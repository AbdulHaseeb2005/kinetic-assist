# Keep Gson DTO fields used by Retrofit responses.
-keep class com.kineticassist.app.models.** { *; }
-keepattributes Signature
-keepattributes *Annotation*

# Retrofit / OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}

# osmdroid
-dontwarn org.osmdroid.**
