-keep class com.argyle.AccountData { *; }
-keep class com.argyle.ArgyleLink { *; }
-keep class com.argyle.ArgyleLink$* { *; }
-keep class com.argyle.FormData { *; }
-keep class com.argyle.LinkConfig { *; }
-keep class com.argyle.LinkConfig$* { *; }
-keep class com.argyle.LinkError { *; }
-keep class com.argyle.LinkError$* { *; }
-keep class com.argyle.UIEvent { *; }
-keep class com.argyle.Language { *; }

-keepclassmembers class com.argyle.WebLinkBridge {
    @android.webkit.JavascriptInterface <methods>;
}
