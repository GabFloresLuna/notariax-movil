# Conectar la app a otro servidor

La app nunca se conecta directo a una base de datos: habla con una **API REST** por HTTPS. Para
usar el backend propio de un cliente (por ejemplo, el de una notaría que compre el producto),
ese backend debe exponer una API. Las credenciales de la base de datos nunca van en la app,
porque cualquiera puede extraerlas del APK.

Cada versión de la app (*flavor*) entrega su propia URL. Hoy existen:

| Flavor | Backend | Dónde está la URL |
|---|---|---|
| `xano` | Servidor de Xano | `URL_SERVIDOR` en `app/src/xano/java/cl/duoc/myapplication/di/ContainerFactory.kt` |
| `demo` | Ninguno (datos ficticios en memoria) | No usa red |

La URL se valida al abrir la app (`NetworkConfig.urlServidor`): debe empezar con `https://` y
tener dominio. Si le falta la `/` final, se agrega sola.

## Caso 1: el cliente tiene una API con el mismo contrato que Xano

Si su API respeta los endpoints, campos y respuestas de `docs/xano-endpoints.md`, basta con
agregar un flavor con su URL. Ejemplo para un cliente ficticio "notariademo":

1. En `app/build.gradle.kts`, dentro de `productFlavors`:
   ```kotlin
   create("notariademo") {
       dimension = "ambiente"
       applicationIdSuffix = ".notariademo" // se instala junto a las otras versiones
       versionNameSuffix = "-notariademo"
   }
   ```
2. Crear `app/src/notariademo/java/cl/duoc/myapplication/di/ContainerFactory.kt`:
   ```kotlin
   package cl.duoc.myapplication.di

   import android.content.Context

   internal const val URL_SERVIDOR = "https://api.notariademo.test/v1/"

   fun crearContenedor(context: Context): AppContainer = DefaultAppContainer(context, URL_SERVIDOR)
   ```
3. Compilar con `./gradlew assembleNotariademoDebug`.

Opcional: nombre de la app, ícono o colores propios en `app/src/notariademo/res/`.

## Caso 2: la API del cliente es distinta

Las pantallas y los ViewModels solo conocen las interfaces de `data/repository/`
(`AuthRepository`, `ProcedureRepository`, `AdminRepository`). Entonces:

1. Escribir implementaciones nuevas para esa API (por ejemplo `ProcedureRepositoryNotariaDemo`)
   en el source set del flavor nuevo, con su propio `ApiService` de Retrofit si hace falta.
2. En el `ContainerFactory.kt` del flavor, devolver un `AppContainer` que use esas
   implementaciones.
3. Las pantallas, la máquina de estados (`ProcedureStateMachine`) y las pruebas de los
   ViewModels se mantienen iguales.

Si el inicio de sesión es distinto (por ejemplo Clave Única o SSO), solo cambia `AuthRepository`.

## Caso 3: el cliente entrega solo la base de datos

Hay que construir una API delante de esa base (en Xano, Spring, Node, etc.). Lo más simple es
que esa API respete el contrato de `docs/xano-endpoints.md`, porque así se aplica el caso 1.

## Antes de usar datos reales

El MVP usa solo datos ficticios. Para operar con personas reales, ver
`docs/limitaciones-y-trabajo-futuro.md` (F8-T5): protección de datos (leyes 19.628 y 21.719),
proveedor real de firma electrónica avanzada y política de seguridad del servidor.
