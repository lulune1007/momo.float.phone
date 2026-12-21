import java.util.Base64
import org.gradle.api.GradleException

plugins {
    id("com.android.application")
}

val appUrl: String = (project.findProperty("appUrl") as String?)
    ?: System.getenv("APP_URL")
    ?: ""

val versionCodeValue: Int = System.getenv("VERSION_CODE")?.toIntOrNull() ?: 1
val versionNameValue: String = System.getenv("VERSION_NAME") ?: "1.0.0"

// Release signing is provided exclusively through environment variables.
// Nothing is read from a checked-in keystore or gradle.properties.
val keystoreBase64: String? = System.getenv("SHELL_KEYSTORE_BASE64")
val keystorePassword: String? = System.getenv("SHELL_KEYSTORE_PASSWORD")
val keystoreAlias: String? = System.getenv("SHELL_KEY_ALIAS")
val keyPassword: String? = System.getenv("SHELL_KEY_PASSWORD")

val signingEnv = listOf(
    "SHELL_KEYSTORE_BASE64" to keystoreBase64,
    "SHELL_KEYSTORE_PASSWORD" to keystorePassword,
    "SHELL_KEY_ALIAS" to keystoreAlias,
    "SHELL_KEY_PASSWORD" to keyPassword,
)
val providedSigningValues = signingEnv.count { !it.second.isNullOrBlank() }
if (providedSigningValues in 1..3) {
    val missing = signingEnv.filter { it.second.isNullOrBlank() }.joinToString(", ") { it.first }
    throw GradleException("Release signing is partially configured. Missing environment variables: $missing")
}
val hasReleaseSigning = providedSigningValues == 4

android {
    namespace = "com.float.phone"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.float.phone"
        minSdk = 24
        targetSdk = 35
        versionCode = versionCodeValue
        versionName = versionNameValue

        val escapedUrl = appUrl.replace("\\", "\\\\").replace("\"", "\\\"")
        buildConfigField("String", "APP_URL", "\"$escapedUrl\"")
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                val base64 = keystoreBase64
                    ?: throw GradleException("SHELL_KEYSTORE_BASE64 is missing")
                val keystoreFile = layout.buildDirectory.file("signing/release.jks").get().asFile
                keystoreFile.parentFile.mkdirs()
                // Base64.getMimeDecoder tolerates line breaks and whitespace.
                keystoreFile.writeBytes(Base64.getMimeDecoder().decode(base64))

                storeFile = keystoreFile
                storePassword = keystorePassword
                keyAlias = keystoreAlias
                keyPassword = keyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
}
