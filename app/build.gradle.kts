plugins { id("com.android.application") }

val buildNumber = providers.environmentVariable("VERSION_CODE").getOrElse("1").toInt()
android {
    namespace = "com.example.updaterblock"
    compileSdk = 37
    // API 37 is only published as android-37.0; the minor selects that package.
    compileSdkMinor = 0
    buildToolsVersion = "37.0.0"
    defaultConfig {
        applicationId = "com.example.updaterblock"
        minSdk = 27
        targetSdk = 35
        versionCode = buildNumber
        versionName = "1.0.$buildNumber"
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
dependencies {
    compileOnly("io.github.libxposed:api:102.0.0")
}
