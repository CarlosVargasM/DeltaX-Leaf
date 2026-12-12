import java.util.Properties
plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
val props=Properties().apply { rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) } }
android {
    namespace="com.deltax.fieldvision"
    compileSdk=36
    defaultConfig {
        applicationId="com.deltax.fieldvision"
        minSdk=31
        targetSdk=36
        versionCode=1
        versionName="0.1"
        manifestPlaceholders["mwdat_application_id"]=props.getProperty("mwdat_application_id","0")
        manifestPlaceholders["mwdat_client_token"]=props.getProperty("mwdat_client_token","0")
    }
    compileOptions { sourceCompatibility=JavaVersion.VERSION_17; targetCompatibility=JavaVersion.VERSION_17 }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
dependencies {
    implementation("androidx.activity:activity-ktx:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.10.0")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("com.meta.wearable:mwdat-core:1.1.1")
    implementation("com.meta.wearable:mwdat-camera:1.1.1")
}
