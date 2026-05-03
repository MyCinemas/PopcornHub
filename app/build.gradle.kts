import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.popcornhub.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.popcornhub.app"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
        vectorDrawables.useSupportLibrary = true

        val localProps = Properties()
        val localFile = rootProject.file("local.properties")
        if (localFile.exists()) {
            localFile.inputStream().use { localProps.load(it) }
        }
        buildConfigField("String", "AWS_ACCESS_KEY_ID", "\"${localProps.getProperty("AWS_ACCESS_KEY_ID", "")}\"")
        buildConfigField("String", "AWS_SECRET_ACCESS_KEY", "\"${localProps.getProperty("AWS_SECRET_ACCESS_KEY", "")}\"")
        buildConfigField("String", "AWS_REGION", "\"${localProps.getProperty("AWS_DEFAULT_REGION", "eu-west-2")}\"")
        buildConfigField("String", "AWS_DYNAMODB_TABLE", "\"${localProps.getProperty("AWS_DYNAMODB_TABLE", "PopcornHubMetadataCache")}\"")
        buildConfigField("String", "COGNITO_USER_POOL_ID", "\"${localProps.getProperty("COGNITO_USER_POOL_ID", "")}\"")
        buildConfigField("String", "COGNITO_CLIENT_ID", "\"${localProps.getProperty("COGNITO_CLIENT_ID", "")}\"")
        buildConfigField("String", "COGNITO_REGION", "\"${localProps.getProperty("COGNITO_REGION", "eu-west-2")}\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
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

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.02.00"))

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material:material")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("com.google.code.gson:gson:2.10.1")

    implementation("androidx.navigation:navigation-compose:2.7.7")

    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")

    implementation("androidx.activity:activity-ktx:1.8.0")
    implementation("androidx.activity:activity-compose:1.8.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.6.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.6.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.6.2")

    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // Room for local metadata caching
    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // AWS SDK for Kotlin — DynamoDB cloud cache + Cognito auth
    implementation("aws.sdk.kotlin:dynamodb:1.3.20")
    implementation("aws.sdk.kotlin:cognitoidentityprovider:1.3.20")

    // VLC libvlc-android for universal audio/video codec support (AC3, DTS, E-AC3, TrueHD, etc.)
    implementation("org.videolan.android:libvlc-all:3.6.0")

    implementation("io.coil-kt:coil-compose:2.6.0")
    implementation("com.google.accompanist:accompanist-pager:0.32.0")
    implementation("com.google.accompanist:accompanist-pager-indicators:0.32.0")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.02.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
}
