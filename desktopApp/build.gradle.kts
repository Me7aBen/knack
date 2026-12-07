import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    jvmToolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
        vendor.set(JvmVendorSpec.JETBRAINS)
    }
}

dependencies {
    implementation(projects.shared)
    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutines.swing)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.cio)
    implementation(libs.ktor.server.websockets)

    testImplementation(libs.kotlin.test)
    testImplementation(libs.compose.ui.test)
}

// The app saves attempts on disk; tests get a fresh folder of their own instead of the user's.
tasks.test {
    val dataDir = layout.buildDirectory.dir("test-data")
    systemProperty("knack.data.dir", dataDir.get().asFile.absolutePath)
    // Each app in a test starts past the first-run screen, with every other setting at its default.
    systemProperty("knack.settings.app.firstRunDone", "true")
    // Tests make no sound and put no Java icon in the macOS Dock.
    systemProperty("knack.sound", "off")
    systemProperty("apple.awt.UIElement", "true")
    doFirst { dataDir.get().asFile.deleteRecursively() }
}

compose.desktop {
    application {
        mainClass = "io.github.me7aben.knack.desktop.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "Knack"
            packageVersion = "1.0.0"
            macOS { iconFile.set(project.file("icons/knack.icns")) }
            windows {
                iconFile.set(project.file("icons/knack.ico"))
                // Start menu entry and desktop shortcut, so Knack can be found after installing it.
                menu = true
                menuGroup = "Knack"
                shortcut = true
            }
            linux { iconFile.set(project.file("icons/knack.png")) }
        }
    }
}
