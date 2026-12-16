
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val insercodeKeystorePath =
    System.getenv("INSERCODE_KEYSTORE_PATH")

val insercodeKeystorePassword =
    System.getenv("INSERCODE_KEYSTORE_PASSWORD")

val usarFirmaPermanente =
    !insercodeKeystorePath.isNullOrBlank() &&
    !insercodeKeystorePassword.isNullOrBlank()

val guardianReleasePath = System.getenv("GUARDIAN_KEYSTORE_PATH")
val guardianReleasePassword = System.getenv("GUARDIAN_KEYSTORE_PASSWORD")

android {

    namespace = "com.example.modoguardian"
    compileSdk = 35

    defaultConfig {

        applicationId = "com.example.modoguardian"

        minSdk = 33
        targetSdk = 35

        versionCode = 7
        versionName = "1.0.6"

        testInstrumentationRunner =
            "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {

        if (!guardianReleasePath.isNullOrBlank() &&
            !guardianReleasePassword.isNullOrBlank()) {

            create("guardianRelease") {

                storeFile = file(guardianReleasePath!!)
                storePassword = guardianReleasePassword
                keyAlias = "modoguardian"
                keyPassword = guardianReleasePassword
                storeType = "jks"
            }
        }


        if (usarFirmaPermanente) {

            create("insercodeDebug") {

                storeFile = file(
                    insercodeKeystorePath!!
                )

                storePassword =
                    insercodeKeystorePassword

                keyAlias = "insercode"

                keyPassword =
                    insercodeKeystorePassword

                storeType = "pkcs12"
            }
        }
    }

    buildTypes {

        getByName("debug") {

            enableUnitTestCoverage = true

            if (usarFirmaPermanente) {

                signingConfig =
                    signingConfigs.getByName(
                        "insercodeDebug"
                    )
            }
        }

        getByName("release") {

            if (signingConfigs.findByName("guardianRelease") != null) {
                signingConfig = signingConfigs.getByName("guardianRelease")
            }


            isMinifyEnabled = false

            proguardFiles(
                getDefaultProguardFile(
                    "proguard-android-optimize.txt"
                ),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {

        sourceCompatibility =
            JavaVersion.VERSION_17

        targetCompatibility =
            JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

dependencies {

    // JETPACK COMPOSE

    val composeBom = platform(
        "androidx.compose:compose-bom:2024.06.00"
    )

    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation(
        "androidx.activity:activity-compose:1.9.0"
    )

    implementation(
        "androidx.compose.material3:material3"
    )

    implementation(
        "androidx.compose.ui:ui"
    )

    implementation(
        "androidx.compose.ui:ui-graphics"
    )

    implementation(
        "androidx.compose.ui:ui-tooling-preview"
    )

    implementation(
        "androidx.compose.runtime:runtime-saveable"
    )

    implementation(
        "androidx.compose.material:material-icons-extended:1.6.8"
    )

    implementation(
        "androidx.compose.material3:material3-window-size-class:1.2.1"
    )

    // ANDROID Y LIFECYCLE

    implementation(
        "androidx.core:core-ktx:1.13.1"
    )

    implementation(
        "androidx.lifecycle:lifecycle-runtime-ktx:2.8.2"
    )

    implementation(
        "androidx.lifecycle:lifecycle-viewmodel-compose:2.8.2"
    )

    implementation(
        "androidx.lifecycle:lifecycle-runtime-compose:2.8.2"
    )

    implementation(
        "androidx.navigation:navigation-compose:2.7.7"
    )

    // RETROFIT Y API REST

    implementation(
        "com.squareup.retrofit2:retrofit:2.11.0"
    )

    implementation(
        "com.squareup.retrofit2:converter-gson:2.11.0"
    )

    // CORRUTINAS

    implementation(
        "org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.0"
    )

    // BASE DE DATOS LOCAL ROOM

    val roomVersion = "2.8.5"

    implementation(
        "androidx.room:room-runtime:$roomVersion"
    )

    implementation(
        "androidx.room:room-ktx:$roomVersion"
    )

    ksp(
        "androidx.room:room-compiler:$roomVersion"
    )

    // DATASTORE

    implementation(
        "androidx.datastore:datastore-preferences:1.1.1"
    )

    // CARGA DE IMÁGENES

    implementation(
        "io.coil-kt:coil-compose:2.6.0"
    )

    // AUTENTICACIÓN CON GOOGLE SIN FIREBASE

    implementation(
        "androidx.credentials:credentials:1.3.0"
    )

    implementation(
        "androidx.credentials:credentials-play-services-auth:1.3.0"
    )

    implementation(
        "com.google.android.libraries.identity.googleid:googleid:1.1.1"
    )

    // PRUEBAS UNITARIAS

    testImplementation(
        "org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.0"
    )

    testImplementation(libs.junit)

    // PRUEBAS DE ANDROID

    androidTestImplementation(
        "androidx.compose.ui:ui-test-junit4"
    )

    androidTestImplementation(
        libs.androidx.espresso.core
    )

    androidTestImplementation(
        libs.androidx.junit
    )

    debugImplementation(
        "androidx.compose.ui:ui-test-manifest"
    )

    debugImplementation(
        "androidx.compose.ui:ui-tooling"
    )
}

