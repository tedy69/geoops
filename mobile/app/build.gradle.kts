plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

val shared = rootProject.layout.projectDirectory.dir("../shared")
val bundledAssets = layout.buildDirectory.dir("generated/geoops/assets")
val bundledResources = layout.buildDirectory.dir("generated/geoops/res")
val testDatasets = layout.buildDirectory.dir("generated/geoops/test-datasets")

val bundleTestDatasets by tasks.registering(Sync::class) {
    from(shared.dir("datasets")) { include("fixture.json", "benchmark.json") }
    into(testDatasets)
}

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
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    sourceSets {
        named("main") {
            assets.srcDir(bundledAssets)
            res.srcDir(bundledResources)
        }
        named("androidTest") {
            assets.srcDir("$projectDir/schemas")
            assets.srcDir(testDatasets)
        }
    }

    testOptions {
        unitTests.isIncludeAndroidResources = false
    }
}

kotlin {
    jvmToolchain(17)
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

tasks.named("preBuild") {
    dependsOn(bundleAssets, bundleResources, bundleTestDatasets)
}

tasks.withType<Test>().configureEach {
    systemProperty("geoops.shared", shared.asFile.absolutePath)
}

dependencyLocking {
    lockAllConfigurations()
    // Kotlin aligns common metadata to the JVM stdlib even when AGP drops the common variant.
    ignoredDependencies.add("org.jetbrains.kotlin:kotlin-stdlib-common")
}

dependencies {
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.maplibre.android)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.core.ktx)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.espresso.core)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}
