import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.roborazzi)
}

/**
 * Configurarea API-ului meteo, într-un singur loc: `local.properties` (nu intră în git).
 * Implicit = planul gratuit Open-Meteo, fără cheie. Pentru planul plătit vezi README
 * („Trecerea pe planul plătit Open-Meteo”) și `local.properties.example`.
 */
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use(::load)
}
fun weatherConfig(key: String, default: String): String =
    localProperties.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() } ?: default

android {
    namespace = "app.orbcast.weather"
    // Compose 1.13 cere API 37.1.
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "app.orbcast.weather"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"

        // Adresele Open-Meteo și cheia (goală pe planul gratuit). Codul le citește doar de aici.
        buildConfigField("String", "WEATHER_BASE_URL", "\"${weatherConfig("weather.baseUrl", "https://api.open-meteo.com/")}\"")
        buildConfigField("String", "WEATHER_GEOCODING_URL", "\"${weatherConfig("weather.geocodingUrl", "https://geocoding-api.open-meteo.com/")}\"")
        buildConfigField("String", "WEATHER_API_KEY", "\"${weatherConfig("weather.apiKey", "")}\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    androidResources {
        // Lista de limbi pentru alegerea limbii aplicației din setările Android 13+.
        generateLocaleConfig = true
    }
    testOptions {
        // Robolectric (screenshot tests) are nevoie de resursele aplicației: fonturi, culori.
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

    // Etapa 6: date reale, locație, cache, reîmprospătare periodică.
    implementation(libs.retrofit)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.play.services.location)

    // Widget-ul de pe ecranul principal.
    implementation(libs.androidx.glance.appwidget)

    testImplementation(libs.junit)

    // Etapa 7: screenshot tests (Roborazzi + Robolectric, rulează pe JVM, fără emulator).
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

roborazzi {
    // Imaginile de referință stau lângă teste, în git; `recordRoborazziDebug` le regenerează,
    // `verifyRoborazziDebug` compară ecranul actual cu ele.
    outputDir.set(file("src/test/screenshots"))
}
