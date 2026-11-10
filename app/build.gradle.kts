import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// La URL de la API de sensores NO se escribe en el código: se lee de local.properties
// (archivo no versionado) con la clave sensores.api.url.
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
val sensoresApiUrl: String = localProps.getProperty("sensores.api.url", "")

android {
    namespace = "com.aplicacion.appiot"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.aplicacion.appiot"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "SENSORES_API_URL", "\"$sensoresApiUrl\"")
    }

    buildFeatures {
        buildConfig = true
        viewBinding = true
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.recyclerview)
    implementation(libs.material)
    implementation(libs.lottie)
    implementation(libs.sweetalert)
    implementation(libs.volley)
    testImplementation(libs.junit)
    testImplementation(libs.org.json)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
