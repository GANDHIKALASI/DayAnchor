# Keep kotlinx.serialization & Room generated classes intact
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.SerializationKt

# Preserve @Serializable models and their generated $serializer / Companion classes
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keep,includedescriptorclasses class com.dayanchor.app.domain.**$$serializer { *; }
-keepclassmembers class com.dayanchor.app.domain.** {
    *** Companion;
}

# Preserve Room entities, DAOs, and database implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao interface *

# Preserve Android services, activities, and widget receivers
-keep public class com.dayanchor.app.service.DayAnchorAccessibilityService
-keep public class com.dayanchor.app.ui.BlockedShieldActivity
-keep public class com.dayanchor.app.widget.DayAnchorWidgetProvider
