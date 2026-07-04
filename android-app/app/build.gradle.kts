plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.chaquo.python")
}

android {
    namespace = "re.mvt.android"
    compileSdk = 35

    defaultConfig {
        applicationId = "re.mvt.android"
        // Bugreport/AndroidQF/backup analysis works on older devices; the
        // Intrusion Logs screen is hidden at runtime below API 36 (see
        // MainActivity) rather than raising minSdk for the whole app.
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        ndk {
            // arm64-v8a covers virtually all real devices this app targets;
            // x86_64 is kept for emulator testing. Drop armeabi-v7a unless a
            // supported-device survey shows it's still needed.
            abiFilters += listOf("arm64-v8a", "x86_64")
        }

        python {
            pip {
                // Trimmed from pyproject.toml: iOS-only (iOSbackup,
                // NSKeyedUnArchiver) and dead/unused (adb-shell, libusb1,
                // both left over from the removed live-ADB command) deps are
                // dropped. See android-app/README.md for the Phase 0
                // native-dependency spike these three need before relying
                // on this list: pyahocorasick, cryptography, pydantic.
                install("click==8.3.3")
                install("rich==14.3.3")
                install("tld==0.13.2")
                install("requests==2.33.1")
                install("simplejson==3.20.2")
                install("packaging==26.2")
                install("appdirs==1.4.4")
                install("cryptography==47.0.0")
                install("PyYAML>=6.0.2")
                install("pyahocorasick==2.3.1")
                install("betterproto2==0.9.1")
                install("pydantic==2.13.3")
                install("pydantic-settings==2.14.0")
                install("python-dateutil==2.9.0.post0")
                install("tzdata==2026.2")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.15"
    }

    sourceSets {
        getByName("main") {
            // Vendored mvt/common + mvt/android package (mvt/ios dropped).
            python.srcDir("src/main/python")
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.documentfile:documentfile:1.0.1")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
}
