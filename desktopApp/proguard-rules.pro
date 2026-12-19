# SQLite JDBC ProGuard rules
-dontwarn org.sqlite.util.LoggerFactory**
-dontwarn org.slf4j.**
-keep class org.sqlite.** { *; }

# JNA ProGuard rules
-dontwarn com.sun.jna.**
-keep class com.sun.jna.** { *; }
-keep class * implements com.sun.jna.** { *; }

# Keep Addon SPI and Compose runtime/UI surface for dynamically loaded .jar addons
-keep class com.voc2048.neiloumei.addon.** { *; }
-keep class androidx.compose.runtime.** { *; }
-keep class androidx.compose.foundation.** { *; }
-keep class androidx.compose.material3.** { *; }
-keep class androidx.compose.ui.** { *; }
-dontwarn com.voc2048.neiloumei.addon.**
