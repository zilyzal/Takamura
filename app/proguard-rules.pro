-keepclassmembers class * {
    @androidx.annotation.Keep <fields>;
}
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**
-keep class com.takamura.data.local.** { *; }
-keep class com.takamura.domain.model.** { *; }

# Strip verbose/debug logging in R8 release builds for leaner, snappier DEX execution
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
