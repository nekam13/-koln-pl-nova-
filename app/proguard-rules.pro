# Keep serializable domain model names for the JSON sync format
-keepattributes *Annotation*, InnerClasses
-keepclassmembers class cz.skolnicek.app.data.model.** { *; }
-keep class cz.skolnicek.app.data.model.** { *; }

# Room
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Kotlin serialization
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-keep,includedescriptorclasses class cz.skolnicek.app.**$$serializer { *; }
-keepclassmembers class cz.skolnicek.app.** {
    *** Companion;
}
-keepclasseswithmembers class cz.skolnicek.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# WorkManager workers are created reflectively
-keep class cz.skolnicek.app.notify.** { *; }
