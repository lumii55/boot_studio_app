import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val moduleProps = Properties().apply {
    rootProject.file("module/module.prop").inputStream().use { load(it) }
}
val bundledModuleVersion: String = moduleProps.getProperty("version", "v2.0.0").trim()
val bundledModuleVersionCode: Int = moduleProps.getProperty("versionCode", "200").trim().toInt()

android {
    namespace = "com.bootcreator.studio"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.bootcreator.studio"
        minSdk = 28
        targetSdk = 35
        versionCode = 20010
        versionName = "2.0.0-alpha.11"

        buildConfigField("String", "BUNDLED_MODULE_VERSION", "\"$bundledModuleVersion\"")
        buildConfigField("int", "BUNDLED_MODULE_VERSION_CODE", "$bundledModuleVersionCode")
        buildConfigField(
            "String",
            "UPDATE_MANIFEST_URL",
            "\"https://raw.githubusercontent.com/lumii55/boot_studio_module/main/update.json\""
        )
    }

    signingConfigs {
        val ksPath = System.getenv("KEYSTORE_FILE")
        if (!ksPath.isNullOrBlank() && file(ksPath).isFile) {
            create("release") {
                storeFile = file(ksPath)
                storePassword = System.getenv("KEYSTORE_PASSWORD") ?: ""
                keyAlias = System.getenv("KEY_ALIAS") ?: ""
                keyPassword = System.getenv("KEY_PASSWORD") ?: ""
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            val releaseSign = signingConfigs.findByName("release")
            if (releaseSign != null) {
                signingConfig = releaseSign
            }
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
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

tasks.named("preBuild") {
    dependsOn(rootProject.tasks.named("packageModule"))
}

dependencies {
    implementation(project(":core:root"))
    implementation(project(":core:archive"))
    implementation(project(":core:media"))
    implementation(project(":core:data"))
    implementation(project(":core:updater"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
}
