# Endpoints Xano – NotariaX (Tarea 2)

Base: `https://x8ki-letl-twmt.n7.xano.io/api:notariax/` (workspace nuevo desde el 03-12-2026; el anterior `api:m4gqBliW` está en otra cuenta y ya no se usa). Plan gratuito: **10 peticiones cada 20 s**.
Todos los endpoints con 🔒 llevan `Authorization: Bearer <authToken>` y activan **Authentication → tabla `user`** en el endpoint.

## Índice: endpoints que usa la app (F8-T5, 04-12-2026)

Lista completa según `app/src/main/java/cl/duoc/myapplication/data/remote/ApiService.kt`. El detalle de cada uno (tablas, *function stack*, pruebas) está en las secciones de abajo, ordenadas por tarea. «Pendiente en Xano» indica que la app ya lo usa pero, en la última revisión registrada en este documento, el endpoint aún no estaba creado en el servidor: si falta, la app muestra un mensaje de error comprensible en vez de cerrarse.

| Método | Ruta | 🔒 | Para qué | Tarea |
|---|---|---|---|---|
| POST | `auth/login` | | Iniciar sesión; devuelve `authToken` | Base |
| POST | `auth/signup` | | Crear usuario | Base |
| POST | `auth/recover` | | Recuperar contraseña | Base |
| GET | `auth/me` | 🔒 | Datos, rol y tipo de cuenta del usuario | Base, F5-T1, F3-T7 |
| GET | `procedure` | 🔒 | Trámites del usuario | Base |
| GET | `procedure/{id}` | 🔒 | Detalle de un trámite | Base |
| POST | `procedure` | 🔒 | Crear trámite (o borrador) | Base, F3-T5 |
| PATCH | `procedure/{id}` | 🔒 | Actualizar borrador o datos corregidos | F3-T5, F3-T6 |
| DELETE | `procedure/{id}` | 🔒 | Eliminar borrador | F3-T5 |
| GET | `documento?procedure_id=` | 🔒 | Documentos de un trámite | Base |
| POST | `documento` | 🔒 | Registrar documento | Base |
| DELETE | `documento/{id}` | 🔒 | Quitar documento | F3-T5 |
| POST | `archivo` | 🔒 | Subir archivo (base64, opción A) | F2-T3 |
| GET | `archivo/{id}` | 🔒 | Descargar archivo | F2-T3 |
| GET | `procedure/{id}/eventos` | 🔒 | Historial de cambios de estado | F2-T2 |
| GET | `procedure/{id}/observaciones` | 🔒 | Observaciones del notario | F2-T2 |
| POST | `procedure/{id}/cancelar` | 🔒 | Cliente cancela | F2-T2 |
| POST | `procedure/{id}/reenviar` | 🔒 | Cliente reenvía corregido | F2-T2, F3-T6 |
| GET | `notario/bandeja` | 🔒 | Bandeja del notario | F5-T2 |
| POST | `procedure/{id}/tomar` | 🔒 | Notario toma el trámite | F2-T2, F5-T3 |
| POST | `procedure/{id}/aprobar` | 🔒 | Notario aprueba (genera código NX) | F2-T2, F4-T4 |
| POST | `procedure/{id}/observar` | 🔒 | Notario devuelve con observaciones | F2-T2, F5-T3 |
| POST | `procedure/{id}/rechazar` | 🔒 | Notario rechaza con motivo | F2-T2 |
| GET | `verificar/{codigo}` | | Verificador público por código NX | F6-T1 |
| GET | `formatos` | 🔒 | Catálogo de formatos | F3-T5 |
| GET | `admin/tramites` | 🔒 | Panel admin: todos los trámites (pendiente en Xano) | F5-T4 |
| GET | `admin/usuarios` | 🔒 | Panel admin: usuarios (pendiente en Xano) | F5-T4 |

La URL base se configura por flavor (ver [`conectar-otro-servidor.md`](conectar-otro-servidor.md)). La versión demo no llama a ninguno de estos endpoints.

## Tablas (Database → Add Table)

**procedure** (además de `id` y `created_at`, que Xano crea solo):
| Campo | Tipo |
|---|---|
| user_id | Table Reference → `user` |
| rut | text |
| nombre_completo | text |
| tipo_persona | text |
| tipo_firma | text |
| estado | text (valor por defecto `PENDIENTE`) |
| direccion | text (opcional) |
| representante | text (opcional) |
| mecanismo_firma | text (opcional) |

**documento**:
| Campo | Tipo |
|---|---|
| procedure_id | Table Reference → `procedure` |
| nombre | text |
| uri | text |

(Solo se guarda nombre y uri del archivo; no se sube el archivo a Xano.)

## Lista de endpoints

| # | Método | Ruta | Auth |
|---|---|---|---|
| 1 | GET | auth/me | 🔒 |
| 2 | POST | auth/recover | no |
| 3 | GET | procedure | 🔒 |
| 4 | POST | procedure | 🔒 |
| 5 | GET | procedure/{procedure_id} | 🔒 |
| 6 | PATCH | procedure/{procedure_id} | 🔒 |
| 7 | DELETE | procedure/{procedure_id} | 🔒 |
| 8 | POST | documento | 🔒 |
| 9 | GET | documento | 🔒 |
| 10 | DELETE | documento/{documento_id} | 🔒 |

## Pasos (en el API Group existente: API → grupo de auth/login → Add API Endpoint)

Para cada uno: Add API Endpoint → elegir verbo → escribir la ruta → armar el function stack → **Run & Debug** para probar → **Publish**.

1. **GET auth/me**: activar Authentication (tabla `user`). Stack: `Get Record` de `user` con `id = $auth.id` → Response = ese registro. Quitar `password` del response (Response → Remove field o `Add field` seleccionando solo name, email, apellidos, rut, role).
2. **POST auth/recover**: sin Authentication. Input: `email` (email). Stack: `Get Record` en `user` con `email = $input.email`. Response: `{ "mensaje": "Si el correo existe, recibirás instrucciones" }` (igual exista o no). Nota: Xano no envía correos por sí solo; esto solo valida y responde. Enviar correo real exigiría un servicio externo; no lo he verificado.
3. **GET procedure**: Authentication activa. Stack: `Query All Records` de `procedure`, filtro `user_id = $auth.id`, orden `created_at` descendente. Response = lista.
4. **POST procedure**: Authentication activa. Inputs: rut, nombre_completo, tipo_persona, tipo_firma, direccion, representante, mecanismo_firma (text; los 3 últimos opcionales). Stack: `Add Record` en `procedure` con esos campos más `user_id = $auth.id` y `estado = "PENDIENTE"`. Response = registro creado.
5. **GET procedure/{procedure_id}**: Authentication activa. Input `procedure_id` (integer, Path). Stack: `Get Record` en `procedure` con `id = $input.procedure_id` **y** `user_id = $auth.id` (campo "Additional filter"). Si no existe, Xano devuelve 404.
6. **PATCH procedure/{procedure_id}**: igual al 5 para encontrar el registro, luego `Edit Record` (o Patch Record) con los campos que se quieran cambiar (por ejemplo `estado`). Mismo filtro por `user_id`.
7. **DELETE procedure/{procedure_id}**: mismo filtro por dueño; `Delete Record`. Antes, `Query All Records` de `documento` con `procedure_id` y borrarlos (o se quedan huérfanos).
8. **POST documento**: Authentication activa. Inputs: procedure_id (integer), nombre, uri. Stack: primero comprobar que el trámite es del usuario (`Get Record` en `procedure` con id y `user_id = $auth.id`), luego `Add Record` en `documento`.
9. **GET documento**: Input `procedure_id` (query). Verificar dueño igual que en 8, luego `Query All Records` de `documento` con `procedure_id`.
10. **DELETE documento/{documento_id}**: verificar que el trámite del documento es del usuario, luego `Delete Record`.

## Cómo probar en Xano (sin app)
1. En el endpoint → **Run & Debug**. Para los 🔒 pegar el token en el campo Authorization (`Bearer ...`) o usar el que devuelve `POST auth/login`.
2. Orden sugerido: login → auth/me → POST procedure → GET procedure → GET procedure/{id} → PATCH → DELETE.
3. Probar que con el token de OTRO usuario, GET procedure/{id} del primero devuelve 404 (aislamiento por usuario).

---

# Estado final (lo que quedó hecho)

## Xano (publicado)
- Tablas creadas: `procedure` y `documento`.
- Los 10 endpoints de la lista están creados y publicados en el grupo `api:m4gqBliW`. Se verificó sin token: `auth/recover` responde 200 y los demás responden 401.
- `auth/login`, `auth/signup` y la tabla `user` no se modificaron.

## App (consume 7 endpoints)
| # | Método | Ruta | Dónde se usa |
|---|---|---|---|
| 1 | GET | auth/me | `AuthRepositoryImpl.getUsuarioLogueado` (valida el token; si da 401 cierra la sesión) |
| 2 | POST | auth/recover | `AuthRepositoryImpl.recoverPassword` |
| 3 | GET | procedure | `ProcedureRepositoryImpl.getProcedures` (pantallas Estado e Historial) |
| 4 | POST | procedure | `ProcedureRepositoryImpl.createProcedure` |
| 5 | GET | procedure/{id} | `ProcedureRepositoryImpl.getProcedure`, llamado al final de `createProcedure` para devolver el trámite guardado |
| 6 | POST | documento | `ProcedureRepositoryImpl.createProcedure` (un documento por llamada) |
| 7 | GET | documento | `ProcedureRepositoryImpl.getProcedures` y `getProcedure` |

Los endpoints PATCH y DELETE de `procedure`, y DELETE de `documento`, existen en Xano pero la app aún no los usa.

## Token y sesión
- `authToken` se guarda en Room (columna `token` de `UsuarioEntity`, base de datos versión 2).
- Se envía en cada llamada protegida como `Authorization: Bearer <authToken>`.
- Errores manejados: HTTP, sin internet y 401 (cierra la sesión guardada).

## Pruebas unitarias
- `ValidatorsTest` y `ProcedureRepositoryImplTest` (JUnit + MockK 1.14.12).
- Ejecutar: `./gradlew testDebugUnitTest`.

## Mejora opcional: documentos anidados en `GET procedure` (F0-T4)

La app ya pide la lista de trámites con **una sola petición** y los documentos solo al abrir un trámite.
Si quieres que la lista también muestre la cantidad de documentos sin peticiones extra:

1. En el endpoint `GET procedure` agrega un **Add-on** sobre la tabla `documento` (relación `procedure_id`) que devuelva una lista.
2. Nómbralo `documentos` y asegúrate de que cada elemento incluya `id`, `nombre` y `uri`.
3. Respuesta esperada por trámite: `{ "id": 1, ..., "documentos": [ { "id": 10, "nombre": "hoja.pdf", "uri": "..." } ] }`.

No hace falta cambiar la app: si el campo `documentos` llega, lo usa; si no llega, sigue funcionando como hasta ahora.

---

# Fase 2 — Ciclo de vida del trámite (F2-T2) · PENDIENTE DE CREAR EN XANO

> **Estado:** la app (flavor `xano`) **ya llama** a estos endpoints, pero todavía **no existen en Xano**: el agente no tiene acceso al panel. Mientras no se creen, esas acciones muestran "No se encontró en el servidor. Si es una función nueva, puede que aún no esté creada en Xano" y **todo lo anterior sigue funcionando** (nada de lo existente se modifica). El flavor `demo` ya implementa exactamente este comportamiento en memoria (`DemoProcedureRepository`): sirve de referencia.

## 1. Cambios en tablas (Database)

**user** — agregar columna:
| Campo | Tipo | Nota |
|---|---|---|
| role | enum `CLIENTE`, `NOTARIO`, `ADMIN` | valor por defecto `CLIENTE`. Agregarlo también al response de `auth/me`. |

**procedure** — agregar columnas (las existentes no cambian):
| Campo | Tipo | Nota |
|---|---|---|
| codigo_verificacion | text (único, opcional) | `NX-` + 6 caracteres; se llena al finalizar |
| formato_id | Table Reference → `formato` (opcional) | Fase 3 |
| datos_formato | json (opcional) | Fase 3 |
| notario_id | Table Reference → `user` (opcional) | quién tomó el trámite |
| updated_at | timestamp | se actualiza en cada cambio de estado |

Estados válidos de `procedure.estado`: `BORRADOR, PENDIENTE_FIRMA, ENVIADO, EN_REVISION, OBSERVADO, APROBADO, FINALIZADO, RECHAZADO, CANCELADO`.
**Datos existentes:** los registros con `PENDIENTE` pueden quedarse así (la app los lee como `ENVIADO`) o migrarse con un `Edit Record` masivo a `ENVIADO`. Cambiar el valor por defecto de `estado` a `ENVIADO` (el trámite se crea ya firmado).

**evento_tramite** (tabla nueva):
| Campo | Tipo |
|---|---|
| procedure_id | Table Reference → `procedure` |
| actor_id | Table Reference → `user` (vacío si es el sistema) |
| actor_rol | text (`CLIENTE`, `NOTARIO`, `ADMIN`, `SISTEMA`) |
| actor_nombre | text |
| estado_anterior | text (vacío en el evento de creación) |
| estado_nuevo | text |
| comentario | text (opcional) |

**observacion** (tabla nueva):
| Campo | Tipo |
|---|---|
| procedure_id | Table Reference → `procedure` |
| autor_id | Table Reference → `user` |
| documento_id | Table Reference → `documento` (opcional) |
| documento_nombre | text (opcional) |
| texto | text |
| resuelta | boolean (por defecto `false`) |

**formato** (tabla nueva, se usa en la Fase 3): `codigo` text, `nombre` text, `categoria` text, `descripcion` text, `campos` json, `tipos_firma_permitidos` json (lista de textos), `precio_referencia` integer.

## 2. Reglas de transición (validar SIEMPRE en el servidor)

Misma tabla que `domain/ProcedureStateMachine.kt`:

| Desde | Hacia | Quién | Endpoint |
|---|---|---|---|
| BORRADOR | PENDIENTE_FIRMA | CLIENTE dueño | `PATCH procedure/{id}` (Fase 3) |
| PENDIENTE_FIRMA | ENVIADO | CLIENTE dueño | `POST procedure/{id}/enviar` (Fase 3) |
| ENVIADO | EN_REVISION | NOTARIO | `POST procedure/{id}/tomar` |
| EN_REVISION | APROBADO → FINALIZADO | NOTARIO (+ SISTEMA) | `POST procedure/{id}/aprobar` |
| EN_REVISION | OBSERVADO | NOTARIO | `POST procedure/{id}/observar` |
| OBSERVADO | ENVIADO | CLIENTE dueño | `POST procedure/{id}/reenviar` |
| EN_REVISION | RECHAZADO | NOTARIO | `POST procedure/{id}/rechazar` |
| BORRADOR, PENDIENTE_FIRMA, ENVIADO | CANCELADO | CLIENTE dueño | `POST procedure/{id}/cancelar` |

Respuestas de error esperadas por la app:
- **403** si el rol no corresponde (ej.: un cliente que llama a `aprobar`). Criterio de aceptación de F2-T2.
- **409** (o 400) con `{ "message": "..." }` si el estado actual no permite el cambio (ej.: cancelar un trámite EN_REVISION).
- **404** si el trámite no existe o no es del usuario.

## 3. Endpoints nuevos

| # | Método | Ruta | Auth | Body | Responde |
|---|---|---|---|---|---|
| 11 | GET | procedure/{id}/eventos | 🔒 dueño o notario | — | lista de `evento_tramite` |
| 12 | GET | procedure/{id}/observaciones | 🔒 dueño o notario | — | lista de `observacion` |
| 13 | POST | procedure/{id}/cancelar | 🔒 cliente dueño | `{ "comentario": "opcional" }` | `procedure` actualizado |
| 14 | POST | procedure/{id}/reenviar | 🔒 cliente dueño | `{ "comentario": "opcional" }` | `procedure` actualizado |
| 15 | GET | notario/bandeja | 🔒 notario | — | trámites `ENVIADO`, `EN_REVISION`, `OBSERVADO`, `created_at` ascendente |
| 16 | POST | procedure/{id}/tomar | 🔒 notario | — | `procedure` actualizado |
| 17 | POST | procedure/{id}/aprobar | 🔒 notario | `{ "comentario": "opcional" }` | `procedure` FINALIZADO con `codigo_verificacion` |
| 18 | POST | procedure/{id}/observar | 🔒 notario | `{ "observaciones": ["texto", "..."], "documentos": ["nombre.pdf", null] }` (mín. 1; `documentos` opcional, mismo largo) | `procedure` actualizado |
| 19 | POST | procedure/{id}/rechazar | 🔒 notario | `{ "comentario": "motivo obligatorio" }` | `procedure` actualizado |
| 20 | GET | verificar/{codigo} | **público** | — | `{ codigo, valido, estado, tipo_firma, fecha }` — **nunca** nombre, RUT ni documentos; 404 si no existe |
| 21 | GET | formatos | 🔒 | — | lista de `formato` (Fase 3) |

Todos los `procedure` devueltos deben incluir los campos de siempre más `codigo_verificacion` y `updated_at` (en milisegundos, como `created_at`).

## 4. Receta del function stack (igual para 13, 14, 16–19)

1. **Authentication** activa (tabla `user`). Input `procedure_id` (integer, Path) y los del body.
2. `Get Record` en `user` con `id = $auth.id` → variable `usuario` (para `role` y `name`).
3. `Get Record` en `procedure` con `id = $input.procedure_id` → `tramite`. Si es nulo → **Stop & Debug / Return** 404.
4. **Dueño:** en las acciones de cliente, `Precondition` `tramite.user_id == $auth.id` (si no, 404).
5. **Rol:** `Precondition` `usuario.role == "NOTARIO"` (o `CLIENTE`) → si falla, error **403** (`Precondition` permite elegir el código "accessdenied").
6. **Transición:** `Precondition` `tramite.estado` está en la lista de estados de origen de la tabla de la sección 2 → si falla, 409 con mensaje ("Un trámite en revisión no puede pasar a cancelado").
7. `Edit Record` en `procedure`: `estado = <nuevo>`, `updated_at = now` (y `notario_id = $auth.id` en `tomar`).
8. `Add Record` en `evento_tramite`: `procedure_id`, `actor_id = $auth.id`, `actor_rol = usuario.role`, `actor_nombre = usuario.name`, `estado_anterior = tramite.estado`, `estado_nuevo`, `comentario = $input.comentario`.
9. Extras por endpoint:
   - **observar:** `For Each` sobre `$input.observaciones` → `Add Record` en `observacion` (`autor_id = $auth.id`, `resuelta = false`). Rechazar si la lista viene vacía (400).
   - **reenviar:** `Query All Records` de `observacion` del trámite → `Edit Record` `resuelta = true` en cada una.
   - **rechazar:** `Precondition` `comentario` no vacío (400 "El motivo del rechazo es obligatorio").
   - **aprobar:** después del evento APROBADO, generar el código (`NX-` + 6 caracteres de `ABCDEFGHJKMNPQRSTUVWXYZ23456789`; con `Create Variable` + función de texto aleatorio o un `Lambda`), `Edit Record` `estado = FINALIZADO`, `codigo_verificacion = código`, y un segundo `evento_tramite` con `actor_rol = SISTEMA`, `actor_nombre = "Sistema NotariaX"`, `estado_anterior = APROBADO`.
10. Response = `tramite` actualizado (`Get Record` de nuevo).

**Eventos y observaciones (11, 12):** mismas comprobaciones de dueño **o** rol `NOTARIO`; `Query All Records` filtrando por `procedure_id`, orden `created_at` ascendente.
**POST procedure (existente):** para que el historial nazca completo, agregar al final tres `Add Record` en `evento_tramite` (∅→BORRADOR "Trámite creado", BORRADOR→PENDIENTE_FIRMA, PENDIENTE_FIRMA→ENVIADO "Firmado: <mecanismo>") y guardar `estado = ENVIADO`. No cambia sus inputs ni su respuesta.
**Verificar (20):** sin Authentication. `Get Record` en `procedure` por `codigo_verificacion`; si no existe → 404. Response armada a mano solo con `codigo`, `valido = (estado == FINALIZADO)`, `estado`, `tipo_firma`, `fecha = updated_at`.

## 5. Cómo probar (Run & Debug)

1. Crear dos usuarios de prueba (ficticios, `@notariax.test`): uno con `role = CLIENTE` y otro con `role = NOTARIO`.
2. Con el cliente: `POST procedure` → `GET procedure/{id}/eventos` (3 eventos).
3. Con el cliente: `POST procedure/{id}/aprobar` → **403** (criterio de aceptación).
4. Con el notario: `tomar` → `observar` (2 textos) → con el cliente: `reenviar` → con el notario: `tomar` → `aprobar` → la respuesta trae `FINALIZADO` y `codigo_verificacion`.
5. Sin token: `GET verificar/{codigo}` → `valido: true`, sin datos personales.
6. Con el cliente: `cancelar` sobre un trámite `EN_REVISION` → 409.

## 6. Dónde lo usa la app

| Endpoint | Método del repositorio (`ProcedureRepositoryImpl`) |
|---|---|
| 11, 12 | `getEventos`, `getObservaciones` (detalle del trámite, F2-T5) |
| 13, 14 | `cancelar`, `reenviar` (acciones del cliente en el detalle) |
| 15–19 | `getBandejaNotario`, `tomar`, `aprobar`, `observar`, `rechazar` (pantallas del notario, Fase 5) |
| 20 | `verificar` (verificador, F6-T1) |
| 21 | `ApiService.getFormatos` (asistente, Fase 3) |

Pruebas: `ProcedureRepositorySeguimientoTest` (xano, con MockK) y `DemoCicloDeVidaTest` (demo).

---

# F2-T3 — Subida real de archivos · PENDIENTE DE CREAR EN XANO

Reglas acordadas por el equipo (02-12-2026): **solo PDF, JPG y PNG; máximo 5 MB por archivo y 3 por trámite**. La app ya las valida antes de enviar (`domain/ValidadorArchivos.kt`) y comprime las fotos de la cámara (lado mayor 2048 px, JPEG 80 %). El servidor debe validar lo mismo.
⚠️ Límites del plan gratuito de Xano para archivos: **no verificados**. Si son menores, bajar `MAX_BYTES` / `MAX_POR_TRAMITE` en `ValidadorArchivos` y la precondición de abajo.

**Tabla `documento`** — agregar columnas opcionales: `mime_type` (text), `tamano_bytes` (integer), `version` (integer, por defecto 1). `uri` pasa a guardar la URL del archivo en Xano.

| # | Método | Ruta | Auth | Body | Responde |
|---|---|---|---|---|---|
| 22 | POST | documento/archivo | 🔒 | multipart, campo `archivo` (tipo *file resource*) | `{ "url": "https://…/vault/…" }` |

Function stack:
1. Authentication activa. Input `archivo` de tipo **file resource**.
2. `Precondition`: `$input.archivo.mime` está en `application/pdf`, `image/jpeg`, `image/png` → si no, 400 "Solo se aceptan PDF, JPG y PNG".
3. `Precondition`: `$input.archivo.size <= 5242880` → si no, 400 "El archivo supera los 5 MB".
4. `Create Attachment` / `Create File Resource` (almacenamiento de Xano) con el archivo → variable `guardado`.
5. Response: `{ "url": guardado.url }` (o `guardado.path` armado con la URL del vault).

**Cómo lo usa la app (`ProcedureRepositoryImpl.createProcedure`):** primero sube cada archivo (si falla una subida, no se crea el trámite a medias), luego `POST procedure` y después `POST documento` con `uri = url`, `mime_type`, `tamano_bytes` y `version`. **Si este endpoint aún no existe (404), la app guarda la uri local como antes**, así que nada se rompe mientras el equipo lo crea. En `POST documento` conviene validar también que el trámite no tenga ya 3 documentos.

**Prueba de aceptación (cuando exista):** crear un trámite con un PDF desde el teléfono A (cliente) y abrirlo desde el teléfono B con la cuenta de notario: el documento se debe ver (visor F2-T4), porque la URL es del servidor y no del teléfono A.

---

# F3-T5 — Borradores y continuidad (ya incluido en `docs/prompt-xano-agent.md`, Parte 2)

El asistente "Nuevo trámite" guarda su avance en el teléfono (`filesDir/borrador_asistente.json`, se borra al cerrar sesión) y, **desde que los antecedentes están completos**, también en Xano. Así se puede continuar desde otro dispositivo ("Mis trámites" › Borradores › *Continuar borrador*).

| Paso | Llamada | Detalle |
|---|---|---|
| Primer guardado (al pasar del paso 2 al 3) | `POST procedure` con `estado = "BORRADOR"` | Además de los campos de siempre, `formato_id` y `datos_formato`. Xano registra 1 evento "Borrador creado". |
| Siguientes cambios de paso | `PATCH procedure/{id}` sin `estado` | Solo datos: rut, nombre_completo, tipo_persona, tipo_firma, direccion, representante, formato_id, datos_formato. |
| Al firmar | `GET procedure/{id}` → `PATCH {estado: "PENDIENTE_FIRMA"}` (con los datos) → `POST documento/archivo` + `POST documento` por cada archivo → `PATCH {estado: "ENVIADO", mecanismo_firma}` | Si el borrador ya estaba en PENDIENTE_FIRMA (un intento anterior quedó a medias) se salta el primer PATCH. Si ya no existe (404), la app crea el trámite con `POST procedure` como antes. |
| "Empezar de nuevo" | `DELETE procedure/{id}` | Solo borradores (409 en otro estado). |

`GET procedure` y `GET procedure/{id}` deben devolver `formato_id` y `datos_formato`: la app los usa para retomar el borrador con su formato. `datos_formato` se lee de forma tolerante (si viene vacío, como texto o nulo, se toma como sin datos).

Los documentos adjuntos **no** viajan con el borrador: se suben al firmar. Si se continúa desde otro dispositivo, se adjuntan de nuevo (el PDF del formato se genera solo).

Pruebas: `BorradorRepositorioTest` (xano, MockK), `BorradorTramiteTest` (ViewModel) y `DemoBorradoresTest` (demo).

---

# F3-T6 — Corrección tras observaciones (usa endpoints ya existentes)

En un trámite `OBSERVADO`, la pantalla "Corregir trámite" deja reemplazar documentos, editar datos y marcar cada observación como atendida; solo con todas atendidas se puede reenviar. Al reenviar, `ProcedureRepositoryImpl.reenviarCorregido` hace:

1. `GET procedure/{id}`: si ya no está `OBSERVADO`, se detiene (409).
2. Por cada documento reemplazado: `POST documento/archivo` (subida) → `DELETE documento/{documento_id}` del anterior → `POST documento` con `version = anterior + 1`. Se borra antes de adjuntar para no pasar del máximo de 3.
3. Si cambió algún dato: `PATCH procedure/{id}` sin `estado` (Xano lo permite en OBSERVADO).
4. `POST procedure/{id}/reenviar` con `comentario` = resumen de los cambios (ej. "Corregido por el cliente. Reemplazó «Anexo.pdf» por «Anexo firmado.pdf» (versión 2). Editó: Dirección. Observaciones atendidas: 2."). Ese texto queda en el evento OBSERVADO → ENVIADO: es lo que el notario lee para saber qué cambió.

No requiere cambios en Xano. Pruebas: `CorreccionTramiteViewModelTest`, `BorradorRepositorioTest` (casos `reenviarCorregido_*`) y `DemoCorreccionTest`.

---

# F3-T7 — Perfil

`GET auth/me` (ya pedido en `docs/prompt-xano-agent.md`) debe responder `id, name, apellidos, rut, email, role, tipo` (nunca `password`). La app lo usa en la pestaña Perfil (`AuthRepository.getPerfil`). Si `role` o `tipo` faltan, se muestran como Cliente / Persona natural. Las preferencias (tema, notificaciones, desbloqueo biométrico simulado) se guardan solo en el teléfono (DataStore), no en Xano.

---

# Prueba completa del workspace nuevo (03-12-2026) — `https://x8ki-letl-twmt.n7.xano.io/api:notariax`

Probado por API (script con pausas: el plan gratuito permite **10 peticiones cada 20 s**).

✅ Funciona: login de los 4 usuarios demo (clave `demo1234`); `auth/me` con `role` y `tipo`; 12 formatos con campos; `POST procedure` (queda ENVIADO con 3 eventos en orden); borrador (POST con `estado=BORRADOR`, PATCH, DELETE); documentos (POST, GET, DELETE en OBSERVADO, versión 2); ciclo notario completo (bandeja → tomar → observar → reenviar con observaciones resueltas → tomar → aprobar → FINALIZADO con `NX-…`); verificador público sin datos personales; 403 cliente aprobando; 404 trámite/código inexistente; 400 correo repetido en signup.

❌ Pendiente en Xano:
1. `POST documento/archivo` falla con `Unable to locate input: archivo.mime` (el input `archivo` debe ser de tipo *file resource*). Sin esto no se puede crear un trámite con documentos desde la versión xano.
2. Las reglas que bloquean un cambio (borrar un trámite no borrador, transición inválida) responden **200** con `{"payload": "...", "statement": "Throw Error"}`. Deben responder **400** con `message` (Xano no tiene 409). La app ya se defiende: no acepta un 200 sin trámite (`ServidorSinConfirmarException`) y muestra el `message` de un 400.
3. (Menor) `GET procedure` no trae `documentos` anidados; la app los pide al abrir el detalle.


---

# F5-T3 — Revisión del notario

`POST procedure/{id}/observar` acepta ahora un campo **opcional** `documentos`: lista del mismo largo que `observaciones` con el nombre del documento al que se refiere cada una (`null` = ninguno). Ejemplo: `{"observaciones": ["La página 2 no se lee", "Falta la fecha"], "documentos": ["poder.pdf", null]}`. Solo se envía si al menos una observación tiene documento.
- ✅ **Hecho en Xano (03-12-2026):** cada valor se guarda en `observacion.documento_nombre` (`""` si es `null` o no viene; `documento_id` queda en 0). Si `documentos` viene con un largo distinto al de `observaciones` responde **400** "La lista de documentos debe tener el mismo largo que las observaciones". Sin `documentos` funciona igual que antes.
- Verificado por API: largos distintos → 400 y el trámite sigue `EN_REVISION`; `["Poder simple.pdf", null]` → se guardan `"Poder simple.pdf"` y `""`; sin `documentos` → `""`; lista vacía sigue con 400. En el teléfono (versión xano) el cliente ve "Documento: Respaldo demo.pdf" bajo la observación en "Corregir trámite".

## Re-prueba del workspace nuevo (03-12-2026)
- ✅ Reglas de negocio responden **400** con `message` (DELETE de no borrador, cancelar un FINALIZADO).
- ✅ `GET procedure` trae `documentos` anidados.
- ❌ `POST documento/archivo` sigue con `Unable to locate input: archivo.mime` (500). La app envía el campo multipart `archivo`.


## Subida de archivos en el plan gratuito (03-12-2026) — ❓ decisión pendiente
Revisado en Run & Debug del workspace nuevo: en el plan **Free** de Xano, `Create Attachment` responde `ERROR_CODE_ACCESS_DENIED` ("Not supported. Please upgrade your Xano instance") y el input de archivo llega como un texto cifrado sin `name`, `size`, `type` ni `mime`. **`POST documento/archivo` no puede funcionar en este plan**, sin importar cómo se escriba. Es la decisión ❓ 5 del plan (límites del plan gratuito para archivos): opciones en el aviso al equipo.


---

# Archivos — opción A: base64 en la tabla `archivo` (03-12-2026, decidido por el equipo)

El plan Free no permite `Create Attachment`, así que los archivos se guardan como texto base64. `POST documento/archivo` (multipart) queda sin uso.

**Tabla `archivo`:** `id`, `created_at`, `user_id`, `nombre`, `mime_type`, `tamano_bytes`, `contenido` (base64).

| Endpoint | Auth | Cuerpo / respuesta | Errores |
|---|---|---|---|
| `POST archivo` | sí | `{nombre, mime_type, tamano_bytes, contenido}` → `{id, nombre, mime_type, tamano_bytes}` (sin contenido) | 400 tipo no permitido, vacío o > 2 MB |
| `GET archivo/{archivo_id}` | sí | `{id, nombre, mime_type, tamano_bytes, contenido}` | 403 si no es el dueño ni NOTARIO/ADMIN · 404 |

`POST documento`: máximo **4** documentos por trámite (3 del cliente + `Firma manuscrita.png`), 400 "Máximo 4 documentos por trámite".

**Cómo lo usa la app:** `ProcedureRepositoryImpl.subirOConservar` lee el archivo, rechaza más de 2 MB (`ArchivoMuyGrandeException`), lo sube con `POST archivo` y guarda en el documento `uri = "xano-archivo://{id}"` (`ArchivoServidor`). Uno que ya tiene esa uri no se vuelve a subir. Al abrirlo, `ArchivosAndroid.abrirLocal` lo descarga con `GET archivo/{id}` (decodifica base64) y lo deja en caché. Límite de la app bajado de 5 a 2 MB (`ValidadorArchivos.MAX_BYTES`); la firma manuscrita no cuenta para el máximo de 3.

**Probado por API (03-12-2026):** subida y descarga íntegra de 500 KB, 1 MB y 2 MB (≈2 s, 3,6 s y 6,2 s); el notario puede leer, otro cliente recibe 403; sin token 401; inexistente 404; `text/plain`, vacío y > 2 MB dan 400; el 5.º documento da 400.

---

## F4-T4 · Comprobante de firma (código NX y QR)

Al enviar un trámite firmado, la app muestra un **comprobante** con el código de verificación, su QR (generado en el teléfono con ZXing core, sin red ni cámara), un botón para compartir (solo código, tipo de firma y estado: **nunca** nombre, RUT ni documentos) y "Ver trámite". No hay endpoints nuevos: el comprobante usa el `procedure` que devuelven `POST procedure` y `POST procedure/{id}/enviar`.

- La app muestra el código solo si `codigo_verificacion` tiene la forma válida: `NX-` + 6 caracteres de `ABCDEFGHJKMNPQRSTUVWXYZ23456789`. Si viene vacío o con otra forma, el comprobante dice "Tu código de verificación se generará cuando el notario apruebe el trámite".
- En la versión demo el código nace al firmar y `aprobar` **conserva** ese mismo código al finalizar, así lo que el cliente compartió sirve en el verificador.

**Cambio sugerido en Xano (no rompe nada, pendiente de hacer y verificar):** visto por API el 03-12-2026, los trámites 6, 7 y 8 (OBSERVADO) ya traen un código antes de finalizar, pero con forma hexadecimal (ej. `NX-2101BE`, con 0 y 1), que el verificador de la app no acepta, y los finalizados traen otro código con la forma correcta. Para que el comprobante muestre el código en Xano:
1. En `POST procedure` (cuando se crea ENVIADO) y en `POST procedure/{id}/enviar`, generar el código con el alfabeto de arriba (no hexadecimal).
2. En `POST procedure/{id}/aprobar`, si el trámite ya tiene `codigo_verificacion` válido, **conservarlo**; solo generar uno nuevo si está vacío.
3. `verificar/{codigo}` sigue igual: `valido = (estado == FINALIZADO)`, así un código de un trámite aún en revisión responde `valido: false` con su estado.

---

## F5-T4 · Panel de administración (2 endpoints nuevos, pendientes de crear en Xano)

El inicio del usuario `ADMIN` es ahora un panel de solo lectura con tres pestañas: **Resumen** (métricas calculadas en la app con `domain/PanelAdmin.metricas`), **Formatos** (usa el `GET formatos` que ya existe) y **Usuarios**. No cambia ningún endpoint existente; se agregan dos:

| # | Método | Ruta | Auth | Respuesta |
|---|---|---|---|---|
| 21 | GET | admin/tramites | 🔒 solo `role = ADMIN` | lista de `procedure` de **todos** los usuarios, con los mismos campos que `GET procedure` (incluye `codigo_verificacion`, `created_at`, `updated_at`) |
| 22 | GET | admin/usuarios | 🔒 solo `role = ADMIN` | lista de `{ id, name, apellidos, email, role, tipo }`: **nunca** `password` ni `rut` |

**Cómo armarlos en Xano:** Authentication `user`; primer paso `Get Record` del usuario del token y, si `role != "ADMIN"`, `Precondition`/`Throw Error` con código **403** (no 200). Luego `Query All Records` en `procedure` (sin filtro) o en `user`; en `admin/usuarios`, en la Response elegir solo los 6 campos de la tabla de arriba.

**Qué muestra la app si faltan:** 404 → "El panel de administración aún no está publicado en el servidor (Xano)"; 403 → "Solo el administrador puede ver este panel". Cada pestaña muestra su propio error, así que la de Formatos funciona aunque las otras dos aún no existan.

**Métricas (calculadas en la app):** total, por estado (los 9), firmados por tipo de firma (sin borradores ni pendientes de firma), por revisar (ENVIADO + EN_REVISION), observados, finalizados, creados en los últimos 7 días, % de finalizados sobre cerrados (finalizado, rechazado, cancelado), tiempo promedio creación → finalización y monto referencial de los finalizados (precio referencial del tipo de firma; no son cobros reales).

---

## F6-T1 · Verificador de documentos (sin cambios en Xano)

La pantalla "Verificar documento" (pestaña del cliente y, sin sesión, desde el login) usa el endpoint público que ya existe, `GET verificar/{codigo}`: 200 con `{ codigo, valido, estado, tipo_firma, fecha }` o 404 si no existe (la app lo muestra como "Código no encontrado"). Para que un código del comprobante se pueda verificar en la versión xano hace falta el cambio de la Tarea 1 de `docs/PROMPT_XANO_PENDIENTES.md` (código válido desde que se firma y conservado al aprobar).

## F6-T2 y F6-T3: sin cambios en Xano

Los avisos de estado (F6-T2) usan `GET procedure` ya existente y el candado con huella simulada (F6-T3) es solo local. No requieren endpoints nuevos.

## F6-T4 · Multi-firmante para empresas (1 columna nueva, pendiente de crear en Xano)

Sin endpoints nuevos: se reutilizan `POST procedure`, `PATCH procedure/{id}` y `GET procedure/{id}`.

1. **Tabla `procedure`** → agregar la columna `firmantes` de tipo **JSON** (vacía por defecto). Guarda una lista:
   ```json
   [ { "nombre": "Socia Demo Uno", "correo": "socia.uno@notariax.test", "firmado_en": 1796300000000 },
     { "nombre": "Socio Demo Dos", "correo": "socio.dos@notariax.test", "firmado_en": null } ]
   ```
2. En **`POST procedure`** y **`PATCH procedure/{id}`**: agregar el input opcional `firmantes` (JSON) y guardarlo en el registro. En **`GET procedure`** y **`GET procedure/{id}`**: devolverlo (sale solo si el response es el registro completo).
3. Regla que debe validar el servidor (igual que la app): si `firmantes` tiene alguno con `firmado_en = null`, el trámite **no** puede pasar de `PENDIENTE_FIRMA` a `ENVIADO`.

Cómo lo usa la app (`ProcedureRepositoryImpl`):
- `enviarBorrador`: si hay firmantes sin firmar, hace `PATCH` con `firmantes` y `mecanismo_firma` y deja el trámite en `PENDIENTE_FIRMA`. **Mientras Xano no tenga la columna** (no la devuelve en la respuesta), la app envía el trámite igual (`ENVIADO`), para que nunca quede trabado.
- `firmarComoFirmante` (botón "Simular firma" del detalle): lee el trámite, marca `firmado_en` del firmante y hace `PATCH` con la lista; con el último firmante manda también `estado = ENVIADO`.
- No se envían correos: la invitación y la firma de cada firmante son simuladas (aviso "Simulación — MVP académico" en el detalle).

## F6-T5 · Descarga y compartir (sin cambios en Xano)

El PDF del documento finalizado (código NX y QR en el pie de cada página) se arma en el teléfono a partir del documento principal del trámite, que ya se baja con `GET archivo/{id}` (opción A). No requiere endpoints nuevos.
