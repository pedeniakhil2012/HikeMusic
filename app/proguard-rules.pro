# HikeMusic Proguard Rules
-keepattributes *Annotation*
-keepclassmembers class * {
    @androidx.room.* *;
}

# MariaDB / MySQL JDBC Driver Preservation for Android ART
-keep class org.mariadb.jdbc.** { *; }
-keep interface org.mariadb.jdbc.** { *; }
-keep class * implements java.sql.Driver
-keep class * implements java.sql.Connection
-dontwarn org.mariadb.jdbc.**

