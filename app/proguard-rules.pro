# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keep,includedescriptorclasses class com.fitatlas.app.**$$serializer { *; }
-keepclassmembers class com.fitatlas.app.** { *** Companion; }
-keepclasseswithmembers class com.fitatlas.app.** { kotlinx.serialization.KSerializer serializer(...); }
-keep class com.fitatlas.app.data.** { *; }
