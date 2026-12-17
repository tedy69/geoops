plugins {
    id("com.android.application") version "8.13.2"
    id("org.jetbrains.kotlin.android") version "2.2.21"
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.21"
    id("org.jetbrains.kotlin.plugin.serialization") version "2.2.21"
}

val shared = rootProject.layout.projectDirectory.dir("../shared")
val bundledAssets = layout.buildDirectory.dir("generated/geoops/assets")
val bundledResources = layout.buildDirectory.dir("generated/geoops/res")

val bundleAssets by tasks.registering(Sync::class) {
    from(shared.dir("datasets")) {
        include("demo.json", "demo.metadata.json")
        into("geoops/datasets")
    }
    from(shared.dir("map-styles")) { into("geoops/map-styles") }
    from(shared.file("resources.json")) { into("geoops") }
    from(shared.file("fonts/OFL.txt")) {
        rename { "plus-jakarta-sans.txt" }
        into("geoops/licenses")
    }
    into(bundledAssets)
}

val bundleResources by tasks.registering(Sync::class) {
    from(shared.file("fonts/plus_jakarta_sans.ttf")) { into("font") }
    from(shared.file("branding/app-icon.png")) {
        rename { "app_icon.png" }
        into("drawable-nodpi")
    }
    into(bundledResources)
}

android {
    namespace = "com.geoops.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.geoops.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures { compose = true }
    sourceSets.named("main") {
        assets.srcDir(bundledAssets)
        res.srcDir(bundledResources)
    }
}

kotlin { jvmToolchain(17) }

tasks.named("preBuild") { dependsOn(bundleAssets, bundleResources) }

dependencyLocking {
    lockAllConfigurations()
    // Kotlin aligns common metadata to the JVM stdlib even when AGP drops the common variant.
    ignoredDependencies.add("org.jetbrains.kotlin:kotlin-stdlib-common")
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.10.01"))
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.compose.material3:material3")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
}
