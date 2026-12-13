# NotariaX Móvil

Aplicación Android desarrollada como MVP académico para la asignatura **DSY1105 Desarrollo de Aplicaciones Móviles** de Duoc UC. Responde al caso **NotariaX**: mejorar la experiencia móvil en la gestión y el seguimiento de trámites notariales digitales.

> **Proyecto académico.** Trabaja solo con datos ficticios y no debe usarse para hacer trámites notariales reales. Todo lo externo (e-token, firma avanzada, certificados, biometría, pagos, videollamada) es una **simulación** y la app lo indica con el aviso «Simulación — MVP académico».

![Android CI](https://github.com/GabFloresLuna/notariax-movil/actions/workflows/android.yml/badge.svg?branch=rangel)

## Video de la app

[![Video de NotariaX Móvil en YouTube](https://img.youtube.com/vi/JLtzH28NCbc/maxresdefault.jpg)](https://www.youtube.com/watch?v=JLtzH28NCbc)

Recorrido completo de un trámite en 3 minutos: el cliente lo crea y firma, el notario lo observa, el cliente corrige, el notario aprueba y cualquiera verifica el documento. [Ver en YouTube](https://www.youtube.com/watch?v=JLtzH28NCbc).

**Descargar la app:** los APK de la versión demo (sin internet) y de la versión conectada a Xano están en [Releases](https://github.com/GabFloresLuna/notariax-movil/releases/latest).

## Qué hace

El ciclo completo de un trámite notarial digital, con tres perfiles:

| Perfil | Qué puede hacer |
| --- | --- |
| **Cliente** (persona natural o empresa) | Crear un trámite desde un **formato** del catálogo o con **documentos propios** (PDF, imagen o foto), en un asistente de 5 pasos que guarda el borrador solo. Firmar con **firma simple** (dibujada), **avanzada** (e-token o certificado, simulados) o **notariada** (con validación de identidad simulada). Varios firmantes para empresas. Guardar su **firma en el perfil** para ponerla con un toque en cada trámite. Seguir el estado y el historial, corregir lo que el notario observó y descargar o compartir el documento final con su código **NX** y su QR. |
| **Notario** | Bandeja de revisión con filtros y contadores; tomar un trámite, revisar antecedentes y documentos con un checklist, **aprobar**, **devolver con observaciones** o **rechazar** con motivo. En tablets y pantallas anchas, lista y detalle lado a lado. |
| **Administrador** | Panel con métricas de trámites por estado y la lista de usuarios. |
| **Cualquiera, sin sesión** | **Verificar** un documento con su código NX o escaneando el QR. |

Además: tema claro y oscuro, desbloqueo con huella **simulado**, avisos (notificaciones) cuando cambia el estado de un trámite, funciona sin internet mostrando la última lista guardada, y textos y botones accesibles para TalkBack.

### Cómo funciona un trámite, paso a paso

La app separa dos momentos: **tu cuenta**, que se crea una sola vez, y **tus trámites**, que se crean cada vez que se necesita uno.

| Etapa | Quién | Qué pasa en la app | Para qué sirve |
| --- | --- | --- | --- |
| 1. Crear la cuenta | Cliente | «Crear mi cuenta» con nombre, RUT ficticio, correo y tipo (persona o empresa). En el perfil, «Mi firma» guarda su firma dibujada. | Identificar a quien firma. La firma se dibuja una vez y se reutiliza. |
| 2. Armar el trámite | Cliente | Asistente de 5 pasos: origen (formato del catálogo o documentos propios), antecedentes, documentos, tipo de firma y resumen. Cada paso se valida antes de avanzar y el borrador se guarda solo. | Que el trámite llegue completo al notario, sin omisiones. |
| 3. Firmar | Cliente | Firma simple (dibujada o la guardada), avanzada (e-token o certificado simulados) o notariada (con validación de identidad simulada). Vista previa sobre el documento, donde se **arrastra la firma** hasta su lugar y se ajusta su tamaño. Al enviar, comprobante con código NX y QR. | Dejar constancia de la voluntad de quien firma, con el nivel de firma que exige el documento. |
| 4. Revisar | Notario | Bandeja con los trámites enviados; toma uno, revisa antecedentes y documentos con un checklist y decide: aprobar, observar (con comentarios) o rechazar. | Controlar la legalidad y la calidad de lo que se firma. |
| 5. Corregir (si hay observaciones) | Cliente | Ve las observaciones en el detalle, corrige datos o reemplaza documentos y reenvía. Todo queda en el historial. | Resolver los problemas sin empezar de cero ni ir a la notaría. |
| 6. Finalizar y verificar | Notario y cualquiera | El notario aprueba y finaliza; el cliente descarga el documento final sellado con código NX y QR. Cualquiera, sin cuenta, lo verifica escaneando el QR. | Que terceros (un banco, una empresa) confirmen que el documento es auténtico. |

En cada etapa el cliente ve el estado del trámite y recibe un aviso cuando cambia.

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

## Datos, privacidad y simulaciones

- **Todo es ficticio:** usuarios, RUT (con dígito verificador válido, pero inventados), empresas (`Empresa Demo SpA`), correos `@notariax.test`, documentos y códigos.
- **Se simula:** firma electrónica avanzada, e-token, certificados, validación de identidad, desbloqueo con huella, pagos y videollamada. No se captura ni se guarda biometría.
- **En el teléfono:** el token de sesión va cifrado con Android Keystore; la firma guardada en el perfil queda en la carpeta privada de la app, separada por cuenta, y no se borra al cerrar sesión (se puede borrar desde «Mi firma»).
- **En el servidor (versión xano):** trámites, documentos (en base64, máximo 2 MB por archivo y 3 por trámite) e historial.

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

## Estructura del proyecto

```
app/src/
├── main/java/cl/duoc/myapplication/
│   ├── data/          # repositorios, Room, Retrofit (Xano), archivos y PDF, firma guardada, avisos
│   ├── di/            # contenedor de dependencias (sin librerías de inyección)
│   ├── domain/        # reglas del negocio: máquina de estados, formatos, firmas, validaciones
│   ├── model/         # modelos, estados de pantalla y DTOs de la API
│   ├── navigation/    # rutas tipadas y grafo de navegación
│   ├── ui/            # pantallas, componentes Nx* y tema NotariaX
│   ├── validation/    # RUT, correo y otros validadores
│   └── viewmodel/     # un ViewModel por pantalla
├── demo/  xano/       # lo propio de cada flavor (datos en memoria o servidor real)
├── test/  testDemo/   # pruebas unitarias
└── androidTest/  androidTestDemo/   # pruebas de UI
baselineprofile/       # perfil de arranque (Baseline Profile)
docs/                  # documentación, capturas y kit de venta
```

Más detalle en [`docs/arquitectura.md`](docs/arquitectura.md).

## Documentación

**Del caso**

| Documento | Contenido |
| --- | --- |
| [`docs/Caso_DSY1105-03_NotariaX_Caso1.pdf`](docs/Caso_DSY1105-03_NotariaX_Caso1.pdf) | Enunciado del caso NotariaX (DSY1105) |
| [`docs/Flujo 1.png`](docs/Flujo%201.png) | Diagrama del flujo del trámite |

**Para usar y probar la app**

| Documento | Contenido |
| --- | --- |
| [`docs/manual-usuario.md`](docs/manual-usuario.md) | Cómo usar la app como cliente, notario y administrador |
| [`docs/casos-de-prueba.md`](docs/casos-de-prueba.md) | Casos de prueba y su resultado |
| [`docs/capturas/`](docs/capturas/) | 15 capturas en tema oscuro y claro, teléfono y tablet |

**Técnica**

| Documento | Contenido |
| --- | --- |
| [`docs/arquitectura.md`](docs/arquitectura.md) | Capas, paquetes, flavors, diagrama de estados y navegación |
| [`docs/xano-endpoints.md`](docs/xano-endpoints.md) | Endpoints del backend Xano |
| [`docs/conectar-otro-servidor.md`](docs/conectar-otro-servidor.md) | Cómo apuntar la versión xano a otro servidor |
| [`docs/release.md`](docs/release.md) | Firma y compilación del APK de release |
| [`docs/rendimiento.md`](docs/rendimiento.md) | Listas, estabilidad de Compose y Baseline Profile |
| [`docs/limitaciones-y-trabajo-futuro.md`](docs/limitaciones-y-trabajo-futuro.md) | Qué se simula hoy y cómo seguir |

**Gestión del proyecto y presentación**

| Documento | Contenido |
| --- | --- |
| [`docs/PLAN_MEJORA_NOTARIAX.md`](docs/PLAN_MEJORA_NOTARIAX.md) | Hoja de ruta por fases y tareas, con su avance (incluye la Fase 9: feedback de NotariaX) |
| [`docs/RESUMEN_DEL_TRABAJO.md`](docs/RESUMEN_DEL_TRABAJO.md) | Resumen sin tecnicismos de lo hecho |
| [`docs/kit-venta/one-pager.md`](docs/kit-venta/one-pager.md) | Propuesta en una página: problema, solución, beneficios y hoja de ruta |
| [`docs/kit-venta/guion-demo.md`](docs/kit-venta/guion-demo.md) | Guion de demo de 5 minutos |
| [`docs/kit-venta/guion-presentacion.md`](docs/kit-venta/guion-presentacion.md) | Guion de presentación completa (unos 10 minutos) |
| [`docs/kit-venta/guion-video.md`](docs/kit-venta/guion-video.md) | Guion del video para el cliente, por escenas |

## Feedback de NotariaX (Fase 9)

NotariaX revisó la entrega de `main` y pidió: (1) separar mejor el registro del usuario de la creación de documentos; (2) poder ubicar la firma dentro del documento y guardarla para usarla después; (3) un video que explique el objetivo de cada proceso. El avance está en la Fase 9 del [plan](docs/PLAN_MEJORA_NOTARIAX.md):

- [x] Firma guardada en el perfil («Mi firma») y botón «Usar mi firma guardada» al firmar.
- [x] Ubicar y ajustar el tamaño de la firma sobre el documento (en el PDF del formato y en los PDF que sube el cliente).
- [x] Cuenta y trámites como etapas separadas: al registrarse se entra de inmediato y se propone guardar la firma; el paso «Antecedentes» parte con los datos de la cuenta; el inicio muestra «1 Tu cuenta (una vez) → 2 Tus trámites (cada vez)».
- [x] Video y presentación con la explicación de cada proceso: [video en YouTube](https://www.youtube.com/watch?v=JLtzH28NCbc) y [presentación del Hito 3](docs/kit-venta/NotariaX_Movil_Hito3_DSY1105.pptx).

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
- **Asistentes de IA:** los archivos de configuración de asistentes de código (instrucciones, *skills*, *prompts*) se mantienen en el equipo local de cada integrante y no se suben al repositorio (ver `.gitignore`).
