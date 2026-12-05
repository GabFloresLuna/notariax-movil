# Casos de prueba — NotariaX Móvil (MVP académico)

Casos que demuestran las **señales de éxito** del caso DSY1105 (sección 4.1) y los **casos de error** principales. Todos usan datos ficticios.

## Cómo se ejecutan

| Tipo | Comando | Dónde están |
|---|---|---|
| Unitarias (lógica, ViewModels, repositorios) | `./gradlew testXanoDebugUnitTest testDemoDebugUnitTest` | `app/src/test/`, `app/src/testDemo/` |
| Cobertura | `./gradlew createDemoDebugUnitTestCoverageReport` | informe en `app/build/reports/coverage/test/demo/debug/index.html` |
| UI de la app completa (necesita teléfono o emulador) | `./gradlew connectedDemoDebugAndroidTest` | `app/src/androidTestDemo/` |
| Manual | Instalar la versión **demo** (`./gradlew installDemoDebug`) y seguir los pasos | — |

**Usuarios demo** (versión demo, clave `demo1234`): `cliente.demo@notariax.test`, `empresa.demo@notariax.test`, `notario.demo@notariax.test`, `admin.demo@notariax.test`.

**Estado de los resultados (04-12-2026):** las pruebas unitarias se ejecutaron y pasan todas (cobertura de líneas: `domain/` 95,4 %, `viewmodel/` 95,4 %). Las 6 pruebas de UI pasan en una tablet RedMagic Nova (Android 16), ejecutadas dos veces seguidas el 04-12-2026. Los casos manuales y las capturas de evidencia quedan pendientes para la sesión de pruebas en el teléfono. En la columna «Resultado obtenido», «Pendiente» significa que ese caso todavía no se ejecuta.

## 1. Señales de éxito (caso, sección 4.1)

| ID | Señal 4.1 | Precondición | Pasos | Resultado esperado | Resultado obtenido | Evidencia |
|---|---|---|---|---|---|---|
| CP-01 | Flujo principal comprensible | App demo instalada, sin sesión | 1. Abrir la app. 2. Ver o saltar la bienvenida. 3. Iniciar sesión como cliente. | El inicio muestra el saludo «Hola, …», el resumen por estado y los accesos a «Mis trámites», «Nuevo» y «Verificar». | Pendiente (manual) | Captura pendiente |
| CP-02 | Cargar o seleccionar documentación ficticia | Sesión de cliente | 1. Tocar «Nuevo». 2. Elegir «Usar un formato» → «Declaración jurada simple». 3. Completar los datos ficticios. 4. Continuar hasta «Resumen y confirmación». | El resumen muestra el formato, los datos y el documento generado; «Ir a firmar» queda habilitado. | Lógica: pasa (`NuevoTramiteAsistenteTest`, `NuevoTramiteDocumentosTest`, `DocumentoFormatoTest`). UI: `FlujosDemoUiTest.e_…`, pasa (tablet, 04-12-2026). | Captura pendiente |
| CP-03 | Consultar el estado del trámite | Sesión de cliente | 1. Abrir «Mis trámites». 2. Buscar «Elena Ejemplar». 3. Abrir el trámite. | Se ve el chip «Finalizado», el historial y «Documento finalizado» con descarga. | Lógica: pasa (`MisTramitesViewModelTest`, `DetalleTramiteViewModelTest`). UI: `FlujosDemoUiTest.b_…`, pasa (tablet, 04-12-2026). | Captura pendiente |
| CP-04 | Etapa de envío (firma simple) | Trámite en PENDIENTE_FIRMA | 1. «Ir a firmar». 2. Dibujar la firma. 3. Confirmar. | El trámite pasa a ENVIADO, se genera el comprobante con código NX y se registra el evento en el historial. | Lógica: pasa (`FirmaSimpleTest`, `ComprobanteTest`, `ProcedureStateMachineTest.cliente_firmaYEnvia`). UI: `FlujosDemoUiTest.e_…`, pasa (tablet, 04-12-2026). | Captura pendiente |
| CP-05 | Etapas de revisión y observación | Sesión de notario; trámite «Pedro Prueba» EN_REVISION | 1. Abrir la bandeja. 2. Abrir «Pedro Prueba». 3. «Devolver con observaciones». 4. Escribir la observación. 5. «Enviar observaciones al cliente». | El trámite queda OBSERVADO: «Devuelto al cliente: esperando su corrección». | Lógica: pasa (`RevisionTramiteViewModelTest`, `RevisionTramiteTest`). UI: `FlujosDemoUiTest.d_…`, pasa (tablet, 04-12-2026). | Captura pendiente |
| CP-06 | Etapa de corrección | CP-05 hecho; sesión de cliente | 1. Abrir el trámite observado. 2. «Corregir y reenviar». 3. Marcar la observación como atendida. 4. «Reenviar al notario». | El trámite vuelve a ENVIADO; no se puede reenviar con observaciones sin atender. | Lógica: pasa (`CorreccionTramiteViewModelTest`). UI: `FlujosDemoUiTest.d_…`, pasa (tablet, 04-12-2026). | Captura pendiente |
| CP-07 | Etapa de finalización | Sesión de notario; trámite EN_REVISION | 1. Marcar todo el checklist. 2. «Aprobar». 3. Confirmar. | El trámite pasa a APROBADO y luego a FINALIZADO con un código NX; el cliente puede descargar el PDF sellado con QR. | Lógica: pasa (`RevisionTramiteViewModelTest`, `CodigoVerificacionTest`, `DocumentoFinalTest`). En la app: pendiente. | Captura pendiente |
| CP-08 | Trazabilidad básica | Cualquier trámite con cambios | Abrir el detalle → «Historial». | Cada cambio de estado aparece con fecha y hora (de Chile), quién lo hizo y el detalle. | Lógica: pasa (`ProcedureRepositorySeguimientoTest`, `EventosViewModelTest`). En la app: pendiente. | Captura pendiente |
| CP-09 | Menos omisiones y errores de interacción | Asistente de nuevo trámite | Intentar avanzar con campos vacíos o un RUT mal escrito. | El paso no avanza, marca los campos en rojo y dice qué falta. | Lógica: pasa (`NuevoTramiteAsistenteTest`, `ValidatorsTest`). En la app: pendiente. | Captura pendiente |
| CP-10 | Experiencia clara y legible | Teléfono con TalkBack y fuente al 200 % | Recorrer el inicio, «Mis trámites» y el detalle. | Los títulos se leen como encabezados, los botones se anuncian como botones y no hay textos cortados. | Pendiente (manual) | Captura pendiente |
| CP-11 | Simulaciones comprensibles | Sesión de cliente; trámite con firma avanzada | Firmar con el e-token (simulado). | Se ve el aviso «Simulación — MVP académico», se explica que el e-token se confirma en el computador y no se pide ningún certificado real. | Lógica: pasa (`AdvancedSignatureViewModelTest`, `FirmaAvanzadaTest`). En la app: pendiente. | Captura pendiente |
| CP-12 | Verificación pública del documento | Sin sesión | 1. «Iniciar sesión» → «Verificar un documento». 2. Escribir `NX-4K7Q2M`. 3. «Verificar». | «Documento válido», con el tipo de firma y la fecha de finalización. | Lógica: pasa (`VerificadorViewModelTest`). UI: `FlujosDemoUiTest.c_…`, pasa (tablet, 04-12-2026). | Captura pendiente |

## 2. Casos de error

| ID | Caso | Precondición | Pasos | Resultado esperado | Resultado obtenido | Evidencia |
|---|---|---|---|---|---|---|
| CE-01 | Sin conexión | Versión xano, modo avión | Abrir «Mis trámites». | Se muestra la última lista guardada y el aviso «Sin conexión con el servidor», con la opción «Reintentar». | Lógica: pasa (`RepositoriosConServidorTest.sinConexion_…`, `ProcedureRepositoryImplTest`, `MensajesDeErrorTest`). En la app: pendiente. | Captura pendiente |
| CE-02 | Sesión expirada | Versión xano con el token vencido (401) | Hacer cualquier acción que llame al servidor. | Se cierra la sesión, aparece «Tu sesión expiró, inicia sesión nuevamente» y la app vuelve al inicio de sesión. | Lógica: pasa (`AuthInterceptorTest`, `RepositoriosConServidorTest.tokenVencido_…`). En la app: pendiente. | Captura pendiente |
| CE-03 | Archivo muy grande | Asistente, paso «Documentos» | Adjuntar un PDF ficticio de más de 2 MB. | Se rechaza con «"archivo.pdf" pesa X MB; el máximo es 2 MB» y no se agrega. | Lógica: pasa (`ValidadorArchivosTest.masDe2Mb_…`). En la app: pendiente. | Captura pendiente |
| CE-04 | RUT inválido | Asistente, paso «Antecedentes» | Escribir `12.345.678-9` (dígito verificador incorrecto). | Mensaje bajo el campo con el RUT inválido; no deja continuar. | Lógica: pasa (`ValidatorsTest.validarRut_conDigitoVerificadorMalo_…`). En la app: pendiente. | Captura pendiente |
| CE-05 | Transición inválida | Trámite EN_REVISION, rol cliente | Intentar aprobar o cancelar el propio trámite (la app no muestra el botón; la regla también se prueba en la lógica). | La máquina de estados lo rechaza con un motivo comprensible (403 si es falta de permiso). | Lógica: pasa (`ProcedureStateMachineTest.cliente_noPuedeAprobarSuPropioTramite`, `transicionar_sinPermiso_esUn403`, `transicionar_imposible_explicaElMotivo`). | No aplica (sin botón en la UI) |
| CE-06 | Credenciales incorrectas | Sin sesión | Iniciar sesión con una clave equivocada. | «Correo o contraseña incorrectos», sin abrir la sesión. | Lógica: pasa (`LoginViewModelTest`, `AuthRepositoryImplTest`, `RepositoriosConServidorTest.login_rechazado_…`). UI: `FlujosDemoUiTest.a_…`, pasa (tablet, 04-12-2026). | Captura pendiente |
| CE-07 | Código de verificación inexistente | Sin sesión | Verificar `NX-ZZZZZZ`. | «Código no encontrado» y el consejo de revisar cómo está escrito. | Lógica: pasa (`VerificadorViewModelTest`). UI: `FlujosDemoUiTest.c_…`, pasa (tablet, 04-12-2026). | Captura pendiente |
| CE-08 | Reenviar sin atender las observaciones | Trámite OBSERVADO | En «Corregir trámite», tocar «Reenviar al notario» sin marcar las observaciones. | No reenvía y muestra «Falta marcar 1 observación como atendida antes de reenviar». | Lógica: pasa (`CorreccionTramiteViewModelTest`). En la app: pendiente. | Captura pendiente |

## Evidencias

Guardar las capturas en `docs/evidencias/` con el nombre del ID (por ejemplo `CP-05.png`) y actualizar las columnas «Resultado obtenido» y «Evidencia» al ejecutar cada caso.
