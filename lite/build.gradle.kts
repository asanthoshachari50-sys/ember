plugins { id("com.android.application") }

android {
    namespace = "dev.ember.lite"
    compileSdk = 37
    defaultConfig {
        applicationId = "dev.srinivasachari.ember.lite"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"
    }
    val store = providers.environmentVariable("EMBER_STORE").orNull
    if (store != null) {
        signingConfigs.create("ember") {
            storeFile = file(store)
            storePassword = providers.environmentVariable("EMBER_PASSWORD").get()
            keyAlias = "ember"
            keyPassword = storePassword
        }
        buildTypes.named("release") { signingConfig = signingConfigs.getByName("ember") }
    }
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.18.1")
}
