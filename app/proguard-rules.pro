# F7-T3: reglas de R8 para el build release (se suman a proguard-android-optimize.txt
# y a las reglas que traen las librerías). Mantener solo lo que se lee por reflexión.

# --- Retrofit 2.9 (no trae reglas completas para el modo full de R8) ---
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations, AnnotationDefault
# Las interfaces con anotaciones HTTP (ApiService) se usan por proxy dinámico
-if interface * { @retrofit2.http.* <methods>; }
-keep,allowobfuscation interface <1>
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
# Tipos genéricos que Retrofit lee de las firmas de las funciones suspend
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn javax.annotation.**
-dontwarn kotlin.Unit
-dontwarn retrofit2.KotlinExtensions
-dontwarn retrofit2.KotlinExtensions$*

# --- Gson (2.8, sin reglas propias): lee y escribe los campos por nombre ---
-keep,allowobfuscation,allowshrinking class com.google.gson.reflect.TypeToken
-keep,allowobfuscation,allowshrinking class * extends com.google.gson.reflect.TypeToken
# DTOs de Xano (model/), y lo que se guarda como JSON en el teléfono:
# el borrador del asistente (con su Formato) y los firmantes en Room.
-keepclassmembers class cl.duoc.myapplication.model.** {
    <fields>;
    <init>(...);
}
-keepclassmembers class cl.duoc.myapplication.domain.BorradorAsistente { <fields>; <init>(...); }
-keepclassmembers class cl.duoc.myapplication.domain.Formato { <fields>; <init>(...); }
# F9-T1: firma guardada en el perfil (JSON con Gson)
-keepclassmembers class cl.duoc.myapplication.domain.FirmaDibujada { <fields>; <init>(...); }
-keepclassmembers class cl.duoc.myapplication.domain.PuntoFirma { <fields>; <init>(...); }
-keepclassmembers class cl.duoc.myapplication.domain.CampoFormato { <fields>; <init>(...); }
-keepclassmembers enum cl.duoc.myapplication.domain.** { <fields>; }
# Los nombres de estas clases no importan (Gson usa los de los campos), pero sí que no se fusionen
-keep,allowobfuscation class cl.duoc.myapplication.model.**
-keep,allowobfuscation class cl.duoc.myapplication.domain.BorradorAsistente
-keep,allowobfuscation class cl.duoc.myapplication.domain.Formato
-keep,allowobfuscation class cl.duoc.myapplication.domain.FirmaDibujada
-keep,allowobfuscation class cl.duoc.myapplication.domain.PuntoFirma
-keep,allowobfuscation class cl.duoc.myapplication.domain.CampoFormato

# Trazas legibles en los reportes de errores (mapping.txt se guarda con cada release)
-keepattributes SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile
