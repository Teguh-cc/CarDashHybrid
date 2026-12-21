# Keep Kotlin serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keep,includedescriptorclasses class com.teguh.cardash.core.model.**$$serializer { *; }
-keepclassmembers class com.teguh.cardash.core.model.** {
    *** Companion;
}
