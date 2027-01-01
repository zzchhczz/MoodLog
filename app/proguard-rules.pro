# MoodLog release: R8 minification + resource shrinking (same approach as GlassTavern).
-keepattributes *Annotation*, InnerClasses, EnclosingMethod, Signature, Exceptions

# Room entities/DAOs/database: generated implementations read columns by name.
-keep class com.moodlog.app.data.db.** { *; }
-dontwarn androidx.room.paging.**

# WorkManager instantiates workers by class name stored in its database.
-keep class * extends androidx.work.ListenableWorker { public <init>(...); }
-keep class * extends androidx.work.CoroutineWorker { public <init>(...); }

# Hilt/Dagger generated components and entry points.
-keep class dagger.hilt.** { *; }
-dontwarn dagger.hilt.**

# Glance widget receivers and their generated helpers are referenced from the manifest.
-keep class com.moodlog.app.widget.** { *; }
-dontwarn androidx.glance.**

# SSHJ and BouncyCastle (JCA providers/algorithms are loaded by name via reflection).
-keep class net.schmizz.** { *; }
-dontwarn net.schmizz.**
-keep class org.bouncycastle.** { *; }
-dontwarn org.bouncycastle.**
-dontwarn javax.naming.**
-dontwarn javax.security.**
-dontwarn sun.security.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn org.slf4j.**

# Commons Net FTP/FTPS client.
-keep class org.apache.commons.net.** { *; }
-dontwarn org.apache.commons.net.**

# Coil/OkHttp transitive networking backends.
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
