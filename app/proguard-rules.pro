# Keep Kotlinx Serialization generated serializers & companion objects
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.kyawzinlinn.sonora.**$$serializer { *; }
-keepclassmembers class com.kyawzinlinn.sonora.** {
    *** Companion;
}
-keepclasseswithmembers class com.kyawzinlinn.sonora.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Navigation Compose type-safe routes
-keep class com.kyawzinlinn.sonora.navigation.SonoraRoute** { *; }

# Keep Serializable DTOs used by Backup, PlaybackStateStore, and LocalSync
-keep class com.kyawzinlinn.sonora.data.importexport.** { *; }
-keep class com.kyawzinlinn.sonora.data.preferences.PersistedPlayback** { *; }
-keep class com.kyawzinlinn.sonora.data.sync.** { *; }

# Keep AndroidManifest components (Services, Receivers, Providers)
-keep public class com.kyawzinlinn.sonora.service.** { *; }
-keep public class com.kyawzinlinn.sonora.widget.** { *; }
-keep public class com.kyawzinlinn.sonora.playback.service.** { *; }

# Strip debug/verbose logs in release for smaller DEX & cleaner runtime
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
