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
    signingConfigs {
        create("release") {
            storeFile = providers.environmentVariable("KEYSTORE_FILE").orNull?.let { file(it) }
            storePassword = providers.environmentVariable("KEYSTORE_PASSWORD").orNull
            keyAlias = providers.environmentVariable("KEY_ALIAS").orNull
            keyPassword = providers.environmentVariable("KEY_PASSWORD").orNull
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = signingConfigs.getByName("release")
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
