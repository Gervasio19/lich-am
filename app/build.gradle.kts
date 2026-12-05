import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// CI đặt VERSION_CODE = số commit trên main, VERSION_NAME = 0.1.<số commit>
val ciVersionCode = System.getenv("VERSION_CODE")?.toIntOrNull() ?: 1
val ciVersionName = System.getenv("VERSION_NAME")?.removePrefix("v") ?: "0.1.0-dev"
// Repo public nên app đọc GitHub Releases không cần token
val updateRepo = System.getenv("GITHUB_REPOSITORY") ?: "Gervasio19/lich-am"

android {
    namespace = "com.gervasio.licham"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.gervasio.licham"
        minSdk = 26
        targetSdk = 35
        versionCode = ciVersionCode
        versionName = ciVersionName
        buildConfigField("String", "UPDATE_REPO", "\"$updateRepo\"")
    }

    signingConfigs {
        create("release") {
            // Khoá cố định trong repo (app dùng cá nhân) – mọi bản build cùng chữ ký nên cập nhật đè được
            storeFile = rootProject.file("keystore/release.jks")
            storePassword = "licham"
            keyAlias = "licham"
            keyPassword = "licham"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
            buildConfigField("boolean", "UPDATES_ENABLED", "true")
        }
        debug {
            buildConfigField("boolean", "UPDATES_ENABLED", "false")
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = true
    }

    lint {
        abortOnError = true
        checkDependencies = false
        // App dùng cá nhân: không cần cảnh báo về phiên bản thư viện / target SDK của Play Store
        disable += setOf("GradleDependency", "AndroidGradlePluginVersion", "NewerVersionAvailable", "OldTargetApi", "ExpiredTargetSdkVersion", "MissingTranslation")
    }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    testImplementation("junit:junit:4.13.2")
}
