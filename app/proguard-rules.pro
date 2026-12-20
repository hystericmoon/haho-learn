# Haho Learn production R8 / ProGuard rules

# Preserve readable stack trace line numbers while hiding local source filenames
-keepattributes SourceFile,LineNumberTable,Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations
-renamesourcefileattribute SourceFile

# Keep classes explicitly annotated with @Keep (e.g., Firestore data models)
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Keep Firestore document models for serialization/deserialization
-keep class com.example.data.cloud.** { *; }

# Keep Moshi KSP-generated JsonAdapter classes and their constructors (looked up reflectively by Moshi)
-keep class com.squareup.moshi.JsonClass
-keepclassmembers class * extends com.squareup.moshi.JsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
    public <init>(com.squareup.moshi.Moshi, java.lang.reflect.Type[]);
}
-keep class com.example.data.**JsonAdapter { *; }
-keep class com.example.data.model.** { *; }
-keep class com.example.data.update.UpdateManifest { *; }
-keep class com.example.data.update.RemoteContentFile { *; }
-keep class com.example.data.voice.VoiceIndex { *; }
-keep class com.example.data.voice.VoicePackFile { *; }
-keep class com.example.data.ScrapbookPlacement { *; }
-keep class com.example.data.SavedPracticeItem { *; }
-keep class com.example.data.SavedPracticeSession { *; }

# Keep Room database & generated implementation
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# Strip verbose and debug logs in minified release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
