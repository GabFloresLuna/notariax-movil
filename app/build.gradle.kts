import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.androidx.baselineprofile)
}

android {
    namespace = "cl.duoc.myapplication"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "cl.duoc.myapplication"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            // F7-T3: R8 (código) + recursos sin usar; reglas propias en proguard-rules.pro
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // La firma de release se configura fuera del repo (ver docs/release.md); sin ella el
            // APK release queda sin firmar y solo sirve para probar R8 con `assembleRelease`.
            val llaves = rootProject.file("keystore.properties")
            if (llaves.exists()) {
                val datos = Properties().apply { llaves.inputStream().use { load(it) } }
                signingConfig = signingConfigs.create("release") {
                    storeFile = file(datos.getProperty("storeFile"))
                    storePassword = datos.getProperty("storePassword")
                    keyAlias = datos.getProperty("keyAlias")
                    keyPassword = datos.getProperty("keyPassword")
                }
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }

    // Dos versiones de la app: "xano" usa el servidor real y "demo" funciona sola, sin internet
    flavorDimensions += "ambiente"
    productFlavors {
        create("xano") {
            dimension = "ambiente"
        }
        create("demo") {
            dimension = "ambiente"
            // Se puede instalar junto a la versión xano (otro applicationId y otra base de datos)
            applicationIdSuffix = ".demo"
            versionNameSuffix = "-demo"
        }
    }
}

// F7-T6: Compose trata como estables los modelos inmutables (ver compose_stability.conf)
composeCompiler {
    stabilityConfigurationFiles.add(project.layout.projectDirectory.file("compose_stability.conf"))
}

// F7-T6: el perfil se genera con la versión demo (no necesita internet) y se guarda en
// src/main, así lo usan las dos versiones. Regenerar: ./gradlew :app:generateDemoReleaseBaselineProfile
baselineProfile {
    mergeIntoMain = true
    // Solo se regenera a mano (con un teléfono conectado), no en cada compilación de release
    automaticGenerationDuringBuild = false
    // Solo la versión demo genera el perfil (no usa servidor ni cuentas reales)
    variants {
        create("demo") {
            from(project(":baselineprofile"))
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    // MockK: simula la API y el DAO en las pruebas unitarias
    testImplementation(libs.mockk)
    // Pruebas de corrutinas y de Flow (ViewModels con StateFlow)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    // MockWebServer: prueba el interceptor de token y el manejo de 401 (F0-T3)
    testImplementation(libs.okhttp.mockwebserver)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    // Room: persistencia local
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Retrofit: conexión con la API (Xano)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)

    // OkHttp: cliente HTTP base (interceptor de token, timeouts y logging solo en debug)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging.interceptor)
    // F4-T4: QR del código de verificación en el comprobante (solo generación)
    implementation(libs.zxing.core)
    // F6-T1: escanear el QR del verificador con el lector de Google (la app no pide la cámara)
    implementation(libs.play.services.code.scanner)
    // F6-T2: WorkManager revisa cada 15 min si cambió el estado de los trámites y avisa
    implementation(libs.androidx.work.runtime.ktx)
    // F7-T5: ListDetailPaneScaffold (lista y detalle lado a lado en pantallas anchas)
    implementation(libs.androidx.compose.material3.adaptive.layout)
    implementation(libs.androidx.compose.material3.adaptive.navigation)
    // F7-T6: instala el Baseline Profile al instalar la app, para que el arranque sea más rápido
    implementation(libs.androidx.profileinstaller)
}
