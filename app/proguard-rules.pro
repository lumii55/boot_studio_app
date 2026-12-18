# Keep Kotlinx Serialization generated classes
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.bootcreator.studio.**$$serializer { *; }
-keepclassmembers class com.bootcreator.studio.** {
    *** Companion;
}
-keepclasseswithmembers class com.bootcreator.studio.** {
    kotlinx.serialization.KSerializer serializer(...);
}
