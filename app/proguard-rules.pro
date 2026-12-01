# Keep line numbers so release stack traces stay readable, but hide source file names.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Strip debug/verbose logging from release builds.
# The app logs entitlement ids, offer ids and purchase state at Log.d — all of it
# is readable via `adb logcat` on any release device unless removed here.
# Warnings and errors are deliberately kept.
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static boolean isLoggable(...);
}

# kotlinx.serialization — required by the type-safe navigation routes (Routes.kt) and
# any @Serializable model. The app owns these rules directly: nothing else on the
# classpath contributes them, so they must not be removed or navigation breaks under
# R8 full mode.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**

-keepclassmembers @kotlinx.serialization.Serializable class ** {
    static <1>$Companion Companion;
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static **$* *;
}
-keepclassmembers class **$* extends kotlinx.serialization.KSerializer {
    static <1>$<2> INSTANCE;
}
-keepclasseswithmembers class ** {
    public static ** Companion;
    @kotlinx.serialization.Serializable <fields>;
}
