# NotariaX Móvil

Aplicación Android desarrollada como MVP académico para la asignatura **DSY1105 Desarrollo de Aplicaciones Móviles** de Duoc UC. Responde al caso **NotariaX**: mejorar la experiencia móvil en la gestión y el seguimiento de trámites notariales digitales.

> **Proyecto académico.** Trabaja solo con datos ficticios y no debe usarse para hacer trámites notariales reales. Todo lo externo (e-token, firma avanzada, certificados, biometría, pagos, videollamada) es una **simulación** y la app lo indica con el aviso «Simulación — MVP académico».

![Android CI](https://github.com/GabFloresLuna/notariax-movil/actions/workflows/android.yml/badge.svg?branch=rangel)

## Qué hace

El ciclo completo de un trámite notarial digital, con tres perfiles:

| Perfil | Qué puede hacer |
| --- | --- |
| **Cliente** (persona natural o empresa) | Crear un trámite desde un **formato** del catálogo o con **documentos propios** (PDF, imagen o foto), en un asistente de 5 pasos que guarda el borrador solo. Firmar con **firma simple** (dibujada), **avanzada** (e-token o certificado, simulados) o **notariada** (con validación de identidad simulada). Varios firmantes para empresas. Seguir el estado y el historial, corregir lo que el notario observó y descargar o compartir el documento final con su código **NX** y su QR. |
| **Notario** | Bandeja de revisión con filtros y contadores; tomar un trámite, revisar antecedentes y documentos con un checklist, **aprobar**, **devolver con observaciones** o **rechazar** con motivo. En tablets y pantallas anchas, lista y detalle lado a lado. |
| **Administrador** | Panel con métricas de trámites por estado y la lista de usuarios. |
| **Cualquiera, sin sesión** | **Verificar** un documento con su código NX o escaneando el QR. |

Además: tema claro y oscuro, desbloqueo con huella **simulado**, avisos (notificaciones) cuando cambia el estado de un trámite, funciona sin internet mostrando la última lista guardada, y textos y botones accesibles para TalkBack.

**Estados del trámite:** `BORRADOR → PENDIENTE_FIRMA → ENVIADO → EN_REVISION → APROBADO → FINALIZADO`, con `OBSERVADO` (vuelve a `ENVIADO` al corregir), `RECHAZADO` y `CANCELADO`. El diagrama completo está en [`docs/arquitectura.md`](docs/arquitectura.md).

### Capturas

Tomadas en una tablet RedMagic Nova (Android 16) con la versión demo. Todas las demás están en [`docs/capturas/`](docs/capturas/).

| Inicio del cliente | Historial y observaciones | Asistente de nuevo trámite |
| --- | --- | --- |
| <img src="docs/capturas/03-inicio-cliente.png" width="240" alt="Inicio del cliente con trámites que requieren atención"> | <img src="docs/capturas/06-historial-trazabilidad.png" width="240" alt="Detalle de un trámite observado con su historial"> | <img src="docs/capturas/08-asistente-formatos.png" width="240" alt="Paso 1 del asistente con el catálogo de formatos"> |
| **Verificador público** | **Bandeja del notario (tema claro)** | **Revisión con checklist** |
| <img src="docs/capturas/09-verificador-valido.png" width="240" alt="Verificador mostrando documento válido"> | <img src="docs/capturas/14-bandeja-notario-claro.png" width="240" alt="Bandeja de revisión del notario en tema claro"> | <img src="docs/capturas/12-revision-notario.png" width="240" alt="Revisión del trámite con checklist"> |

En tablet horizontal, el notario ve la lista y el detalle a la vez:

<img src="docs/capturas/13-bandeja-tablet-horizontal.png" width="740" alt="Bandeja del notario en tablet horizontal con lista y detalle lado a lado">

## Dos versiones de la app (flavors)

| Flavor | Para qué | Datos |
| --- | --- | --- |
| **demo** | Presentaciones y pruebas. Funciona **sin internet** y nunca falla por el servidor. | En memoria: 15 trámites ficticios en todos los estados y 4 usuarios demo. Se reinicia al cerrar la app. |
| **xano** | La versión conectada al servidor real (backend en Xano). | Servidor Xano; sesión y última lista guardadas en el teléfono (Room, token cifrado con Keystore). |

Las dos se pueden instalar a la vez (la demo usa el sufijo `.demo`). Para conectar la versión xano a otro servidor, ver [`docs/conectar-otro-servidor.md`](docs/conectar-otro-servidor.md).

## Usuarios de prueba

**Versión demo** (todos con la clave `demo1234`):

| Correo | Perfil |
| --- | --- |
| `cliente.demo@notariax.test` | Cliente persona natural |
| `empresa.demo@notariax.test` | Cliente empresa (Empresa Demo SpA) |
| `notario.demo@notariax.test` | Notario |
| `admin.demo@notariax.test` | Administrador |

Cada cuenta ve solo sus trámites: los de persona natural son de `cliente.demo`, los de empresa son de `empresa.demo`, y el notario y el administrador ven todos. Una cuenta creada con «Crear mi cuenta» parte sin trámites (dura hasta cerrar la app).

Códigos NX válidos para probar el verificador: `NX-4K7Q2M`, `NX-8H3T6W`, `NX-2P9V5C`.

**Versión xano:** los mismos 4 usuarios demo existen en el servidor, con la misma clave (`demo1234`). También se puede crear una cuenta nueva desde «Crear mi cuenta». Los usuarios de las primeras versiones del proyecto ya no se usan.

## Cómo ejecutar

### Requisitos

- Android Studio reciente, compatible con AGP 9.
- JDK 21.
- Android SDK con API 37.
- Teléfono o emulador con Android 8.0 (API 26) o superior.

### Desde Android Studio

1. Clonar: `git clone https://github.com/GabFloresLuna/notariax-movil.git`
2. Abrir la carpeta en Android Studio y esperar la sincronización de Gradle.
3. En **Build Variants**, elegir `demoDebug` (sin internet) o `xanoDebug` (servidor real).
4. Elegir el teléfono o emulador y presionar **Run**.

### Desde la terminal

```bash
./gradlew installDemoDebug        # instala la versión demo en el teléfono conectado
./gradlew installXanoDebug        # instala la versión conectada a Xano
./gradlew assembleDebug           # compila las dos versiones (APK en app/build/outputs/apk/)
```

El APK de release necesita una llave de firma fuera del repositorio: ver [`docs/release.md`](docs/release.md).

## Calidad y pruebas

```bash
./gradlew testXanoDebugUnitTest testDemoDebugUnitTest   # pruebas unitarias (JUnit4, MockK, Turbine, MockWebServer)
./gradlew createDemoDebugUnitTestCoverageReport         # cobertura (domain/ y viewmodel/ sobre 95 %)
./gradlew connectedDemoDebugAndroidTest                 # pruebas de UI con un teléfono conectado
./gradlew ktlintCheck lintDemoDebug                     # estilo y Android Lint
```

El CI de GitHub Actions ([`.github/workflows/android.yml`](.github/workflows/android.yml)) corre estilo, Lint, pruebas y compila el APK demo en cada PR a `main` o `rangel`; el APK queda como artefacto descargable. Los casos de prueba documentados están en [`docs/casos-de-prueba.md`](docs/casos-de-prueba.md).

## Tecnologías

| Tecnología | Uso |
| --- | --- |
| Kotlin 2.2 + Jetpack Compose (Material 3) | Interfaz declarativa, tema NotariaX negro y dorado (Playfair Display + Montserrat) |
| Navigation Compose 2.9 (rutas tipadas) | Navegación por grafos: autenticación, cliente, nuevo trámite |
| Material 3 Adaptive | Lista y detalle lado a lado en pantallas anchas |
| ViewModel + StateFlow | MVVM con estado inmutable y eventos de una sola vez |
| Retrofit + OkHttp + Gson | API REST de Xano, con token, reintentos y manejo de 401 |
| Room | Sesión y copia local de los trámites (sin internet) |
| DataStore | Preferencias: tema, avisos, bienvenida, desbloqueo |
| WorkManager | Revisión periódica de cambios de estado para los avisos |
| Android Keystore | Cifrado del token de sesión |
| ML Kit Code Scanner | Lectura del QR (lo abre Google Play services, sin pedir la cámara) |
| PdfDocument + ZXing | Documento final sellado con código NX y QR |
| JUnit4, MockK, Turbine, MockWebServer, Compose UI Test | Pruebas |
| ktlint (+ reglas de Compose) y Android Lint | Calidad del código |

## Documentación

| Documento | Contenido |
| --- | --- |
| [`docs/arquitectura.md`](docs/arquitectura.md) | Capas, paquetes, flavors y diagrama de estados |
| [`docs/manual-usuario.md`](docs/manual-usuario.md) | Cómo usar la app como cliente, notario y administrador |
| [`docs/xano-endpoints.md`](docs/xano-endpoints.md) | Endpoints del backend Xano |
| [`docs/casos-de-prueba.md`](docs/casos-de-prueba.md) | Casos de prueba y su resultado |
| [`docs/limitaciones-y-trabajo-futuro.md`](docs/limitaciones-y-trabajo-futuro.md) | Qué se simula hoy y cómo seguir |
| [`docs/PLAN_MEJORA_NOTARIAX.md`](docs/PLAN_MEJORA_NOTARIAX.md) | Hoja de ruta por fases y tareas |
| [`docs/RESUMEN_DEL_TRABAJO.md`](docs/RESUMEN_DEL_TRABAJO.md) | Resumen sin tecnicismos de lo hecho |
| [`docs/release.md`](docs/release.md), [`docs/rendimiento.md`](docs/rendimiento.md) | Firma de release y rendimiento |

## Equipo

| Integrante | Rama |
| --- | --- |
| Gabriel Flores | `gabo` |
| Daniel Rangel | `rangel` |
| Javier Herrera | `javier` |

Docente: Álvaro Maurelia

## Organización

- **Control de versiones:** ramas por integrante, integradas a `main` mediante Pull Requests.
- **Gestión de tareas:** [tablero de Trello](https://trello.com/invite/b/6ab2c63ef0608de7d0555359/ATTIc47aa4f011b04f162c9220c8a5732f3947094E64/notariax-movil).
- **Documentación del caso:** carpeta [`docs/`](docs/).
