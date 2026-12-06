# Guion de demo — 5 minutos

> Versión corta. Para una presentación completa (unos 10 minutos, con plan B y cierre técnico), usar [`guion-presentacion.md`](guion-presentacion.md). Para grabar el video para el cliente, usar [`guion-video.md`](guion-video.md).

**Objetivo:** mostrar el ciclo completo de un trámite notariado en el teléfono: el cliente lo crea y firma, el notario lo observa, el cliente corrige, el notario aprueba y cualquiera verifica el documento por QR.

**Antes de empezar (preparación, 5 min antes):**

- Instalar la **versión demo** (`./gradlew installDemoDebug`): no depende de internet ni del servidor.
- Cerrar la app por completo y volver a abrirla (así los datos demo parten limpios).
- Tema oscuro (se ve la marca negro y dorado); brillo alto; «No molestar» activado.
- Proyectar el teléfono (por ejemplo con `scrcpy` o la duplicación de pantalla de Android Studio).
- Tener a mano un segundo teléfono con cualquier lector de QR, o usar el escáner de la propia app.
- Usuarios: `cliente.demo@notariax.test` y `notario.demo@notariax.test`, clave `demo1234`.

| Tiempo | Quién | Qué se hace | Qué se dice |
|---|---|---|---|
| 0:00 – 0:30 | — | Abrir la app: splash y bienvenida. | «Hoy un trámite notarial obliga a ir y volver entre el computador, el correo y la notaría. NotariaX Móvil lo lleva al teléfono, de principio a fin, y siempre dice en qué va.» |
| 0:30 – 1:45 | Cliente | Iniciar sesión como cliente → botón central **+** → **Usar un formato** → buscar «poder» o elegir «Declaración jurada simple» → completar datos (RUT con dígito verificador) → documento generado → **Firma notariada** → **Resumen**: marcar la declaración → **Ir a firmar**. | «El asistente guía en 5 pasos y no deja avanzar con datos incompletos o un RUT mal escrito: menos trámites devueltos por errores. Si se corta, el borrador se guarda solo.» |
| 1:45 – 2:30 | Cliente | **Comenzar validación** → esperar la guía → **Simular verificación exitosa** → **Continuar a la firma** → firmar con el dedo → **Firmar y enviar** → **Comprobante** con código NX → **Activar avisos**. | «La validación de identidad y la firma avanzada están **simuladas**, con el aviso visible: la app ya está lista para conectarse a un proveedor acreditado por API.» |
| 2:30 – 3:15 | Notario | Cerrar sesión → entrar como notario → **Bandeja de revisión** (contadores y filtros) → abrir el trámite → **Comenzar revisión** → **Devolver con observaciones** → escribir «Falta indicar la fecha del hecho declarado» → **Enviar observaciones al cliente**. | «El notario trabaja con una bandeja ordenada por antigüedad, un checklist y observaciones concretas; en tablet ve la lista y el detalle a la vez.» |
| 3:15 – 4:00 | Cliente | Cerrar sesión → cliente → el trámite aparece en **Requieren acción** → **Corregir y reenviar** → editar el dato → **Marcar como atendida** → **Reenviar al notario**. Mostrar el **Historial**. | «El cliente sabe exactamente qué corregir, y no puede reenviar sin atender cada observación. Cada paso queda en el historial con fecha y hora: trazabilidad completa.» |
| 4:00 – 4:30 | Notario | Notario → abrir el trámite → **Comenzar revisión** → marcar los 5 puntos del checklist → **Aprobar**. | «Al aprobar, el sistema finaliza el trámite y genera el código de verificación.» |
| 4:30 – 5:00 | Cualquiera | Cliente → abrir el trámite → **Descargar documento** (PDF con sello, código NX y QR) → **Verificar** → **Escanear código QR** → **Documento válido**. | «Cualquier persona, sin cuenta, puede comprobar que el documento es auténtico escaneando el QR. Eso es NotariaX Móvil: menos idas y vueltas, menos errores y todo trazable.» |

**Si algo falla en vivo:** el trámite de «Elena Ejemplar» ya está finalizado (código `NX-4K7Q2M`) y sirve para mostrar el documento final y el verificador sin repetir el flujo.

**Preguntas probables:**

- *¿La firma es legal?* Hoy está simulada (MVP académico). La arquitectura separa el proveedor de firma para integrar uno acreditado por API (ver `docs/limitaciones-y-trabajo-futuro.md`).
- *¿Y sin internet?* La versión conectada muestra la última lista guardada y avisa; la demo funciona completamente sin conexión.
- *¿Qué pasa con los datos personales?* La demo usa solo datos inventados; el token se guarda cifrado y la app no guarda biometría.
