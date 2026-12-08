plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.paparazzi)
}

// Firma de distribución: solo desde variables de entorno / GitHub Secrets. Nunca en el repo.
val releaseKeystore: String? = System.getenv("KB_KEYSTORE_PATH")

// ---- Edición privada (solo compilaciones locales) ----
// -PkbPrivatePhoto=/ruta/foto.jpg y/o -PkbPrivateLogo=/ruta/logo.jpg copian las imágenes a build/ (ignorado por git)
// como assets "private/". Sin esas propiedades (CI, repositorio público) el APK no contiene ninguna imagen personal.
val kbPrivateAssets: File? = run {
    val photo = (project.findProperty("kbPrivatePhoto") as String?)?.let(::File)?.takeIf { it.isFile }
    val logo = (project.findProperty("kbPrivateLogo") as String?)?.let(::File)?.takeIf { it.isFile }
    if (photo == null && logo == null) return@run null
    val root = layout.buildDirectory.dir("generated/kbPrivateAssets").get().asFile
    val dir = File(root, "private").apply { deleteRecursively(); mkdirs() }
    photo?.copyTo(File(dir, "kb_photo.jpg"), overwrite = true)
    logo?.copyTo(File(dir, "kb_logo.jpg"), overwrite = true)
    root
}

android {
    namespace = "com.castrolabs.kbmusiquero"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.castrolabs.kbmusiquero"
        minSdk = 29
        targetSdk = 35
        versionCode = (System.getenv("KB_VERSION_CODE") ?: "2").toInt()
        versionName = "0.1.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }
    }

    androidResources {
        generateLocaleConfig = true
    }

    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = System.getenv("KB_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KB_KEY_ALIAS")
                keyPassword = System.getenv("KB_KEY_PASSWORD")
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
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (releaseKeystore != null) signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    lint {
        abortOnError = true
        checkReleaseBuilds = true
        warningsAsErrors = false
        disable += setOf("MissingTranslation")
        xmlReport = true
        htmlReport = true
    }
    kbPrivateAssets?.let { sourceSets.getByName("main").assets.srcDir(it) }

    testOptions {
        unitTests.isReturnDefaultValues = true
        unitTests.all { t ->
            // Foto privada opcional SOLO para capturas locales (nunca se versiona): -PkbPrivatePhoto=/ruta/foto.jpg
            (project.findProperty("kbPrivatePhoto") as String?)?.let { t.systemProperty("kbPrivatePhoto", it) }
            (project.findProperty("kbPrivateLogo") as String?)?.let { t.systemProperty("kbPrivateLogo", it) }
        }
    }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.exoplayer.hls)
    implementation(libs.media3.session)
    implementation(libs.media3.common)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.guava)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.json)
}
