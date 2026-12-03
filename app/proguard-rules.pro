# HYR Player — UyghurAI ProGuard / R8 Rules
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class org.uyghurai.hyrplayer.data.model.** { *; }
-keep class org.uyghurai.hyrplayer.core.export.** { *; }
-dontwarn androidx.media3.**
