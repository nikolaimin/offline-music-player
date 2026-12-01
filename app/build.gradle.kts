
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.offlineplayer.music"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.offlineplayer.music"
        minSdk = 23
        targetSdk = 35
        // Номер версии растёт с каждой сборкой в GitHub Actions, чтобы Android всегда считал
        // новый APK обновлением. Локально остаётся 1.
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
        versionName = "1.0"
    }

    // Постоянный ключ подписи: тогда каждый APK ставится поверх прошлого, и данные не теряются.
    // Файл ключа и пароли приходят из секретов репозитория (см. .github/workflows/android-build.yml);
    // без них сборка подписывается обычным временным debug-ключом.
    signingConfigs {
        val keystore = System.getenv("PLANIX_KEYSTORE_FILE")?.let { file(it) }
        // Пароли приходят из секретов репозитория (PLANIX_STORE_PASSWORD, PLANIX_KEY_PASSWORD).
        val storePass = System.getenv("PLANIX_STORE_PASSWORD")
        val keyPass = System.getenv("PLANIX_KEY_PASSWORD")
        if (keystore != null && keystore.exists() && !storePass.isNullOrEmpty() && !keyPass.isNullOrEmpty()) {
            create("planix") {
                storeFile = keystore
                storePassword = storePass
                keyAlias = "planix"
                keyPassword = keyPass
            }
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfigs.findByName("planix")?.let { signingConfig = it }
        }
        // Рабочая сборка: код сжимается и оптимизируется (R8), лишние ресурсы удаляются.
        // Подписывается тем же ключом, что и debug, поэтому ставится поверх без потери данных.
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.findByName("planix") ?: signingConfigs.getByName("debug")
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
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.0")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")

    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-session:1.5.1")

    testImplementation("junit:junit:4.13.2")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
