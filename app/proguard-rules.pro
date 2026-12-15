# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# Google Mobile Ads (AdMob) & UMP Consent
-keep class com.google.android.gms.ads.** { *; }
-keep class com.google.android.ump.** { *; }

# Meta Audience Network
-keep class com.facebook.ads.** { *; }
-dontwarn com.facebook.ads.**

# Unity Ads
-keepattributes SourceFile,LineNumberTable
-keepattributes JavascriptInterface
-keep class com.unity3d.ads.** { *; }
-keep class com.unity3d.services.** { *; }
-dontwarn com.unity3d.services.**

# Google Play Billing Library
-keep class com.android.billingclient.api.** { *; }

# Firebase Realtime Database & Kotlin Serialization
-keepattributes Signature
-keepattributes *Annotation*
-keepclassmembers class com.example.model.** { *; }
-keepclassmembers class com.example.ads.** { *; }
-keepclassmembers class com.example.billing.** { *; }
