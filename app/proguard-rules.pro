# Used by R8, only with -PavecR8 (docs/refonte/VITESSE.md). R8KeepTest checks these lines on the JVM;
# scripts/verifie_r8.py checks the classes in the finished APK.
# Room, WorkManager, Media3, OkHttp, Coil and kotlinx.serialization bring their own rules in their libraries.

# Names stay: crash reports stay readable, and several places recognise a failure by the name of its class
# (core/player/Classify.kt, core/util/Outcome.kt, BackgroundErrors.kt). NewPipe does the same.
-dontobfuscate

# Lines of the crash reports.
-keepattributes SourceFile,LineNumberTable

# NewPipe Extractor and Rhino, the JavaScript engine it uses to read the signatures of YouTube: the rules of its README and
# of the NewPipe app. Rhino finds its own methods and its messages by name.
-keep class org.mozilla.javascript.** { *; }
-keep class org.mozilla.classfile.ClassFileWriter { *; }
-keep class org.schabi.newpipe.extractor.timeago.patterns.** { *; }
-dontwarn org.mozilla.javascript.tools.**
-dontwarn org.mozilla.javascript.JavaToJSONConverters
-dontwarn java.beans.**
-dontwarn javax.script.**
-dontwarn jdk.dynalink.**
# protobuf-lite reads the fields of its messages by name.
-keepclassmembers class * extends com.google.protobuf.GeneratedMessageLite { <fields>; }

# Recognised by the names of their superclasses too: R8 may not merge them (core/player/Classify.kt).
-keep class org.schabi.newpipe.extractor.exceptions.** { *; }
-keep class * extends org.schabi.newpipe.extractor.exceptions.ExtractionException { *; }

# The page of the official player calls these methods by name.
-keepclassmembers class * { @android.webkit.JavascriptInterface <methods>; }
