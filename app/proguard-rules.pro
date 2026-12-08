# Preserve line numbers and source file info for Play Console crash & ANR deobfuscation
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile

# Keep BuildConfig fields
-keep class com.example.BuildConfig { *; }

# Preserve @Keep and Firestore serialization models (constructors, fields, getters/setters)
-keep @androidx.annotation.Keep class * { *; }
-keep @com.google.firebase.firestore.IgnoreExtraProperties class * { *; }
-keep class com.example.model.** {
    <init>(...);
    <fields>;
    <methods>;
}

# Preserve enum values() / valueOf() and Parcelable creators
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}

# Preserve ViewModel constructors invoked by ViewModelProvider.Factory / reflection
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}

# Preserve Jetpack Credential Manager & Google Identity Services runtime classes
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
