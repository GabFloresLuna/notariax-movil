# Prompt para Xano: cambios pendientes de F4-T4 y F5-T4

Copiar el bloque de abajo en el asistente de IA de Xano (o seguirlo a mano). Detalle técnico en `docs/xano-endpoints.md`, secciones F4-T4 y F5-T4. Ninguno de estos cambios modifica los inputs ni la forma de las respuestas de los endpoints existentes.

```text
Trabajo en el workspace de NotariaX, grupo de API "notariax" (https://x8ki-letl-twmt.n7.xano.io/api:notariax). Es un MVP académico con datos 100 % ficticios. NO cambies los inputs ni la forma de la respuesta de ningún endpoint existente (auth/*, procedure, documento, formatos, verificar, notario/*), solo lo que se pide abajo.

Tablas que ya existen:
- user: id, name, apellidos, rut, email, password, role (enum CLIENTE, NOTARIO, ADMIN), tipo (PERSONA o EMPRESA).
- procedure: id, user_id, estado (BORRADOR, PENDIENTE_FIRMA, ENVIADO, EN_REVISION, OBSERVADO, APROBADO, FINALIZADO, RECHAZADO, CANCELADO), tipo_firma, codigo_verificacion (text, único, opcional), created_at, updated_at y el resto de campos actuales.
- evento_tramite: historial de cambios de estado.

TAREA 1 · Código de verificación válido desde que se firma
El código público tiene la forma "NX-" seguido de exactamente 6 caracteres tomados SOLO de este alfabeto: ABCDEFGHJKMNPQRSTUVWXYZ23456789 (sin 0, O, 1, I ni L). Hoy algunos trámites reciben códigos hexadecimales como "NX-2101BE", que la app rechaza; eso hay que corregirlo.
1. Crea una función reutilizable "generar_codigo_nx" que arme "NX-" + 6 caracteres aleatorios de ese alfabeto y repita (máximo 5 intentos) si ya existe otro procedure con ese codigo_verificacion.
2. POST procedure: si el registro se crea con estado distinto de BORRADOR (normalmente ENVIADO), guarda codigo_verificacion = generar_codigo_nx(). Si es BORRADOR, déjalo vacío.
3. POST procedure/{procedure_id}/enviar: si el trámite no tiene un codigo_verificacion con el formato válido (regex ^NX-[ABCDEFGHJKMNPQRSTUVWXYZ23456789]{6}$), asígnale uno nuevo con generar_codigo_nx() en el mismo Edit Record que lo deja ENVIADO.
4. POST procedure/{procedure_id}/aprobar: ya no generes siempre un código nuevo. Si el trámite ya tiene un codigo_verificacion con el formato válido, CONSÉRVALO; solo si está vacío o es inválido, genera uno con generar_codigo_nx(). Todo lo demás de aprobar queda igual (evento APROBADO, estado FINALIZADO, segundo evento con actor_rol = SISTEMA y actor_nombre = "Sistema NotariaX").
5. Migración única (opcional pero recomendada): a los procedure con estado distinto de FINALIZADO cuyo codigo_verificacion no esté vacío y NO cumpla el formato válido, asígnales un código nuevo con generar_codigo_nx(). No toques los FINALIZADO.
6. GET verificar/{codigo} queda igual: valido = (estado == FINALIZADO); para un trámite aún en revisión responde valido = false con su estado.

TAREA 2 · Dos endpoints nuevos para el panel de administración (solo lectura)
Ambos con Authentication de la tabla user. Primer paso en los dos: Get Record del user con id = $auth.id; si su role no es "ADMIN", corta con un error 403 (Precondition con tipo "accessdenied"), nunca con una respuesta 200.
1. GET admin/tramites: Query All Records de procedure SIN filtrar por usuario (todos los trámites de todos), ordenados por created_at descendente. Devuelve cada procedure con los MISMOS campos que devuelve hoy GET procedure (incluidos codigo_verificacion, created_at y updated_at en milisegundos).
2. GET admin/usuarios: Query All Records de user, ordenados por id. En la respuesta incluye SOLO estos campos: id, name, apellidos, email, role, tipo. Nunca devuelvas password ni rut.

PRUEBAS (respeta el límite del plan gratis: 10 peticiones cada 20 segundos)
Usuarios de prueba, clave demo1234: cliente.demo@notariax.test, empresa.demo@notariax.test, notario.demo@notariax.test, admin.demo@notariax.test.
1. Login como admin.demo → GET admin/tramites responde 200 con todos los trámites; GET admin/usuarios responde 200 con los 4 usuarios y sin password ni rut.
2. Login como cliente.demo → GET admin/tramites y GET admin/usuarios responden 403.
3. Como cliente.demo, crea un procedure (POST procedure) → la respuesta trae codigo_verificacion con el formato válido.
4. GET verificar/{ese código} sin token → valido = false y estado ENVIADO.
5. Como notario.demo: POST procedure/{id}/tomar y luego POST procedure/{id}/aprobar → estado FINALIZADO y el MISMO codigo_verificacion del paso 3.
6. GET verificar/{ese código} → valido = true.
```

Al terminar, avisar al agente para que lo verifique por API desde la app (flavor `xano`).
