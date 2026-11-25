// Configuração do app. Como o projeto tem um módulo só (decisão E1),
// o plugin do Android é aplicado aqui mesmo, na raiz.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.hubwise.books"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.hubwise.books"
        minSdk = 26 // Android 8.0 — mesmo piso do teste das vozes (A0)
        targetSdk = 35
        versionCode = 4
        versionName = "0.4.0-a4a"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    testOptions {
        // testes de banco e de telas rodam no computador (Robolectric), sem celular
        unitTests.isIncludeAndroidResources = true
    }
    // os "desenhos" do banco (schemas/) ficam visíveis para o teste de migração
    // (só na versão de teste/debug; o APK final não leva esses arquivos)
    sourceSets["debug"].assets.srcDir("$projectDir/schemas")
}

ksp {
    // guarda o "desenho" do banco em schemas/ para revisar as migrações futuras
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.datastore.preferences)
    // A3 · importação: tarefas em segundo plano, leitura de EPUB (HTML) e de PDF
    implementation(libs.work.runtime)
    implementation(libs.jsoup)
    implementation(libs.pdfbox.android)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.work.testing)
    testImplementation(libs.room.testing)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
}
