// F7-T6: módulo que genera el Baseline Profile de la app con Macrobenchmark.
// Recorre el arranque, el inicio de sesión y las pantallas principales de la versión demo
// (datos ficticios, sin internet) en un teléfono conectado. Ver docs/rendimiento.md.
plugins {
    alias(libs.plugins.android.test)
    alias(libs.plugins.androidx.baselineprofile)
}

android {
    namespace = "cl.duoc.myapplication.baselineprofile"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        // Generar perfiles sin root exige Android 13 (API 33) o superior en el teléfono
        minSdk = 28
        targetSdk = 37
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    targetProjectPath = ":app"

    // Solo la versión demo: el recorrido no depende del servidor ni de cuentas reales
    flavorDimensions += "ambiente"
    productFlavors {
        create("demo") {
            dimension = "ambiente"
        }
    }
}

baselineProfile {
    useConnectedDevices = true
}

dependencies {
    implementation(libs.androidx.junit)
    implementation(libs.androidx.uiautomator)
    implementation(libs.androidx.benchmark.macro.junit4)
}
