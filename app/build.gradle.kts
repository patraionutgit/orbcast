import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.roborazzi)
}

/**
 * The weather API configuration, in one place: `local.properties` (not in git).
 * Default = the free Open-Meteo plan, no key. For the paid plan see README
 * ("Switching to the paid Open-Meteo plan") and `local.properties.example`.
 */
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use(::load)
}
fun weatherConfig(key: String, default: String): String =
    localProperties.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() } ?: default

/**
 * The upload key for Google Play, from `keystore.properties` (not in git; see
 * `keystore.properties.example` and README, "Publishing on Google Play").
 * Without it, `bundleRelease` produces an unsigned bundle that Play Console rejects.
 */
val keystoreProperties = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use(::load)
}
val hasUploadKey = listOf("storeFile", "storePassword", "keyAlias", "keyPassword")
    .all { !keystoreProperties.getProperty(it).isNullOrBlank() }
/** Local check of the minified release on an emulator only: `-PreleaseWithDebugKey=true`. Never upload that build. */
val releaseWithDebugKey = (findProperty("releaseWithDebugKey") as String?) == "true"

android {
    namespace = "app.orbcast.weather"
    // Compose 1.13 requires API 37.1.
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "app.orbcast.weather"
        minSdk = 26
        targetSdk = 37
        // Each upload to Google Play needs a higher versionCode.
        versionCode = 1
        versionName = "1.0.0"

        // The Open-Meteo URLs and the key (empty on the free plan). The code reads them only from here.
        buildConfigField("String", "WEATHER_BASE_URL", "\"${weatherConfig("weather.baseUrl", "https://api.open-meteo.com/")}\"")
        buildConfigField("String", "WEATHER_GEOCODING_URL", "\"${weatherConfig("weather.geocodingUrl", "https://geocoding-api.open-meteo.com/")}\"")
        buildConfigField("String", "WEATHER_API_KEY", "\"${weatherConfig("weather.apiKey", "")}\"")
    }

    signingConfigs {
        if (hasUploadKey) {
            create("upload") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // R8: smaller, faster app; unused code and resources are removed.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = when {
                releaseWithDebugKey -> signingConfigs.getByName("debug")
                hasUploadKey -> signingConfigs.getByName("upload")
                else -> null
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    androidResources {
        // The language list for choosing the app language in Android 13+ settings.
        generateLocaleConfig = true
    }
    testOptions {
        // Robolectric (screenshot tests) needs the app's resources: fonts, colors.
        unitTests.isIncludeAndroidResources = true
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Stage 6: real data, location, cache, periodic refresh.
    implementation(libs.retrofit)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.play.services.location)

    // The home screen widget.
    implementation(libs.androidx.glance.appwidget)

    testImplementation(libs.junit)

    // Stage 7: screenshot tests (Roborazzi + Robolectric, run on the JVM, no emulator).
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

roborazzi {
    // The reference images live next to the tests, in git; `recordRoborazziDebug` regenerates them,
    // `verifyRoborazziDebug` compares the current screen with them.
    outputDir.set(file("src/test/screenshots"))
}
