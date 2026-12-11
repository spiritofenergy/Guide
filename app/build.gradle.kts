import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.google.gms.google.services)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.plugin.serialization)
    alias(libs.plugins.ksp.plugin)
    alias(libs.plugins.hilt.plugin)
}

android {
    namespace = "com.kodex.guide"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.kodex.guide"
        minSdk = 29
        targetSdk = 36
        versionCode = 5
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
    }
}

configurations.all {
    exclude(group = "com.intellij", module = "annotations")
    resolutionStrategy {
        force("org.jetbrains:annotations:23.0.0")
    }
    // Удалил глобальный exclude для remote-creation-compose,
    // если он нужен — добавьте обратно, но лучше решать конфликты точечно.
}

dependencies {
    // ===== CORE & COMPOSE =====
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
  //  implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.material3)
    //implementation(libs.androidx.compose.runtime)
   // implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.navigation.compose)
   // implementation(libs.androidx.remote.creation.compose)
   // implementation(libs.androidx.compose.remote.creation.core)

    // ===== DI (Dependency Injection) =====
    // Оставил Hilt. Если Koin действительно нужен — раскомментируйте.
    implementation(libs.android.hilt)
    ksp(libs.android.hilt.compiler)
    implementation(libs.hilt.navigation.compose)
    ksp(libs.hilt.navigation.compose.compiler)
    // implementation(libs.koin.androidx.compose) // <- Удалите, если не используете Koin

    // ===== DATABASE (Room) =====
    implementation(libs.androidx.room.ktx)
    ksp(libs.room.compiler) // ✅ ТОЛЬКО KSP
    implementation(libs.androidx.paging)

    // ===== FIREBASE =====
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.database)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.ai)
    implementation(libs.firebase.appcheck.debug)
    implementation(libs.firebase.appcheck.playintegrity)

    // ===== NETWORK & UTILS =====
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.coil.compose)

    // OpenStreetMap & Network (Лучше вынести в libs.versions.toml, но пока оставим тут)
    implementation(libs.osmdroid.android)
    implementation(libs.okhttp)
    implementation(libs.gson)

    // ===== TESTS (Unit) =====
    testImplementation(libs.junit)
   // testImplementation(libs.kotlinx.coroutines.test.v1110)
   // testImplementation(libs.mockk.v11411)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockk)

    // ===== TESTS (Instrumentation / UI) =====
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core) // ✅ Перенесли сюда
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)

    // ===== DEBUG TOOLS =====
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}