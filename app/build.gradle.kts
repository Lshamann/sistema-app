import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.io.InputStream
import java.io.OutputStream
import java.net.URI

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "com.sistema.cacador"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.sistema.cacador"
        minSdk = 26
        targetSdk = 35
        // o número do build do GitHub vira a versão, para o Android aceitar a atualização por cima
        val build = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionCode = build
        versionName = "0.2.$build"
    }

    // Chave fixa: todo APK sai com a mesma assinatura e atualiza por cima sem perder o progresso.
    // A chave não fica no repositório (ele é público): o GitHub Actions cria uma vez e guarda no cache dele.
    val chave = file("chave/arise.keystore")
    signingConfigs {
        if (chave.exists()) create("fixa") {
            storeFile = chave
            storePassword = "arise-pessoal"
            keyAlias = "arise"
            keyPassword = "arise-pessoal"
        }
    }

    buildTypes {
        debug {
            signingConfigs.findByName("fixa")?.let { signingConfig = it }
        }
        release {
            isMinifyEnabled = false
            signingConfigs.findByName("fixa")?.let { signingConfig = it }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.05.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.0")
    implementation("androidx.webkit:webkit:1.13.0")
    implementation("androidx.work:work-runtime-ktx:2.10.1")

    // Health Connect: lê Samsung Health, Google Fit, Strava e outros apps que sincronizam com ele
    implementation("androidx.health.connect:connect-client:1.1.0")

    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.1")
}

// A biblioteca 3D (three.js) vai dentro do app para o corpo 3D funcionar offline.
// Ela é baixada uma única vez, na primeira compilação; depois fica em assets/corpo/three.min.js.
val baixarThree by tasks.registering {
    val destino = file("src/main/assets/corpo/three.min.js")
    outputs.file(destino)
    onlyIf { !destino.exists() }
    doLast {
        destino.parentFile.mkdirs()
        val url = URI("https://cdn.jsdelivr.net/npm/three@0.147.0/build/three.min.js").toURL()
        url.openStream().use { entrada: InputStream ->
            destino.outputStream().use { saida: OutputStream -> entrada.copyTo(saida) }
        }
        logger.lifecycle("three.js salvo em ${destino.path}")
    }
}
tasks.named("preBuild") { dependsOn(baixarThree) }
