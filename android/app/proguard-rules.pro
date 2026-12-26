# Shizuku: newProcess is private API, called by reflection (Ways.shell)
-keep class rikka.shizuku.Shizuku { *; }
-keep class rikka.shizuku.ShizukuRemoteProcess { *; }
# ARSCLib builds blocks by class; apksig reads its ASN.1 classes by reflection and annotations
-keep class com.reandroid.** { *; }
-keep class com.android.apksig.** { *; }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-dontwarn com.reandroid.**
-dontwarn org.xmlpull.**
-dontwarn android.content.res.**
-dontwarn android.util.**
