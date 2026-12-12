-keepattributes SourceFile,LineNumberTable,*Annotation*,InnerClasses
-renamesourcefileattribute SourceFile

# kotlinx.serialization runtime & generated serializers
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <methods>;
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static final <1>$Companion Companion;
}
-if @kotlinx.serialization.Serializable class **
-keep class <1>$$serializer { *; }
-keepclassmembers class kotlinx.serialization.json.** { *; }

# Room database & entities
-keep class * extends androidx.room.RoomDatabase
-dontwarn javax.annotation.**
