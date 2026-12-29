plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.gms.google-services")
}

android {
    namespace = "edu.mob2.minisocial"
    compileSdk = 36
    buildToolsVersion = "35.0.0"

    defaultConfig {
        applicationId = "edu.mob2.minisocial"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        buildConfigField("boolean", "PHOTO_UPLOADS", "true")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    val keyPath = System.getenv("MINISOCIAL_STORE_FILE")
    signingConfigs {
        create("course") {
            if (!keyPath.isNullOrBlank()) {
                storeFile = file(keyPath)
                storePassword = System.getenv("MINISOCIAL_STORE_PASSWORD")
                keyAlias = System.getenv("MINISOCIAL_KEY_ALIAS")
                keyPassword = System.getenv("MINISOCIAL_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            val uploads = providers.gradleProperty("miniSocialPhotoUploads").orNull?.toBooleanStrict() ?: true
            buildConfigField("boolean", "PHOTO_UPLOADS", uploads.toString())
            signingConfig = signingConfigs.getByName("course")
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
        debug { applicationIdSuffix = ".debug" }
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
kotlin { jvmToolchain(17) }

apply(from = rootProject.file("gradle/verify-release.gradle.kts"))
tasks.named("verifyFirebaseConfig") { dependsOn("processReleaseGoogleServices") }
tasks.matching { it.name == "preReleaseBuild" }.configureEach { dependsOn("verifyRelease") }

dependencies {
    implementation("com.google.android.material:material:1.13.0")
    implementation("androidx.activity:activity-ktx:1.11.0")
    implementation("androidx.fragment:fragment-ktx:1.8.9")
    implementation("androidx.viewpager:viewpager:1.1.0")
    implementation("androidx.recyclerview:recyclerview:1.4.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.9.4")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.4")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.10.2")

    implementation(platform("com.google.firebase:firebase-bom:35.3.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-database")
    implementation("com.google.firebase:firebase-storage")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test:core-ktx:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
}
