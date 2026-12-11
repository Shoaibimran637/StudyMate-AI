# Keep annotations used by Room and serialization at runtime.
-keepattributes *Annotation*, InnerClasses, Signature, RuntimeVisibleAnnotations
-keep class com.studymate.ai.data.local.** { *; }
-keep class com.studymate.ai.model.** { *; }

# kotlinx.serialization generated serializers.
-keepclassmembers class **$$serializer { *; }
-keepclasseswithmembers class ** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep the official Gen AI SDK model types used by JSON serialization.
-keep class com.google.genai.kotlin.types.** { *; }
-dontwarn com.google.genai.kotlin.**

# Preserve line numbers for readable crash reports.
-keepattributes SourceFile,LineNumberTable
