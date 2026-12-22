# Keep PocketCare services referenced only in AndroidManifest.xml
-keep class com.gunturaa.pocketcare.service.** { *; }
-keep class com.gunturaa.pocketcare.worker.** { *; }
-keep class io.github.jaredmdobson.concentus.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
