# Guion del video para el cliente — NotariaX Móvil

**Para quién:** el equipo de NotariaX, que verá el video sin nadie al lado que explique. Todo tiene que entenderse con la imagen, la voz y los rótulos.
**Duración objetivo:** 4 min 30 s – 5 min.
**Formato:** vertical 9:16 (1080 × 2400, como la pantalla del teléfono) o, si se exporta en horizontal 16:9, el teléfono al centro sobre fondo `#0A0A0A` con los rótulos a los lados.
**Idea que se repite:** *el cliente siempre sabe en qué va su trámite, el notario recibe trámites completos y todo queda trazable.*

Este guion es distinto al de la presentación en vivo ([`guion-presentacion.md`](guion-presentacion.md)):

- **Se graba por escenas** (un clip por escena) y después se edita: los inicios de sesión, los tiempos de espera y los errores de tipeo **se cortan**.
- **Hablan tres personas, con cámara:** Daniel, Gabo y Javier. Cada uno graba su cara y su voz leyendo sus escenas (ver «Reparto» y la sección 3). Unas 140 palabras por minuto.
- **Lo edita un agente:** las escenas del teléfono se graban con un registro de cada toque (segundo exacto), y todo se describe en `proyecto-video.json` (las instrucciones de edición están en `EDICION.md`, dentro de esa misma carpeta). Las escenas del teléfono ya están grabadas (06-12-2026) en `C:\Users\danie\Videos\NotariaX-video\`, fuera del repositorio por su peso.
- **Los rótulos** (textos sobre la imagen) reemplazan a lo que en vivo explicaría el presentador.
- Se le habla a NotariaX: «sus clientes», «su notario», «su notaría».

## Reparto

| Persona | Papel en el video | Escenas |
|---|---|---|
| Daniel | Presenta: abre con el problema, muestra la verificación y cierra | 1, 7 y 8 |
| Gabo | Cuenta el lado del cliente | 2, 3 y 5 |
| Javier | Cuenta el lado del notario | 4 y 6 |

En la portada y el cierre aparecen los tres juntos o uno tras otro (cada uno dice su nombre y «del equipo NotariaX Móvil»). En el resto, la cara de quien habla va en un recuadro pequeño junto a la pantalla del teléfono.

---

## 1. Antes de grabar

### En el teléfono

- [ ] Versión demo recién instalada (`./gradlew installDemoDebug`) y abierta desde cero, para que los datos demo partan limpios. **No cerrar la app entre escenas**: los cambios de la demo se pierden.
- [ ] Tema **oscuro** (Perfil → Preferencias → Tema → Oscuro).
- [ ] «No molestar» activado, batería cargada, sin notificaciones en la barra.
- [ ] Mostrar los toques en pantalla: `adb shell settings put system show_touches 1` (al terminar, volver a `0`).
- [ ] Tamaño de fuente normal (la grabación debe verse igual que en las capturas).

### Datos que se escriben (todos ficticios)

| Campo | Valor |
|---|---|
| Usuarios (clave `demo1234`) | `cliente.demo@notariax.test`, `notario.demo@notariax.test` |
| Nombre / Apellido | Valentina / Ficticia |
| Nombre del declarante | Valentina Ficticia |
| RUT (primero el malo, después el bueno) | `12345678-0` → `12345678-5` |
| Hecho que declara | Vivo en Calle Inventada 123, Ciudad Demo |
| Fecha | 01-12-2026 |
| Observación del notario | Falta indicar la comuna del domicilio declarado |
| Código falso para verificar | `NX-ZZZZZZ` |

### Cómo se graba

Cada escena es un archivo aparte: `escena-01.mp4`, `escena-02.mp4`, … Se graba con `adb shell screenrecord` (sin audio, máximo 3 minutos por archivo) o con la duplicación de pantalla de Android Studio. **Cambiar de usuario se hace con la grabación detenida**, así no hay que recortarlo.

---

## 2. Escenas

Los tiempos son del video ya editado. Lo que está entre comillas en «Voz» se lee tal cual.

### Escena 0 — Portada (0:00 – 0:08)

- **Imagen:** fondo negro, logo de NotariaX en dorado. Sin teléfono.
- **Rótulo:** «NotariaX Móvil — Trámites notariales digitales, de principio a fin, desde el teléfono».
- **Voz:** —
- **Música:** suave, entra aquí y baja de volumen cuando empieza la voz.

### Escena 1 — El problema (0:08 – 0:35) · `escena-01.mp4`

- **Se graba:** abrir la app → splash → las 3 páginas de bienvenida con «Siguiente» → pantalla de inicio de sesión.
- **Rótulo:** «Todos los datos de este video son ficticios. Firmas, validación de identidad y pagos están simulados.»
- **Voz (Daniel):**
  > «Hoy, un trámite notarial obliga a ir y volver entre el computador, el correo y la notaría. El cliente no sabe en qué va su trámite ni qué tiene que corregir, y el notario recibe solicitudes incompletas.
  > NotariaX Móvil lleva todo el trámite al teléfono: crearlo, firmarlo, revisarlo, corregirlo y verificarlo.»

### Escena 2 — El cliente crea su trámite (0:35 – 1:35) · `escena-02.mp4`

- **Se graba:** iniciar sesión como cliente → **Inicio** (recuadro «Requiere tu atención» y contadores) → botón central **+** → «Usar un formato» → mostrar el buscador → «Declaración jurada simple» → «Continuar» → en **Datos**, escribir el RUT malo y tocar «Continuar» (aparece «El dígito verificador no corresponde») → corregirlo → completar el resto → «Continuar» → **Docs** → «Continuar» → **Firma**: «Firma notariada» → «Continuar» → **Resumen**: marcar la declaración → «Ir a firmar».
- **En edición:** cortar el inicio de sesión (que el clip parta en el Inicio) y acelerar al doble la escritura de los campos largos.
- **Rótulos:** «Asistente de 5 pasos» (al entrar al asistente) · «El RUT se valida al escribirlo» (al aparecer el error) · «Tres niveles de firma» (en el paso Firma).
- **Voz (Gabo):**
  > «Al entrar, su cliente ve primero lo que necesita de él.
  > Para un trámite nuevo, puede subir su documento o partir de un formato. Un asistente lo guía en cinco pasos y siempre muestra en cuál va.
  > Si escribe mal un RUT, la app lo detecta al instante. Un dato mal escrito ya no llega al notario: menos trámites devueltos.
  > Si se corta la conexión, el borrador se guarda solo.
  > Elige el tipo de firma —simple, avanzada o notariada— y revisa el resumen antes de firmar.»

### Escena 3 — Valida su identidad y firma (1:35 – 2:15) · `escena-03.mp4`

- **Se graba:** «Comenzar validación» → la guía → «Simular verificación exitosa» → «Continuar a la firma» → firmar con el dedo → «Firmar y enviar» → comprobante «¡Trámite firmado y enviado!» con el código NX → bajar → «Activar avisos».
- **En edición:** cortar la espera de la guía de validación (dejar 1–2 segundos). Hacer zoom al código NX del comprobante.
- **Rótulos:** «Validación simulada: la app no captura ni guarda rostro ni huella» · «Código de verificación único» (sobre el código NX).
- **Voz (Gabo):**
  > «La firma notariada exige validar la identidad. En esta demo está simulada, con un aviso visible; la app está preparada para conectarse a un proveedor acreditado.
  > Su cliente firma con el dedo y recibe al momento un comprobante con un código único. Y la app le avisará cuando el notario revise su trámite.»

### Escena 4 — El notario revisa y observa (2:15 – 3:00) · `escena-04.mp4`

- **Antes de grabar (sin grabar):** cerrar sesión y entrar como notario.
- **Se graba:** **Bandeja de revisión** (contadores, filtros y avisos «prioritario») → abrir el trámite de Valentina Ficticia → «Comenzar revisión» → mostrar antecedentes, el PDF y el checklist → «Devolver con observaciones» → escribir la observación → «Enviar observaciones al cliente» → estado **Observado**.
- **Rótulo de transición (1 s):** «Del otro lado: el notario».
- **Rótulos:** «Ordenado por antigüedad» · «Checklist obligatorio».
- **Voz (Javier):**
  > «Del otro lado, el notario trabaja con una bandeja ordenada por antigüedad: lo que lleva más días esperando aparece marcado.
  > Revisa los antecedentes y el documento con un checklist. Si falta algo, devuelve el trámite con una observación concreta, y el cliente sabe exactamente qué corregir.»

### Escena 5 — El cliente corrige y reenvía (3:00 – 3:35) · `escena-05.mp4`

- **Antes de grabar:** cerrar sesión y entrar como cliente.
- **Se graba:** **Inicio** con el trámite en «Requiere tu atención» → abrirlo → «Corregir y reenviar» → leer la observación → «Marcar como atendida» → «Reenviar al notario» → estado **Enviado** → abrir **Historial**.
- **Rótulos:** «Aviso inmediato al cliente» · «Historial con fecha, hora y responsable».
- **Voz (Gabo):**
  > «Su cliente no tiene que adivinar: la app le muestra que hay algo pendiente. Atiende cada observación y reenvía; no puede reenviar si deja alguna sin atender.
  > Cada paso queda en el historial, con fecha, hora y quién lo hizo. Trazabilidad completa, algo que hoy se pierde entre correos.»

### Escena 6 — El notario aprueba (3:35 – 3:55) · `escena-06.mp4`

- **Antes de grabar:** cerrar sesión y entrar como notario.
- **Se graba:** abrir el trámite → «Comenzar revisión» → marcar los 5 puntos del checklist (el botón pasa de «Aprobar (faltan 5 puntos)» a «Aprobar») → «Aprobar» → confirmar → **Finalizado**.
- **En edición:** acelerar el marcado del checklist.
- **Voz (Javier):**
  > «Con todo en orden, el notario completa el checklist y aprueba. El trámite queda finalizado y su código pasa a validar el documento.»

### Escena 7 — Cualquiera verifica el documento (3:55 – 4:35) · `escena-07.mp4`

- **Antes de grabar:** cerrar sesión y entrar como cliente.
- **Se graba:** «Mis trámites» → «Finalizados» → abrir el trámite → «Descargar documento» → «Descargas» → «Guardar» → abrir el PDF (datos, firma dibujada y, al pie, sello con código NX y QR) → volver a la app → cerrar sesión → «Verificar un documento» → escribir el código → «Verificar» → **Documento válido** → probar `NX-ZZZZZZ` → «Código no encontrado».
- **En edición:** cortar el cierre de sesión. Zoom al QR del PDF.
- **Rótulos:** «Sello, código y QR en el documento» · «Verificación sin cuenta» · «Un código falso no pasa».
- **Voz (Daniel):**
  > «El documento final lleva el sello de NotariaX, el código y un QR.
  > Cualquier persona, sin tener cuenta, puede comprobar que es auténtico. Por privacidad solo se muestra el estado, el tipo de firma y la fecha; nunca nombres ni RUT. Y un código falso, simplemente, no pasa.»

### Escena 8 — Cierre (4:35 – 5:00)

- **Imagen:** fondo negro. Los tres beneficios aparecen uno a uno en dorado. Al final, el logo.
- **Rótulos:**
  1. «Menos idas y vueltas»
  2. «Menos errores»
  3. «Todo trazable»
  4. «Próximos pasos: firma electrónica avanzada real, notificaciones push y publicación en Google Play».
- **Voz (Daniel):**
  > «NotariaX Móvil funciona en teléfonos y tablets, y está lista para conectarse a sus sistemas y a un proveedor de firma acreditado.
  > Menos idas y vueltas, menos errores y todo trazable. NotariaX Móvil.»

---

## 3. Grabar las caras y las voces

- **Un archivo por persona y escena:** `voz-<persona>-escena-NN.mp4` (por ejemplo `voz-gabo-escena-02.mp4`). Si una toma sale mal, grabar otra y llamarla `...-toma2.mp4`; el agente usa la última.
- **Cámara:** horizontal, a la altura de los ojos, cara centrada con espacio sobre la cabeza, luz de frente (una ventana delante, nunca detrás). Fondo liso y ordenado.
- **Sonido:** pieza silenciosa, micrófono del celular a 30–40 cm o audífonos con micrófono. Grabar 3 segundos de silencio antes de hablar (sirve para limpiar ruido).
- **Lectura:** se puede leer el texto en el computador detrás de la cámara. Mirar a la cámara al empezar y al terminar cada escena. Si alguien se equivoca, hacer una pausa y repetir la frase completa: el agente corta la parte mala.
- **Los tres usan el mismo dispositivo y el mismo lugar** si es posible, para que se vea parejo.
- Dejar los archivos en la carpeta `voces/` del proyecto de video (`C:\Users\danie\Videos\NotariaX-video\voces\`).

## 4. Edición

- **Programa:** cualquiera sirve (Clipchamp viene con Windows; también CapCut o DaVinci Resolve).
- **Orden:** poner los clips en orden, cortar esperas e inicios de sesión, agregar la voz escena por escena y ajustar cada clip al largo de su voz (acelerar o congelar el último cuadro, no al revés).
- **Rótulos:** Montserrat para el texto y Playfair Display para la portada y el cierre; dorado `#D8B274` o blanco sobre fondo semitransparente negro. Máximo 8 palabras por rótulo y al menos 2 segundos en pantalla.
- **Subtítulos:** agregarlos con la misma voz (muchos lo verán sin sonido). Clipchamp y CapCut los generan solos; revisarlos a mano.
- **Música:** sin derechos de autor (biblioteca de YouTube o la del editor), al 10–15 % bajo la voz.
- **Exportar:** 1080p, 30 fps, MP4. Revisar antes de enviar que no aparezca ningún dato real (correos, notificaciones, nombre del teléfono).

## 5. Revisión final (antes de enviarlo a NotariaX)

- [ ] Dura menos de 5 minutos.
- [ ] Se entiende sin sonido (rótulos y subtítulos).
- [ ] Aparece el aviso de simulación y se dice en voz que las firmas y la validación están simuladas.
- [ ] Solo se ven datos ficticios.
- [ ] Ningún botón tapado ni texto cortado.
- [ ] La voz no lee lo que ya dice el rótulo palabra por palabra.
