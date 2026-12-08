import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// ---------------------------------------------------------------------------
// Версия приложения. В CI задаётся через переменные окружения, локально - фолбэк.
// versionCode обязан расти при каждом релизе, иначе Android не поставит OTA-обновление.
// ---------------------------------------------------------------------------
fun envOrNull(name: String): String? = System.getenv(name)?.takeIf { it.isNotBlank() }

val appVersionName: String = envOrNull("APP_VERSION_NAME") ?: "1.0.0"
val appVersionCode: Int = envOrNull("APP_VERSION_CODE")?.toIntOrNull() ?: 1

// Отпечаток сертификата подписи (для отображения в «О приложении»).
// В GitHub Actions незаданные секреты приходят как ПУСТЫЕ строки, а не null,
// поэтому ранее объявленный envOrNull() отсекает и пустые значения.
val signingCertSha256: String = envOrNull("SIGNING_CERT_SHA256")
    ?: runCatching { file("../keystore/cert-sha256.txt").readText().trim() }.getOrDefault("")

// Базовый адрес OTA-канала (GitHub Pages этого же репозитория).
val otaBaseUrl: String = envOrNull("OTA_BASE_URL")
    ?: "https://alfagideon.github.io/WiFi-Booster"

// Резервный канал: GitHub Releases того же репозитория (работает даже без Pages).
val githubRepo: String = envOrNull("GITHUB_REPOSITORY") ?: "AlfaGideon/WiFi-Booster"

android {
    namespace = "io.github.alfagideon.wifibooster"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.alfagideon.wifibooster"
        minSdk = 24
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersionName

        // Встроенный OTA-канал: приложение само знает, где искать обновления,
        // никаких сторонних ссылок и ручного скачивания APK.
        buildConfigField("String", "OTA_BASE_URL", "\"$otaBaseUrl\"")
        buildConfigField("String", "SIGNING_CERT_SHA256", "\"$signingCertSha256\"")
        buildConfigField("String", "GITHUB_REPO", "\"$githubRepo\"")

        vectorDrawables { useSupportLibrary = true }
    }

    // ---------------------------------------------------------------------
    // Подпись. В CI ключ приходит из секретов, локально - из keystore/.
    // ---------------------------------------------------------------------
    signingConfigs {
        create("release") {
            val storeFilePath = envOrNull("SIGNING_KEY_FILE")
                ?: file("../keystore/wifibooster-release.p12").absolutePath
            val propsFile = file("../keystore/keystore.properties")
            val props = Properties().apply {
                if (propsFile.exists()) propsFile.inputStream().use { load(it) }
            }

            storeFile = file(storeFilePath)
            storePassword = envOrNull("SIGNING_KEY_PASSWORD")
                ?: props.getProperty("storePassword")
            keyAlias = envOrNull("SIGNING_KEY_ALIAS")
                ?: props.getProperty("keyAlias")
                ?: "wifibooster"
            keyPassword = envOrNull("SIGNING_KEY_PASSWORD")
                ?: props.getProperty("storePassword")
            storeType = "pkcs12"
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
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

    packaging {
        resources.excludes += setOf(
            "/META-INF/{AL2.0,LGPL2.1}",
            "/META-INF/*.kotlin_module"
        )
    }

    lint {
        abortOnError = false
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    testImplementation("junit:junit:4.13.2")
}
