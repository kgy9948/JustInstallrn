import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.namulabs.justinstallrn"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.namulabs.justinstallrn"
        minSdk = 26
        targetSdk = 35
        versionCode = 10
        versionName = "0.11.0"
        buildConfigField("boolean", "BETA", "true")          // 사전 릴리스로 내는 판 (정보에 '베타' 로 보임)
        // 공개 앱: 사이트 releases.json → GitHub → 해시 확인 → 태그 (다른 공개 앱과 같은 방식)
        buildConfigField("boolean", "SELF_UPDATE", "true")
        buildConfigField("String", "UPDATE_BASE", "\"" + ((findProperty("updateBase") as String?) ?: "") + "\"")   // 업데이트 시험용 주소 (배포판은 빈칸)
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    // 배포 키: android/signing/keystore.properties + release.jks (저장소에 넣지 말 것 · 잃어버리면 업데이트 불가). 없으면 debug 키
    val ksFile = rootProject.file("signing/keystore.properties")
    val ks = Properties().apply { if (ksFile.exists()) ksFile.inputStream().use { load(it) } }
    signingConfigs {
        if (ksFile.exists()) create("release") {
            storeFile = rootProject.file("signing/" + ks.getProperty("storeFile"))
            storePassword = ks.getProperty("storePassword")
            keyAlias = ks.getProperty("keyAlias")
            keyPassword = ks.getProperty("keyPassword")
        }
    }
    buildTypes {
        // 시험용: 다른 패키지 이름으로 깔려 진짜 앱(데이터)과 겹치지 않음
        debug { applicationIdSuffix = ".test" }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
        // 배포판과 똑같이 줄인 코드를 에뮬레이터에서 시험 (tests/e2e.py)
        create("e2e") { initWith(getByName("release")); applicationIdSuffix = ".test"; matchingFallbacks += "release"; signingConfig = signingConfigs.getByName("debug") }
    }
    sourceSets { getByName("e2e") { java.srcDir("src/debug/java"); manifest.srcFile("src/debug/AndroidManifest.xml") } }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs += listOf("-opt-in=androidx.compose.foundation.layout.ExperimentalLayoutApi", "-opt-in=androidx.compose.foundation.ExperimentalFoundationApi")
    }
    buildFeatures { compose = true; buildConfig = true }
    testOptions { unitTests.isReturnDefaultValues = true }
    packaging { resources { excludes += setOf("META-INF/LICENSE*", "META-INF/NOTICE*", "META-INF/DEPENDENCIES", "META-INF/versions/9/module-info.class", "frameworks/**", "arsclib.properties") } }
}

dependencies {
    val bom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(bom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("androidx.documentfile:documentfile:1.0.1")
    implementation(project(":adb"))                             // 무선 디버깅 연결 (ADB client 의 모듈 사본)
    implementation("io.github.reandroid:ARSCLib:1.4.0")        // 매니페스트 · 리소스 읽고 고치기 (Apache-2.0)
    implementation("com.android.tools.build:apksig:8.8.0")     // APK 서명 · 정렬 · 서명 확인 (Apache-2.0)
    // Shizuku (폰에 깔려 있을 때만 씀)
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")               // 단위 시험에서 진짜 org.json (Android 스텁 대신)
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}
