# SQLite JDBC ProGuard rules
-dontwarn org.sqlite.util.LoggerFactory**
-dontwarn org.slf4j.**
-keep class org.sqlite.** { *; }

# JNA ProGuard rules
-dontwarn com.sun.jna.**
-keep class com.sun.jna.** { *; }
-keep class * implements com.sun.jna.** { *; }
