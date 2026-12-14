import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import java.util.Properties

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    jvmToolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
        vendor.set(JvmVendorSpec.JETBRAINS)
    }
}

val versionProps = Properties().apply {
    val propsFile = rootProject.layout.projectDirectory.file("version.properties").asFile
    if (propsFile.exists()) {
        propsFile.inputStream().use { load(it) }
    }
}
val appVersion = versionProps.getProperty("appVersion") ?: "1.0.0"
val buildNumber = versionProps.getProperty("buildNumber") ?: "100"
val dynamicPackageVersion = "1.0.$buildNumber"

val bumpBuildNumber by tasks.registering {
    val propsFile = rootProject.layout.projectDirectory.file("version.properties").asFile
    doLast {
        val props = Properties()
        if (propsFile.exists()) {
            propsFile.inputStream().use { props.load(it) }
        }
        val currentBuild = props.getProperty("buildNumber")?.toIntOrNull() ?: 100
        props.setProperty("appVersion", props.getProperty("appVersion") ?: "1.0.0")
        props.setProperty("buildNumber", (currentBuild + 1).toString())
        propsFile.outputStream().use { props.store(it, "Auto-incremented on compile") }
    }
}

tasks.named<Copy>("processResources") {
    dependsOn(bumpBuildNumber)
    from(rootProject.layout.projectDirectory.file("version.properties"))
}

dependencies {
    implementation(project(":shared"))

    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.kotlinx.coroutinesSwing)
    implementation(libs.jna.core)
    implementation(libs.jna.platform)

    compileOnly(libs.compose.uiToolingPreview)
}

compose.desktop {
    application {
        mainClass = "com.voc2048.neiloumei.MainKt"

        jvmArgs += listOf(
            "-Dsun.java2d.d3d=false",
            "-Dsun.java2d.noddraw=true",
            "-Dcompose.reload.devToolsEnabled=false",
            "-Xms24m",
            "-Xmx128m",
            "-XX:+UseG1GC",
            "-XX:MinHeapFreeRatio=10",
            "-XX:MaxHeapFreeRatio=25",
            "-XX:+UseStringDeduplication",
        )

        buildTypes.release.proguard {
            configurationFiles.from(project.file("proguard-rules.pro"))
        }

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            modules("java.base", "java.desktop", "java.logging", "java.sql", "java.management", "jdk.unsupported")
            packageName = "NeiLouMei"
            packageVersion = dynamicPackageVersion
            vendor = "voc2048"
            description = "NeiLouMei Desktop Pet"

            macOS {
                bundleID = "com.voc2048.neiloumei"
                dockName = "你滷味"
                iconFile.set(project.file("src/main/resources/app-icon.icns"))
            }
            windows {
                menuGroup = "NeiLouMei"
                shortcut = true
                iconFile.set(project.file("src/main/resources/app-icon.ico"))
            }
            linux {
                iconFile.set(project.file("src/main/resources/app-icon.png"))
            }
        }
    }
}
