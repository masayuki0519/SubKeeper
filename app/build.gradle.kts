import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// AdMob本番ID等の秘密値は local.properties（gitignore対象）または環境変数から読み込む。
// コードへ直書きせず、未設定でもビルドが失敗しないようにするための小さなヘルパー。
val localProperties = Properties().apply {
    val localFile = rootProject.file("local.properties")
    if (localFile.exists()) {
        localFile.inputStream().use { load(it) }
    }
}
fun secretProperty(key: String): String? =
    (localProperties.getProperty(key) ?: System.getenv(key))?.takeIf { it.isNotBlank() }

// Googleが公式に配布しているテスト用ID。秘密情報ではないため直書きで問題ない。
// https://developers.google.com/admob/android/test-ads
val admobTestAppId = "ca-app-pub-3940256099942544~3347511713"
val admobTestBannerUnitId = "ca-app-pub-3940256099942544/9214589741"

// Release署名鍵の設定。keystore.properties（gitignore対象、実鍵の情報を含む）が
// 存在する場合のみ署名設定を組み立てる。存在しない場合はReleaseビルドを
// 非署名のまま続行させる（勝手に実運用鍵を生成しない。詳細はdocs/SIGNING_GUIDE.md）。
val keystorePropertiesFile = rootProject.file("keystore.properties")
val hasSigningConfig = keystorePropertiesFile.exists()
val keystoreProperties = Properties().apply {
    if (hasSigningConfig) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}

android {
    namespace = "com.subkeeper.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.subkeeper.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // AndroidManifest.xml の com.google.android.gms.ads.APPLICATION_ID meta-data 用。
        // releaseでADMOB_APP_IDが未設定の場合もGoogleのテストIDにフォールバックし、
        // manifestのプレースホルダ解決自体は常に成功する（広告表示可否はADS_ENABLEDで制御）。
        manifestPlaceholders["admobAppId"] = admobTestAppId
    }

    signingConfigs {
        if (hasSigningConfig) {
            create("release") {
                storeFile = file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            buildConfigField("String", "ADMOB_BANNER_UNIT_ID", "\"$admobTestBannerUnitId\"")
            buildConfigField("boolean", "ADS_ENABLED", "true")
        }
        release {
            val releaseAppId = secretProperty("ADMOB_APP_ID")
            val releaseBannerUnitId = secretProperty("ADMOB_BANNER_UNIT_ID")
            val hasRealAdIds = releaseAppId != null && releaseBannerUnitId != null

            if (releaseAppId != null) {
                manifestPlaceholders["admobAppId"] = releaseAppId
            }
            buildConfigField("String", "ADMOB_BANNER_UNIT_ID", "\"${releaseBannerUnitId ?: admobTestBannerUnitId}\"")
            // 本番のApp ID/バナー広告ユニットIDが両方揃っていない場合は広告自体を無効化する
            // （テストIDのまま実運用へ出さないための安全側デフォルト）。
            buildConfigField("boolean", "ADS_ENABLED", "$hasRealAdIds")

            if (hasSigningConfig) {
                signingConfig = signingConfigs.getByName("release")
            }

            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
        }
    }

    sourceSets {
        // Robolectricのローカルユニットテストは mergeDebugAssets の出力を参照するため、
        // MigrationTestHelper用にエクスポートしたRoomスキーマをdebugのassetsとして含める。
        getByName("debug") {
            assets.srcDirs("$projectDir/schemas")
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)

    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    testImplementation(libs.androidx.room.testing)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    implementation(libs.androidx.work.runtime.ktx)
    testImplementation(libs.androidx.work.testing)
    androidTestImplementation(libs.androidx.work.testing)

    implementation(libs.kotlinx.coroutines.android)
    testImplementation(libs.kotlinx.coroutines.test)

    implementation(libs.androidx.datastore.preferences)

    implementation(libs.play.services.ads)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.turbine)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.ui.test.junit4)
    testImplementation(libs.androidx.ui.test.manifest)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.ui.test.junit4)
}
