# Proguard rules for Bonk
# Compose rules are automatically packed by Compose libraries.
# Add custom app rules if needed.
-dontwarn androidx.**

# Keep logging for diagnostics
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
}
-keep class android.util.Log {
    public static *** d(...);
    public static *** i(...);
    public static *** w(...);
    public static *** e(...);
}
