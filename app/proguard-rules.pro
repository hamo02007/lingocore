-keepattributes *Annotation*, InnerClasses
-keepclassmembers class com.m7mdov.lingocore.** {
    *** Companion;
}
-keepclasseswithmembers class com.m7mdov.lingocore.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.m7mdov.lingocore.widget.** { *; }
