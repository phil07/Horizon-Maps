plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val tomtomApiKey: String = ((findProperty("tomtomApiKey") as String?) ?: "")
    .takeUnless { it.isBlank() || it == "YOUR_TOMTOM_API_KEY" } ?: ""
val escapedTomtomApiKey = tomtomApiKey.replace("\\", "\\\\").replace("\"", "\\\"")

android {
    namespace = "com.headunit.launcher"
    compileSdk = 36

    defaultConfig {
        // Keep the established application ID so releases install as updates to existing Horizon Nav installations.
        applicationId = "com.headunit.nav"
        minSdk = 26
        targetSdk = 36
        // each GitHub build gets a higher version number, so Android always treats a new APK as an update
        // BUILD_NUMBER (set by the Build APK workflow) wins over the run number, so builds continue above earlier releases
        val run = (System.getenv("BUILD_NUMBER") ?: System.getenv("GITHUB_RUN_NUMBER"))?.toIntOrNull() ?: 0
        versionCode = 100 + run
        versionName = "1.0.$run"
        resValue("string", "app_name", "Horizon Nav")
        // only the chips head units and phones use (the Mapbox map comes with a copy for each, so this keeps the APK much smaller)
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
        // the small native bridge that lets the MapLibre test map draw its 3D landmarks inside the map (src/main/cpp)
        externalNativeBuild { cmake { arguments += listOf("-DANDROID_STL=c++_static", "-DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON"); cppFlags += "-std=c++17" } }
    }

    // Sign every build with the same key: the signing.keystore file in your GitHub repo (found by looking up from the project folder).
    // Android only installs a new APK over the old one when both are signed with the same key.
    val repoKeystore = generateSequence(rootDir) { it.parentFile }.take(6).map { File(it, "signing.keystore") }.firstOrNull { it.isFile }
    signingConfigs {
        if (repoKeystore != null) create("stable") {
            storeFile = repoKeystore
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        // Google Play: its own upload key (Play refuses anything signed with a debug key). The workflow restores
        // play-upload.keystore from a secret and passes the password in PLAY_UPLOAD_KEYSTORE_PASSWORD; never in the repo.
        val playKeystore = generateSequence(rootDir) { it.parentFile }.take(6).map { File(it, "play-upload.keystore") }.firstOrNull { it.isFile }
        val playPassword = System.getenv("PLAY_UPLOAD_KEYSTORE_PASSWORD").orEmpty()
        if (playKeystore != null && playPassword.isNotEmpty()) create("playUpload") {
            storeFile = playKeystore
            storePassword = playPassword
            keyAlias = "upload"
            keyPassword = playPassword
        }
    }

    buildFeatures { compose = true; buildConfig = true }
    // A release build runs noticeably faster than the debug one (no debug overhead, and the libraries' built-in speed-up profiles are applied).
    // R8 removes the code and resources the app never uses, which makes the app much smaller. In the GitHub version it doesn't rename
    // or change anything (proguard-github.pro), so problem reports stay readable; in the Play version it does (proguard-play.pro),
    // as Google Play asks for. Either way the map library and the offline router are left alone (proguard-rules.pro).
    buildTypes {
        // Local test builds install beside the released app (com.headunit.nav.public.dev) under their own name, so the
        // real one needn't be uninstalled to try a change on a phone or the Desktop Head Unit.
        debug {
            applicationIdSuffix = ".dev"
            resValue("string", "app_name", "Horizon Nav Dev")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            isDebuggable = false
            // the key comes from the flavor: the GitHub build ("public") and the Google Play build ("play") are signed differently
        }
    }
    // the unit tests run against the release build, so CI compiles the app once for the tests and the APK
    testBuildType = "release"
    testOptions { unitTests.isReturnDefaultValues = true }
    lint { checkReleaseBuilds = false; abortOnError = false }
    // The public flavor suffix gives the package ID com.headunit.nav.public, preserving update compatibility with existing releases.
    // The live links of a shared trip: this app's own server (the build works its address out, see release-apk.yml). Empty: "Share ETA" sends a plain message.
    defaultConfig.buildConfigField("String", "TRIP_SERVER", "\"${(project.findProperty("tripServer") as String?).orEmpty()}\"")
    flavorDimensions += "key"
    productFlavors {
        create("public") {
            dimension = "key"
            applicationIdSuffix = ".public"
            proguardFile("proguard-github.pro")
            // No TomTom key is ever built into the app: anyone can pull it out of a shared APK and run up the bill on it.
            // People paste their own in Settings > Data (or the app uses Mapbox).
            buildConfigField("String", "TOMTOM_API_KEY", "\"\"")
            signingConfig = signingConfigs.findByName("stable") ?: signingConfigs.getByName("debug")
            buildConfigField("String", "DEFAULT_MAP", "\"maplibre\"")
            // where the build's "publish" option puts new versions (the "app" release); the app checks it for updates
            buildConfigField("String", "UPDATE_REPO", "\"phil07/Horizon-Maps\"")
            // the APK file the updater looks for in that release
            buildConfigField("String", "UPDATE_APK", "\"HorizonNav-public.apk\"")
            // the GitHub edition updates itself from GitHub
            buildConfigField("Boolean", "SELF_UPDATE", "true")
            buildConfigField("String", "STORE", "\"github\"")
            // Shared road reports (server/README.md): the server of the project this app is based on. Empty: shared reports are switched off.
            buildConfigField("String", "REPORT_SERVER", "\"https://horizon-maps-keys.benbishop028.workers.dev\"")
            // The offline search files' storage (Cloudflare R2, public address; .github/workflows/build-search-files.yml). Empty:
            // they aren't downloaded and areas keep their older search lists.
            buildConfigField("String", "SEARCH_FILES", "\"https://files.hrznmaps.com\"")
        }
        // The Google Play edition: the same app as its own package (com.headunit.nav), so it installs beside the GitHub one.
        // Play only allows apps to update through Play, so it has no updater (and no permission to install apps),
        // and no "how to get it into Android Auto" help (Android Auto lists Play apps by itself).
        // Only built when asked for (-PwithPlay, the build's publish run), so ordinary builds take no longer.
        create("play") {
            dimension = "key"
            // unsigned when the upload key isn't there (the workflow then skips the Play build)
            signingConfig = signingConfigs.findByName("playUpload")
            proguardFile("proguard-play.pro")
            // called Horizon Maps on the home screen, in Android Auto and in its own messages, so it's easy to tell from the GitHub one
            resValue("string", "app_name", "Horizon Maps")
            buildConfigField("String", "TOMTOM_API_KEY", "\"\"")
            buildConfigField("String", "DEFAULT_MAP", "\"maplibre\"")
            // (kept for the feedback and issue links, which still go to GitHub)
            buildConfigField("String", "UPDATE_REPO", "\"phil07/Horizon-Maps\"")
            buildConfigField("String", "UPDATE_APK", "\"\"")
            buildConfigField("Boolean", "SELF_UPDATE", "false")
            buildConfigField("String", "STORE", "\"play\"")
            // Shared road reports: the same server's address (both editions share one set of reports). Empty: switched off.
            buildConfigField("String", "REPORT_SERVER", "\"https://horizon-maps-keys.benbishop028.workers.dev\"")
            // The offline search files' storage (Cloudflare R2, public address; .github/workflows/build-search-files.yml). Empty:
            // they aren't downloaded and areas keep their older search lists.
            buildConfigField("String", "SEARCH_FILES", "\"https://files.hrznmaps.com\"")
        }
    }
    externalNativeBuild { cmake { path = file("src/main/cpp/CMakeLists.txt") } }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
        // the map engine and the offline router (Valhalla) may both bring the C++ runtime: one copy is kept
        jniLibs.pickFirsts += "**/libc++_shared.so"
    }
}

// The Play edition is only built when asked for: -PwithPlay (otherwise "assembleRelease" would build it too and the GitHub build would
// take twice as long)
androidComponents {
    beforeVariants { v -> if (v.flavorName == "play" && !project.hasProperty("withPlay")) v.enable = false }
}

kotlin { jvmToolchain(17) }

// One edition's Kotlin after the other: compiled at the same time, the two together ran out of the Kotlin compiler's memory.
tasks.matching { it.name == "compilePlayReleaseKotlin" }.configureEach { mustRunAfter("compilePublicReleaseKotlin") }

dependencies {
    val bom = platform("androidx.compose:compose-bom:2026.06.00")
    implementation(bom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    // QR codes (pairing with a phone)
    implementation("com.google.zxing:core:3.5.3")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("androidx.core:core-ktx:1.18.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    // The map is drawn with MapLibre (below), in both editions; the Mapbox map library is no longer used. Small stand-ins in
    // src/main/kotlin/com/mapbox keep the app's layer code the same.
    // GeoJSON shapes (points, lines, features): Mapbox's small open-source (MIT) GeoJSON library, the one the app's map code is written
    // against. It is not the map engine and needs no account
    implementation("com.mapbox.mapboxsdk:mapbox-sdk-geojson:5.8.0")
    // Android Auto: Google's car app library (the navigation layout, search and list screens, and the map surface)
    implementation("androidx.car.app:app:1.8.0")
    implementation("androidx.car.app:app-projected:1.8.0")
    // Offline routing engine (Valhalla) that runs on downloaded road data, with the libraries it needs at run time
    implementation("io.github.rallista:valhalla-mobile:0.6.6")
    implementation("com.squareup.moshi:moshi-kotlin:1.15.1")

    // MapLibre Native: the free, open-source map engine, in both editions. Its 64-bit libraries are made for 16 KB memory pages (as
    // Google Play requires); it also has 32-bit ones.
    implementation("org.maplibre.gl:android-sdk-opengl:13.8.1")
    // (what MapLibre itself downloads with, at its version: named here so MapNet.kt can step in when a piece of map does not arrive)
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // Small, fast JVM tests for camera and GPS decision policies; these don't require a device.
    testImplementation("junit:junit:4.13.2")
    // (reads the road authorities' files in the tests: Android's own reader isn't there)
    testImplementation("net.sf.kxml:kxml2:2.3.0")
    // (real JSON reading in unit tests: the Android one there is only a stand-in that reads nothing)
    testImplementation("org.json:json:20240303")
}

// After a release build, put the APK in one folder with a clear name (HorizonNav-public.apk), where the GitHub build picks it up.
val collectApks by tasks.registering(Copy::class) {
    from(layout.buildDirectory.dir("outputs/apk/public/release")) { include("*.apk"); rename { "HorizonNav-public.apk" } }
    into(layout.buildDirectory.dir("outputs/apk/release"))
}
tasks.matching { it.name == "assembleRelease" || it.name == "assemblePublicRelease" }.configureEach { finalizedBy(collectApks) }

// After the Google Play build, put the app bundle in one folder with a clear name (HorizonNav-play.aab).
val collectBundle = tasks.register<Copy>("collectBundle") {
    description = "Copies the Google Play app bundle to outputs/bundle/release."
    from(layout.buildDirectory.dir("outputs/bundle/playRelease")) { include("*.aab"); rename { "HorizonNav-play.aab" } }
    into(layout.buildDirectory.dir("outputs/bundle/release"))
}
tasks.matching { it.name == "bundlePlayRelease" }.configureEach { finalizedBy(collectBundle) }
