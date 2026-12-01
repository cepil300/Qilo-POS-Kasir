# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.

# Preserve attributes needed by reflection, Kotlin serialization, Ktor, and Room
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable

# Keep all application classes, entities, DTOs, ViewModels, and helpers
-keep class com.example.** { *; }
-keepclassmembers class com.example.** { *; }

# Keep Supabase SDK
-keep class io.github.jan.supabase.** { *; }
-keepinterface io.github.jan.supabase.** { *; }
-dontwarn io.github.jan.supabase.**

# Keep Ktor Client & Engines
-keep class io.ktor.** { *; }
-keepinterface io.ktor.** { *; }
-dontwarn io.ktor.**

# Keep Kotlinx Serialization & @Serializable classes/serializers
-keep class kotlinx.serialization.** { *; }
-keepclassmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.**$$serializer { *; }
-keepclassmembers class com.example.** {
    *** Companion;
}
-keepclasseswithmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-dontwarn kotlinx.serialization.**

# Keep Room Database, Entities, and DAOs
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# Keep OkHttp / Okio / Multiplatform Settings optional platform references
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.slf4j.**
-dontwarn java.lang.instrument.**
-dontwarn sun.misc.Unsafe
