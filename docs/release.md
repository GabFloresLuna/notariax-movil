# Build release (F7-T3)

## Qué hace el build release

- **R8** minifica y ofusca el código (`isMinifyEnabled = true`) y **quita los recursos sin uso**
  (`isShrinkResources = true`), con `proguard-android-optimize.txt` + `app/proguard-rules.pro`.
- Resultado medido (04-12-2026): APK debug ≈ 24 MB → APK release ≈ 2,8 MB (ambos flavors).
- Reglas propias (`app/proguard-rules.pro`), solo para lo que se lee por reflexión:
  - **Retrofit 2.9**: interfaces con anotaciones HTTP y firmas genéricas (`Continuation`, `Response`).
  - **Gson**: campos de los DTO de Xano (`model/`) y de lo que se guarda como JSON en el teléfono
    (borrador del asistente con su `Formato`, firmantes en Room).
  - `SourceFile`/`LineNumberTable` para leer los errores con `mapping.txt`.
- Al agregar un DTO o un JSON nuevo **fuera de `model/`**, sumar su regla `-keepclassmembers`.

## Firmar el release (la llave nunca va al repositorio)

1. Crear la llave una sola vez, **fuera de la carpeta del proyecto**:
   ```bash
   keytool -genkeypair -v -keystore ~/llaves/notariax-release.jks -alias notariax \
     -keyalg RSA -keysize 4096 -validity 10000
   ```
2. Crear `keystore.properties` en la raíz del proyecto (está en `.gitignore`, igual que `*.jks`):
   ```properties
   storeFile=C:/Users/<usuario>/llaves/notariax-release.jks
   storePassword=********
   keyAlias=notariax
   keyPassword=********
   ```
3. `./gradlew assembleDemoRelease` o `./gradlew assembleXanoRelease` (o `bundleXanoRelease` para Play).
   Sin `keystore.properties` el APK sale **sin firmar** (`app-*-release-unsigned.apk`): sirve
   para revisar R8, no para instalar.
4. Guardar `app/build/outputs/mapping/<flavor>Release/mapping.txt` junto a cada versión
   publicada: sin él no se pueden leer las trazas de errores.
5. Respaldar la llave y sus claves en un lugar seguro del equipo (gestor de contraseñas). Si se
   pierde, no se pueden publicar actualizaciones de la app.

## Antes de entregar un release

- Instalar el APK firmado y recorrer el guion de demo (F8-T6) en los dos flavors: login, crear
  trámite, firmar, detalle, visor, descarga y verificación por código. Un error de reflexión
  (Gson/Retrofit) aparece como datos vacíos o un cierre al abrir la pantalla.
- En release, la firma, la validación de identidad y el visor **no permiten capturas** (F7-T1).
