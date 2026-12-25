# Keep Kotlinx Serialization generated serializers for persisted PS5 launcher state
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class com.dc3r.ps5launcher.model.**$$serializer { *; }
-keepclassmembers class com.dc3r.ps5launcher.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.dc3r.ps5launcher.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
