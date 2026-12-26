# Jejak Roda — R8 / ProGuard Rules (Release V1.1)

# Keep Kotlinx Serialization DTOs (Backup & Type-Safe Navigation Routes)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.ezlab.jejakroda.data.backup.**$$serializer { *; }
-keepclassmembers class com.ezlab.jejakroda.data.backup.** {
    *** Companion;
}
-keepclasseswithmembers class com.ezlab.jejakroda.data.backup.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.ezlab.jejakroda.core.navigation.**$$serializer { *; }
-keepclassmembers class com.ezlab.jejakroda.core.navigation.** {
    *** Companion;
}
-keepclasseswithmembers class com.ezlab.jejakroda.core.navigation.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Domain Enums (Room TypeConverters & Backup Serialization)
-keep enum com.ezlab.jejakroda.domain.model.** { *; }

# Keep Room Database & Entities
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Keep WorkManager Workers
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters, ...);
}

# Keep Line Numbers for Crash Stack Traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
