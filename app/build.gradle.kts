import com.android.build.api.dsl.ApplicationExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    // Consumes what :baselineprofile records and compiles it into the release build.
    alias(libs.plugins.baselineprofile)
}

val appVersionCode = 1
val appVersionName = "1.0"

configure<ApplicationExtension> {
    namespace = "com.dreamedge.usewhatyouhave"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.dreamedge.usewhatyouhave"
        minSdk = 24
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // The app is localised; en is the default and the rest ship alongside it (ar, fa, iw and
    // ur drive RTL). This list must stay in step with res/xml/locale_config.xml and
    // AppLanguageModel — a locale missing here is stripped from the APK silently, so the
    // picker would offer a language whose strings are not in the build.
    //
    // iw/in rather than he/id: those are the resource qualifiers Android canonicalises to.
    androidResources {
        localeFilters += setOf(
            "en",
            "af", "ar", "bn", "cs", "de", "es", "fa", "fil", "fr", "hi",
            "in", "it", "iw", "ja", "ko", "lv", "ms", "nl", "pt", "ro",
            "ru", "sv", "ta", "th", "tr", "uk", "ur", "vi", "zh",
        )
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
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    bundle {
        language {
            enableSplit = false
        }
        density {
            enableSplit = true
        }
        abi {
            enableSplit = true
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
    }
}

base {
    // No spaces or brackets. The previous name produced
    // "Use_What_You_Have-1.0 (1)-debug.apk", which needs quoting on every `adb install`
    // and reads like a Windows duplicate-file suffix rather than the version code.
    archivesName.set("${rootProject.name.replace(" ", "_")}-$appVersionName-$appVersionCode")
}

/**
 * PRD §13: INTERNET must be absent from the *merged* manifest. Several dependencies
 * (ML Kit, Coil) declare it in their own manifests, so this is a real risk, not a
 * formality — the app's "no network" guarantee is only true if this task passes.
 */
val verifyNoInternetPermission by tasks.registering {
    group = "verification"
    description = "Fails if INTERNET or ACCESS_NETWORK_STATE survived manifest merging."

    val manifests = layout.buildDirectory.dir("intermediates/merged_manifest")
    inputs.dir(manifests).withPropertyName("mergedManifests").optional()

    doLast {
        val banned = listOf(
            "android.permission.INTERNET",
            "android.permission.ACCESS_NETWORK_STATE",
        )
        val dir = manifests.get().asFile
        if (!dir.exists()) error("No merged manifest found — run assembleDebug first.")

        val offenders = dir.walkTopDown()
            .filter { it.name == "AndroidManifest.xml" }
            .flatMap { file ->
                val text = file.readText()
                banned.filter { text.contains("\"$it\"") }.map { "$it in ${file.path}" }
            }
            .toList()

        if (offenders.isNotEmpty()) {
            error(
                "Network permissions leaked into the merged manifest:\n" +
                    offenders.joinToString("\n") { "  - $it" } +
                    "\nAdd a tools:node=\"remove\" entry in app/src/main/AndroidManifest.xml."
            )
        }
        logger.lifecycle("No network permissions in the merged manifest.")
    }
}

tasks.matching { it.name == "assembleDebug" || it.name == "assembleRelease" }.configureEach {
    finalizedBy(verifyNoInternetPermission)
}

dependencies {

    implementation(project(":domain"))
    implementation(project(":data"))

    // Installs the committed baseline profile at first run. Without it the profile is
    // inert below API 31 — the platform only picks one up on its own from Play installs.
    implementation(libs.androidx.profileinstaller)
    baselineProfile(project(":baselineprofile"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.collections.immutable)

    // Camera + on-device recognition. Both ML Kit models are BUNDLED, so the first scan
    // works offline on a fresh install — no download path, no API key, no network.
    // object-detection supplies the boxes, image-labeling supplies the names.
    implementation(libs.bundles.camerax)
    implementation(libs.mlkit.objectdetection)
    implementation(libs.mlkit.imagelabeling)

    implementation(libs.androidx.work.runtime.ktx)

    implementation(libs.koin)
    implementation(libs.koin.workmanager)
    implementation(libs.coil.compose)
    implementation(libs.lottie.compose)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)

    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)

    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
