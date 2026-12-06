# Plan de mejora — NotariaX Móvil ("Digi Notas")

> **Para el agente que lea esto:** este documento es tu hoja de ruta. Trabaja **fase por fase y tarea por tarea**, en orden. Cada tarea tiene un ID (`F1-T3`), los archivos que toca, qué hacer y un **criterio de aceptación** que debes verificar antes de marcarla como hecha. Al terminar cada tarea, actualiza la casilla `[ ]` → `[x]` en este mismo archivo y haz un commit pequeño.

---

## 0. Reglas de trabajo para el agente

> ⚠️ **Push:** **El agente hace el push, solo a `rangel` y con la cuenta de GitHub del dueño** (`danielrangelksh`, guardada en Git Credential Manager; si desde la terminal del agente no autentica, se corre `git push origin rangel` en la terminal de Android Studio). Prohibido `--force`, push a `main` u otra rama, y crear o fusionar PRs (`gh pr ...` / `gh repo ...`). Decisión del dueño, 03-12-2026.
>
> Hasta el 03-12-2026 solo el usuario hacía push; desde esa fecha el dueño se lo encargó al agente con estas condiciones (ver regla 2.1).

1. **Rama:** trabajar en `rangel`. El agente hace los commits y el push a `origin/rangel` con la cuenta del dueño.
2. **Commits pequeños**, en español, con prefijo convencional: `feat:`, `fix:`, `refactor:`, `test:`, `docs:`, `style:`. Un commit por tarea como mínimo.
   1. **Push.** Al terminar cada tarea, si se cumplen las condiciones, el agente hace `git push origin rangel` (sin `--force`) y le informa al usuario con este resumen:
      - **Cuándo avisar:** al terminar cada fase completa; al terminar una tarea que el equipo necesite ver o probar (por ejemplo, un cambio en Xano o en el modelo de datos que afecte a otros integrantes); o antes de un cambio grande o riesgoso (refactor de paquete, migración de base de datos), para que exista un punto seguro al que volver.
      - **Solo hacer push si:** `./gradlew testXanoDebugUnitTest testDemoDebugUnitTest` (antes de F0-T5: `testDebugUnitTest`) y `./gradlew assembleDebug` pasan, y `git status` está limpio (sin cambios sin commitear).
      - **Formato del aviso:**
        ```
        ✅ PUSH HECHO
        Rama local:        rangel
        Commit subido:     <hash corto> — <mensaje del commit>
        Commits incluidos: <lista de hash + mensaje desde el último push (git log origin/rangel..HEAD --oneline)>
        Tareas cubiertas:  F2-T1, F2-T2 ...
        Verificación:      testDebugUnitTest ✔  assembleDebug ✔
        Comando:           git push origin rangel (cuenta danielrangelksh)
        Notas:             <cambios en Xano, migraciones, cosas que el equipo debe saber>
        ```
      - Nunca subir trabajo a medias: si hay commits que todavía no deben subirse, se sube solo hasta el hash seguro (`git push origin <hash>:rangel`) y se avisa.
      - Si el push falla por autenticación o porque el remoto avanzó, **no** forzar: avisar al usuario (puede correrlo en la terminal de Android Studio) o hacer `git pull --rebase origin rangel` solo si no hay conflictos.
3. **Después de cada tarea** ejecutar:
   ```bash
   ./gradlew testXanoDebugUnitTest testDemoDebugUnitTest
   ./gradlew assembleDebug
   ```
   Si algo falla, se arregla antes de seguir. No dejar la app sin compilar entre tareas.
4. **Datos 100 % ficticios** (exigencia del caso, sección 3.2 y 5.1): ningún RUT, nombre, teléfono, dirección, firma, certificado o dato biométrico real. Los datos semilla deben verse claramente inventados (ej. "Empresa Demo SpA", RUT generado con dígito verificador válido pero ficticio).
5. **Nada real que no se pueda simular:** e-token, firma avanzada, certificados, biometría, pagos y videollamada **se simulan**. Siempre con un aviso visible "Simulación — MVP académico".
6. **No romper el backend Xano existente**: los endpoints actuales (`auth/*`, `procedure`, `documento`) siguen funcionando. Lo nuevo se agrega, no se reemplaza, hasta que la app migre.
7. **Comentarios y textos de UI en español** (estilo actual del proyecto). Nombres de clases/funciones pueden seguir el estilo mixto actual, pero lo nuevo debe ser consistente dentro de cada archivo.
8. **No instalar librerías sin justificar** en el commit qué aportan. Usar el *version catalog* (`gradle/libs.versions.toml`) para toda dependencia nueva.
9. Si una tarea exige una decisión de negocio no definida aquí (marcada con ❓), **parar y preguntar al equipo** en vez de inventar.

---

## 1. Resumen ejecutivo

La app actual cubre lo pedido en las evaluaciones (login con Xano, registro, ingreso de trámite con documentos y cámara, firma simple dibujada, firma avanzada simulada, listado de estado e historial). **Pero el caso de NotariaX pide un ciclo completo que hoy no existe:**

| Lo que pide el caso | Estado actual |
|---|---|
| Rol **notario** que revisa, acepta o **devuelve con observaciones** | ❌ No existe. Solo hay rol cliente. |
| **Corrección** y reenvío tras observaciones | ❌ No existe. |
| **Trazabilidad / historial de cambios de estado** | ❌ Solo se ve el estado actual. |
| **Formatos predefinidos** (+60 plantillas) además de adjuntar | ❌ Solo se pueden adjuntar archivos. |
| Tres tipos de firma: **simple, avanzada, notariada** | ⚠️ Faltan la notariada y el reconocimiento facial simulado. |
| Detalle de un trámite (documentos, observaciones, línea de tiempo) | ❌ Solo tarjetas resumen. |
| Biometría / notificaciones simuladas | ❌ No existen. |
| Casos de prueba y documentación para continuar el MVP | ⚠️ 6 pruebas unitarias; sin casos de prueba documentados. |

**Y para poder venderla**, además falta: identidad visual de NotariaX (hoy usa el morado por defecto de Android Studio), un dashboard útil en vez de tres botones, un **verificador de documentos por código/QR** (pilar de la web de NotariaX), modo demo confiable que no dependa del límite de peticiones de Xano, y endurecer seguridad y arquitectura.

El plan tiene **8 fases**. Las fases 1 a 5 cubren el caso completo; 6 a 8 lo dejan "vendible".

---

## 2. Diagnóstico del repositorio (estado al 02-12-2026)

### 2.1 Stack
- Kotlin 2.2.10, Jetpack Compose (BOM 2026.02.01), Material 3, AGP 9.2.1, compileSdk/targetSdk 37, minSdk 26.
- MVVM con `mutableStateOf` en ViewModels; Navigation Compose 2.9.8 con rutas `String`.
- Room 2.8.4 (solo tabla `usuarios` para sesión + token), Retrofit 2.9.0 + Gson contra Xano (`https://x8ki-letl-twmt.n7.xano.io/api:m4gqBliW/`).
- Pruebas: JUnit4 + MockK (`ValidatorsTest`, `AuthRepositoryImplTest`, `ProcedureRepositoryImplTest`, `LoginViewModelTest`, `RegisterViewModelTest`).

### 2.2 Pantallas existentes
`SplashScreen` → `MainMenuScreen` (3 botones) → `LoginScreen` / `RegisterScreen` / `ForgotPasswordScreen` / `NewProcedureScreen` → `SimpleSignatureScreen` o `AdvancedSignatureScreen` → `StatusScreen` (PENDIENTE + EN_REVISION) / `OldStatusScreen` (APROBADO + RECHAZADO).

### 2.3 Problemas detectados (a corregir en el plan)

| # | Problema | Dónde | Impacto | Tarea |
|---|---|---|---|---|
| P1 | Tema morado por defecto y `dynamicColor = true` (en Android 12+ toma los colores del fondo de pantalla del usuario). Nada de la marca NotariaX. | `ui/theme/*` | Visual, venta | F1-T1 |
| P2 | Paquete `cl.duoc.myapplication`, `app_name = "notariaxmovil"`, título "Digi Notas" mezclado con logo NotariaX. | `build.gradle.kts`, `strings.xml`, pantallas | Profesionalismo | F1-T4 |
| P3 | Repositorios instanciados como parámetro por defecto con `AppDatabase.instancia!!` → crash si se crea antes de `MainActivity`, difícil de testear. | `AuthRepositoryImpl`, `ProcedureRepositoryImpl`, ViewModels | Robustez | F0-T2 |
| P4 | Token enviado a mano en cada llamada (`@Header("Authorization")`); sin interceptor, sin timeouts, sin logging. | `ApiService`, `RetrofitInstance` | Robustez | F0-T3 |
| P5 | N+1 peticiones: `getProcedures()` pide los documentos de cada trámite por separado → con el límite de peticiones de Xano gratis (ver comentario en `AuthRepositoryImpl`) la lista falla con varios trámites. | `ProcedureRepositoryImpl` | Robustez, demo | F0-T4 |
| P6 | Los documentos solo guardan `uri` local (`content://...`): el notario en otro dispositivo **no puede ver el archivo**. | `documento` en Xano | Bloquea flujo notario | F2-T3 |
| P7 | Estados insuficientes (`PENDIENTE, EN_REVISION, APROBADO, RECHAZADO`): no hay OBSERVADO, BORRADOR, etc. | `model/Procedure.kt` | Bloquea caso | F2-T1 |
| P8 | Token guardado en Room en claro y `android:allowBackup="true"` → el token viaja en respaldos. | `AndroidManifest.xml`, `UsuarioEntity` | Seguridad | F7-T1 |
| P9 | `release { optimization { enable = false } }` (sin minificación/R8). | `app/build.gradle.kts` | Tamaño, seguridad | F7-T3 |
| P10 | Versiones desalineadas de lifecycle (`lifecycle-runtime-ktx 2.11.0` vs `lifecycle-viewmodel-compose 2.8.7`), dependencias fuera del catálogo. | `build.gradle.kts` | Mantenibilidad | F0-T1 |
| P11 | README lista usuarios de prueba (`usuario@gmail.com / 1234`) de la época de datos locales; ahora el login es contra Xano. Resuelto (04-12-2026): el equipo decidió borrarlos del README; se documentan los 4 usuarios demo, que existen en la demo y en Xano. | `README.md` | Demo | F8-T2 |
| P12 | Fechas como `String` formateada (`dd/MM/yyyy`) en el modelo de dominio; sin hora. El caso pide "fecha y hora simuladas". | `Procedure.kt` | Trazabilidad | F2-T1 |
| P13 | Sin manejo de "proceso interrumpido": si el usuario sale a mitad del formulario se pierde todo. El caso menciona **cambio de dispositivo** durante el proceso. | `NewProcedureViewModel` | UX, caso | F3-T5 |

---

## 3. Referencia de marca (tomada de notariax.cl)

No copiar la web; **adaptar** su identidad a una app móvil.

| Token | Valor | Uso en la app |
|---|---|---|
| Fondo primario | `#0A0A0A` | Fondo modo oscuro / splash / headers premium |
| Fondo secundario | `#111111` | Superficies, tarjetas en modo oscuro |
| Dorado | `#D8B274` | `primary`: botones principales, acentos, íconos activos |
| Dorado claro | `#E8D5A3` | `primaryContainer`, hover/pressed, bordes suaves |
| Crema | `#F4F0E8` | Texto sobre oscuro; fondo en modo claro |
| Texto secundario | `#A6A6A6` | Subtítulos, metadatos |
| Borde | `rgba(216,178,116,0.15)` | Bordes de tarjetas |
| Azul acento | `#2563EB` | Solo para enlaces/información (uso mínimo) |
| Tipografía títulos | **Playfair Display** (serif) | Títulos de pantalla, cifras destacadas |
| Tipografía cuerpo | **Montserrat** o **Roboto** | Texto, botones, formularios |

**Mensajes y contenidos de la web reutilizables (parafrasear, no copiar literal):**
- Tres niveles de firma con precio de referencia: Simple (desde $2.990), Avanzada (desde $3.990), Notariada (desde $6.990, revisión por ministro de fe + reconocimiento facial).
- "Cómo funciona" en 3 pasos: adjuntar documento o usar plantilla → firmar → obtener documento con trazabilidad y verificación por código/QR.
- **Verificador** de documentos con código `NX-XXXXXX`.
- Perfiles: Persona, Empresa (invita a trabajadores a firmar finiquitos/contratos), Notario (agenda, verificador).
- Ventajas: seguridad, ahorro de tiempo, menores costos, coordinación remota, sustentabilidad, trazabilidad.
- Contacto: `contacto@notariax.cl`, WhatsApp de la web (usar solo como enlace en "Ayuda", no como dato de prueba).

---

## 4. Modelo de dominio objetivo

### 4.1 Estados del trámite y transiciones

```
BORRADOR ──(completar datos + documentos)──► PENDIENTE_FIRMA
PENDIENTE_FIRMA ──(firmar: simple/avanzada/notariada simulada)──► ENVIADO
ENVIADO ──(notario toma el trámite)──► EN_REVISION
EN_REVISION ──(notario aprueba)──► APROBADO ──(sistema genera código NX)──► FINALIZADO
EN_REVISION ──(notario devuelve con observaciones)──► OBSERVADO
OBSERVADO ──(cliente corrige y reenvía)──► ENVIADO
EN_REVISION ──(notario rechaza con motivo)──► RECHAZADO
BORRADOR | PENDIENTE_FIRMA | ENVIADO ──(cliente cancela)──► CANCELADO
```

| Estado | Quién lo provoca | Visible en | Color chip (sobre tema NotariaX) |
|---|---|---|---|
| BORRADOR | Cliente | "Mis trámites" › Borradores | Gris |
| PENDIENTE_FIRMA | Cliente | En curso | Ámbar |
| ENVIADO | Cliente | En curso | Azul |
| EN_REVISION | Notario | En curso | Azul intenso |
| OBSERVADO | Notario | En curso (**destacado, requiere acción**) | Naranja |
| APROBADO / FINALIZADO | Notario / sistema | Historial | Verde / Dorado |
| RECHAZADO | Notario | Historial | Rojo |
| CANCELADO | Cliente | Historial | Gris oscuro |

Reglas: la máquina de estados vive en **una sola clase pura** (`domain/ProcedureStateMachine.kt`) con función `puedeTransicionar(desde, hacia, rol): Boolean` y se prueba con tests unitarios. El backend debe validar lo mismo (no confiar solo en la app).

Mapeo de datos existentes en Xano: `PENDIENTE` → `ENVIADO`; los demás se mantienen.

### 4.2 Entidades

```
User        { id, name, apellidos, rut(ficticio), email, role: CLIENTE|NOTARIO|ADMIN, tipo: PERSONA|EMPRESA }
Formato     { id, codigo, nombre, categoria, descripcion, campos: [CampoFormato], tiposFirmaPermitidos, precioReferencia }
CampoFormato{ clave, etiqueta, tipo: TEXTO|RUT|FECHA|MONTO|SELECCION, obligatorio, opciones? }
Procedure   { id, codigoVerificacion("NX-XXXXXX"), userId, notarioId?, formatoId?, categoria, tipoPersona,
              tipoFirma: SIMPLE|AVANZADA|NOTARIADA, mecanismoFirma, estado, datosFormato(JSON),
              rut, nombreCompleto, direccion, representante, createdAt, updatedAt }
Documento   { id, procedureId, nombre, mimeType, tamanoBytes, url (archivo en servidor), version, createdAt }
Observacion { id, procedureId, autorId, documentoId?, texto, resuelta: Boolean, createdAt }
EventoTramite { id, procedureId, actorId, actorRol, estadoAnterior, estadoNuevo, comentario?, createdAt }
Firmante    { id, procedureId, nombre, email, estadoFirma }   // Fase 6 (multi-firmante empresa)
```

### 4.3 Catálogo ficticio de formatos (semilla)
Mínimo 12 formatos para la demo (el caso habla de +60 en producción), agrupados en categorías:
- **Personales:** Declaración jurada simple, Poder simple, Autorización de viaje de menor (con datos ficticios), Declaración de residencia.
- **Arriendo / propiedad:** Contrato de arriendo, Término de contrato de arriendo, Promesa de compraventa.
- **Laborales:** Contrato de trabajo, Anexo de contrato, Finiquito.
- **Empresa:** Acta de sesión de directorio, Poder especial empresa.
Cada uno con 3–6 campos (`CampoFormato`) y su tipo de firma permitido.

---

## 5. Plan por fases

> Estimación orientativa para un equipo de 3 con apoyo de agente. Las fases 0–5 son **obligatorias** para cubrir el caso.

### FASE 0 — Cimientos técnicos (robustez antes de crecer)

- [x] **F0-T0 · Archivo de contexto para agentes.** Crear `CLAUDE.md` (y/o `AGENTS.md`) en la raíz con: descripción del proyecto, comandos (`./gradlew testDebugUnitTest`, `assembleDebug`), estructura de carpetas, convenciones (español, MVVM, UiState inmutable, datos ficticios) y enlace a este plan.
  *Aceptación:* el archivo existe y resume las reglas de la sección 0.

- [x] **F0-T1 · Ordenar dependencias.** Mover todas las dependencias sueltas al catálogo `libs.versions.toml`; alinear `lifecycle-viewmodel-compose` con `lifecycleRuntimeKtx`; agregar `kotlinx-coroutines-test`, `turbine` (tests de Flow), OkHttp + `logging-interceptor`.
  *Aceptación:* `build.gradle.kts` no tiene strings de versión; compila y pasan los tests.

- [x] **F0-T2 · Inyección de dependencias.** Introducir **Hilt** (recomendado; si el curso no lo permite ❓, usar un `AppContainer` manual en una clase `NotariaXApp : Application`). Eliminar los `= AppDatabase.instancia!!` y `= ProcedureRepositoryImpl()` como valores por defecto. Los ViewModels reciben repositorios por constructor.
  *Archivos:* `MainActivity.kt`, nueva `NotariaXApp.kt`, `di/*`, todos los ViewModels y repositorios, `AndroidManifest.xml` (`android:name`).
  *Aceptación:* ningún `!!` sobre la base de datos; tests de ViewModel siguen pasando con fakes.

- [x] **F0-T3 · Capa de red sólida.** `AuthInterceptor` que agrega `Authorization: Bearer` leyendo el token de un `SessionManager`; `Authenticator`/manejo central de 401 que cierra sesión y emite un evento global "sesión expirada"; timeouts (15 s); logging solo en debug; `BASE_URL` en `BuildConfig` (por *flavor*, ver F0-T5). Quitar los `@Header` de cada método de `ApiService`.
  *Aceptación:* un test con `MockWebServer` comprueba que el header se agrega y que un 401 limpia la sesión.

- [x] **F0-T4 · Eliminar N+1 y cachear.** Opción A (preferida): nuevo endpoint Xano `GET procedure?include=documentos` (o un *addon* de Xano que devuelva los documentos anidados). Opción B: cargar documentos solo al abrir el detalle. Agregar caché local Room de trámites (`ProcedureEntity`, `DocumentoEntity`) con estrategia *offline-first*: mostrar caché inmediatamente y refrescar.
  *Aceptación:* abrir "Mis trámites" con 10 trámites hace **1** petición; sin internet se ve la última lista con aviso "Sin conexión".

- [x] **F0-T5 · Flavors `demo` y `xano`.** `productFlavors { demo; xano }`. En `demo` los repositorios son implementaciones **en memoria/Room con datos semilla** (cliente, notario, admin y ~15 trámites en todos los estados). En `xano` se usa la API real.
  *Por qué:* la presentación al cliente **nunca** debe fallar por el límite de peticiones o por internet.
  *Aceptación:* `./gradlew assembleDemoDebug` instala una app que funciona en modo avión con todos los flujos.

- [x] **F0-T6 · Estado con `StateFlow`.** Migrar ViewModels de `mutableStateOf` a `MutableStateFlow` + `collectAsStateWithLifecycle()`; eventos de una sola vez (navegar, snackbar) por `Channel`/`SharedFlow` en vez de banderas `isSuccess`/`listoParaFirmar`.
  *Aceptación:* rotar la pantalla no duplica navegaciones ni pierde el formulario.

- [x] **F0-T7 · Navegación tipada.** Migrar rutas `String` a rutas `@Serializable` (Navigation Compose type-safe) para pasar `procedureId` al detalle. Agregar *nested graphs*: `authGraph`, `clienteGraph`, `notarioGraph`, `nuevoTramiteGraph` (con ViewModel compartido del graph, reemplazando el `getBackStackEntry(Routes.NEW_PROCEDURE)` actual).
  *Aceptación:* navegación funciona igual o mejor; back stack correcto tras crear un trámite.

### FASE 1 — Identidad visual NotariaX (vistoso)

> Usar la skill **frontend-design** para la dirección estética y el plugin **Design** (`design-system`, `accessibility-review`, `ux-copy`) para revisar. Ver sección 7.

- [x] **F1-T1 · Tema de marca.** Reescribir `Color.kt`, `Theme.kt`, `Type.kt` con la paleta de la sección 3. `dynamicColor = false`. Esquema **oscuro "noir & gold"** como experiencia principal y esquema claro (crema + dorado + negro) igualmente pulido. Fuentes Playfair Display + Montserrat como *downloadable fonts* de Google Fonts o empaquetadas en `res/font`. Definir `Shapes` (radios 12–20 dp) y una escala de espaciado (`Dimens.kt`).
  *Aceptación:* ningún color hardcodeado en pantallas (buscar `Color(0x` fuera de `theme/` → 0 resultados); contraste AA verificado.

- [x] **F1-T2 · Sistema de componentes.** Rediseñar/crear en `ui/components`: `NxPrimaryButton` (dorado), `NxSecondaryButton` (contorno dorado), `NxTextField` (con ícono, ayuda, error, contador), `NxCard`, `StatusChip` (todos los estados de 4.1), `NxTopBar`, `EmptyState` (ilustración + texto + acción), `ErrorState` (con reintentar), `LoadingSkeleton` (shimmer), `StepIndicator` (stepper de N pasos), `Timeline` (línea de tiempo vertical), `SimulationBanner` ("Simulación — MVP académico"), `ConfirmDialog`, `BottomSheet` de acciones.
  *Aceptación:* cada componente tiene `@Preview` claro/oscuro; `ProcedureCard` usa `StatusChip` nuevo.

- [x] **F1-T3 · Splash y onboarding.** Splash con `androidx.core:core-splashscreen` (API oficial, sin pantalla Compose con delay fijo) y logo dorado sobre `#0A0A0A`. Onboarding de 3 páginas (solo primera vez, guardado en DataStore) basado en "Cómo funciona": *Adjunta o elige un formato* → *Firma con el nivel que necesitas* → *Sigue tu trámite y verifica con código*.
  *Aceptación:* onboarding se ve una sola vez; botón "Saltar".

- [x] **F1-T4 · Nombre e ícono.** _Decidido: nombre "NotariaX"; el paquete se mantiene en `cl.duoc.myapplication` por ahora._ ❓ Decidir nombre comercial visible: "NotariaX" (recomendado para vender a NotariaX) o "Digi Notas". Unificar `app_name`, splash y top bar. Cambiar `namespace`/`applicationId` a `cl.notariax.movil` (refactor de paquete completo) ❓ confirmar con el docente. Ícono adaptativo + **ícono monocromático** (Android 13+).
  *Aceptación:* no queda `myapplication` en el código; ícono se ve bien en launcher claro/oscuro/temático.

- [x] **F1-T5 · Microinteracciones.** _Hecho: pull-to-refresh, check animado, vibración, progreso de verificación. La transición compartida se hace en F2-T5._ Transiciones compartidas de tarjeta → detalle (`SharedTransitionLayout`), animación de check al firmar/enviar, `pull-to-refresh`, *haptic feedback* en acciones clave, animación de progreso en la verificación simulada.
  *Aceptación:* sin animaciones que bloqueen la interacción; respetan "Quitar animaciones" de accesibilidad.

### FASE 2 — Ciclo de vida del trámite (núcleo del caso)

- [x] **F2-T1 · Modelo y máquina de estados.** _Hecho: 9 estados con `esFinal` y mapeo de los antiguos (PENDIENTE → ENVIADO), `ProcedureStateMachine` (11 transiciones por rol, 32 pruebas), `TipoFirma`/`Rol` como enum, fechas `Long` formateadas en `ui/format/Fechas.kt`. La firma NOTARIADA usa por ahora el flujo de firma simple (se completa en F4)._ Implementar `ProcedureStatus` completo (4.1), `ProcedureStateMachine`, `TipoFirma` como `enum` (SIMPLE, AVANZADA, NOTARIADA), fechas como `Instant`/`Long` con formateo en la UI (`dd-MM-yyyy HH:mm`, zona `America/Santiago`). Mapeo de estados legados.
  *Aceptación:* `ProcedureStateMachineTest` cubre todas las transiciones válidas e inválidas por rol (≥ 15 casos).

- [x] **F2-T2 · Backend Xano: nuevas tablas y endpoints.** _Hecho en la app y documentado: receta completa (tablas, reglas de transición, endpoints 11–21) en `docs/xano-endpoints.md`. La app ya llama a los endpoints nuevos y, mientras no existan en Xano (404), muestra un aviso claro sin romperse. El flavor demo implementa el mismo comportamiento en memoria. **Pendiente del equipo:** crearlos en Xano y probar con "Run & Debug" (el agente no tiene acceso a Xano)._ (Documentar en `docs/xano-endpoints.md`, mismo formato actual.)
  - Tablas: `formato`, `observacion`, `evento_tramite`; columnas nuevas en `procedure`: `codigo_verificacion`, `formato_id`, `datos_formato` (JSON), `notario_id`, `updated_at`; en `user`: `role`.
  - Endpoints cliente: `GET formatos`, `GET formatos/{id}`, `PATCH procedure/{id}` (editar borrador), `POST procedure/{id}/enviar`, `POST procedure/{id}/reenviar`, `POST procedure/{id}/cancelar`, `GET procedure/{id}/eventos`, `GET procedure/{id}/observaciones`.
  - Endpoints notario (validan `role = NOTARIO`): `GET notario/bandeja?estado=`, `POST procedure/{id}/tomar`, `POST procedure/{id}/aprobar`, `POST procedure/{id}/observar` (body: lista de observaciones), `POST procedure/{id}/rechazar` (motivo obligatorio).
  - Público: `GET verificar/{codigo}` (devuelve solo tipo de trámite, fecha, estado y tipo de firma; **nunca** datos personales).
  - Cada endpoint que cambia estado **inserta un `evento_tramite`** y valida la transición en el servidor.
  *Aceptación:* probado con "Run & Debug" de Xano; un cliente no puede aprobar su propio trámite (403).

- [x] **F2-T3 · Subida real de archivos.** _Hecho: decisión del dueño 5 MB por archivo y 3 por trámite, solo PDF/JPG/PNG (`ValidadorArchivos`); fotos de cámara reducidas a 2048 px; subida multipart a `POST documento/archivo` y, si aún no existe en Xano (404), se conserva la uri local. Room pasó a versión 5. La aceptación con dos teléfonos queda para cuando el equipo cree el endpoint._ Subir el PDF/imagen al almacenamiento de archivos de Xano (multipart; ❓ verificar límites del plan gratuito) y guardar la URL. Validar en la app: tipos permitidos (PDF, JPG, PNG), tamaño máx. (ej. 10 MB), nombre visible, cantidad máx. por trámite. Comprimir fotos de cámara.
  *Aceptación:* un trámite creado en el teléfono A se puede abrir y ver en el teléfono B (cuenta notario).

- [x] **F2-T4 · Visor de documentos.** _Hecho: `VisorDocumentoScreen` con `PdfRenderer` (páginas dibujadas en segundo plano solo al aparecer), zoom de dos dedos y doble toque, indicador "Página x de n", imágenes reducidas y marca de agua. En la demo se genera un PDF ficticio de 5 páginas para probar la aceptación._ Pantalla para ver PDF (`android.graphics.pdf.PdfRenderer`, sin librerías pesadas) e imágenes con zoom. Mostrar marca de agua "DOCUMENTO FICTICIO — DEMO".
  *Aceptación:* se navega por páginas de un PDF de 5 páginas sin lag.

- [x] **F2-T5 · Detalle del trámite.** _Hecho: `DetalleTramiteScreen` (nombre en español) con cabecera, secciones colapsables (`NxSeccionColapsable`), historial en `Timeline`, acciones cancelar/reenviar/compartir código según la máquina de estados, modo sin conexión y transición compartida tarjeta → cabecera. "Corregir" reenvía tal cual por ahora; la edición del borrador llega con F3._ Nueva pantalla `ProcedureDetailScreen`: cabecera con código, estado y tipo de firma; secciones colapsables *Antecedentes*, *Documentos* (abrir visor), *Firma* (mecanismo y fecha), *Observaciones* (pendientes destacadas), *Historial* (componente `Timeline` con cada `EventoTramite`: fecha-hora, actor, cambio, comentario). Acciones contextuales según estado y rol (corregir, cancelar, compartir código). Incluye la transición compartida tarjeta → detalle (`SharedTransitionLayout`) que quedó pendiente de F1-T5.
  *Aceptación:* desde cualquier tarjeta se llega al detalle; la línea de tiempo refleja todos los cambios.

### FASE 3 — Experiencia del cliente (persona / empresa)

- [x] **F3-T1 · Inicio (dashboard).** Reemplazar los 3 botones por: saludo + nombre; tarjeta "Requiere tu atención" (trámites OBSERVADOS o PENDIENTE_FIRMA); contadores por estado; accesos rápidos (Nuevo trámite, Verificar documento, Formatos); últimos 3 trámites. Navegación inferior: **Inicio · Mis trámites · Nuevo (+) · Verificar · Perfil**.
  *Aceptación:* con 0 trámites se ve un `EmptyState` que invita a crear el primero.

- [x] **F3-T2 · Mis trámites.** Unificar `StatusScreen` y `OldStatusScreen` en una sola pantalla con pestañas (*En curso · Requieren acción · Finalizados · Borradores*), búsqueda por código/nombre, filtros por tipo de firma y categoría, orden por fecha.
  *Aceptación:* las pantallas antiguas se eliminan o redirigen; filtros combinables.

- [x] **F3-T3 · Asistente "Nuevo trámite" por pasos.** Stepper de 5 pasos con progreso visible y validación por paso (reduce errores — señal de éxito del caso 4.1):
  1. **Origen:** "Usar un formato" (catálogo con buscador y categorías) o "Subir mis documentos".
  2. **Antecedentes:** formulario dinámico generado desde `CampoFormato` (o el actual persona/empresa si es documento propio). Validación RUT (ya existe), fechas, montos.
  3. **Documentos:** lista con miniatura, peso, quitar/reordenar; cámara (ya existe) y selector de archivos; *checklist* de documentos requeridos por el formato.
  4. **Tipo de firma:** tarjetas comparativas Simple / Avanzada / Notariada (qué incluye, precio de referencia, tiempo estimado), deshabilitando las no permitidas por el formato.
  5. **Resumen y confirmación:** todo lo ingresado, editable por sección, aceptación de "Declaro que los datos son ficticios (demo)" → firmar.
  *Aceptación:* no se puede avanzar con errores; el botón indica qué falta; volver atrás no pierde datos.

- [x] **F3-T4 · Generación de documento desde formato.** Con los datos del paso 2, generar un PDF simple del formato (`android.graphics.pdf.PdfDocument`) con encabezado NotariaX, cuerpo con los campos y espacio de firma; adjuntarlo automáticamente.
  *Aceptación:* el PDF generado se ve en el visor y queda como documento del trámite.

- [x] **F3-T5 · Borradores y continuidad.** Guardado automático del asistente como BORRADOR (local + servidor). Al reabrir la app: "Tienes un trámite sin terminar — Continuar". Como el borrador vive en el servidor, se puede **continuar desde otro dispositivo** (requisito 2.2 del caso).
  *Aceptación:* matar la app en el paso 3 y reabrir recupera el paso 3 con los datos.

- [x] **F3-T6 · Corrección tras observaciones.** En un trámite OBSERVADO: lista de observaciones con su documento asociado; el cliente reemplaza el documento o edita el campo, marca cada observación como atendida y **reenvía** (estado → ENVIADO, versión del documento +1, evento en historial).
  *Aceptación:* no se puede reenviar con observaciones sin atender; el notario ve qué cambió.

- [x] **F3-T7 · Perfil.** Datos del usuario, tipo (persona/empresa), preferencias (tema claro/oscuro/sistema, notificaciones, desbloqueo biométrico simulado), "Acerca de / Aviso MVP académico", ayuda/FAQ (adaptado de la web), contacto, cerrar sesión con confirmación.

### FASE 4 — Firmas (simuladas, pero creíbles)

> Todo con `SimulationBanner` visible. Nada de certificados, tokens ni biometría real.

- [x] **F4-T1 · Firma simple mejorada.** Sobre la pantalla actual: grosor y color del trazo, botón deshacer trazo, limpiar, previsualizar la firma estampada sobre la última página del PDF, bloqueo de rotación mientras se firma. Guardar la firma como PNG **solo dentro del trámite ficticio**.
  *Aceptación:* firma vacía o de un solo punto se rechaza con mensaje claro.

- [x] **F4-T2 · Firma avanzada simulada.** Mantener mecanismos actuales (e-token, certificado digital, adquirir FEA) con flujo creíble:
  - *Certificado digital:* elegir un "certificado de prueba" de una lista mock → ingresar PIN de prueba (`1234` documentado) → verificación animada.
  - *E-token:* como en la realidad depende del computador, mostrar un **código QR / código corto de vinculación** "Continúa en tu computador en notariax.cl/vincular" y simular la confirmación tras unos segundos (representa la dependencia del PC que menciona el caso 2.3).
  - *Adquirir FEA:* pantalla informativa con precio de referencia y botón "Simular compra" (sin pagos reales).
  - Interfaz `ProveedorFirmaAvanzada` con implementación `MockProveedorFirma`, lista para una integración futura por API (requisito 3.4).
  *Aceptación:* resultados posibles simulados: éxito, PIN incorrecto, tiempo agotado — cada uno con su mensaje.

- [x] **F4-T3 · Firma notariada simulada.** Flujo: validación de identidad **simulada** (pantalla de "reconocimiento facial" con animación de guía sobre la vista de cámara *sin capturar ni guardar imagen*, o directamente un mock con botón "Simular verificación exitosa/fallida") → firma simple → envío obligatorio a revisión del notario.
  *Aceptación:* no se persiste ninguna imagen de rostro; el aviso de simulación es visible en todo el flujo.

- [x] **F4-T4 · Comprobante de firma.** Al terminar: pantalla de éxito con código `NX-XXXXXX`, QR del código (librería ZXing core, solo generación), botón compartir y "Ver trámite".

### FASE 5 — Experiencia del notario (y admin)

> **Cambio de orden (03-12-2026, decidido con el equipo):** la Fase 5 en versión simple (notario + aviso para el admin) se hace **antes** que la Fase 4, porque el caso exige que el notario revise, apruebe u observe (3.1) y hoy eso no existe en la app. Después se retoma la Fase 4.

- [x] **F5-T1 · Enrutamiento por rol.** Tras el login, según `user.role`: CLIENTE → `clienteGraph`; NOTARIO → `notarioGraph`; ADMIN → `adminGraph`. Usuarios demo para cada rol (ver F8-T2).

- [x] **F5-T2 · Bandeja del notario.** Lista de trámites ENVIADOS / EN_REVISION / OBSERVADOS (esperando corrección) / reenviados (marcados "Corregido"). Indicadores: pendientes hoy, tiempo promedio de revisión, aprobados/observados de la semana (usar skill **dataviz** para los gráficos). Filtros por tipo de firma y antigüedad; los más antiguos primero.

- [x] **F5-T3 · Revisión de trámite.** Pantalla de revisión: datos, documentos (visor), *checklist* de verificación según formato (ej. "RUT coincide", "Documento legible", "Firma presente"), y tres acciones: **Aprobar** (confirma) · **Devolver con observaciones** (agregar una o varias observaciones, opcionalmente asociadas a un documento) · **Rechazar** (motivo obligatorio). Toda acción crea un evento de historial.
  *Aceptación:* no se puede devolver sin al menos una observación ni rechazar sin motivo.

- [x] **F5-T4 · Panel admin (opcional, si sobra tiempo).** Ver catálogo de formatos y usuarios demo; métricas generales. Prioridad baja (el caso permite priorizar perfiles).

### FASE 6 — Funciones que venden (diferenciadores)

- [x] **F6-T1 · Verificador de documentos.** Pantalla pública (sin login también, accesible desde el login): ingresar código `NX-` o **escanear QR** con la cámara (CameraX + ML Kit Barcode, o el escáner de Google Code Scanner que no requiere permiso de cámara). Resultado: válido/no válido, tipo, fecha, tipo de firma, estado. Replica la función estrella de la web.
- [x] **F6-T2 · Notificaciones.** Canal "Estado de trámites". En modo demo: `WorkManager` periódico que consulta cambios y lanza notificación local ("Tu trámite NX-123 fue observado"). Pedir permiso `POST_NOTIFICATIONS` (Android 13+) en contexto, no al abrir la app. Al tocar la notificación → *deep link* al detalle. (FCM push real queda como trabajo futuro.)
- [x] **F6-T3 · Desbloqueo biométrico (opcional y simulable).** ❓ Confirmar con el docente. `BiometricPrompt` de AndroidX solo como "candado de la app" (Android no entrega datos biométricos a la app; no se captura ni almacena nada). En modo demo, alternativa con botón "Simular huella". Si el docente exige solo simulación, usar únicamente el mock.
  *Decisión del dueño (03-12-2026):* solo el botón "Simular huella", sin `BiometricPrompt`. Hecho: `CandadoAppViewModel` + `CandadoAppScreen` bloquean al abrir y al volver tras 30 s en segundo plano si la opción del perfil está activa y hay sesión. Probado en el teléfono (04-12-2026).
- [x] **F6-T4 · Multi-firmante para empresas.** El trámite de empresa permite agregar firmantes ficticios (nombre + correo demo); cada uno aparece con su estado de firma; el trámite se envía al notario cuando todos firmaron (simulado). Refleja "invita a tus trabajadores a firmar" de la web.
  *Hecho (04-12-2026):* sección "Otros firmantes" en el asistente (empresa, hasta 5, correos `.test`); el trámite queda en PENDIENTE_FIRMA hasta que todos firman ("Simular firma" en el detalle) y luego pasa a ENVIADO. Probado en el teléfono (demo): trámite 14 semilla y uno nuevo llegan a la bandeja del notario. Xano: columna JSON `firmantes` pendiente (ver `docs/xano-endpoints.md`).
- [x] **F6-T5 · Descarga y compartir.** Descargar el documento finalizado con su código y QR estampados en el pie; compartir por `ShareSheet`.
  *Hecho (04-12-2026):* en el detalle de un trámite FINALIZADO, "Descargar documento" (selector "Guardar como", sin permisos) y "Compartir documento" (ShareSheet vía FileProvider). Cada página se copia sin tapar el contenido y se le agrega abajo una franja con QR, código NX, fecha y aviso de simulación. Probado en el teléfono (demo, trámite N.º 6).
- [x] **F6-T6 · Precios y "checkout" simulado.** Mostrar precio de referencia por tipo de firma y un resumen tipo boleta **marcado como simulación** (sin integración de pagos).
  *Hecho (04-12-2026):* `Checkout.boleta` (precio de referencia del tipo de firma, neto + IVA 19 % incluido) y componente `NxBoleta` con `SimulationBanner`: en el resumen del asistente antes de firmar y en el detalle ("Boleta (simulada)", N.º SIM-000123) una vez firmado. Sin datos de pago. Pendiente de mirar en el teléfono.

### FASE 7 — Calidad, seguridad y rendimiento (robusto)

- [x] **F7-T1 · Seguridad de sesión.** Mover token a **DataStore cifrado** (o Room con SQLCipher); `android:allowBackup="false"` o reglas de exclusión del token en `backup_rules.xml`/`data_extraction_rules.xml`; `networkSecurityConfig` solo HTTPS; cerrar sesión limpia cachés; `FLAG_SECURE` en pantallas de firma y documentos (opcional).
  *Hecho (04-12-2026):* token cifrado con AES-256/GCM y clave del Android Keystore (`CifradorKeystore`, sin dependencias nuevas; un token antiguo en texto plano se migra solo); `allowBackup="false"` + reglas que excluyen todo (nube y transferencia entre equipos); `network_security_config` solo HTTPS; al cerrar sesión se borran caché de trámites, borrador y copias temporales (visor, descargas, vistas previas); `FLAG_SECURE` en firma, validación de identidad y visor **solo en release** (en debug se necesitan capturas para F8-T6). Pendiente probar en el teléfono que la sesión xano siga abierta al reabrir la app.
- [x] **F7-T2 · Validación y errores.** Mensajes de error humanos por tipo (sin red, servidor, sesión, validación); `Snackbar` con acción; reintentos con *backoff* para 429/5xx; nunca mostrar stacktrace.
  *Hecho (04-12-2026):* errores por tipo (`SesionExpirada`, `SinPermiso`, `NoEncontrado`, `DemasiadasSolicitudes` 429, `ServidorNoDisponible` 5xx, `SinConexion`) con `errorHttpComun`; `mensajeParaUsuario` en todos los ViewModels: solo pasan los textos escritos por la app, cualquier detalle técnico se cambia por un mensaje comprensible (nunca un stacktrace); `ReintentoInterceptor` con espera creciente 0,5/1/2 s para 429 (respeta `Retry-After`) y 5xx (no en POST/PATCH, para no duplicar); Snackbar con acción "Reintentar" en el detalle cuando falla por red o servidor. Corrige además el doble cifrado del token al validar la sesión (F7-T1).
- [x] **F7-T3 · R8 y release.** Activar minificación y `shrinkResources` en release; reglas keep para Gson/Retrofit (o migrar a `kotlinx.serialization`); firma de release documentada (keystore fuera del repo). Usar la skill oficial de Android para auditoría de R8 (sección 7).
  *Hecho (04-12-2026):* R8 + `shrinkResources` en release (APK 24 MB → 2,8 MB); reglas para Retrofit 2.9 (modo full) y Gson (DTOs de `model/`, borrador y firmantes) en `app/proguard-rules.pro`; firma con `keystore.properties` fuera del repo (en `.gitignore` con `*.jks`), documentada en `docs/release.md`. Auditoría con la skill r8-analyzer: config completa, sin `fullMode=false`; las reglas propias son acotadas a lo que usa reflexión. Pendiente instalar un release firmado en el teléfono y recorrer el guion.
- [x] **F7-T4 · Accesibilidad.** `contentDescription` en todos los íconos e imágenes, tamaños táctiles ≥ 48 dp, soporte de escala de fuente 200 %, orden de foco lógico, TalkBack probado en el flujo principal. Revisar con `accessibility-review` del plugin Design.
- [x] **F7-T5 · Adaptativo y edge-to-edge.** Insets correctos (ya se llama `enableEdgeToEdge()`), layouts que funcionen en teléfonos pequeños y en tablet/plegable (lista-detalle con `ListDetailPaneScaffold` para la bandeja del notario).
- [x] **F7-T6 · Rendimiento.** `LazyColumn` con `key` y `contentType`, evitar recomposiciones (parámetros estables), *Baseline Profile* para el arranque.
- [x] **F7-T7 · Calidad de código.** `ktlint` o `detekt` + Android Lint en CI; cero warnings nuevos.

### FASE 8 — Pruebas, documentación y entrega

- [x] **F8-T1 · Pruebas automáticas.**
  - Unitarias: máquina de estados, validadores (ampliar), todos los ViewModels con repos fake (`kotlinx-coroutines-test` + Turbine), repositorios con `MockWebServer`, generador de código NX.
  - UI (Compose `createAndroidComposeRule`): flujo feliz cliente (crear → firmar → ver estado), flujo notario (observar), flujo corrección (reenviar), verificador.
  - Objetivo: ≥ 70 % de cobertura en `domain/` y `viewmodel/` (JaCoCo).
  - Avance (04-12-2026): unitarias completas; repositorios con MockWebServer (`RepositoriosConServidorTest`); cobertura `domain/` 95,4 % y `viewmodel/` 95,4 %. UI en `app/src/androidTestDemo/` (login, verificador, notario observa → cliente corrige y reenvía, cliente crea desde formato → firma → estado): **6/6 pasan** en tablet RedMagic Nova, Android 16 (04-12-2026). Al correrlas apareció y se corrigió un error real: el login no se desplazaba en horizontal.
- [x] **F8-T2 · Datos y usuarios demo.** Script/semilla con usuarios: `cliente.demo@notariax.test`, `empresa.demo@notariax.test`, `notario.demo@notariax.test`, `admin.demo@notariax.test` (contraseñas de prueba documentadas en README) y ~15 trámites en todos los estados con historial coherente. RUTs ficticios generados con DV válido. Corregir la tabla de usuarios del README (P11).
  - Hecho (04-12-2026): la demo trae los 4 usuarios y 15 trámites ficticios en todos los estados con historial coherente (`DemoData`); los mismos 4 usuarios funcionan en Xano (ver `docs/xano-endpoints.md`). Por decisión del equipo se borraron del README los usuarios antiguos.
- [x] **F8-T3 · Casos de prueba documentados.** `docs/casos-de-prueba.md` (o planilla) con ID, precondición, pasos, resultado esperado, resultado obtenido, evidencia (captura). Mínimo: 1 por cada señal de éxito del caso (sección 4.1) + casos de error (sin red, sesión expirada, archivo muy grande, RUT inválido, transición inválida). Exigido por el caso.
  - Hecho en `docs/casos-de-prueba.md` (12 casos de éxito + 8 de error, con las pruebas automáticas que cubren cada uno). Las columnas «Resultado obtenido» y «Evidencia» de los casos manuales se llenan en la sesión de pruebas en el teléfono.
- [x] **F8-T4 · CI.** GitHub Actions: en cada PR a `main`/`rangel` → `./gradlew lint testDemoDebugUnitTest assembleDemoDebug`, adjuntando el APK demo como artefacto. (El agente crea el archivo del workflow, lo commitea y lo sube a `rangel`; los PR los hace el usuario.)
  - Hecho en `.github/workflows/android.yml`: en PR a `main`/`rangel` y en push a `rangel` corre `ktlintCheck`, `lintDemoDebug`, `lintXanoDebug`, las pruebas unitarias de los dos flavors y `assembleDemoDebug`; el APK queda como artefacto (14 días). `gradlew` quedó ejecutable en git.
- [x] **F8-T5 · Documentación de continuidad.** Actualizar `README.md` (capturas, flujos, roles, cómo ejecutar cada flavor), `docs/arquitectura.md` (diagrama de capas y de estados), `docs/xano-endpoints.md`, `docs/manual-usuario.md` (cliente y notario), `docs/limitaciones-y-trabajo-futuro.md` (integración real FEA por API, e-token, push FCM, pagos, biometría real, publicación en tienda).
  - Avance (04-12-2026): README reescrito (roles, flavors, usuarios demo, cómo ejecutar, calidad), `docs/arquitectura.md` (capas, paquetes, flavors, diagrama de estados en Mermaid), índice de los 27 endpoints en `docs/xano-endpoints.md`, `docs/manual-usuario.md` y `docs/limitaciones-y-trabajo-futuro.md`. Capturas agregadas al README (15 en `docs/capturas/`, tablet RedMagic Nova, temas oscuro y claro y vista de dos paneles en horizontal).
- [ ] **F8-T6 · Kit de venta / presentación.** Guion de demo de 5 minutos (cliente crea notariada → notario observa → cliente corrige → notario aprueba → verificación por QR), capturas en ambos temas, video corto de la demo, *one-pager* con problema → solución → beneficios (ahorro de tiempo, menos errores, trazabilidad) y hoja de ruta futura.
  - Avance (04-12-2026): `docs/kit-venta/guion-demo.md` (guion minuto a minuto con preparación, plan B y preguntas probables) y `docs/kit-venta/one-pager.md` (problema → solución → beneficios → hoja de ruta). Capturas en ambos temas listas (`docs/capturas/`). Guion de presentación completo de unos 10 minutos (`docs/kit-venta/guion-presentacion.md`), ensayado de punta a punta en la tablet. Guion del video para el cliente por escenas, con voz en off, rótulos y pautas de edición (`docs/kit-venta/guion-video.md`, 05-12-2026). **Falta:** grabar y editar el video.

---

## 6. Trazabilidad: requisito del caso → tarea

| Requisito del caso (sección) | Tareas |
|---|---|
| Cargar uno o varios documentos o seleccionar formato predeterminado (3.1) | F3-T3, F3-T4, F2-T3 |
| Completar/verificar información del trámite (3.1) | F3-T3 (paso 2 y 5) |
| Seleccionar/representar tipo de firma (3.1) | F3-T3 (paso 4), F4-T1..T3 |
| Enviar documentación al notario (3.1) | F2-T2, F4-T4 |
| Revisar antecedentes y documentos (3.1) | F5-T3, F2-T4 |
| Aceptar/finalizar o devolver con observaciones (3.1) | F5-T3, F3-T6 |
| Consultar estado de trámites y documentos (3.1) | F3-T1, F3-T2, F2-T5 |
| Visualizar observaciones y trazabilidad básica (3.1) | F2-T5, F3-T6 |
| Simular e-token / FEA (3.1, 3.4) | F4-T2 |
| Identificador, tipo, formato, firma, estado, fecha-hora, rol, observaciones, historial (3.2) | F2-T1, F2-T2 |
| Solo datos ficticios (3.2, 5.1) | Regla 0.4, F8-T2, marca de agua F2-T4 |
| Android, claridad, legibilidad, navegación simple (3.3) | Fase 1, F3-T1, F7-T4 |
| Biometría solo simulada (3.3) | F4-T3, F6-T3 |
| Notificaciones cuando aporten valor (3.3) | F6-T2 |
| Integraciones por mocks/APIs de prueba (3.4) | F0-T5, F4-T2 (`ProveedorFirmaAvanzada`) |
| Cambio de dispositivo durante el proceso (2.2) | F3-T5, F4-T2 (QR vinculación) |
| Disminuir omisiones y errores de interacción (4.1) | F3-T3 (stepper + validación por paso), F3-T6 |
| Demostrar con casos de prueba y documentación para continuar (4.1) | F8-T1, F8-T3, F8-T5 |

---

## 7. Skills y plugins recomendados para el agente

### 7.1 Ya disponibles en esta cuenta de Claude
| Skill | Para qué usarla en este proyecto | Fases |
|---|---|---|
| **frontend-design** (habilitada) | Dirección estética "noir & gold", jerarquía tipográfica, evitar look genérico de plantilla. Aunque está orientada a web, sus principios aplican al rediseño Compose. | 1, 3 |
| **dataviz** | Gráficos de la bandeja del notario y del dashboard (colores, accesibilidad, KPIs). | 5 |
| **skill-creator** | Crear una skill propia del proyecto, `notariax-conventions`, con la paleta, componentes `Nx*`, reglas de datos ficticios y comandos de build, para que cualquier agente futuro las respete. | 0 |
| **docx / pdf** | Generar el manual de usuario, los casos de prueba y el informe final en Word/PDF si el ramo los pide en ese formato. | 8 |
| **pptx** / Slides | Presentación de venta y defensa del proyecto. | 8 |

### 7.2 Plugins del directorio de Anthropic (instalar desde Claude → Plugins)
| Plugin | Qué aporta | Fases |
|---|---|---|
| **Design** (oficial Anthropic) | `design-system`, `design-critique`, `accessibility-review`, `ux-copy`, `design-handoff`. Ideal para definir y auditar el sistema de componentes y los textos de la app. | 1, 3, 7 |
| **code-review** (oficial Anthropic) | Revisar los cambios antes del push. El agente solo reporta los hallazgos al usuario; no publica comentarios ni crea PRs en GitHub. | Todas |
| **KotlinSense** o **kotlin-lsp** (comunidad) | Diagnóstico de tipos e imports de Kotlin cuando el agente edita fuera de Android Studio; reduce errores de compilación. Revisar antes de instalar (son de terceros). | Todas |

### 7.3 Skills externas de Android (GitHub, formato Agent Skills — revisar el contenido antes de instalar, son de terceros salvo la de Google)
| Skill | Fuente | Para qué |
|---|---|---|
| **Android skills oficiales de Google** | developer.android.com/skills (`android skills add <nombre>`) | Edge-to-edge, actualización a AGP 9, Navigation 3, auditoría R8, UI adaptativa. Prioridad alta por ser oficial. |
| **claude-android-skill** | github.com/dpconde/claude-android-skill | Arquitectura por capas estilo *Now in Android*, patrones Compose, testing, Gradle. Útil para Fase 0. |
| **chrisbanes/skills** | github.com/chrisbanes/skills | Buenas prácticas de Kotlin y Compose (estado, efectos, estabilidad). |
| **android-skills** | github.com/rcosteira79/android-skills | Coroutines/Flow, networking, persistencia, DI, testing y debugging. |
| **mobile-android-design** | wshobson/agents | Patrones de diseño Material 3 para Android. |

Instalación típica en el proyecto: copiar la carpeta de la skill a `.claude/skills/<nombre>/` (debe contener `SKILL.md`) y commitearla para que todo el equipo y el agente la usen.

---

## 8. Orden sugerido de ejecución (sprints)

| Sprint | Contenido | Resultado demostrable |
|---|---|---|
| 1 | F0 completa + F1-T1, F1-T2 | App con marca NotariaX, flavor demo estable, arquitectura limpia |
| 2 | F2 completa | Trámites con estados completos, detalle con historial, documentos visibles en otro equipo |
| 3 | F3-T1..T4 + F4-T1..T2 | Dashboard, asistente por pasos con formatos, firmas simple y avanzada mejoradas |
| 4 | F5 + F3-T6 + F4-T3, F4-T4 | **Ciclo completo**: notario observa → cliente corrige → notario aprueba (caso cubierto) |
| 5 | F6-T1, F6-T2, F3-T5, F3-T7, F1-T3..T5 | Verificador QR, notificaciones, borradores, onboarding, pulido visual |
| 6 | F7 + F8 + F6 restantes | Pruebas, CI, documentación, kit de venta |

**Definición de "listo para vender":** el guion de demo de F8-T6 se ejecuta de principio a fin en el flavor `demo`, en modo avión, en un teléfono físico Android, sin errores, en tema claro y oscuro.

---

## 9. Decisiones pendientes del equipo (❓)
1. ~~Nombre visible~~ → **NotariaX** (decidido 02-12-2026).
2. ~~Cambio de paquete~~ → **no por ahora**; se mantiene `cl.duoc.myapplication` (decidido 02-12-2026).
3. Hilt vs contenedor manual según lo permitido en DSY1105 (F0-T2).
4. `BiometricPrompt` real como candado o solo simulación (F6-T3).
5. ~~Límites del plan gratuito de Xano para archivos y peticiones~~ → el plan Free no permite guardar archivos: **opción A**, base64 en la tabla `archivo`, máximo 2 MB por archivo; peticiones: 10 cada 20 s (decidido 03-12-2026).
6. ¿Notario revisa los tres tipos de firma o solo la notariada? (Recomendación MVP: **todos pasan por revisión**, para demostrar el flujo que pide el caso; la notariada además exige verificación de identidad simulada.)
