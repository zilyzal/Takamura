-keepclassmembers class * {
    @androidx.annotation.Keep <fields>;
}
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**
-keep class com.takamura.data.local.** { *; }
-keep class com.takamura.domain.model.** { *; }
