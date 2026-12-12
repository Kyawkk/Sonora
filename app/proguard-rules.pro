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

# ---- Size ----
# Merge everything into one package and let R8 widen access, which shrinks names and bridges.
-repackageclasses ''
-allowaccessmodification
-optimizationpasses 5

# Kotlin null-check helpers are called for every parameter of every public function. Removing them
# drops thousands of calls; a null would still fail where it is first used.
-assumenosideeffects class kotlin.jvm.internal.Intrinsics {
    static void checkNotNull(java.lang.Object);
    static void checkNotNull(java.lang.Object, java.lang.String);
    static void checkNotNullParameter(java.lang.Object, java.lang.String);
    static void checkExpressionValueIsNotNull(java.lang.Object, java.lang.String);
    static void checkNotNullExpressionValue(java.lang.Object, java.lang.String);
    static void checkReturnedValueIsNotNull(java.lang.Object, java.lang.String);
    static void checkReturnedValueIsNotNull(java.lang.Object, java.lang.String, java.lang.String);
    static void checkFieldIsNotNull(java.lang.Object, java.lang.String);
    static void checkFieldIsNotNull(java.lang.Object, java.lang.String, java.lang.String);
}
