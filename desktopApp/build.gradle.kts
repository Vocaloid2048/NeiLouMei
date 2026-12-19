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
    dependsOn(
        bumpBuildNumber,
        ":addons:schedule-addon:jar",
        ":addons:pomodoro-addon:jar",
        ":addons:music-addon:jar",
        ":addons:sysmon-addon:jar",
        ":addons:minigame-addon:jar",
    )
    from(rootProject.layout.projectDirectory.file("version.properties"))
    from(project(":addons:schedule-addon").tasks.named<Jar>("jar").flatMap { it.archiveFile }) {
        into("addons")
        rename { "schedule-addon.jar" }
    }
    from(project(":addons:pomodoro-addon").tasks.named<Jar>("jar").flatMap { it.archiveFile }) {
        into("addons")
        rename { "pomodoro-addon.jar" }
    }
    from(project(":addons:music-addon").tasks.named<Jar>("jar").flatMap { it.archiveFile }) {
        into("addons")
        rename { "music-addon.jar" }
    }
    from(project(":addons:sysmon-addon").tasks.named<Jar>("jar").flatMap { it.archiveFile }) {
        into("addons")
        rename { "sysmon-addon.jar" }
    }
    from(project(":addons:minigame-addon").tasks.named<Jar>("jar").flatMap { it.archiveFile }) {
        into("addons")
        rename { "minigame-addon.jar" }
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(project(":addon-api"))

    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.kotlinx.coroutinesSwing)
    implementation(libs.jna.core)
    implementation(libs.jna.platform)

    compileOnly(libs.compose.uiToolingPreview)
}

tasks.withType<JavaExec>().configureEach {
    environment("SKIKO_RENDER_API", "SOFTWARE")
    systemProperty("skiko.renderApi", "SOFTWARE")
}

compose.desktop {
    application {
        mainClass = "com.voc2048.neiloumei.MainKt"

        jvmArgs += listOf(
            "-Dskiko.renderApi=SOFTWARE",
            "-Xms16m",
            "-Xmx512m",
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
