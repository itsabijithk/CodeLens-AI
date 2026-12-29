# ProGuard / R8 rules for CodeLens AI release builds (Play Internal Testing)
-keepattributes *Annotation*
-keepattributes Signature

# Preserve Firestore @Keep models and constructors
-keep @androidx.annotation.Keep class * { *; }
-keep class com.example.data.** { *; }

# Firebase AI Logic & Credentials
-dontwarn com.google.firebase.appcheck.**
-dontwarn androidx.credentials.**
