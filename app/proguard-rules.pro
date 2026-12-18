# JNA, from its FAQ: it finds these classes and their members by reflection
# and from native code.
-dontwarn java.awt.**
-keep class com.sun.jna.** { *; }
-keepclassmembers class * extends com.sun.jna.Structure { *; }
-keepclassmembers class * extends com.sun.jna.Callback { *; }
-keepclassmembers class * extends com.sun.jna.Library { *; }

# The core's generated bindings: JNA reads their structures and callbacks by
# reflection.
-keep class uniffi.** { *; }
