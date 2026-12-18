plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("io.gitlab.arturbosch.detekt")
}

detekt {
    toolVersion = "1.23.8"
    buildUponDefaultConfig = true
    config.setFrom(rootProject.files("config/detekt/detekt.yml"))
    baseline = rootProject.file("config/detekt/baseline.xml")
    source.setFrom(
        files(
            "src/main/java",
            "src/main/kotlin",
            "src/test/java",
            "src/test/kotlin",
            "src/androidTest/java",
            "src/androidTest/kotlin",
        ),
    )
}

tasks.withType<io.gitlab.arturbosch.detekt.Detekt>().configureEach {
    jvmTarget = "17"
    reports {
        html.required.set(true)
        sarif.required.set(true)
    }
}

tasks.withType<io.gitlab.arturbosch.detekt.DetektCreateBaselineTask>().configureEach {
    jvmTarget = "17"
}

tasks.register("detektAll") {
    group = "verification"
    description = "Run detekt formatting and type-aware analysis for the app and both test source sets."
    dependsOn(
        "detekt",
        "detektDebug",
        "detektDebugUnitTest",
        "detektDebugAndroidTest",
    )
}

android {
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    namespace = "com.nassian.cloudrelay"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.nassian.cloudrelay"
        minSdk = 30
        targetSdk = 36
        versionCode = 7
        versionName = "0.5.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    signingConfigs {
        getByName("debug") {
            storeFile = rootProject.file("signing/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        // Release signing is optional: without these variables the release APK stays
        // unsigned (as in CI).
        val releaseKeystore = providers.environmentVariable("CLOUD_RELAY_KEYSTORE").orNull
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storeType = "PKCS12"
                storePassword = providers.environmentVariable("CLOUD_RELAY_KEYSTORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("CLOUD_RELAY_KEY_ALIAS").getOrElse("cloud-relay-release")
                keyPassword = providers.environmentVariable("CLOUD_RELAY_KEY_PASSWORD")
                    .orElse(providers.environmentVariable("CLOUD_RELAY_KEYSTORE_PASSWORD"))
                    .get()
            }
        }
    }
    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            resValue("string", "app_name", "Cloud Relay Debug")
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isDebuggable = false
            // R8 shrinks, optimizes and obfuscates the release build. Upload
            // build/outputs/mapping/release/mapping.txt to Play with each bundle.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            resValue("string", "app_name", "Cloud Relay")
            signingConfig = signingConfigs.findByName("release")
        }
    }
}

dependencies {
    detektPlugins("io.gitlab.arturbosch.detekt:detekt-formatting:1.23.8")
    implementation("androidx.activity:activity-compose:1.10.1")
    // Align Compose with the existing Kotlin 2.1 / AGP 8.10 toolchain.
    val composeBom = platform("androidx.compose:compose-bom:2025.05.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    implementation("androidx.webkit:webkit:1.14.0")
    // Google Play in-app review (Play Core SDK Terms of Service, not open source).
    implementation("com.google.android.play:review:2.0.2")
    constraints {
        // play-services-basement brings Fragment 1.1.0, which breaks ActivityResult permission requests.
        implementation("androidx.fragment:fragment:1.8.6")
    }
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.9.0")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    // Override Compose's older transitive Espresso, which reflects on removed InputManager APIs.
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
