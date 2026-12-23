# Keep Kotlinx Serialization generated serializers & companion objects
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

# Keep WebView JS bridge methods
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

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
# Note: do NOT use -repackageclasses / -allowaccessmodification. Moving every class into one package
# breaks libraries that load resources relative to their own package (OkHttp's publicsuffixes.gz),
# which shows up as "Network request failed" in release builds only.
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
