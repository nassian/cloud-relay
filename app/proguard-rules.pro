# R8 rules for the Cloud Relay release build.
#
# The default proguard-android-optimize.txt file and the consumer rules shipped by
# AndroidX, Compose, androidx.webkit and com.google.android.play:review cover the
# libraries. This file only adds what the app itself needs.
#
# WebView bridges: the injected scripts in src/main/assets reach the app through
# WebViewCompat.addWebMessageListener objects (relayRumble, relayRefresh,
# relayPlayerUi, relayGeForceAuth). Their names are string arguments and messages
# are JSON parsed with org.json, so obfuscation cannot break them. The app has no
# @JavascriptInterface classes; if one is added, proguard-android-optimize.txt
# already keeps methods carrying that annotation.
#
# Reflection: SessionViewModel is created by the default ViewModelProvider factory,
# whose no-argument constructor is kept by lifecycle-viewmodel's consumer rules.
# Activities are kept through the manifest.

# Keep line numbers so Play can deobfuscate crash stack traces with mapping.txt.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
