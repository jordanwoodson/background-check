import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
val signingProperties = Properties().apply {
    val path = providers.environmentVariable("BGCHECK_SIGNING_PROPERTIES")
        .orElse("${System.getProperty("user.home")}/.local/share/background-check/signing.properties").get()
    val source = file(path)
    if (source.exists()) source.inputStream().use { load(it) }
}
android {
    namespace = "dev.bgcheck.app"
    compileSdk = 36
    defaultConfig {
        applicationId = "dev.bgcheck.app"
        minSdk = 30
        targetSdk = 36
        versionCode = providers.gradleProperty("releaseVersionCode").map(String::toInt).getOrElse(3)
        versionName = providers.gradleProperty("releaseVersionName").getOrElse("1.1.1")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        manifestPlaceholders["appLabel"] = "Background Check"
    }
    testOptions.unitTests {
        isIncludeAndroidResources = true
        all { it.systemProperty("robolectric.pixelCopyRenderMode", "hardware") }
    }
    lint { checkDependencies = true }
    buildFeatures { compose = true; aidl = true; buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    kotlin { jvmToolchain(21) }
    signingConfigs {
        if (signingProperties.isNotEmpty()) create("localRelease") {
            storeFile = file(signingProperties.getProperty("storeFile"))
            storePassword = signingProperties.getProperty("storePassword")
            keyAlias = signingProperties.getProperty("keyAlias")
            keyPassword = signingProperties.getProperty("keyPassword")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (signingProperties.isNotEmpty()) signingConfig = signingConfigs.getByName("localRelease")
        }
        debug {
            // Installs beside the release app, so its data survives testing a local build.
            applicationIdSuffix = ".debug"
            manifestPlaceholders["appLabel"] = "Background Check debug"
            if (signingProperties.isNotEmpty()) signingConfig = signingConfigs.getByName("localRelease")
        }
    }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}
dependencies {
    implementation(project(":network"))
    implementation("androidx.core:core-ktx:1.18.0")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
    implementation(platform("androidx.compose:compose-bom:2026.05.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3:1.4.0")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("androidx.window:window:1.5.1")
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.81.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.81.0")
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("org.mockito:mockito-core:5.25.0")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("androidx.window:window-testing:1.5.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("com.vaadin.external.google:android-json:0.0.20131108.vaadin1")
    androidTestImplementation("androidx.room:room-runtime:2.8.4")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    androidTestImplementation(platform("androidx.compose:compose-bom:2026.05.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

// CI runs the plain unit tests. Load the renderer only for screenshot requests so ordinary
// builds retain their configuration cache and never read or write references.
val screenshotRun = gradle.startParameter.taskNames.any { "Roborazzi" in it } ||
    listOf("record", "compare", "verify").any { providers.gradleProperty("roborazzi.test.$it").orNull == "true" }
if (screenshotRun) {
    apply(plugin = "io.github.takahirom.roborazzi")
    extensions.configure<io.github.takahirom.roborazzi.RoborazziExtension> {
        outputDir.set(layout.projectDirectory.dir(
            providers.gradleProperty("bgcheck.screenshots.dir").orElse("../screenshots/reference")
        ))
        compare { outputDir.set(layout.buildDirectory.dir("screenshots/diff")) }
    }
}
tasks.withType<Test>().configureEach {
    if (screenshotRun) {
        notCompatibleWithConfigurationCache("Roborazzi 1.81 captures the Gradle project in its output directory provider")
        inputs.files(fileTree(rootProject.file("screenshots/reference")))
            .withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("screenshotReferences")
    } else {
        exclude("**/screenshots/**")
    }
}
