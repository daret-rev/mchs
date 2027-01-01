plugins {
    kotlin("jvm") version "2.2.21"
    id("org.jetbrains.compose") version "1.7.3"
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.21"
}

group = "com.dar.daret_rev"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
    maven("https://maven.pkg.jetbrains.space/public/p/compose/dev")
    google()
}

dependencies {
    testImplementation(kotlin("test"))

    // Compose Desktop
    implementation(compose.desktop.currentOs)
    // ORM фреймворк Exposed
    implementation("org.jetbrains.exposed:exposed-core:0.51.1")
    implementation("org.jetbrains.exposed:exposed-dao:0.51.1")
    implementation("org.jetbrains.exposed:exposed-jdbc:0.51.1")

    // Драйвер SQLite
    implementation("org.xerial:sqlite-jdbc:3.45.3.0")
    implementation("org.apache.poi:poi-ooxml:5.4.1")

    // работа с датами
    implementation("org.jetbrains.exposed:exposed-java-time:0.51.1")

    // работа с файловой системой
    //implementation("org.jetbrains.compose.components:components-swing:1.6.11")
}

compose.desktop {
    application {
        mainClass = "com.dar.daret_rev.MainKt"

        nativeDistributions {
            targetFormats(org.jetbrains.compose.desktop.application.dsl.TargetFormat.Msi)
            packageName = "MCHS"
            packageVersion = "1.0.0"
            vendor = "Daret (daret-rev)"
            includeAllModules = true

            windows {
                menuGroup = "MCHS"
                shortcut = true
                console = true
            }
        }
    }
}

kotlin {
    jvmToolchain(21)
}

tasks.test {
    useJUnitPlatform()
}

tasks.processResources {
    from("docs_user") {
        into("help")
    }
}