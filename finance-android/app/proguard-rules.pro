# Add project specific ProGuard rules here.
# Preserve line numbers for stack traces
-keepattributes SourceFile,LineNumberTable,Signature,*Annotation*,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile

# kotlinx.serialization (zero-reflection compile-time serializers & companions)
-keepattributes *Annotation*,InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.samiy.financemanager.data.model.**$$serializer { *; }
-keepclassmembers class com.samiy.financemanager.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.samiy.financemanager.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.samiy.financemanager.core.**$$serializer { *; }
-keepclassmembers class com.samiy.financemanager.core.** {
    *** Companion;
}

# Keep serialization entrypoints and Room entities; allow R8 to shrink unused methods in model/core
-keep,includedescriptorclasses class com.samiy.financemanager.core.**$$serializer { *; }
-keepclassmembers class com.samiy.financemanager.core.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.samiy.financemanager.data.local.**Entity { <init>(...); <fields>; }
-keep @androidx.room.Entity class * { <init>(...); <fields>; }

# Hilt / Room / Coroutines / OkHttp / Biometric / Play Services Auth safety
-keep class dagger.hilt.** { *; }
-keep class * extends androidx.room.RoomDatabase
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn javax.annotation.**
-dontwarn okhttp3.**
-dontwarn okio.**
