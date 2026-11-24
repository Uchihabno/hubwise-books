plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// AAR do sherpa-onnx v1.13.8 (com espeak-ng). Não vai para o Git.
// Para obter: powershell -ExecutionPolicy Bypass -File android\spike-tts\scripts\baixar-sherpa-onnx.ps1
val sherpaOnnxAar = file("libs/sherpa-onnx-1.13.8.aar")
if (!sherpaOnnxAar.exists()) {
    logger.warn(
        "AVISO: ${sherpaOnnxAar.path} não existe. Rode scripts/baixar-sherpa-onnx.ps1 " +
            "antes de compilar, senão o código não encontra as classes do sherpa-onnx."
    )
}

android {
    namespace = "com.hubwise.books.spiketts"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.hubwise.books.spiketts"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1-spike"

        ndk {
            // Só celulares arm64. Emulador x86 não serve para medir desempenho.
            abiFilters += listOf("arm64-v8a")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(files(sherpaOnnxAar))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    testImplementation(libs.junit)
}
