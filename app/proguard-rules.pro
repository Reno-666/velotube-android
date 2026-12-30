# Keep JavascriptInterface bridge methods exposed to WebView
-keepclassmembers class com.velotube.app.VeloJsBridge {
    @android.webkit.JavascriptInterface <methods>;
}
