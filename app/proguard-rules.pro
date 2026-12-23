# Strip verbose and debug logs in release builds so sensitive info cannot leak
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}

# Room entities & DAOs
-keep class com.shieldguard.app.data.db.** { *; }
