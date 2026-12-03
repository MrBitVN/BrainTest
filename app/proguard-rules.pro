# Keep kotlinx.serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.mindtwist.game.data.model.**$$serializer { *; }
-keepclassmembers class com.mindtwist.game.data.model.** {
    *** Companion;
}
