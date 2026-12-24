plugins {
    kotlin("jvm") version "2.0.21"
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21"
    id("org.jetbrains.compose") version "1.7.1"
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation("org.json:json:20240303")
    implementation("net.java.dev.jna:jna:5.14.0")
    for (m in listOf("lwjgl", "lwjgl-tinyfd")) {
        implementation("org.lwjgl:$m:3.3.4")
        runtimeOnly("org.lwjgl:$m:3.3.4:natives-windows")
    }
    for (m in listOf("base", "graphics", "media")) implementation("org.openjfx:javafx-$m:21.0.5:win")
}

kotlin { jvmToolchain(17) }

compose.desktop {
    application {
        mainClass = "MainKt"
        jvmArgs += listOf("-Xms256m", "-XX:+UseZGC")  // без пауз збирача сміття
        jvmArgs += "-Dprism.order=sw"  // JavaFX лише для звуку: не займає відеокарту
        nativeDistributions {
            packageName = "Maxann"
            packageVersion = "1.0.0"
            includeAllModules = true
            appResourcesRootDir.set(project.layout.projectDirectory.dir("resources"))
            windows { iconFile.set(project.file("icon.ico")) }
        }
    }
}
