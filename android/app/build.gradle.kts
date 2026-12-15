import java.util.Properties
import java.time.LocalDate
import java.time.ZoneId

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
    compileSdk = 36

    defaultConfig {
        applicationId = "com.hubwise.books.santa" // TESTE SANTA: instala ao lado do app da Play
        minSdk = 26 // Android 8.0 — mesmo piso do teste das vozes (A0)
        targetSdk = 36
        versionCode = 18
        versionName = "1.0.0-teste-santa"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // a voz (sherpa-onnx) só tem bibliotecas nativas úteis em celulares arm64 (spike A0)
        ndk { abiFilters += listOf("arm64-v8a") }
        // versão de teste com validade: ./gradlew assembleDebug -PtesteDias=7
        // (sem a opção, o app não expira). A data é fixada na hora do build.
        // ou com data fixa: -PtesteAte=2026-12-05 (vale até 23h59 desse dia, horário de Brasília)
        val testeDias = (project.findProperty("testeDias") as String?)?.toLongOrNull() ?: 0L
        val testeAte = project.findProperty("testeAte") as String?
        val expira = when {
            testeAte != null -> LocalDate.parse(testeAte).plusDays(1)
                .atStartOfDay(ZoneId.of("America/Sao_Paulo")).toInstant().toEpochMilli() - 60_000
            testeDias > 0 -> System.currentTimeMillis() + testeDias * 24 * 60 * 60 * 1000
            else -> 0L
        }
        buildConfigField("long", "TEST_EXPIRES_AT", "${expira}L")
    }

    // A8 · assinatura da versão de loja: a chave fica SÓ no computador do Bruno
    // (android/app/keystore.properties + o arquivo .jks), nunca no Git. Sem ela, o release
    // é assinado com a chave de teste (serve só para conferir o build, não para a loja).
    val keystoreFile = rootProject.file("keystore.properties")
    val keystore = Properties().apply { if (keystoreFile.isFile) keystoreFile.inputStream().use { load(it) } }
    if (!keystoreFile.isFile) {
        logger.warn("AVISO: sem keystore.properties — a versão de release sai com a chave de TESTE e a Play Store não aceita.")
    }
    signingConfigs {
        if (keystoreFile.isFile) {
            create("upload") {
                // caminho com barras normais (C:/dev/...): no .properties, "\" é lido como escape
                storeFile = rootProject.file(requireNotNull(keystore.getProperty("storeFile")) { "storeFile ausente em keystore.properties" })
                storePassword = keystore.getProperty("storePassword")
                keyAlias = keystore.getProperty("keyAlias")
                keyPassword = keystore.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = if (keystoreFile.isFile) signingConfigs.getByName("upload") else signingConfigs.getByName("debug")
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
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        // testes de banco e de telas rodam no computador (Robolectric), sem celular
        unitTests.isIncludeAndroidResources = true
    }
    // os "desenhos" do banco (schemas/) ficam visíveis para o teste de migração
    // (só na versão de teste/debug; o APK final não leva esses arquivos)
    sourceSets["debug"].assets.srcDir("$projectDir/schemas")
    // A4b: a voz Piper faber vai dentro do APK (assets/vozes/piper-faber), fora do Git
    sourceSets["main"].assets.srcDir("$projectDir/voz-embutida")
    // TESTE SANTA: só a voz Kokoro vai no APK (a Faber fica de fora)
    androidResources { ignoreAssetsPattern = "!piper-faber:!.svn:!.git:!.ds_store:!*.scc:.*:<dir>_*:!CVS:!thumbs.db:!picasa.ini:!*~" }
}

ksp {
    // guarda o "desenho" do banco em schemas/ para revisar as migrações futuras
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    // motor de voz offline (sherpa-onnx v1.13.8, decisão do spike A0). O AAR fica em libs/,
    // fora do Git: android/spike-tts/scripts/baixar-sherpa-onnx.ps1 baixa e confere o SHA-256.
    implementation(files("libs/sherpa-onnx-1.13.8.aar"))
    // A5: notificação, tela de bloqueio, fone e Bluetooth (sessão de mídia padrão do Android)
    implementation(libs.media3.session)
    implementation(libs.media3.common)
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

// A4b: sem a voz ou sem o motor, o app compila mas não fala. Falhar cedo, explicando o que fazer.
val conferirVoz by tasks.registering {
    val voz = file("voz-embutida/vozes/piper-faber/pt_BR-faber-medium.onnx")
    val aar = file("libs/sherpa-onnx-1.13.8.aar")
    doLast {
        if (!aar.isFile) throw GradleException(
            "Falta libs/sherpa-onnx-1.13.8.aar. Copie de android/spike-tts/app/libs/ " +
                "(ou rode android/spike-tts/scripts/baixar-sherpa-onnx.ps1 e copie de lá).",
        )
        if (!voz.isFile) throw GradleException(
            "Falta a voz embutida. Rode: powershell -ExecutionPolicy Bypass -File android\\app\\scripts\\preparar-voz.ps1",
        )
    }
}
tasks.named("preBuild") { dependsOn(conferirVoz) }
