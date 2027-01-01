# Finance Manager Windows (Desktop) ProGuard rules (JDK 21 / ProGuard 7.10.0)
# Shrinks unused code & metadata inside FinanceManagerWindows, finance-ui, and finance-core
# while keeping Room KMP, Kotlinx Serialization, Compose Runtime, JNA, and Skiko entrypoints intact.

-dontobfuscate
-dontoptimize
-allowaccessmodification
-dontwarn kotlin.**
-dontwarn kotlinx.**
-dontwarn androidx.**
-dontwarn org.jetbrains.skia.**
-dontwarn org.jetbrains.skiko.**
-dontwarn com.sun.jna.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn java.lang.invoke.**
-ignorewarnings

# Entrypoint & Compose Desktop launcher
-keep class com.samiy.financemanager.desktop.MainKt {
    public static void main(java.lang.String[]);
}

# Preserve Kotlin metadata & source-level annotations used by Compose/Serialization/Room
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations

# Keep Room KMP database, generated _Impl, DAOs, and entities
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class com.samiy.financemanager.desktop.*_Impl { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.samiy.financemanager.desktop.DesktopRoomDatabase* { *; }

# Keep Kotlinx Serialization models & generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.samiy.financemanager.**$$serializer { *; }
-keepclassmembers class com.samiy.financemanager.** {
    *** Companion;
}
-keepclasseswithmembers class com.samiy.financemanager.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep @kotlinx.serialization.Serializable class com.samiy.financemanager.** { *; }

# Keep JNA interfaces / Windows titlebar theme hooks
-keep class * implements com.sun.jna.Library { *; }
-keep class * extends com.sun.jna.Structure { *; }
-keep class com.samiy.financemanager.desktop.WindowsTitleBarTheme { *; }

# Keep core domain data & UI snapshot models safe from aggressive field stripping
-keepclassmembers class com.samiy.financemanager.core.** { *; }
-keepclassmembers class com.samiy.financemanager.ui.model.** { *; }
-keepclassmembers class com.samiy.financemanager.desktop.DesktopSecurity$* { *; }
