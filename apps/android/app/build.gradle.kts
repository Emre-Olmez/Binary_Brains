plugins {
    alias(libs.plugins.application)
    alias(libs.plugins.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "dev.binarybrains"
    compileSdk = 37
    defaultConfig {
        applicationId = "dev.binarybrains"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
    }
    buildTypes {
        create("demo") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".rota"
            matchingFallbacks += "debug"
        }
    }
    sourceSets["debug"].res.directories.add("src/demo/res")
    // Run demo client tests with the project's locked Robolectric debug runtime.
    sourceSets["testDebug"].kotlin.directories.addAll(listOf("src/demo/java", "../../../tests/android/rota"))
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    sourceSets["test"].apply {
        kotlin.directories.add("../../../tests/android/src")
    }
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencyLocking { lockMode.set(LockMode.STRICT) }

configurations.matching {
    it.name in setOf("demoRuntimeClasspath", "debugRuntimeClasspath", "debugUnitTestRuntimeClasspath", "releaseRuntimeClasspath")
}.configureEach {
    resolutionStrategy.activateDependencyLocking()
}

dependencies {
    implementation(platform(libs.bom))
    implementation(libs.activity)
    implementation(libs.ui)
    implementation(libs.material)
    implementation(libs.lifecycle)
    implementation(libs.viewmodel)
    implementation(libs.room)
    implementation(libs.work)
    ksp(libs.compiler)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}

val verifyTestSdks by tasks.registering(Exec::class) {
    commandLine("sh", "../test-sdks.sh")
}

tasks.withType<Test>().configureEach {
    dependsOn(verifyTestSdks)
    // Robolectric's API 37 image requires Java 21. Android compilation stays at 17.
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(21)) })
    systemProperty("robolectric.dependency.dir", "/root/.m2/repository/org/robolectric/android-all-instrumented")
    systemProperty("contracts", rootDir.resolve("../../contracts").path)
    inputs.dir(rootDir.resolve("../../contracts"))
    inputs.files(file("/p0/first.json"), file("/p0/retry.json"))
}
