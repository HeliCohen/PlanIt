plugins {
    // הכרזה על הפלאגין ברוט, ללא הפעלה
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android)       apply false
    alias(libs.plugins.kotlin.kapt)          apply false
    id("com.google.gms.google-services")     apply false

}
