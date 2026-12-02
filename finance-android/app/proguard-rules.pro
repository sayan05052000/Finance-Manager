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

# Gson rules (used by batch SyncProtocol raw JSON envelopes)
-dontwarn sun.misc.**
-keep class com.google.gson.** { *; }
-keep class com.google.gson.stream.** { *; }

# Keep all Finance Manager domain models, core protocol DTOs, and reflection targets
-keep class com.samiy.financemanager.data.model.** { *; }
-keep class com.samiy.financemanager.core.** { *; }
-keep class com.samiy.financemanager.data.local.**Entity { *; }

# Hilt / Room / Coroutines / OkHttp / Biometric / Play Services Auth safety
-keep class dagger.hilt.** { *; }
-keep class * extends androidx.room.RoomDatabase
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn javax.annotation.**
-dontwarn okhttp3.**
-dontwarn okio.**
