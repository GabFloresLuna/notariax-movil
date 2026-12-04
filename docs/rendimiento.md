# Rendimiento (F7-T6)

## Listas (`LazyColumn`)

Todas las listas que crecen con datos usan `key` (el id del trámite, formato, usuario o página)
y `contentType`, para que Compose reutilice las filas del mismo tipo al desplazarse y no
recomponga la lista entera cuando cambia un elemento:

| Pantalla | Elementos con `key` + `contentType` |
|---|---|
| Inicio del cliente (`MainMenuScreen`) | secciones fijas y últimos trámites (`"tramite"`) |
| Mis trámites | aviso y trámites (`"tramite"`) |
| Bandeja del notario | contadores, filtros y trámites (`"tramite"`) |
| Panel de administración | categorías, formatos (`"formato"`) y usuarios (`"usuario"`) |
| Visor de PDF | páginas (`"pagina"`) |

## Estabilidad de los parámetros

`app/compose_stability.conf` le indica al compilador de Compose que los modelos de
`model/`, `domain/` y los `*UiState` de `viewmodel/` (listados uno por uno) son inmutables (solo `val` y listas de
solo lectura). Con eso, una pantalla se salta la recomposición cuando recibe un estado igual
(`equals`), no solo cuando es la misma instancia.

**Regla:** si se agrega a esos paquetes una clase con `var` o con colecciones mutables, hay que
sacarla del archivo o volverla inmutable; si no, la UI podría no actualizarse.

## Baseline Profile

El módulo `:baselineprofile` recorre con Macrobenchmark lo que hace casi todo usuario al abrir la
app: arranque, bienvenida, inicio de sesión con el cliente demo, inicio y "Mis trámites". El
resultado queda en `app/src/main/generated/baselineProfiles/` y lo usan las dos versiones
(`demo` y `xano`); `profileinstaller` lo instala junto con la app, así esas pantallas ya vienen
compiladas y el primer arranque es más rápido.

Para regenerarlo (después de cambios grandes en las pantallas de arranque):

1. Conectar un teléfono con Android 13 o superior, desbloqueado y con la depuración USB activa.
2. Ejecutar `./gradlew :app:generateDemoReleaseBaselineProfile` (solo existe para `demo`: el recorrido no usa el servidor ni cuentas reales; el perfil sirve igual para `xano` porque las pantallas son las mismas).
3. Commitear los archivos que cambien en `app/src/main/generated/baselineProfiles/`.

No se regenera solo en cada compilación de release (`automaticGenerationDuringBuild = false`),
porque necesita un teléfono conectado.
