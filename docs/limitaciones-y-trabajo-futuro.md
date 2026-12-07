# Limitaciones y trabajo futuro

NotariaX Móvil es un **MVP académico** (DSY1105). Este documento dice con honestidad qué se simula hoy, qué límites tiene y qué haría falta para llevarlo a producción.

## 1. Qué se simula hoy

| Funcionalidad | Cómo funciona en el MVP | Qué haría falta en producción |
|---|---|---|
| **Firma electrónica avanzada (FEA)** | `MockProveedorFirma` responde como lo haría un proveedor, sin certificados reales. | Integrar por API a un proveedor acreditado (Ley 19.799), con el proveedor como responsable de la firma y la custodia de las llaves. La interfaz `ProveedorFirmaAvanzada` ya separa esa integración del resto de la app. |
| **e-token** | Se genera un código de vinculación y la confirmación «desde el computador» se simula. | Una aplicación o web de escritorio que use el e-token y confirme la vinculación al servidor; la app consultaría ese estado. |
| **Certificado digital** | PIN de prueba, sin certificado. | El certificado lo administra el proveedor de FEA; la app nunca debe guardar el PIN ni el certificado. |
| **Validación de identidad (notariada)** | Botones «Simular verificación exitosa/fallida». No se captura rostro ni huella. | Un proveedor de validación de identidad (biometría con prueba de vida o videollamada con el notario), con consentimiento explícito y sin guardar datos biométricos en el teléfono. |
| **Desbloqueo con huella** | Simulado. | `BiometricPrompt` de Android: el sistema hace la verificación y la app solo recibe «sí/no». |
| **Pagos** | Boleta simulada (`Checkout`/`NxBoleta`). | Pasarela de pago (por ejemplo Webpay o Mercado Pago) y boleta electrónica del SII emitida por el backend. |
| **Avisos de cambios de estado** | WorkManager revisa periódicamente y muestra notificaciones locales. | Notificaciones push con Firebase Cloud Messaging (FCM) enviadas por el backend al cambiar el estado: llegan al instante y gastan menos batería y red. |
| **Datos** | Solo ficticios (`@notariax.test`, RUT con dígito verificador válido pero inventados). | Datos reales solo con las medidas de la Ley 19.628 (y la nueva Ley 21.719 de protección de datos): consentimiento, cifrado y retención definida. |

## 2. Limitaciones técnicas actuales

- **Firma ubicada en el documento (F9-T2):** Android no edita PDF, así que la copia «(firmado)» de un PDF del cliente se arma redibujando cada página como imagen (el texto deja de poder seleccionarse). Si la copia pasa de 2 MB se baja la resolución, y si aun así no cabe, se envía el original con la firma como imagen aparte. La firma se ubica solo en la última página del primer PDF; las fotos (JPG/PNG) usan la hoja de firma. Al corregir un trámite observado, el documento del formato se rearma con la firma sobre la línea, no donde la había dejado el usuario. En producción: estampar la firma en el servidor con una librería de PDF (por ejemplo PDFBox), sin redibujar las páginas.
- **Backend en Xano gratuito:** límite de peticiones por minuto y **no guarda archivos**. Por eso los documentos se limitan a 3 por trámite y 2 MB cada uno, y se guardan como texto en la base. En producción: almacenamiento de objetos (por ejemplo S3 o Cloud Storage) con URL firmadas.
- **Reglas de estado en el servidor:** la app valida todas las transiciones con `ProcedureStateMachine`, pero el servidor debe aplicar las mismas reglas por rol; hoy no es seguro asumirlo para todos los endpoints.
- **Versión demo en memoria:** los cambios se pierden al cerrar la app (es intencional, para que cada demostración parta igual).
- **Un notario y sin asignación:** cualquier notario ve toda la bandeja; no hay reparto de trámites ni plazos (SLA) por notaría.
- **Documento final:** el PDF sellado con código NX y QR lo genera el teléfono. En producción debería generarlo y firmarlo el servidor, para que nadie pueda fabricar uno.
- **Verificación:** el verificador consulta el estado del trámite por su código. Para documentos reales haría falta además comprobar que el archivo no fue alterado (hash del PDF firmado).
- **Pruebas de UI:** 6 flujos de la versión demo (incluido crear y firmar) pasan en una tablet con Android 16; falta ejecutarlas en teléfonos de distintos tamaños y en la versión xano.
- **Accesibilidad:** encabezados, roles y tamaños táctiles están cubiertos, pero falta una prueba completa con TalkBack y fuente al 200 % en un teléfono.

## 3. Hoja de ruta sugerida

1. **Backend propio o Xano de pago:** almacenamiento de archivos, reglas de estado por rol en el servidor, auditoría de eventos.
2. **Integración FEA por API** con un proveedor acreditado y validación de identidad real (con consentimiento).
3. **Notificaciones push (FCM)** en lugar de la revisión periódica.
4. **Pagos reales** y boleta electrónica.
5. **Asignación de trámites a notarios**, plazos y métricas para la notaría.
6. **Documento final firmado por el servidor** con hash verificable desde el verificador público.
7. **Publicación en Google Play:** cuenta de desarrollador, política de privacidad, formulario de seguridad de datos, firma de la app con Play App Signing, pruebas cerradas y luego producción (ver [`release.md`](release.md)).
8. **Más pruebas:** UI en varios tamaños de pantalla, pruebas de capturas (screenshot testing) y pruebas de rendimiento en CI.

## 4. Fuera de alcance del caso

Según las condiciones del caso DSY1105, este MVP **no** debe usarse para hacer, validar ni autorizar trámites notariales reales, no usa datos personales reales ni accede a sistemas productivos de NotariaX, y no se publica en tiendas como parte de la entrega académica.
