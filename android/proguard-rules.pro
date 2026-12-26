# Debug logging is a user-facing setting, so Log calls must survive R8.
# Never add -assumenosideeffects for android.util.Log here.
-keep class com.drdisagree.teledrive.core.common.SafeLog { *; }
-keep class android.util.Log { *; }

# TDLib is reached through JNI, so its classes and native callbacks must stay.
-keep class org.drinkless.tdlib.** { *; }
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}

# Room entities are constructed reflectively by generated code; the database
# implementation class is looked up by name (TeleDriveDatabase_Impl).
-keep class com.drdisagree.teledrive.data.local.entity.** { *; }
-keep class com.drdisagree.teledrive.data.local.dao.** { *; }
-keep class com.drdisagree.teledrive.data.local.database.** { *; }
-dontwarn androidx.room.paging.**

# WorkManager persists worker class names in its database; renaming them
# would orphan already-scheduled backup/migration work after an update.
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class com.drdisagree.teledrive.**Worker { *; }
-dontwarn androidx.work.**

# kotlinx.serialization: generated serializers live on the classes themselves
# and are found reflectively (also by type-safe Navigation for Route).
# Cover every app package, not just the telegram manifest models:
# MigrationOptions, GitHubRelease, FileBase, CollectionSections, Route...
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-dontnote kotlinx.serialization.**
-keepclassmembers class com.drdisagree.teledrive.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class com.drdisagree.teledrive.** {
    kotlinx.serialization.KSerializer serializer(...);
}
# Serial names default to the fully-qualified class name and are written
# into stored JSON / navigation state, so keep @Serializable names stable.
-keep @kotlinx.serialization.Serializable class com.drdisagree.teledrive.** { *; }

# Enum names are persisted (preferences, saved state, route arguments) and
# read back with valueOf(), e.g. CollectionType, FileSortField, AppLanguage.
-keepclassmembers enum com.drdisagree.teledrive.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    <fields>;
}

# Koin, Compose, Coil and Media3 ship their own consumer rules; these are
# belt-and-braces for reflective entry points only.
-dontwarn org.koin.**
-dontwarn coil3.**
-dontwarn androidx.media3.**
-keep class androidx.media3.session.MediaSessionService { *; }
