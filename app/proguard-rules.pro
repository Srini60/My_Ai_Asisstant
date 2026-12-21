# Keep AccessibilityService subclass intact for system binding
-keep public class * extends android.accessibilityservice.AccessibilityService {
    public <init>();
}

# Keep BroadcastReceiver for notification Stop action
-keep public class com.cachesweep.cleaner.service.StopCleaningReceiver {
    public <init>();
}

# Preserve line numbers for readable crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
