plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.ledgerops.counter"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    val ciVersionCode = providers.gradleProperty("ciVersionCode").orNull?.toIntOrNull()
    val ciVersionName = providers.gradleProperty("ciVersionName").orNull
    val defaultSupabaseUrl = providers.gradleProperty("supabaseUrl").orNull
        ?: System.getenv("CHAHAL_SUPABASE_URL")
        ?: ""
    val defaultSupabaseAnonKey = providers.gradleProperty("supabaseAnonKey").orNull
        ?: System.getenv("CHAHAL_SUPABASE_ANON_KEY")
        ?: ""

    defaultConfig {
        applicationId = "com.ledgerops.counter"
        minSdk = 34
        targetSdk = 36
        versionCode = ciVersionCode ?: 100
        versionName = ciVersionName ?: "1.0.0"

        buildConfigField("String", "DEFAULT_SUPABASE_URL", "\"$defaultSupabaseUrl\"")
        buildConfigField("String", "DEFAULT_SUPABASE_ANON_KEY", "\"$defaultSupabaseAnonKey\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    val ksPath = System.getenv("ANDROID_KEYSTORE_PATH")
        ?: "${System.getProperty("user.home")}/.gemini/counter-signing/counter-release.p12"
    val ksFile = file(ksPath)
    val ksPassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
    val ksAlias = System.getenv("ANDROID_KEY_ALIAS")
    val ksKeyPassword = System.getenv("ANDROID_KEY_PASSWORD") ?: ksPassword
    val hasPersistentSigning =
        ksFile.exists() && !ksPassword.isNullOrBlank() && !ksAlias.isNullOrBlank()

    signingConfigs {
        if (hasPersistentSigning) {
            create("persistent") {
                storeFile = ksFile
                storeType = "PKCS12"
                storePassword = ksPassword
                keyAlias = ksAlias
                keyPassword = ksKeyPassword
            }
        }
    }

    flavorDimensions += "env"
    productFlavors {
        create("dev") {
            dimension = "env"
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
            buildConfigField("boolean", "IS_DEV", "true")
            resValue("string", "app_name", "Chahal Dev")
        }
        create("prod") {
            dimension = "env"
            buildConfigField("boolean", "IS_DEV", "false")
            resValue("string", "app_name", "Chahal")
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            if (hasPersistentSigning) {
                signingConfig = signingConfigs.getByName("persistent")
            }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasPersistentSigning) {
                signingConfig = signingConfigs.getByName("persistent")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigationevent.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation("androidx.compose.ui:ui-util")
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.animation)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.mlkit.barcode.scanning)

    implementation(libs.coil.compose)
    implementation(libs.haze)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
}
