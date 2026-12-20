# Hardened R8 / ProGuard rules for Quest Vault (Release builds)

# Aggressive safe obfuscation & repackaging
-repackageclasses 'o'
-allowaccessmodification
-optimizationpasses 5
-overloadaggressively
-renamesourcefileattribute SourceFile
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Strip debug/verbose/info/warning logs in release builds so internals cannot be leaked via logcat
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
}

# Keep Firestore data models (reflection-based deserialization via toObject)
-keep class com.example.data.firebase.** { *; }
-keepclassmembers class com.example.data.firebase.** {
    public <init>();
    public <fields>;
    public <methods>;
}

# Keep Room entities & DAOs
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Keep Moshi generated adapters & Retrofit interfaces
-keepclassmembers class * {
    @com.squareup.moshi.FromJson <methods>;
    @com.squareup.moshi.ToJson <methods>;
}
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation

# Keep Google Play Services / Firebase / Credential Manager internals safe
-dontwarn com.google.android.gms.**
-dontwarn com.google.firebase.**
-dontwarn androidx.credentials.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn org.bouncycastle.**
-dontwarn com.applovin.**
-dontwarn com.startapp.**
