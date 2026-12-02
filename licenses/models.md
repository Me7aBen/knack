# 3D models

The models that a kit's intro can show were made in Blender with scripts written for Knack, from scratch, and are dedicated to the public domain under CC0 1.0
(<https://creativecommons.org/publicdomain/zero/1.0/>).

## Multimeter (`multimeter`)

A digital multimeter with its test leads plugged in. glTF binary, Y up, in meters, origin at the bottom
center, front facing -Z.

| File | What it is |
|---|---|
| `androidApp/src/main/assets/models/multimeter.glb` | The model. Only the Android XR app uses it, to place it in the room. |
| `models/multimeter/hotspots.json` | The 3D position (x, y, z in meters) of each marked point, by id. |
| `shared/src/commonMain/composeResources/files/models/multimeter/turntable_00.webp` … `turntable_35.webp` | The model rendered turning a full circle, 10° per frame, frame 0 from the front, 512 × 512 with a transparent background. Rendered as PNG by the same script and converted with `cwebp -q 80 -alpha_q 100 -m 6`. |
| `shared/src/commonMain/composeResources/files/models/multimeter/turntable_hotspots.json` | For each frame, where each marked point shows (x and y as fractions from the top left) and whether it faces the camera. |

## Mosquito (`mosquito`)

An *Aedes aegypti* mosquito, the one that carries dengue, built from primitives (black body, white lyre on the thorax,
white bands on the abdomen and white rings on the legs) and enlarged so the body is about 30 cm long. glTF binary, Y up,
in meters, origin on the ground under the body, head toward -Z. Made by `models/mosquito/make_mosquito.py`
(`blender -b -P models/mosquito/make_mosquito.py -- <repo root>`), which writes every file below; the frames are then
converted to WebP with the same `cwebp` command as the multimeter's.

| File | What it is |
|---|---|
| `androidApp/src/main/assets/models/mosquito.glb` | The model, for the Android XR app. |
| `models/mosquito/hotspots.json` | The 3D position of each marked point, by id. |
| `shared/src/commonMain/composeResources/files/models/mosquito/turntable_00.webp` … `turntable_35.webp` | The model turning a full circle, 10° per frame, frame 0 from its right side, 512 × 512, transparent background. |
| `shared/src/commonMain/composeResources/files/models/mosquito/turntable_hotspots.json` | For each frame, where each marked point shows and whether it faces the camera. |
