plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// CI passes these; local builds fall back to the defaults.
val buildNumber = (System.getenv("VERSION_CODE") ?: "2").toInt()
val keystorePassword = System.getenv("KEYSTORE_PASSWORD") ?: (project.findProperty("keystorePassword") as String? ?: "")
val updateRepo = System.getenv("UPDATE_REPO") ?: (project.findProperty("updateRepo") as String? ?: "")

android {
    namespace = "com.driveroutine.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.driveroutine.app"
        minSdk = 26
        targetSdk = 36
        versionCode = buildNumber
        versionName = "1.$buildNumber"
    }

    // github: sideloaded APK that checks GitHub releases for updates.
    // play:   Play Store bundle; the store handles updates, so no update check.
    flavorDimensions += "store"
    productFlavors {
        create("github") {
            dimension = "store"
            buildConfigField("String", "UPDATE_REPO", "\"$updateRepo\"")
        }
        create("play") {
            dimension = "store"
            buildConfigField("String", "UPDATE_REPO", "\"\"")
        }
    }

    buildFeatures { buildConfig = true }

    signingConfigs {
        create("release") {
            storeFile = file(System.getenv("KEYSTORE_FILE") ?: "../keystore/driveroutine.jks")
            storePassword = keystorePassword
            keyAlias = "driveroutine"
            keyPassword = keystorePassword
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all { t -> System.getenv("I18N_FRAGS")?.let { t.systemProperty("i18n.frags", it) } }
    }
}

dependencies {
    implementation("com.google.android.gms:play-services-location:21.3.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
}
