plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.vivek.pulsetrade"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.vivek.pulsetrade"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val wsUrl = providers.gradleProperty("PULSETRADE_WS_URL").orElse("wss://stream.binance.com:9443/stream").get()
        val restUrl = providers.gradleProperty("PULSETRADE_REST_URL").orElse("https://api.coingecko.com/api/v3/").get()
        val binanceHost = providers.gradleProperty("PULSETRADE_BINANCE_HOST").orElse("stream.binance.com").get()
        val coingeckoHost = providers.gradleProperty("PULSETRADE_CG_HOST").orElse("api.coingecko.com").get()

        buildConfigField("String", "BINANCE_WS_URL", "\"$wsUrl\"")
        buildConfigField("String", "COINGECKO_BASE_URL", "\"$restUrl\"")
        buildConfigField("String", "BINANCE_HOST", "\"$binanceHost\"")
        buildConfigField("String", "COINGECKO_HOST", "\"$coingeckoHost\"")
        buildConfigField("long", "SESSION_LOCK_TIMEOUT_MS", "60000L")
        buildConfigField("int", "CHART_RING_BUFFER_CAPACITY", "120")
        buildConfigField("int", "CHART_SEED_POINTS", "48")
        buildConfigField("double", "INITIAL_PAPER_CASH_USD", "100000.0")
        buildConfigField("int", "ORDER_BOOK_DEPTH_LEVELS", "8")
        buildConfigField("double", "SLIPPAGE_BASIS_POINTS", "5.0")
        buildConfigField("long", "WS_RECONNECT_INITIAL_MS", "1500L")
        buildConfigField("long", "WS_RECONNECT_MAX_MS", "20000L")
        buildConfigField("long", "STATE_SUBSCRIPTION_TIMEOUT_MS", "5000L")
        buildConfigField("int", "MAX_RECENT_ORDERS", "50")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            buildConfigField("boolean", "STRICT_CERT_PINNING", "true")
        }
        debug {
            isMinifyEnabled = false
            buildConfigField("boolean", "STRICT_CERT_PINNING", "false")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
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
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    implementation(libs.datastore.preferences)
    implementation(libs.androidx.biometric)

    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.collections.immutable)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation(libs.kotlinx.coroutines.test)
}
