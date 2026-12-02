# DINOVA — R8 qoidalari
-keepattributes Signature, InnerClasses, EnclosingMethod, *Annotation*, Exceptions

# kotlinx.serialization (API DTO, zaxira, kesh)
-keepclassmembers @kotlinx.serialization.Serializable class uz.dinova.app.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class uz.dinova.app.**$$serializer { *; }
-keepclassmembers class uz.dinova.app.** {
    *** Companion;
}

# Retrofit (suspend + generic)
-keep interface uz.dinova.app.data.remote.** { *; }
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation

# OkHttp ixtiyoriy platformalari
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
