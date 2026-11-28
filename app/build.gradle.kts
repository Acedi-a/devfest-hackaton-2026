import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use(::load)
    }
}

fun readEnvKey(name: String): String {
    val envFile = rootProject.file(".env")
    if (!envFile.exists()) return ""
    return envFile.readLines()
        .map { it.trim() }
        .firstOrNull { it.startsWith("$name=") && !it.startsWith("#") }
        ?.substringAfter("$name=")
        ?.trim()
        ?.removeSurrounding("\"")
        ?.removeSurrounding("'")
        .orEmpty()
}

fun resolveKey(name: String): String {
    val raw = localProps.getProperty(name)
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: readEnvKey(name)
    return raw.replace("\\", "\\\\").replace("\"", "\\\"")
}

val escapedGeminiKey = resolveKey("GEMINI_API_KEY")
val escapedTkHarborKey = resolveKey("TK_HARBOR")

android {
    namespace = "com.abue.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.abue.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        buildConfigField("String", "GEMINI_API_KEY", "\"$escapedGeminiKey\"")
        buildConfigField("String", "TK_HARBOR", "\"$escapedTkHarborKey\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
        buildConfig = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")

    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
