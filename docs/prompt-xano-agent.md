# Prompt para Xano Agent — NotariaX (workspace nuevo)

**Cómo usarlo:** pega cada parte por separado en Xano Agent, en orden (1 → 2 → 3 → 4). Revisa y publica lo que genere antes de pasar a la siguiente. Al final, revisa la sección "Verificación" y entrega al agente de Claude la nueva URL base del API group.

---

## PARTE 1 — Base de datos y autenticación

```
Estoy construyendo el backend de "NotariaX", una app Android de trámites notariales (MVP académico, solo datos ficticios). Workspace nuevo y vacío. Usa EXACTAMENTE los nombres de tablas, campos y valores que indico (minúsculas y guion bajo); la app ya está programada con ellos. No agregues campos extra salvo id y created_at, que Xano crea solo. created_at y updated_at deben ser de tipo timestamp (la app los lee como milisegundos epoch).

Crea un único API group llamado "notariax". TODOS los endpoints (los de auth y los demás) deben estar en ese mismo grupo, porque la app usa una sola URL base.

NO crees endpoints CRUD automáticos para las tablas (ni GET/POST/PATCH/DELETE genéricos de user, procedure, documento, etc.): crea SOLO los endpoints que te indico, con las reglas de permisos que te indico. Un CRUD automático sin autenticación expondría datos de otros usuarios.

TABLAS:

1) user (tabla de autenticación)
- name: text
- apellidos: text
- rut: text
- email: email, único
- password: password
- role: enum ["CLIENTE","NOTARIO","ADMIN"], por defecto "CLIENTE"
- tipo: enum ["PERSONA","EMPRESA"], por defecto "PERSONA"

2) formato
- codigo: text, único
- nombre: text
- categoria: text
- descripcion: text
- campos: json
- tipos_firma_permitidos: json (lista de textos, ej. ["Simple","Avanzada","Notariada"])
- precio_referencia: integer

3) procedure
- user_id: referencia a user
- rut: text
- nombre_completo: text
- tipo_persona: text ("Persona natural" o "Empresa", exactamente así)
- tipo_firma: text ("Simple", "Avanzada" o "Notariada")
- estado: enum ["BORRADOR","PENDIENTE_FIRMA","ENVIADO","EN_REVISION","OBSERVADO","APROBADO","FINALIZADO","RECHAZADO","CANCELADO"], por defecto "ENVIADO"
- direccion: text, opcional
- representante: text, opcional
- mecanismo_firma: text, opcional
- codigo_verificacion: text, opcional, con índice único (formato "NX-" + 6 caracteres)
- formato_id: referencia a formato, opcional
- datos_formato: json, opcional
- notario_id: referencia a user, opcional
- updated_at: timestamp

4) documento
- procedure_id: referencia a procedure
- nombre: text
- uri: text (guarda la URL del archivo en Xano)
- mime_type: text, opcional
- tamano_bytes: integer, opcional
- version: integer, por defecto 1

5) evento_tramite
- procedure_id: referencia a procedure
- actor_id: referencia a user, opcional (vacío cuando es el sistema)
- actor_rol: text ("CLIENTE","NOTARIO","ADMIN" o "SISTEMA")
- actor_nombre: text
- estado_anterior: text, opcional (vacío en el evento de creación)
- estado_nuevo: text
- comentario: text, opcional

6) observacion
- procedure_id: referencia a procedure
- autor_id: referencia a user
- documento_id: referencia a documento, opcional
- documento_nombre: text, opcional
- texto: text
- resuelta: boolean, por defecto false

ENDPOINTS DE AUTENTICACIÓN (en el grupo "notariax"):

- POST auth/signup — sin autenticación. Inputs: name, apellidos, rut, email, password. Crea el usuario con role = "CLIENTE" SIEMPRE, fijado en el servidor; NO aceptes "role" como input. Si el email ya existe, error 400 con mensaje en español. Responde { "authToken": "..." }.
- POST auth/login — sin autenticación. Inputs: email, password. Responde { "authToken": "..." }. Credenciales incorrectas: error 401 con mensaje en español.
- GET auth/me — autenticado. Responde el usuario dueño del token con SOLO: id, name, apellidos, rut, email, role, tipo (nunca password).
- POST auth/recover — sin autenticación. Input: email. Responde siempre { "mensaje": "Si el correo existe, recibirás instrucciones" }, exista o no el correo (no revelar si existe). No envía correos.

Los tokens de signup y login deben durar 7 días (604800 segundos).
Todos los mensajes de error deben ir en español en el campo "message".
```

---

## PARTE 2 — Funciones reutilizables y endpoints del cliente

```
Continúa en el mismo workspace y en el API group "notariax". Todos los endpoints de esta parte requieren autenticación con la tabla user (header Authorization: Bearer <authToken>).

FUNCIONES REUTILIZABLES (Library → Functions):

1) validar_transicion(estado_actual, estado_nuevo)
Permite SOLO estas transiciones; cualquier otra lanza error 409 con message en español del tipo "Un trámite en <estado_actual> no puede pasar a <estado_nuevo>":
- BORRADOR → PENDIENTE_FIRMA
- PENDIENTE_FIRMA → ENVIADO
- ENVIADO → EN_REVISION
- EN_REVISION → APROBADO
- APROBADO → FINALIZADO
- EN_REVISION → OBSERVADO
- OBSERVADO → ENVIADO
- EN_REVISION → RECHAZADO
- BORRADOR, PENDIENTE_FIRMA o ENVIADO → CANCELADO

2) registrar_evento(procedure_id, actor_id, actor_rol, actor_nombre, estado_anterior, estado_nuevo, comentario)
Agrega un registro en evento_tramite con esos valores.

REGLAS COMUNES:
- "Dueño" significa procedure.user_id == id del usuario autenticado.
- Si el trámite no existe, o el cliente no es su dueño: error 404.
- Si el rol del usuario no corresponde a la acción: error 403 (access denied).
- Todo cambio de estado: llama a validar_transicion, actualiza procedure.estado y procedure.updated_at = ahora, y llama a registrar_evento con actor_id = usuario autenticado, actor_rol = su role y actor_nombre = su name.
- Cuando un endpoint responde un "procedure", devuelve el registro completo y actualizado con todos sus campos (incluidos codigo_verificacion y updated_at).

ENDPOINTS DEL CLIENTE:

1) GET procedure
Trámites del usuario autenticado (user_id = auth id), ordenados por created_at descendente. Agrega a cada trámite un addon "documentos" con la lista de sus documentos (id, nombre, uri, mime_type, tamano_bytes, version). Todo en una sola respuesta.

2) GET procedure/{procedure_id}
Un trámite del usuario (filtrar por id Y por user_id). Si el usuario tiene role NOTARIO, puede ver cualquier trámite (lo necesita para revisarlo). Si no existe o no tiene acceso: 404.

3) POST procedure
Inputs: rut, nombre_completo, tipo_persona, tipo_firma (obligatorios); direccion, representante, mecanismo_firma (opcionales, text); formato_id (opcional, integer); datos_formato (opcional, json); estado (opcional, text: solo se acepta "BORRADOR"; cualquier otro valor se ignora).
- Si estado == "BORRADOR": crea el trámite con user_id = auth id, estado = "BORRADOR" y updated_at = ahora, y registra UN evento: estado_anterior vacío → BORRADOR, comentario "Borrador creado". (Lo usa el guardado automático del asistente.)
- En cualquier otro caso: crea el trámite con user_id = auth id, estado = "ENVIADO" y updated_at = ahora. Después registra TRES eventos, en este orden:
  a) estado_anterior vacío → BORRADOR, comentario "Trámite creado"
  b) BORRADOR → PENDIENTE_FIRMA
  c) PENDIENTE_FIRMA → ENVIADO, comentario "Firmado: <mecanismo_firma>" (o "Firmado" si viene vacío)
Responde el trámite creado.

4) PATCH procedure/{procedure_id}
Solo el dueño (404 si no) y solo role CLIENTE (403 si no). Solo si el estado actual es BORRADOR, PENDIENTE_FIRMA u OBSERVADO; si no, 409. Permite editar rut, nombre_completo, tipo_persona, tipo_firma, direccion, representante, mecanismo_firma, formato_id y datos_formato.
Si viene "estado", SOLO se aceptan estas dos transiciones del cliente: BORRADOR → PENDIENTE_FIRMA y PENDIENTE_FIRMA → ENVIADO (cualquier otra: 409; en particular OBSERVADO → ENVIADO solo se hace con "reenviar"). Valida con validar_transicion y registra el evento; en PENDIENTE_FIRMA → ENVIADO el comentario es "Firmado: <mecanismo_firma>". Actualiza updated_at.

5) DELETE procedure/{procedure_id}
Solo el dueño (404 si no) y solo si el estado es BORRADOR (si no, 409 "Solo se pueden eliminar borradores; usa cancelar"). Así nunca se pierde el historial de un trámite enviado. Borra antes sus documentos y eventos, y luego el trámite.

6) POST documento
Inputs: procedure_id (integer), nombre, uri (obligatorios); mime_type, tamano_bytes, version (opcionales). Verifica que el trámite sea del usuario (si no, 404). Solo si el trámite está en BORRADOR, PENDIENTE_FIRMA, ENVIADO u OBSERVADO (la app adjunta los documentos justo después de crear el trámite, ya en ENVIADO); si no, 409 "El trámite ya no admite documentos". Si el trámite ya tiene 3 documentos: error 400 "Máximo 3 documentos por trámite". Crea y responde el documento.

7) GET documento
Input por query: procedure_id. El usuario debe ser dueño del trámite o tener role NOTARIO; si no, 404. Responde la lista de documentos del trámite.

8) DELETE documento/{documento_id}
Solo el dueño del trámite del documento (404 si no) y solo si el trámite está en BORRADOR, PENDIENTE_FIRMA u OBSERVADO (si no, 409). Borra el registro.

9) POST procedure/{procedure_id}/cancelar
Body: { "comentario": text opcional }. Solo el dueño (404 si no) y solo role CLIENTE (403 si no). Transición a CANCELADO (validar_transicion decide si se permite). Responde el trámite.

10) POST procedure/{procedure_id}/reenviar
Body: { "comentario": text opcional }. Solo el dueño, role CLIENTE. Transición OBSERVADO → ENVIADO. Antes de cambiar el estado, marca resuelta = true en todas las observaciones del trámite. Responde el trámite.

11) GET procedure/{procedure_id}/eventos
El usuario debe ser dueño del trámite o NOTARIO (si no, 404). Lista de evento_tramite del trámite, ordenada por created_at ascendente.

12) GET procedure/{procedure_id}/observaciones
Mismo permiso que eventos. Lista de observacion del trámite, ordenada por created_at ascendente.

13) GET formatos
Lista de todos los registros de formato.
```

---

## PARTE 3 — Notario, subida de archivos y verificador público

```
Continúa en el mismo workspace y API group "notariax". Usa las funciones validar_transicion y registrar_evento y las reglas comunes ya creadas.

ENDPOINTS DEL NOTARIO (autenticados; si el usuario no tiene role = "NOTARIO", error 403):

1) GET notario/bandeja
Todos los trámites (de cualquier usuario) con estado ENVIADO, EN_REVISION u OBSERVADO, ordenados por created_at ascendente (los más antiguos primero). Incluye el addon "documentos" igual que en GET procedure. Una sola respuesta.

2) POST procedure/{procedure_id}/tomar
Sin body. Transición ENVIADO → EN_REVISION. Además fija notario_id = id del notario autenticado. Responde el trámite.

3) POST procedure/{procedure_id}/aprobar
Body: { "comentario": text opcional }.
  a) Transición EN_REVISION → APROBADO con evento del notario.
  b) Genera codigo_verificacion = "NX-" + 6 caracteres aleatorios tomados de "ABCDEFGHJKMNPQRSTUVWXYZ23456789"; si ya existe en otro trámite, genera otro.
  c) Transición APROBADO → FINALIZADO, guardando codigo_verificacion, con un segundo evento: actor_id vacío, actor_rol = "SISTEMA", actor_nombre = "Sistema NotariaX", estado_anterior = "APROBADO", estado_nuevo = "FINALIZADO".
  Responde el trámite en estado FINALIZADO con su codigo_verificacion.

4) POST procedure/{procedure_id}/observar
Body: { "observaciones": lista de textos }. Si la lista viene vacía o falta: error 400 "Debe agregar al menos una observación". Por cada texto, crea un registro en observacion con autor_id = notario autenticado y resuelta = false. Transición EN_REVISION → OBSERVADO; el comentario del evento es la cantidad de observaciones (ej. "2 observaciones"). Responde el trámite.

5) POST procedure/{procedure_id}/rechazar
Body: { "comentario": text }. Si el comentario está vacío: error 400 "El motivo del rechazo es obligatorio". Transición EN_REVISION → RECHAZADO, con el motivo como comentario del evento. Responde el trámite.

SUBIDA DE ARCHIVOS (autenticado):

6) POST documento/archivo
Input "archivo" de tipo file resource (multipart/form-data).
- Solo acepta application/pdf, image/jpeg e image/png; si no: 400 "Solo se aceptan PDF, JPG y PNG".
- Tamaño máximo 5242880 bytes (5 MB); si lo supera: 400 "El archivo supera los 5 MB".
- Guarda el archivo en el almacenamiento de Xano con Create Attachment Metadata (acceso público).
- Responde SOLO { "url": "<URL pública del archivo guardado>" }.
No crea el registro en documento; la app llama después a POST documento con esa url.

VERIFICADOR PÚBLICO (SIN autenticación):

7) GET verificar/{codigo}
Busca el trámite por codigo_verificacion. Si no existe: error 404 con message "Código no encontrado".
Responde SOLO estos campos, armados a mano:
{ "codigo": codigo_verificacion, "valido": true si estado == "FINALIZADO" si no false, "estado": estado, "tipo_firma": tipo_firma, "fecha": updated_at }
NUNCA devuelvas nombre, rut, dirección, representante, user_id ni documentos.
```

---

## PARTE 4 — Datos de prueba (todo ficticio)

```
En el mismo workspace, agrega estos registros a la tabla formato (todo ficticio, para una demo):

1. codigo DJ-SIMPLE, nombre "Declaración jurada simple", categoria "Personal", tipos_firma_permitidos ["Simple","Avanzada","Notariada"], precio_referencia 2990
2. codigo PODER-SIMPLE, nombre "Poder simple", categoria "Personal", ["Simple","Avanzada","Notariada"], 2990
3. codigo AUT-VIAJE, nombre "Autorización de viaje de menor", categoria "Personal", ["Notariada"], 6990
4. codigo DECL-RESIDENCIA, nombre "Declaración de residencia", categoria "Personal", ["Simple","Avanzada"], 2990
5. codigo ARRIENDO, nombre "Contrato de arriendo", categoria "Arriendo", ["Avanzada","Notariada"], 3990
6. codigo TERMINO-ARRIENDO, nombre "Término de contrato de arriendo", categoria "Arriendo", ["Avanzada","Notariada"], 3990
7. codigo PROMESA-CV, nombre "Promesa de compraventa", categoria "Arriendo", ["Notariada"], 6990
8. codigo CONTRATO-TRABAJO, nombre "Contrato de trabajo", categoria "Laboral", ["Simple","Avanzada"], 2990
9. codigo ANEXO-CONTRATO, nombre "Anexo de contrato", categoria "Laboral", ["Simple","Avanzada"], 2990
10. codigo FINIQUITO, nombre "Finiquito", categoria "Laboral", ["Avanzada","Notariada"], 3990
11. codigo ACTA-DIRECTORIO, nombre "Acta de sesión de directorio", categoria "Empresa", ["Avanzada","Notariada"], 3990
12. codigo PODER-EMPRESA, nombre "Poder especial empresa", categoria "Empresa", ["Notariada"], 6990

Para cada uno: descripcion de una línea, y "campos" como lista JSON de 3 a 6 objetos { "clave", "etiqueta", "tipo" (TEXTO, RUT, FECHA, MONTO o SELECCION), "obligatorio": true/false, "opciones": lista de textos (solo cuando tipo es SELECCION; si no, omitir) }. Las claves en minúsculas con guion bajo (ej. "rut_mandante", "fecha_inicio").
```

**Usuarios de prueba (hazlo a mano, no con la IA):**
1. En *Run & Debug* de `POST auth/signup`, crea `cliente.demo@notariax.test`, `empresa.demo@notariax.test`, `notario.demo@notariax.test` y `admin.demo@notariax.test`, con nombres y RUT ficticios (RUT con dígito verificador válido pero inventado) y la misma clave que usa el flavor demo: `demo1234`.
2. En **Database → user**, cambia a mano el `role` del notario a `NOTARIO` y el del admin a `ADMIN`, y el `tipo` de `empresa.demo` a `EMPRESA`.
3. Anota las contraseñas en el README.

---

## Verificación (antes de conectar la app)

En *Run & Debug*:
1. Login como cliente → `POST procedure` → `GET procedure/{id}/eventos` devuelve 3 eventos.
2. Como cliente: `POST procedure/{id}/aprobar` → **403**.
3. Como notario: `tomar` → `observar` (2 textos) → como cliente: `reenviar` → como notario: `tomar` → `aprobar` → la respuesta tiene `FINALIZADO` y `codigo_verificacion`.
4. Sin token: `GET verificar/{codigo}` → `valido: true`, sin nombre ni RUT.
5. Como cliente: `cancelar` un trámite `EN_REVISION` → **409**.
6. Con un segundo cliente: `GET procedure/{id}` del primero → **404**.
7. `POST auth/signup` enviando `"role": "NOTARIO"` → el usuario se crea como `CLIENTE`.
8. `POST documento/archivo` con un PDF de prueba → devuelve `url`, y la URL abre el archivo.
9. Como cliente: `DELETE procedure/{id}` de un trámite `ENVIADO` → **409**; `POST procedure` con `"estado": "BORRADOR"` → queda en `BORRADOR` con 1 evento.
10. Como cliente: `PATCH procedure/{id}` con `"estado": "EN_REVISION"` → **409**.
11. En la lista de endpoints del grupo `notariax` NO hay endpoints CRUD automáticos de las tablas (por ejemplo `GET user`).

**Después:** copia la URL base del API group `notariax` (formato `https://xxxx.xano.io/api:XXXXXXXX/`) y exporta el Swagger/OpenAPI. Pásale ambos al agente de Claude para que actualice la app (flavor `xano`).
