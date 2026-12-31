/*
 * The web OAuth client id the app asks Google to mint sign-in tokens for
 * (Credential Manager's serverClientId; SIGN_IN.md 2.2). It is public, not a
 * secret, but it is per-deployment, so it is not written here: set
 * `lagna.googleWebClientId` in ~/.gradle/gradle.properties, pass
 * -Plagna.googleWebClientId=..., or set LAGNA_GOOGLE_WEB_CLIENT_ID. Without
 * it the app builds and its Account tab says sign-in is not set up yet.
 */
val googleWebClientId: String = providers.gradleProperty("lagna.googleWebClientId")
    .orElse(providers.environmentVariable("LAGNA_GOOGLE_WEB_CLIENT_ID"))
    .orElse("")
    .get()
    .trim()
    .also { id ->
        require(id.isEmpty() || Regex("""[0-9A-Za-z-]+\.apps\.googleusercontent\.com""").matches(id)) {
            "lagna.googleWebClientId must be a web client id ending in .apps.googleusercontent.com"
        }
    }

/*
 * The release signing key. It never lives in the repo: tools/create-release-key.ps1
 * makes the keystore outside it and writes these four properties to
 * ~/.gradle/gradle.properties, where the password stays on this machine.
 * Without them a release build still works, unsigned, as before.
 */
fun releaseProperty(name: String): String? =
    providers.gradleProperty("lagna.release.$name").orNull?.trim()?.takeIf { it.isNotEmpty() }

val releaseStoreFile: String? = releaseProperty("storeFile")

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "site.lagnaatelier.app"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "site.lagnaatelierswap.app"
        minSdk = 28
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$googleWebClientId\"")
    }

    signingConfigs {
        if (releaseStoreFile != null) {
            create("release") {
                storeFile = file(releaseStoreFile)
                storePassword = releaseProperty("storePassword")
                keyAlias = releaseProperty("keyAlias")
                keyPassword = releaseProperty("keyPassword") ?: releaseProperty("storePassword")
            }
        }
    }

    buildTypes {
        release {
            signingConfigs.findByName("release")?.let { signingConfig = it }
            // The whole app, with no packageScope: limited to the androidx and kotlin
            // packages, R8 split a Kotlin class from its parent and every release
            // build crashed on launch (IllegalAccessError).
            optimization {
                enable = true
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.google.identity.googleid)
    testImplementation(libs.junit)
    testImplementation(libs.org.json)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}