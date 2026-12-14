import java.util.Properties
import org.gradle.api.GradleException

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.navigation.safeargs)
}

val localProperties = Properties().apply {
    val propertiesFile = rootProject.file("local.properties")
    if (propertiesFile.isFile) {
        propertiesFile.inputStream().use { load(it) }
    }
}

val releaseStoreFile = localProperties.getProperty("RELEASE_STORE_FILE")?.takeIf(String::isNotBlank)
val releaseStorePassword = localProperties.getProperty("RELEASE_STORE_PASSWORD")?.takeIf(String::isNotBlank)
val releaseKeyAlias = localProperties.getProperty("RELEASE_KEY_ALIAS")?.takeIf(String::isNotBlank)
val releaseKeyPassword = localProperties.getProperty("RELEASE_KEY_PASSWORD")?.takeIf(String::isNotBlank)
val hasReleaseSigning = listOf(
    releaseStoreFile, releaseStorePassword, releaseKeyAlias, releaseKeyPassword
).all { it != null }
val gradleApiBaseUrl = providers.gradleProperty("apiBaseUrl")
val configuredApiBaseUrl = if (gradleApiBaseUrl.isPresent) {
    gradleApiBaseUrl.orNull?.takeIf(String::isNotBlank)
} else {
    localProperties.getProperty("agroclima.apiBaseUrl")?.takeIf(String::isNotBlank)
}
val debugApiBaseUrl = configuredApiBaseUrl ?: "http://192.168.0.15:3000/api/v1/"
val releaseApiBaseUrl = configuredApiBaseUrl.orEmpty()

fun validateApiBaseUrl(value: String) {
    if (!value.endsWith("/")) {
        throw GradleException("AgroClima API base URL must end with '/'.")
    }
}

fun buildConfigString(value: String): String =
    "\"${value.replace("\\", "\\\\").replace("\"", "\\\"")}\""

validateApiBaseUrl(debugApiBaseUrl)
if (releaseApiBaseUrl.isNotEmpty()) {
    validateApiBaseUrl(releaseApiBaseUrl)
}

val validateReleaseApiBaseUrl = tasks.register("validateReleaseApiBaseUrl") {
    doLast {
        if (releaseApiBaseUrl.isBlank()) {
            throw GradleException(
                "Release builds require agroclima.apiBaseUrl in local.properties or -PapiBaseUrl."
            )
        }
    }
}

val validateReleaseSigning = tasks.register("validateReleaseSigning") {
    doLast {
        if (!hasReleaseSigning) {
            throw GradleException(
                "Release builds require RELEASE_STORE_FILE, RELEASE_STORE_PASSWORD, " +
                        "RELEASE_KEY_ALIAS, and RELEASE_KEY_PASSWORD in local.properties."
            )
        }
    }
}

tasks.configureEach {
    if (name == "preReleaseBuild") {
        dependsOn(validateReleaseApiBaseUrl, validateReleaseSigning)
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

android {
    namespace = "com.example.agroclima"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.example.agroclima"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(releaseStoreFile!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            buildConfigField("String", "API_BASE_URL", buildConfigString(debugApiBaseUrl))
        }
        release {
            isMinifyEnabled = false
            buildConfigField("String", "API_BASE_URL", buildConfigString(releaseApiBaseUrl))
            signingConfig = if (hasReleaseSigning) signingConfigs.getByName("release") else null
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
    buildFeatures {
        buildConfig = true
        viewBinding = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.coroutines.android)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)
    implementation(libs.retrofit)
    implementation(libs.converter.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.serialization.json)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.exifinterface)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.swipe.refresh.layout)
    implementation(libs.androidx.viewpager2)
    implementation(libs.glide)
    implementation(libs.maplibre.android)
    ksp(libs.androidx.room.compiler)
    testImplementation(libs.junit)
    testImplementation(libs.androidx.coroutines.test)
    testImplementation(libs.androidx.work.testing)
    testImplementation(libs.mockwebserver)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.core)
}