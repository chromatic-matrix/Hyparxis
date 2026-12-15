# Magus suite release rules: shrink unused library code, keep all of our own code and names
# (readable crash traces; reflection-free code, but org.json/Compose/Robolectric-safe).
-dontobfuscate
# Audit F-01 (7 Dec 2026): R8's optimiser twice produced a class Android refused to load (Tarot, 0.21-0.22).
# Everything of ours is kept and unobfuscated already, so optimisation buys little; shrinking of unused library code stays on.
-dontoptimize
-keep class net.magnum.** { *; }
-keep class net.magus.** { *; }
-keep class io.github.cosinekitty.astronomy.** { *; }
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod
-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**

# ML Kit GenAI (Gemini Nano) references optional classes
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.libraries.**
-keep class com.google.mlkit.genai.** { *; }

# LiteRT / TensorFlow Lite (on-device figure upscaling): JNI looks up these classes by name
-keep class org.tensorflow.lite.** { *; }
-dontwarn org.tensorflow.lite.**

# Filament (3D): JNI looks up these classes and methods by name
# AR (ARCore, SceneView, Filament): native code reaches these classes by name
-keep class com.google.ar.** { *; }
-keep class io.github.sceneview.** { *; }
-keep class com.google.android.filament.** { *; }
-dontwarn com.google.ar.**
