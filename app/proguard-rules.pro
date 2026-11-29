-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable

# Entry points & Widget Receiver
-keep class com.axion.precisioncalc.MainActivity { *; }
-keep class com.axion.precisioncalc.widget.AxionQuickWidgetProvider { *; }

# ViewModel / AndroidViewModel reflection constructors
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(android.app.Application);
}

# Domain engines, DataStore models & enums
-keepclassmembers class com.axion.precisioncalc.domain.** { *; }
-keepclassmembers class com.axion.precisioncalc.data.** { *; }
-keepclassmembers enum com.axion.precisioncalc.** { *; }

# Kotlin Coroutines (FastServiceLoader & atomic/volatile fields)
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
-dontwarn kotlinx.coroutines.**
-dontwarn java.lang.instrument.ClassFileTransformer
-dontwarn sun.misc.Signal
-dontwarn sun.misc.SignalHandler

# Preferences DataStore (Protobuf / Okio)
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}
-keepclassmembers class androidx.datastore.preferences.** { *; }
-dontwarn androidx.datastore.**

# Jetpack Compose & AndroidX Window / Parcelables
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}
-dontwarn androidx.compose.**
-dontwarn androidx.window.**
