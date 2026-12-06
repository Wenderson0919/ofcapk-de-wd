#-dontshrink
#-keepclasseswithmembernames class com.nvidia.devtech.*, com.wardrumstudios.utils.*

-keep public class com.nvidia.devtech.* { *; }

-keep public class com.wardrumstudios.utils.* { *; }

-keep public class com.xyron.game.main.* { *; }

-keep class com.startapp.** {
      *;
}

-keep class com.truenet.** {
      *;
}

-keepattributes Exceptions, InnerClasses, Signature, Deprecated, SourceFile,
LineNumberTable, *Annotation*, EnclosingMethod
-dontwarn android.webkit.JavascriptInterface
-dontwarn com.startapp.**

-dontwarn org.jetbrains.annotations.**
# JNI and local settings WebView bridge
-keep class com.xyron.game.main.ui.VerticeSettingsBridge { *; }
-keep class com.xyron.game.main.ui.VerticeSettingsOverlay$Bridge { *; }

# Dealership addon JNI
-keep class com.xyron.game.main.ui.VerticeDealershipBridge { *; }

-keep class com.xyron.game.main.ui.VerticePhoneNative { *; }
-keep class com.xyron.game.main.ui.VerticePhoneBridge { *; }
