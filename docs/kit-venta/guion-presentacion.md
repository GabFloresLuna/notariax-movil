# Guion de presentación — NotariaX Móvil

**Duración:** unos 10 minutos (7 de demo y 3 de cierre técnico y preguntas). Si hay solo 5 minutos, usar [`guion-demo.md`](guion-demo.md).
**Dispositivo:** la tablet (o un teléfono) con la **versión demo**, proyectada.
**Idea central que se repite:** *el cliente siempre sabe en qué va su trámite, el notario recibe trámites completos y todo queda trazable.*

Los nombres de los botones están escritos **tal como aparecen en la app**. El recorrido completo se ensayó en la tablet el 04-12-2026.

---

## 1. Preparación (10 minutos antes)

- [ ] Instalar la versión demo: `./gradlew installDemoDebug`. No necesita internet ni el servidor.
- [ ] Cerrar la app por completo y abrirla de nuevo, para que los datos demo partan limpios.
- [ ] **No cerrar la app durante la presentación.** Para cambiar de usuario se usa «Cerrar sesión»: si se cierra la app, los cambios de la demo se pierden.
- [ ] Tema **oscuro** (Perfil → Preferencias → Tema → Oscuro), brillo alto, «No molestar» activado y la tablet cargada.
- [ ] Proyectar la pantalla (duplicación de pantalla de Android Studio, `scrcpy` o un cable HDMI).
- [ ] Tener abierta en el computador la carpeta [`docs/capturas/`](../capturas/), por si algo falla.
- [ ] Usuarios (clave `demo1234` para todos): `cliente.demo@notariax.test` y `notario.demo@notariax.test`.
- [ ] Datos que se escriben en vivo (todos ficticios): nombre **Sofía Ficticia**, RUT **12345678-5**.

**Reparto sugerido:** una persona maneja la tablet y otra narra. Así nadie habla de espaldas al público mientras escribe.

---

## 2. Apertura — el problema (0:00 – 0:45)

**En pantalla:** la bienvenida de la app (3 páginas). Pasar con «Siguiente».

> «Un trámite notarial digital hoy tiene varios documentos, distintos tipos de firma y una revisión del notario. El cliente muchas veces no sabe en qué va su trámite ni qué tiene que corregir, y el notario recibe solicitudes incompletas. Cada devolución por un dato mal escrito es tiempo perdido para los dos.
> NotariaX Móvil lleva el trámite completo al teléfono: crearlo, firmarlo, revisarlo, corregirlo y verificarlo.»

> «Todo lo que van a ver usa **datos inventados**, y las firmas, la validación de identidad y los pagos están **simulados**: es un MVP académico.»

---

## 3. Acto 1 — El cliente crea y firma un trámite (0:45 – 3:00)

| Se hace | Se dice |
|---|---|
| «Iniciar sesión» → `cliente.demo@notariax.test` / `demo1234` → «Iniciar Sesión». | — |
| Mostrar el **Inicio**: el recuadro «Requiere tu atención» y los contadores. | «Lo primero que ve el cliente es qué necesita de él: aquí hay trámites esperando su firma o una corrección.» |
| Botón central **+** (Nuevo trámite) → «Usar un formato». Mostrar el buscador y los filtros del catálogo. Elegir «Declaración jurada simple» → «Continuar». | «Puede subir su propio documento o partir de un formato. Son 5 pasos, y arriba siempre se ve en cuál va.» |
| En **Datos**, escribir a propósito un RUT malo (`12345678-0`) y tocar «Continuar»: aparece «El dígito verificador no corresponde». Corregirlo a `12345678-5`. | «La app valida el RUT con su dígito verificador. Un dato mal escrito no llega al notario: menos trámites devueltos.» |
| Completar: Nombre «Sofía», Apellido «Ficticia», Nombre del declarante «Sofía Ficticia», RUT del declarante `12345678-5`, Hecho que declara «Vivo en Calle Inventada 123, Ciudad Demo», Fecha «01-12-2026» (con guiones) → «Continuar». Abajo, la línea «Falta: …» dice qué queda por completar. | «Si se corta la conexión o cierra la pantalla, el borrador se guarda solo.» |
| **Docs:** el formato genera el documento → «Continuar». | — |
| **Firma:** elegir **Firma notariada** → «Continuar». | «Hay tres niveles de firma: simple, avanzada y notariada.» |
| **Resumen:** mostrar el resumen de pago simulado → marcar «Declaro que los datos ingresados son ficticios…» → «Ir a firmar». | «El precio es de referencia: no se cobra nada.» |
| «Comenzar validación» → esperar unos segundos a que termine la guía → «Simular verificación exitosa» → «Continuar a la firma». | «La notariada exige validar la identidad. Aquí está **simulada**, con el aviso visible: la app no captura ni guarda rostro ni huella. Está lista para conectarse por API a un proveedor acreditado.» |
| Firmar con el dedo sobre la línea (se puede cambiar grosor y color) → «Firmar y enviar». | — |
| Mostrar el **comprobante**: «¡Trámite firmado y enviado!» y el código de verificación NX (**anotarlo**, se usa en el acto 5) → bajar → «Activar avisos». | «El cliente recibe un comprobante con su código, y la app le avisa cuando el notario lo revise.» |

---

## 4. Acto 2 — El notario revisa y observa (3:00 – 4:30)

| Se hace | Se dice |
|---|---|
| Perfil → «Cerrar sesión» → «Iniciar sesión» → `notario.demo@notariax.test` / `demo1234`. | — |
| Mostrar la **Bandeja de revisión**: contadores, filtros por estado y tipo de firma, y los avisos «prioritario» en rojo. | «El notario trabaja con una bandeja ordenada por antigüedad: lo que lleva más días esperando aparece marcado.» |
| **Si se presenta en tablet: girarla a horizontal.** | «En tablet ve la lista y el detalle a la vez, sin ir y volver.» |
| Abrir el trámite de **Sofía Ficticia** (aparece al final de la lista, como el más nuevo) → «Comenzar revisión». Mostrar antecedentes, el PDF generado y el checklist de verificación. | «El checklist obliga a revisar cada punto: no se puede aprobar si falta uno.» |
| Bajar → «Devolver con observaciones» → en «Qué debe corregir» escribir «Falta indicar la comuna del domicilio declarado» → (opcional) elegir el documento en el chip de abajo → «Enviar observaciones al cliente». El trámite queda **Observado**. | «Las observaciones son concretas, y pueden ir ligadas a un documento: el cliente sabe exactamente cuál corregir.» |

---

## 5. Acto 3 — El cliente corrige y reenvía (4:30 – 5:45)

| Se hace | Se dice |
|---|---|
| Volver a la bandeja → ícono de perfil (arriba a la derecha) → «Cerrar sesión» → entrar como cliente. En **Inicio**, el trámite aparece en «Requiere tu atención». | «El cliente no tiene que adivinar: la app le muestra que hay algo que corregir.» |
| Abrir el trámite → bajar hasta el final → «Corregir y reenviar». | — |
| Leer la observación → «Marcar como atendida» → «Reenviar al notario». | «No puede reenviar sin atender **cada** observación.» |
| De vuelta en el detalle, el estado es **Enviado**. Abrir **Historial**. | «Cada cambio de estado queda registrado con fecha, hora y quién lo hizo: **trazabilidad completa**, algo que hoy se pierde entre correos.» |

---

## 6. Acto 4 — El notario aprueba (5:45 – 6:30)

| Se hace | Se dice |
|---|---|
| Cerrar sesión → notario → abrir el trámite de Sofía Ficticia → «Comenzar revisión». | — |
| Bajar y marcar todos los puntos del checklist (en un trámite hecho desde un formato son 5; el botón pasa de «Aprobar (faltan 5 puntos)» a «Aprobar») → «Aprobar» → en el diálogo, «Aprobar». El trámite queda **Finalizado**. | «Al aprobar, el trámite se finaliza y su código NX pasa a validar el documento.» |

---

## 7. Acto 5 — Cualquiera verifica el documento (6:30 – 7:15)

| Se hace | Se dice |
|---|---|
| Cerrar sesión → cliente → «Mis trámites» → pestaña «Finalizados» → abrir el trámite → bajar → «Descargar documento» → elegir «Descargas» → «Guardar» (aparece «Documento guardado en tu teléfono»). Abrir el PDF desde la app Archivos: muestra los datos, la firma dibujada y, al pie, el sello con código NX y QR. | «El documento final lleva el sello de NotariaX, el código y un QR.» |
| Cerrar sesión. En la pantalla de inicio de sesión: «Verificar un documento» → escribir el código anotado en el acto 1 (o «Escanear código QR» y apuntar al QR del PDF) → «Verificar» → **Documento válido**. | «Cualquier persona, sin cuenta, puede comprobar que el documento es auténtico. Por privacidad solo se muestra el estado, el tipo de firma y la fecha: nunca nombres ni RUT.» |
| Probar un código inventado, `NX-ZZZZZZ` → «Código no encontrado». | «Y un código falso no pasa.» |

---

## 8. Cierre técnico (7:15 – 8:30)

Se puede mostrar el README o [`docs/arquitectura.md`](../arquitectura.md) en el computador.

> «Por dentro: Kotlin y Jetpack Compose con Material 3, arquitectura MVVM, y todas las reglas de estados del trámite pasan por una sola máquina de estados, para que nadie pueda saltarse un paso.
> Tiene dos versiones: la **demo**, que acaban de ver y funciona sin internet, y la **conectada** al backend en Xano, con el token cifrado en el teléfono.
> La lógica tiene cobertura de pruebas de más del 95 %, hay 6 pruebas automáticas de interfaz que recorren estos mismos flujos en una tablet real, y cada cambio pasa por integración continua en GitHub.
> Probarla en una tablet nos hizo encontrar y corregir un error real: en horizontal, la pantalla de inicio de sesión no se podía desplazar.»

**Siguientes pasos** (de [`limitaciones-y-trabajo-futuro.md`](../limitaciones-y-trabajo-futuro.md)): firma electrónica avanzada real por API con un proveedor acreditado, notificaciones push, almacenamiento de archivos en la nube, pagos reales y publicación en Google Play.

> «NotariaX Móvil: menos idas y vueltas, menos errores y todo trazable. Gracias.»

---

## 9. Si algo falla en vivo (plan B)

| Problema | Qué hacer |
|---|---|
| Se cerró la app y se perdió el trámite creado. | Usar los datos que ya trae la demo: «Camila Sintética» (observada, sirve para el acto 3), «Pedro Prueba» (en revisión, sirve para el acto 4) y el código `NX-4K7Q2M` (finalizado, sirve para el acto 5). |
| No aparece el trámite nuevo en la bandeja del notario. | Filtro «Todos», o buscarlo en «Por revisar». Si no está, usar «Pedro Prueba». |
| El teclado tapa un botón. | Ocultarlo con el botón «Atrás» y desplazar la pantalla. |
| Falla la proyección. | Mostrar las capturas de [`docs/capturas/`](../capturas/) en el computador y narrar el mismo recorrido. |
| Se acaba el tiempo. | Saltar el acto 4 y verificar directamente con `NX-4K7Q2M`. |

---

## 10. Preguntas probables

- **¿La firma tiene validez legal?** Hoy está simulada (MVP académico). La firma está separada del resto de la app, así que se puede conectar a un proveedor acreditado de firma electrónica avanzada (Ley 19.799) sin rehacer las pantallas.
- **¿Y si no hay internet?** La versión conectada muestra la última lista guardada y avisa que no hay conexión; la demo funciona completamente sin internet.
- **¿Qué pasa con los datos personales?** Solo se usan datos inventados. El token se guarda cifrado con el Keystore de Android, la app no guarda biometría y al cerrar sesión se borra lo guardado en el teléfono.
- **¿Funciona en tablet?** Sí: se probó en una tablet con Android 16; la bandeja del notario muestra lista y detalle lado a lado.
- **¿Cuánto cuesta seguir?** Lo principal es el backend (Xano de pago o uno propio), el proveedor de firma y la cuenta de Google Play. El detalle está en [`limitaciones-y-trabajo-futuro.md`](../limitaciones-y-trabajo-futuro.md).
