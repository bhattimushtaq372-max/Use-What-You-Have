import com.android.build.api.dsl.TestExtension

/**
 * Generates the baseline profile CODE PRD §11 asks for. This module ships nothing — it is a
 * `com.android.test` harness that drives the installed app through its cold-start path on a
 * real device, and the `androidx.baselineprofile` plugin feeds the captured profile back
 * into `:app` so R8 can compile it into the release build.
 */
plugins {
    alias(libs.plugins.android.test)
    alias(libs.plugins.baselineprofile)
}

/**
 * Windows MAX_PATH. AGP writes one output file per test under
 * `outputs/connected_android_test_additional_output/<variant>/connected/<device name>/`,
 * named `additionaltestoutput.benchmark.message_<fully.qualified.Class>.<method>.txt` —
 * about 120 characters before the project path is even counted. This project already sits
 * ~80 characters deep, which pushed the total past 260 and failed the run *after* the
 * device work had succeeded. Re-rooting only this module's build directory fixes it
 * without asking the machine to enable long-path support.
 *
 * The drive root, deliberately not the temp directory: ddmlib opens these files for
 * writing without creating their parent directories, so anything that reclaims the folder
 * mid-run — which is exactly what a temp directory is for — turns a finished capture into
 * `FileNotFoundException`.
 *
 * Nothing here ships. The profile it produces is copied into
 * `app/src/release/generated/baselineProfiles/`, which stays in the repo as normal.
 */
layout.buildDirectory = file(rootDir.toPath().root.resolve("uwyh-bp").toFile())

configure<TestExtension> {
    // Short on purpose — it lands in those output filenames. See the note above.
    namespace = "com.dreamedge.uwyh.bp"
    compileSdk = 37

    defaultConfig {
        // The macrobenchmark host APK talks to the device over UiAutomator, which needs
        // API 28+; the profile capture itself needs 33+ on an unrooted phone.
        minSdk = 28
        targetSdk = 37
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    targetProjectPath = ":app"
}

baselineProfile {
    // The device is a phone on the desk, not a managed emulator.
    useConnectedDevices = true
}

dependencies {
    implementation(libs.androidx.junit)
    implementation(libs.androidx.test.runner)
    implementation(libs.androidx.uiautomator)
    implementation(libs.androidx.benchmark.macro.junit4)
}
