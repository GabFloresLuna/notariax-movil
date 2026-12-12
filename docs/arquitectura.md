# Arquitectura — NotariaX Móvil

Guía para quien continúe el proyecto: cómo está organizado el código, por dónde pasan los datos y qué reglas sigue el ciclo de vida de un trámite.

## 1. Capas

La app sigue **MVVM** con una capa de dominio pura (sin Android) y una capa de datos intercambiable según el flavor.

```mermaid
flowchart TD
    UI["ui/ — pantallas y componentes Compose<br/>(screen, components, theme)"]
    VM["viewmodel/ — un ViewModel por pantalla<br/>StateFlow&lt;XxxUiState&gt; + eventos por Channel"]
    DOM["domain/ — reglas puras<br/>ProcedureStateMachine, validaciones, asistente,<br/>códigos NX, documento final, revisión"]
    REPO["data/repository — interfaces<br/>AuthRepository, ProcedureRepository, AdminRepository"]
    XANO["Flavor xano<br/>Retrofit + Room + Keystore"]
    DEMO["Flavor demo<br/>repositorios en memoria con datos ficticios"]
    DI["di/ — AppContainer<br/>(crearContenedor por flavor)"]

    UI -->|"acciones del usuario"| VM
    VM -->|"estado inmutable"| UI
    VM --> DOM
    VM --> REPO
    REPO --> XANO
    REPO --> DEMO
    DI -.->|"construye"| REPO
    DI -.->|"AppViewModelProvider.Factory"| VM
```

Reglas que mantienen esta separación:

- Las pantallas **no** llaman repositorios: solo leen el `UiState` del ViewModel y le avisan de las acciones.
- Los ViewModels reciben los repositorios **por constructor** (desde `AppViewModelProvider.Factory`), así se prueban con versiones falsas.
- Los repositorios devuelven `Result<T>` y convierten cualquier error en una excepción con un mensaje en español (`data/repository/Errores.kt`, `mensajeParaUsuario`).
- Toda regla de negocio que no necesita Android vive en `domain/` y tiene pruebas unitarias.

## 2. Paquetes

```
app/src/main/java/cl/duoc/myapplication/
├── MainActivity.kt, NotariaXApp.kt   # Activity única; la Application crea el AppContainer
├── di/                # AppContainer, AppViewModelProvider (fábrica de ViewModels)
├── domain/            # ProcedureStateMachine, AsistenteTramite, FirmaAvanzada, MultiFirma,
│                      # CodigoVerificacion, DocumentoFinal, RevisionTramite, CorreccionTramite,
│                      # BandejaNotario, PanelAdmin, ValidadorArchivos, Checkout/Boleta…
├── model/             # Procedure, Documento, estados (ProcedureStatus), roles, UiState, DTOs de la API
├── data/
│   ├── remote/        # ApiService (Retrofit), ApiClient, AuthInterceptor (token y 401),
│   │                  # ReintentoInterceptor (429/5xx), NetworkConfig
│   ├── repository/    # Interfaces + implementación contra Xano, mapeo y errores
│   ├── local/         # Room: sesión de usuario y copia local de trámites y documentos
│   ├── session/       # SessionManager; token cifrado con Android Keystore
│   ├── preferences/   # DataStore: tema, bienvenida, avisos, desbloqueo
│   ├── archivos/      # Lectura de archivos, PDF generado desde formatos, sello con código NX y QR
│   ├── borrador/      # Borrador del asistente guardado en un archivo
│   ├── firma/         # Proveedor de firma avanzada simulado (MockProveedorFirma)
│   └── avisos/        # WorkManager + notificaciones de cambios de estado
├── navigation/        # Rutas tipadas (@Serializable) y AppNavigation (grafos por rol)
├── ui/
│   ├── components/    # Componentes Nx… reutilizables (botones, tarjetas, chips, timeline, avisos)
│   ├── screen/        # Una pantalla por archivo
│   ├── format/        # Formato de fechas (zona America/Santiago)
│   └── theme/         # Colores, tipografías y dimensiones de la marca
├── validation/        # RUT, correo y otras validaciones de formularios
└── viewmodel/         # Un ViewModel por pantalla

app/src/demo/          # crearContenedor() del flavor demo y sus repositorios en memoria (DemoData)
app/src/xano/          # crearContenedor() del flavor xano y la URL del servidor
app/src/test/          # Pruebas unitarias (con repositorios falsos y MockWebServer)
app/src/androidTestDemo/  # Pruebas de UI de la app completa con la versión demo
baselineprofile/       # Generador del Baseline Profile (arranque más rápido)
```

## 3. Flavors

Cada flavor define su propia función `crearContenedor(context): AppContainer`:

| | demo | xano |
|---|---|---|
| Archivo | `app/src/demo/.../di/ContainerFactory.kt` | `app/src/xano/.../di/ContainerFactory.kt` |
| Sesión | En memoria (`DemoSessionManager`) | Room + token cifrado (`RoomSessionManager`, `CifradorKeystore`) |
| Trámites | `DemoProcedureRepository` (15 trámites ficticios) | `ProcedureRepositoryImpl` contra la API de Xano, con copia local en Room |
| Usuarios | 4 usuarios demo fijos | Cuentas del servidor (`auth/*`) |
| Internet | No lo necesita | Lo necesita (sin red muestra la última lista guardada) |

Lo demás (pantallas, ViewModels, dominio, firma simulada, documentos, preferencias) es el mismo código para los dos.

## 4. Ciclo de vida del trámite

Todas las transiciones pasan por `domain/ProcedureStateMachine.kt`, que dice qué rol puede hacer cada cambio. Cada cambio de estado genera un evento en el historial del trámite.

```mermaid
stateDiagram-v2
    [*] --> BORRADOR: cliente crea
    BORRADOR --> PENDIENTE_FIRMA: cliente completa datos
    PENDIENTE_FIRMA --> ENVIADO: cliente firma y envía
    ENVIADO --> EN_REVISION: notario toma
    EN_REVISION --> APROBADO: notario aprueba
    APROBADO --> FINALIZADO: sistema genera código NX
    EN_REVISION --> OBSERVADO: notario devuelve con observaciones
    OBSERVADO --> ENVIADO: cliente corrige y reenvía
    EN_REVISION --> RECHAZADO: notario rechaza con motivo
    BORRADOR --> CANCELADO: cliente cancela
    PENDIENTE_FIRMA --> CANCELADO: cliente cancela
    ENVIADO --> CANCELADO: cliente cancela
    FINALIZADO --> [*]
    RECHAZADO --> [*]
    CANCELADO --> [*]
```

| Desde | Hacia | Quién | Acción |
|---|---|---|---|
| BORRADOR | PENDIENTE_FIRMA | Cliente | Completar datos |
| PENDIENTE_FIRMA | ENVIADO | Cliente | Firmar y enviar |
| ENVIADO | EN_REVISION | Notario | Tomar para revisión |
| EN_REVISION | APROBADO | Notario | Aprobar |
| APROBADO | FINALIZADO | Sistema | Generar código de verificación |
| EN_REVISION | OBSERVADO | Notario | Devolver con observaciones |
| OBSERVADO | ENVIADO | Cliente | Reenviar corregido |
| EN_REVISION | RECHAZADO | Notario | Rechazar |
| BORRADOR, PENDIENTE_FIRMA, ENVIADO | CANCELADO | Cliente | Cancelar |

El administrador no cambia estados. Un estado desconocido o el antiguo `PENDIENTE` que llegue del servidor se lee como `ENVIADO`. El servidor debe validar las mismas reglas: la app no es la única barrera.

## 5. Navegación

`navigation/AppNavigation.kt` arma un `NavHost` con rutas tipadas (`navigation/Rutas.kt`) agrupadas en grafos:

- **AuthGraph:** inicio de sesión, registro, recuperar clave y verificador público.
- **ClienteGraph:** inicio, Mis trámites, detalle, corrección, verificar, perfil; dentro, el sub-grafo **NuevoTramiteGraph** (asistente, firma simple/avanzada, validación de identidad, comprobante).
- La ruta `MainMenu` elige el inicio según el rol de la sesión (`MainMenuScreen`): el cliente ve su resumen, el notario la bandeja (`BandejaNotarioAdaptativa`) y el administrador su panel (`PanelAdminScreen`).

## 6. Red y sesión (flavor xano)

- `AuthInterceptor` agrega `Authorization: Bearer <token>` y, ante un 401 fuera del login, cierra la sesión y emite el evento «sesión expirada».
- `ReintentoInterceptor` reintenta con espera los 429 y 5xx.
- El token se guarda cifrado con Android Keystore; la app no permite respaldos y solo usa HTTPS.
- Los endpoints están documentados en [`xano-endpoints.md`](xano-endpoints.md).

## 7. Pruebas

| Qué | Dónde | Cómo |
|---|---|---|
| Dominio y validaciones | `app/src/test/.../domain`, `validation` | JUnit4 |
| ViewModels | `app/src/test/.../viewmodel` | Repositorios falsos, `kotlinx-coroutines-test`, Turbine |
| Repositorios y red | `app/src/test/.../data` | MockK y MockWebServer |
| UI de la app completa | `app/src/androidTestDemo` | Compose UI Test sobre la versión demo |

Cobertura actual (JaCoCo): `domain/` 95,4 % y `viewmodel/` 95,4 % de líneas.
