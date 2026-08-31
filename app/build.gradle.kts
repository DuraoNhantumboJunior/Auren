import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    id("com.google.devtools.ksp") version "2.2.10-2.0.2" // versão confirmada para Kotlin 2.2.10

}
// Lê a chave da YouTube Data API do local.properties (NUNCA vai para o Git)
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

android {
    namespace = "com.duraojnr.auren"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.duraojnr.auren"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "YOUTUBE_API_KEY", "\"${localProperties.getProperty("YOUTUBE_API_KEY") ?: ""}\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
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

    // --- leitor local (ExoPlayer + estado do PlayerViewModel) ---
    // adicionadas para esta fase — as três linhas novas abaixo:
    implementation("androidx.media3:media3-exoplayer:1.4.1")
    implementation("androidx.media3:media3-session:1.4.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.4")
    // normalmente já vem transitivamente com media3-session — só é preciso
    // se o Android Studio assinalar MoreExecutors/ListenableFuture como
    // "não resolvido" em PlayerConnection.kt
    implementation("com.google.guava:guava:33.3.1-android")

    // --- playlists (Room) ---
    implementation("androidx.room:room-runtime:2.8.4")
    implementation("androidx.room:room-ktx:2.8.4")
    ksp("androidx.room:room-compiler:2.8.4")

    // --- módulo Descobrir/YouTube ---
    implementation("com.pierfrancescosoffritti.androidyoutubeplayer:core:13.0.0")
    implementation("com.pierfrancescosoffritti.androidyoutubeplayer:custom-ui:13.0.0") // Necessário para a UI padrão na v13+
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("io.coil-kt:coil-compose:2.6.0") // carregar as miniaturas dos vídeos

    // --- desfoque real de fundo (glassmorphism) ---
    // API confirmada: rememberHazeState() + Modifier.hazeSource(state) no
    // conteúdo de fundo, Modifier.hazeEffect(state) { ... } no painel de vidro.
    implementation("dev.chrisbanes.haze:haze:1.7.2")

// Adiciona a biblioteca de ícones extendidos do Material
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.media3:media3-session:1.2.1")
    implementation("androidx.media3:media3-common:1.2.1")

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}