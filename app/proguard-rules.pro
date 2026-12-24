# Narrow keep rules for Android entry points under R8 strict full mode.
# No broad package keeps, no -dontoptimize/-dontobfuscate/-dontshrink.

-keep public class com.dmonly.app.DmOnlyApp {
    public <init>();
}

-keep public class com.dmonly.app.MainActivity {
    public <init>();
}

-keep public class com.dmonly.app.service.IgNotificationListener {
    public <init>();
}

# Strip verbose, debug, and info logging from release builds.
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
