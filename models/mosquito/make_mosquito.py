"""
Builds the Aedes aegypti mosquito of Knack's dengue kit from primitives, then renders its turntable
and exports the glTF model. Run with Blender 5.x, headless:

    blender -b -P models/mosquito/make_mosquito.py -- <repo root>

Writes, relative to the repo root:
  models/mosquito/hotspots.json                       3D position of each marked point (glTF axes, meters)
  build/mosquito-frames/turntable_NN.png              36 frames, 10 degrees apart, frame 0 seen from the side
  shared/.../files/models/mosquito/turntable_hotspots.json   where each point shows on each frame
  androidApp/src/main/assets/models/mosquito.glb      the model, Y up, origin on the ground under the body

The frames are converted to WebP afterwards (see licenses/models.md). The model is enlarged: the body
is about 30 cm long so it reads in a room.
"""

import json
import math
import os
import sys

import bpy
from bpy_extras.object_utils import world_to_camera_view
from mathutils import Vector

ROOT = sys.argv[sys.argv.index("--") + 1] if "--" in sys.argv else os.getcwd()
FRAMES = 36
SIZE = 512
# Smallest distance between two markers on one picture, as a fraction of its side.
MIN_GAP = 0.11

# ---------------------------------------------------------------- scene and materials

bpy.ops.wm.read_factory_settings(use_empty=True)
scene = bpy.context.scene


def material(name, color, roughness=0.4, alpha=1.0, metallic=0.0, specular=0.5):
    mat = bpy.data.materials.new(name)
    mat.use_nodes = True
    bsdf = mat.node_tree.nodes["Principled BSDF"]
    bsdf.inputs["Base Color"].default_value = (*color, 1.0)
    bsdf.inputs["Roughness"].default_value = roughness
    bsdf.inputs["Metallic"].default_value = metallic
    bsdf.inputs["Specular IOR Level"].default_value = specular
    if alpha < 1.0:
        bsdf.inputs["Alpha"].default_value = alpha
        mat.surface_render_method = "BLENDED"
    return mat


BLACK = material("chitin", (0.012, 0.012, 0.016), roughness=0.62, specular=0.25)
WHITE = material("white-scales", (0.95, 0.95, 0.92), roughness=0.7, specular=0.2)
EYE = material("eye", (0.09, 0.03, 0.025), roughness=0.18)
WING = material("wing", (0.82, 0.86, 0.9), roughness=0.15, alpha=0.28)

root = bpy.data.objects.new("mosquito", None)
scene.collection.objects.link(root)
opaque = []
wings = []


def add(obj, mat, solid=True):
    obj.data.materials.append(mat)
    obj.parent = root
    bpy.ops.object.shade_smooth()
    (opaque if solid else wings).append(obj)
    return obj


def ellipsoid(center, radii, mat, segments=32):
    bpy.ops.mesh.primitive_uv_sphere_add(segments=segments, ring_count=segments // 2, location=center)
    obj = bpy.context.active_object
    obj.scale = radii
    return add(obj, mat)


def rod(p0, p1, radius, mat):
    """A cylinder from p0 to p1, closed with small spheres so joints look round."""
    p0, p1 = Vector(p0), Vector(p1)
    axis = p1 - p0
    bpy.ops.mesh.primitive_cylinder_add(vertices=16, radius=radius, depth=axis.length, location=(p0 + p1) / 2)
    obj = bpy.context.active_object
    obj.rotation_mode = "QUATERNION"
    obj.rotation_quaternion = Vector((0, 0, 1)).rotation_difference(axis.normalized())
    add(obj, mat)
    bpy.ops.mesh.primitive_uv_sphere_add(segments=12, ring_count=6, radius=radius, location=p1)
    add(bpy.context.active_object, mat)
    return obj


def banded(points, radius, bands, base=BLACK, band=WHITE):
    """A jointed path; `bands` lists, per segment, how many white rings it carries along its length."""
    for (a, b), rings in zip(zip(points, points[1:]), bands):
        a, b = Vector(a), Vector(b)
        if rings == 0:
            rod(a, b, radius, base)
            continue
        pieces = rings * 2
        for i in range(pieces):
            rod(a.lerp(b, i / pieces), a.lerp(b, (i + 1) / pieces), radius, band if i % 2 == 0 else base)


# ---------------------------------------------------------------- body (head toward +Y, ground at z = 0)

BODY_Z = 0.1

# Head, eyes, proboscis, palps and antennae.
ellipsoid((0, 0.088, BODY_Z), (0.022, 0.022, 0.022), BLACK)
for side in (-1, 1):
    ellipsoid((side * 0.014, 0.094, BODY_Z + 0.006), (0.014, 0.016, 0.017), EYE)
banded([(0, 0.105, BODY_Z - 0.004), (0, 0.16, BODY_Z - 0.026), (0, 0.19, BODY_Z - 0.04)], 0.0028, [0, 0])
for side in (-1, 1):
    banded([(side * 0.004, 0.104, BODY_Z - 0.002), (side * 0.007, 0.128, BODY_Z - 0.01)], 0.0026, [1])
    rod((side * 0.006, 0.1, BODY_Z + 0.014), (side * 0.02, 0.135, BODY_Z + 0.05), 0.0014, BLACK)

# Thorax with the white lyre on its back: two curved stripes and two straight ones between them.
ellipsoid((0, 0.04, BODY_Z + 0.004), (0.03, 0.045, 0.036), BLACK)


def on_thorax(x, y):
    """A point on the top of the thorax, a little above its surface."""
    cx, cy, cz = 0, 0.04, BODY_Z + 0.004
    rx, ry, rz = 0.03, 0.045, 0.036
    u, v = (x - cx) / rx, (y - cy) / ry
    z = cz + rz * math.sqrt(max(0.0, 1 - u * u - v * v)) + 0.0015
    return (x, y, z)


for side in (-1, 1):
    arc = [on_thorax(side * (0.017 - 0.006 * math.sin(t * math.pi)), 0.068 - 0.05 * t) for t in [i / 8 for i in range(9)]]
    for a, b in zip(arc, arc[1:]):
        rod(a, b, 0.0024, WHITE)
    line = [on_thorax(side * 0.004, 0.06 - 0.035 * t) for t in [i / 4 for i in range(5)]]
    for a, b in zip(line, line[1:]):
        rod(a, b, 0.0016, WHITE)

# Abdomen: tapering black segments, each with a white band at its front.
segments = 8
for i in range(segments):
    t = i / (segments - 1)
    y = -0.012 - i * 0.021
    z = BODY_Z - 0.002 - 0.012 * t
    r = 0.022 - 0.011 * t
    ellipsoid((0, y, z), (r, 0.014, r * 0.9), BLACK, segments=24)
    bpy.ops.mesh.primitive_torus_add(location=(0, y + 0.009, z), major_radius=r * 0.86, minor_radius=0.0026,
                                     rotation=(math.pi / 2, 0, 0))
    add(bpy.context.active_object, WHITE)

# Wings: thin translucent blades over the abdomen, a little apart.
for side in (-1, 1):
    bpy.ops.mesh.primitive_circle_add(vertices=48, radius=1, fill_type="NGON", location=(side * 0.024, -0.06, BODY_Z + 0.03))
    wing = bpy.context.active_object
    wing.scale = (0.016, 0.085, 1)
    wing.rotation_euler = (math.radians(-6), math.radians(side * 8), math.radians(side * 12))
    add(wing, WING, solid=False)

# Legs: three pairs from under the thorax; the hind pair raised behind, as Aedes holds it. Each leg ends
# in a long tarsus ringed in white, the mark of Aedes aegypti.
LEGS = [
    # (y of the hip, knee, ankle, foot) for the right side; the left mirrors x.
    ((0.055, BODY_Z - 0.02), (0.05, 0.11, BODY_Z + 0.03), (0.055, 0.15, 0.035), (0.068, 0.19, 0.0)),
    ((0.04, BODY_Z - 0.024), (0.085, 0.045, BODY_Z + 0.035), (0.12, 0.03, 0.03), (0.165, 0.02, 0.0)),
    ((0.025, BODY_Z - 0.02), (0.06, -0.03, BODY_Z + 0.04), (0.07, -0.115, BODY_Z + 0.05), (0.06, -0.185, BODY_Z + 0.095)),
]
for (hip_y, hip_z), knee, ankle, foot in LEGS:
    for side in (-1, 1):
        hip = (side * 0.012, hip_y, hip_z)
        pts = [hip, (side * knee[0], knee[1], knee[2]), (side * ankle[0], ankle[1], ankle[2]),
               (side * foot[0], foot[1], foot[2])]
        banded(pts, 0.0032, [0, 1, 3])

# ---------------------------------------------------------------- marked points (model space)

HOTSPOTS = {
    "proboscis": (0, 0.165, BODY_Z - 0.028),
    "eyes": (0.027, 0.096, BODY_Z + 0.008),
    "lyre": on_thorax(0.012, 0.03),
    "wings": (0.03, -0.035, BODY_Z + 0.05),
    "abdomen": (0.014, -0.15, BODY_Z - 0.012),
    "legs": (0.15, 0.022, 0.012),
}

# ---------------------------------------------------------------- light and camera

world = bpy.data.worlds.new("world")
scene.world = world
world.use_nodes = True
world.node_tree.nodes["Background"].inputs["Color"].default_value = (0.25, 0.27, 0.3, 1)
world.node_tree.nodes["Background"].inputs["Strength"].default_value = 0.5


def area(name, location, energy, size):
    data = bpy.data.lights.new(name, "AREA")
    data.energy = energy
    data.size = size
    light = bpy.data.objects.new(name, data)
    light.location = location
    scene.collection.objects.link(light)
    direction = Vector((0, 0, 0.08)) - Vector(location)
    light.rotation_euler = direction.to_track_quat("-Z", "Y").to_euler()


area("key", (0.6, 0.35, 0.7), 45, 0.6)
area("fill", (-0.5, 0.4, 0.4), 14, 0.8)
area("rim", (0.0, -0.7, 0.5), 40, 0.5)

cam_data = bpy.data.cameras.new("camera")
cam_data.lens = 84
camera = bpy.data.objects.new("camera", cam_data)
scene.collection.objects.link(camera)
scene.camera = camera
camera.location = (0.94, 0.0, 0.36)
target = Vector((0, -0.005, 0.075))
camera.rotation_euler = (target - camera.location).to_track_quat("-Z", "Y").to_euler()

scene.render.engine = "BLENDER_EEVEE"
scene.render.resolution_x = SIZE
scene.render.resolution_y = SIZE
scene.render.film_transparent = True
scene.view_settings.view_transform = "Standard"
scene.render.image_settings.file_format = "PNG"
scene.render.image_settings.color_mode = "RGBA"

# ---------------------------------------------------------------- turntable

frames_dir = os.path.join(ROOT, "build", "mosquito-frames")
os.makedirs(frames_dir, exist_ok=True)
spots_per_frame = []
for frame in range(FRAMES):
    root.rotation_euler = (0, 0, math.radians(10 * frame))
    bpy.context.view_layer.update()
    for w in wings:
        w.hide_render = False
    scene.render.filepath = os.path.join(frames_dir, f"turntable_{frame:02d}.png")
    bpy.ops.render.render(write_still=True)

    # Visibility: a point shows when nothing opaque stands between it and the camera (wings are clear).
    for w in wings:
        w.hide_viewport = True
    bpy.context.view_layer.update()
    depsgraph = bpy.context.evaluated_depsgraph_get()
    spots = {}
    for name, local in HOTSPOTS.items():
        world_point = root.matrix_world @ Vector(local)
        ndc = world_to_camera_view(scene, camera, world_point)
        to_point = world_point - camera.location
        hit, location, *_ = scene.ray_cast(depsgraph, camera.location, to_point.normalized(), distance=to_point.length)
        visible = (not hit) or (location - world_point).length < 0.012
        spots[name] = {"x": round(ndc.x, 6), "y": round(1 - ndc.y, 6), "visible": bool(visible), "depth": to_point.length}
    # Markers must not pile up: when two visible points land closer than MIN_GAP on the picture, only the
    # one nearer the camera shows in this frame; the other shows once the model turns.
    kept = []
    for name in sorted(spots, key=lambda n: spots[n]["depth"]):
        spot = spots[name]
        if spot["visible"]:
            if any(math.hypot(spot["x"] - spots[k]["x"], spot["y"] - spots[k]["y"]) < MIN_GAP for k in kept):
                spot["visible"] = False
            else:
                kept.append(name)
    for spot in spots.values():
        del spot["depth"]
    for w in wings:
        w.hide_viewport = False
    spots_per_frame.append({"frame": frame, "hotspots": spots})

root.rotation_euler = (0, 0, 0)
bpy.context.view_layer.update()

shared_dir = os.path.join(ROOT, "shared", "src", "commonMain", "composeResources", "files", "models", "mosquito")
os.makedirs(shared_dir, exist_ok=True)
with open(os.path.join(shared_dir, "turntable_hotspots.json"), "w") as f:
    json.dump(spots_per_frame, f, indent=1)

# glTF axes: Blender (x, y, z) with z up becomes (x, z, -y); the head ends up toward -Z, the front.
with open(os.path.join(ROOT, "models", "mosquito", "hotspots.json"), "w") as f:
    json.dump({k: [round(v[0], 5), round(v[2], 5), round(-v[1], 5)] for k, v in HOTSPOTS.items()}, f, indent=2)

# ---------------------------------------------------------------- model for Android XR

bpy.ops.object.select_all(action="DESELECT")
for obj in opaque + wings:
    obj.select_set(True)
assets = os.path.join(ROOT, "androidApp", "src", "main", "assets", "models")
os.makedirs(assets, exist_ok=True)
bpy.ops.export_scene.gltf(filepath=os.path.join(assets, "mosquito.glb"), export_format="GLB", use_selection=True,
                          export_yup=True, export_apply=True)
print("mosquito: done")
