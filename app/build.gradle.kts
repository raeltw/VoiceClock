import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "app.rael.voiceclock"
    compileSdk {
        version = release(37)
    }

    // 261208
    // false (預設) 編譯時不自動產生BuildConfig.java 節省編譯時間 但就沒辦法使用BuildConfig.DEBUG和自訂欄位
    // true 讓編譯器自動產生BuildConfig.java 才能判斷現在是不是測試版 並把自訂的編譯時間寫進去給Java讀
    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        applicationId = "app.rael.voiceclock"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val buildTime = SimpleDateFormat("HHmmss", Locale.getDefault()).format(Date())
        buildConfigField("String", "BUILD_TIME", "\"$buildTime\"")
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
        debug {
            applicationIdSuffix = ".debug"
        }

    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}