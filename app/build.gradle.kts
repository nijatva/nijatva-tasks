plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")

    id("org.jetbrains.kotlin.plugin.compose")
}
    
android {
    namespace = "in.nijatva.tasks"
    compileSdk = 35
    buildToolsVersion = "35.0.0"

    defaultConfig {
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
        resourceConfigurations += listOf("en", "hi")
    }

    signingConfigs {
        create("release") {
            storeFile = file("../nijatva-release.keystore")
            storePassword = System.getenv("KEYSTORE_PASSWORD") ?: ""
            keyAlias = "nijatva"                       // not a secret: the alias is public
            keyPassword = System.getenv("KEY_PASSWORD") ?: ""
        }
    }

    buildTypes {
        release {
            // RELEASE-POLICY.md 3.3: a release MUST be minified. tools/verify-build-config.sh
            // fails the build if this ever goes back to false.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release")
        }
        debug {
            // A debug build has to be findable by the other Nijatva apps, so it keeps the real
            // applicationId. The old ".debug" suffix made it a different package entirely: the
            // hub could not see it, the settings provider could not call it, and every cross-app
            // intent quietly found nothing.
            //
            // It is also signed with the release key when that key is present on this machine,
            // because signature-level permissions compare certificates, not package names. Two
            // different keys means the provider refuses the caller â€” which is the second half of
            // "debug APKs do not connect".
            //
            // Without the key the build still works: it falls back to the default debug key and
            // says so, rather than failing on a machine that only wants to compile.
            val releaseKey = file("../nijatva-release.keystore")
            val releaseKeyPassword = System.getenv("KEYSTORE_PASSWORD")
            if (releaseKey.exists() && !releaseKeyPassword.isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("release")
            } else {
                logger.lifecycle(
                    "nijatva: debug is signed with the default key. Cross-app signature " +
                        "permissions will be refused until nijatva-release.keystore exists at " +
                        "the repository root and KEYSTORE_PASSWORD is set."
                )
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    buildFeatures { compose = true }

    lint { abortOnError = true }
}

// targetSdk is asserted here, at configuration time, so a local build fails too — not only CI.
run {
    val minTarget = 34
    val declared = android.defaultConfig.targetSdk ?: 0
    require(declared >= minTarget) {
        "targetSdk must be >= $minTarget (nijatva-suite index-policy minTargetSdk); it is $declared"
    }
}



dependencies {
    // Nijatva signature: the shared Appearance + Developer screens.
    implementation("com.nijatva:signature:1.0.0")
    implementation("androidx.core:core-ktx:1.13.1")

    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")

    testImplementation("junit:junit:4.13.2")

}
