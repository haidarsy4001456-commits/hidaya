# Keep Room entities & backup models intact under R8
-keep class com.hidaya.app.data.local.** { *; }
-keep class com.hidaya.app.data.prefs.** { *; }
-keep class com.hidaya.app.data.backup.** { *; }
-keep class com.hidaya.app.widget.** { *; }

# Keep Hilt generated components
-keep class dagger.hilt.** { *; }
-keep class * extends androidx.work.Worker
-keep class * extends androidx.work.CoroutineWorker

# Suppress harmless Room/JSON warnings
-dontwarn org.json.**
