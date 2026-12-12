# Keep Kotlinx Serialization generated serializers & companion objects
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

# The Kotlinx Serialization plugin automatically generates R8 rules for @Serializable classes.
# AAPT2 automatically generates R8 rules for components (Activities, Services, Receivers) declared in AndroidManifest.xml.
# Compose Navigation automatically handles generic Type erasure internally.

# Strip debug/verbose logs in release for smaller DEX & cleaner runtime
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
