# Add project specific ProGuard / R8 rules here.
# R8 full mode is enabled in gradle.properties to keep the release APK compact (4-8 MB target).

# Keep Room database implementations & entities if referenced reflectively
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Biometric / AppCompat safety
-dontwarn androidx.biometric.**

# Strip verbose debug logs in Play Store release builds
-assumenosideeffects class android.util.Log {
    public static int d(...);
}
