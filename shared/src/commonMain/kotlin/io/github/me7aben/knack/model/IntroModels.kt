package io.github.me7aben.knack.model

/**
 * The 3D models bundled with the app that an [Intro] can show, each with the ids of the points it
 * has marked. A kit names a model; it never carries one, so a kit stays plain text.
 */
object IntroModels {
    /** A digital multimeter with its test leads plugged in. */
    const val MULTIMETER = "multimeter"

    /** An Aedes aegypti mosquito, the one that carries dengue, enlarged. */
    const val MOSQUITO = "mosquito"

    /** The marked points of each model, in the order an editor lists them. */
    val hotspots: Map<String, List<String>> =
        mapOf(
            MULTIMETER to
                listOf(
                    "display",
                    "dial",
                    "off",
                    "socket_10a",
                    "socket_vohm",
                    "socket_com",
                    "probe_red",
                    "probe_black",
                ),
            MOSQUITO to listOf("proboscis", "eyes", "lyre", "wings", "abdomen", "legs"),
        )

    /** The names a kit can use. */
    val names: Set<String> get() = hotspots.keys

    /** How many points an intro can mark: enough to explore, few enough to stay short. */
    val hotspotCount: IntRange = 2..8
}
