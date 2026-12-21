# ZeroCatch Safety — R8 rules for the sideloadable minified APK.
# Compose, Navigation, and DataStore already ship consumer rules. Keep only
# reflection-heavy libraries and manifest entry points.

-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile

# Manifest components: SOS, timers, widget, boot restore, fake call, disguise aliases.
-keep class eu.zerocatch.safety.ZeroCatchApp { *; }
-keep class eu.zerocatch.safety.MainActivity { *; }
-keep class eu.zerocatch.safety.ui.fakecall.FakeCallActivity { *; }
-keep class eu.zerocatch.safety.service.** { *; }
-keep class eu.zerocatch.safety.receiver.** { *; }
-keep class eu.zerocatch.safety.widget.** { *; }

# Enums restored from DataStore by name.
-keepclassmembers enum eu.zerocatch.safety.data.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# EncryptedSharedPreferences + Tink + Android Keystore use reflection.
-keep class eu.zerocatch.safety.data.SecurePinStore { *; }
-keep class eu.zerocatch.safety.data.SafetyRepository { *; }
-keep class androidx.security.crypto.** { *; }
-keep class com.google.crypto.tink.** { *; }
-keep class com.google.crypto.tink.proto.** { *; }
-keep class com.google.crypto.tink.shaded.protobuf.** { *; }
-keepclassmembers class * extends com.google.crypto.tink.shaded.protobuf.GeneratedMessageLite {
    <fields>;
}
-keep class android.security.keystore.** { *; }
-dontwarn android.security.keystore.**
-dontwarn com.google.crypto.tink.**
-dontwarn com.google.api.client.**
-dontwarn org.joda.time.**
-dontwarn javax.annotation.**

# Optional Play Billing scaffold
-keep class com.android.billingclient.api.** { *; }
-dontwarn com.android.billingclient.**

# Coroutines internals used by DataStore
-dontwarn kotlinx.coroutines.**
-keepclassmembers class kotlinx.coroutines.** { volatile <fields>; }
