plugins {
    alias(libs.plugins.agp.app) apply false
    alias(libs.plugins.kotlin) apply false
    alias(libs.plugins.compose.compiler) apply false
}

extra["androidMinSdkVersion"] = 26
// EMUI 8/9 (Android 8/9) devices cannot handle targetSdk 37 startup paths.
extra["androidTargetSdkVersion"] = 28
extra["androidCompileSdkVersion"] = 37
extra["androidCompileSdkVersionMinor"] = 2
extra["androidBuildToolsVersion"] = "37.0.0"
extra["androidCompileNdkVersion"] = libs.versions.ndk.get()
extra["androidSourceCompatibility"] = JavaVersion.VERSION_21
extra["androidTargetCompatibility"] = JavaVersion.VERSION_21
// KernelSU 0.9.5 native interface + latest manager UI
// versionCode is above the official 0.9.5 manager (11872) so it can be installed as an update.
extra["managerVersionCode"] = 11873
extra["managerVersionName"] = "0.9.5"
