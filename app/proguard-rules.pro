# R8 is off until lot B14. What the code already counts on:

# core/player/Classify.kt recognises the failures of NewPipe by the names of their classes.
-keepnames class org.schabi.newpipe.extractor.exceptions.** { *; }
-keepnames class * extends org.schabi.newpipe.extractor.exceptions.ExtractionException
-keepnames class java.net.** extends java.io.IOException

# The page of the official player calls these methods by name.
-keepclassmembers class * { @android.webkit.JavascriptInterface <methods>; }
