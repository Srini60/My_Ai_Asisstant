# Keep AccessibilityService subclass intact for system binding
-keep public class * extends android.accessibilityservice.AccessibilityService {
    public <init>();
}

# Keep BroadcastReceiver for notification Stop action
-keep public class com.cachesweep.cleaner.service.StopCleaningReceiver {
    public <init>();
}

# Keep Shizuku UserService and its AIDL binder interface intact
-keep public class com.cachesweep.cleaner.shizuku.CacheTrimUserService {
    public <init>();
    public <init>(android.content.Context);
}
-keep interface com.cachesweep.cleaner.shizuku.ICacheTrimService { *; }
-keep class com.cachesweep.cleaner.shizuku.ICacheTrimService$Stub { *; }
-keep class rikka.shizuku.** { *; }

# Preserve line numbers for readable crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
