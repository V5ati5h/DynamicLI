# ProGuard rules for DynamicLI (dev.v5ati5h.dynamicli)

-keep public class dev.v5ati5h.dynamicli.DynamicLI {
    public *;
}

-keepclassmembers class dev.v5ati5h.dynamicli.** {
    public *;
}

-keep class androidx.cardview.widget.** { *; }
-keep class androidx.recyclerview.widget.** { *; }
-keep class com.google.android.material.** { *; }

-dontwarn androidx.transition.**
-dontwarn androidx.viewpager2.**

-optimizationpasses 4
-allowaccessmodification
-mergeinterfacesaggressively
-dontpreverify
