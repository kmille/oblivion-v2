# Everything below is bound by class name from AndroidManifest.xml. The Android
# build tooling normally generates keep rules for manifest components, these
# explicit rules are a second safety net: if R8 ever stripped or renamed them,
# every trigger would silently stop firing in release builds only.
-keep class oblivion.v2.core.admin.DeviceAdminReceiver { *; }
-keep class oblivion.v2.core.guard.GuardAccessibilityService { *; }
-keep class oblivion.v2.core.deadman.DeadmanReceiver { *; }
-keep class oblivion.v2.core.deadman.DeadmanBootReceiver { *; }
-keep class oblivion.v2.core.scheduled.ScheduledWipeReceiver { *; }
-keep class oblivion.v2.core.scheduled.ScheduledWipeBootReceiver { *; }

-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ViewComponentManager$FragmentContextWrapper { *; }

-keepattributes *Annotation*
-keepattributes RuntimeVisibleAnnotations
-keepattributes RuntimeInvisibleAnnotations

# Second line of defence behind OLog/SecLog: strips debug/verbose logging from the
# release binary even if a raw Log call slips in. Forensic value of an empty
# logcat is the whole point.
-assumenosideeffects class android.util.Log {
    public static int d(...);
    public static int v(...);
}
