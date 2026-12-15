# Resumen del trabajo realizado (sin tecnicismos)

Este documento explica, en palabras simples, qué se ha hecho en la aplicación NotariaX Móvil y por qué. No hace falta saber programar para entenderlo.

---

## ¿Qué es esta aplicación?

Es una aplicación para celulares Android que permite hacer trámites notariales desde el teléfono: subir documentos, firmarlos y seguir en qué etapa va cada trámite. Nació como un proyecto académico (Duoc UC), pero el objetivo es dejarla lo bastante sólida y atractiva como para **ofrecérsela a la notaría NotariaX**.

> Importante: todo es una **simulación**. Los datos son inventados (nombres, RUT, correos) y las firmas, verificaciones y notificaciones no son reales. La app lo deja claro con un aviso visible: "Simulación — MVP académico".

## ¿De dónde partimos?

La app ya permitía iniciar sesión, registrarse, ingresar un trámite con documentos y foto, firmar y ver la lista de trámites. Pero tenía dos problemas grandes:

1. **Le faltaba lo que pide el caso de la notaría:** un notario que revise los trámites, los devuelva con observaciones o los apruebe, y un historial de cada cambio.
2. **Se veía como una app genérica** (colores morados por defecto) y por dentro era frágil: se caía con muchos trámites, no funcionaba sin internet y sería difícil seguir creciendo.

Por eso se armó un **plan de mejora de 8 fases**, al que después se sumó una Fase 9 con los comentarios de NotariaX. Se trabajó en orden, fase por fase.

---

## Fase 0 — Reforzar los cimientos (terminada)

Antes de agregar cosas nuevas, se ordenó el interior de la app para que no se rompa al crecer. Lo que se ve desde afuera es poco, pero es lo que hace que la app sea confiable:

- **Orden interno:** se definió cómo se organizan y conectan las partes de la app, para que cada una haga una sola cosa. Es como ordenar los cajones de una oficina antes de contratar más gente.
- **Seguridad de la sesión:** ahora, si el servidor deja de reconocer al usuario (por ejemplo, la sesión venció), la app avisa con un mensaje y lo lleva a iniciar sesión de nuevo, en vez de fallar sin explicación.
- **Funciona mejor sin internet:** la app guarda en el teléfono la última lista de trámites. Si no hay conexión, se muestra esa lista con un aviso ("Sin conexión: mostrando la última lista guardada"). Además, ahora pide los datos de una sola vez en lugar de uno por uno, lo que evitaba fallos cuando había muchos trámites.
- **Dos versiones de la app:**
  - **"xano":** la versión real, conectada al servidor.
  - **"demo":** funciona sola, sin internet, con 15 trámites de ejemplo en todos los estados. Sirve para mostrar la app en una presentación sin depender de nada externo. Se puede instalar junto a la otra.
- **Pantallas más estables:** se reorganizó cómo cada pantalla guarda su información y avisa de lo que ocurre (por ejemplo, "el inicio de sesión fue exitoso, pasa al menú"). Esto evita errores raros al girar el teléfono.
- **Navegación ordenada:** se reorganizó cómo se pasa de una pantalla a otra, agrupándolas por tema (inicio de sesión, cliente, nuevo trámite). Así será simple agregar las pantallas del notario más adelante.

## Fase 1 — Darle identidad visual NotariaX (terminada)

El objetivo es que la app se vea profesional y reconocible como de NotariaX: **negro y dorado**, con un estilo sobrio y elegante.

- **Colores y estilo (hecho):** se creó la paleta de la marca (fondo negro, dorado, crema), con una versión oscura (la principal) y una clara. Se comprobó que los textos se lean bien sobre cada color, para que sea accesible a más personas. Los estados de un trámite (pendiente, en revisión, aprobado, rechazado...) tienen cada uno su color.
- **Piezas visuales reutilizables (hecho):** se construyó un "kit" de elementos con el mismo estilo: botones dorados, campos de texto, tarjetas, etiquetas de estado, barra superior, pantallas de "no hay nada aquí" y de error, animación de carga, indicador de pasos, línea de tiempo de un trámite, aviso de simulación y ventanas de confirmación. Las pantallas actuales ya se ven con este estilo sin haberlas rehecho.
- **Pantalla de inicio y bienvenida (hecho y comprobado):** al abrir la app aparece el logo dorado sobre fondo negro. La primera vez que se usa, se muestran tres pantallas de bienvenida que explican cómo funciona: *adjunta o elige un formato → firma con el nivel que necesitas → sigue tu trámite y verifica con código*. Se puede saltar, y no vuelve a aparecer.
- **Nombre e ícono (hecho):** la app se llama "NotariaX" en todas partes, y su ícono se adapta a los temas de color de Android 13+.
- **Animaciones agradables (hecho):** al firmar aparece un check dorado que se dibuja solo y el teléfono vibra suave; las listas se actualizan deslizando hacia abajo; la verificación simulada de la firma avanzada muestra una barra con sus pasos. Si la persona desactivó las animaciones en su teléfono, se respetan.
- **Detalle pendiente:** las tipografías de la marca (Playfair Display y Montserrat) aún no están; por ahora se usan letras equivalentes del sistema. Hay que agregar los archivos de las fuentes.

## Fase 2 — El ciclo de vida del trámite (terminada)

Es el corazón del caso: que cada trámite avance por etapas claras y que quede registro de todo.

- **Etapas de un trámite:** borrador, pendiente de firma, enviado, en revisión, observado, aprobado, finalizado, rechazado y cancelado. Hay reglas que dicen quién puede mover un trámite de una etapa a otra (por ejemplo, solo el notario puede aprobar; el cliente puede cancelar mientras no esté terminado). Si alguien intenta un cambio no permitido, la app lo explica con un mensaje claro.
- **Historial de cada cambio:** cada vez que un trámite cambia de etapa queda anotado quién lo hizo, cuándo (fecha y hora de Chile) y con qué comentario. Las observaciones del notario se guardan aparte y se marcan como pendientes o atendidas.
- **Código de verificación:** al finalizar, el trámite recibe un código del tipo `NX-4K7Q2M` que se puede compartir para comprobar que el documento existe.
- **Documentos con reglas:** se pueden adjuntar hasta 3 archivos por trámite, de hasta 5 MB cada uno, solo PDF, JPG o PNG. Las fotos tomadas con la cámara se achican solas para que pesen menos.
- **Visor de documentos:** los PDF y las imágenes se abren dentro de la app, se puede hacer zoom con dos dedos y pasar de página. Todo documento lleva encima la marca de agua "DOCUMENTO FICTICIO — DEMO".
- **Pantalla de detalle:** al tocar un trámite de la lista se abre su ficha (con una animación en que la tarjeta "crece"): datos, documentos, firma, observaciones y la línea de tiempo con su historial. Desde ahí se puede cancelar, reenviar un trámite observado o compartir su código.
- **Servidor:** se dejó escrita la "receta" de lo que el equipo debe crear en el servidor (Xano). Mientras no esté, la app sigue funcionando y avisa con un mensaje claro; la versión demo ya hace todo esto sin internet.

## Fase 3 — La experiencia del cliente (terminada)

- **Inicio útil (hecho):** en vez de tres botones, el inicio saluda por el nombre y muestra lo importante: qué trámites esperan una acción de la persona (por ejemplo, corregir lo que pidió el notario o firmar), cuántos trámites hay en curso, observados, en borrador o terminados, accesos rápidos y los últimos tres trámites. Si todavía no hay ninguno, invita a crear el primero.
- **Barra de navegación abajo (hecho):** Inicio · Mis trámites · Nuevo (+) · Verificar · Perfil, como en las apps habituales. "Verificar" y "Perfil" muestran por ahora un aviso de "Muy pronto".
- **Mis trámites (hecho):** las antiguas pantallas "Estado" e "Historial" se juntaron en una sola, con pestañas (En curso, Requieren acción, Finalizados, Borradores), un buscador por código, nombre o RUT, filtros por tipo de firma y por persona/empresa que se pueden combinar, y orden por fecha.
- **Nuevo trámite paso a paso (hecho):** crear un trámite ahora es un asistente de 5 pasos con una barra de progreso: (1) elegir un formato del catálogo —12 plantillas ficticias en 4 categorías, con buscador— o subir documentos propios; (2) completar los datos, con un formulario que cambia según el formato; (3) adjuntar o fotografiar documentos, con su peso y orden; (4) comparar las firmas simple, avanzada y notariada (qué incluyen, precio y plazo referenciales; las que el formato no permite aparecen bloqueadas); (5) revisar el resumen, corregir cualquier sección y aceptar que los datos son ficticios. No se puede avanzar con errores, el botón dice qué falta y volver atrás no borra nada.
- **Documento armado por NotariaX (hecho):** cuando se usa un formato, al firmar la app genera un PDF con el logo de NotariaX, los datos de quien solicita, los datos del formato y un espacio de firma, marcado como documento ficticio. Queda guardado como el primer documento del trámite y se puede abrir en el visor.
- **Trámites sin terminar (hecho):** el asistente guarda solo el avance. Si la app se cierra a mitad de camino, al volver el inicio muestra "Tienes un trámite sin terminar — Continuar" y se retoma en el mismo paso con los mismos datos. Desde que se completan los datos del solicitante, el borrador también queda en el servidor, así que se puede continuar desde otro teléfono ("Mis trámites" › Borradores). También se puede empezar de nuevo, lo que borra el borrador.
- **Corregir lo que pidió el notario (hecho):** en un trámite observado, "Corregir y reenviar" abre una pantalla con cada observación. El cliente reemplaza el documento (queda como versión 2) o corrige el dato, marca cada observación como atendida y recién ahí puede reenviar. En el historial queda escrito qué cambió, para que el notario lo vea.
- **Perfil (hecho):** muestra tus datos (nombre, correo, RUT, si eres persona o empresa y tu rol), deja elegir el tema (oscuro, claro o el del sistema), activar o desactivar avisos y un desbloqueo biométrico simulado (no usa tu huella). Incluye preguntas frecuentes, un contacto de prueba, el aviso de que es un MVP académico y cerrar sesión con confirmación.

---

## ¿Qué viene después?

Las 9 fases del plan están terminadas y la versión 1.0.0 está entregada. Lo que queda para una etapa siguiente (conectar firmas, pagos y notificaciones reales, publicar en la tienda) está en `docs/limitaciones-y-trabajo-futuro.md`.

## ¿Cómo se trabaja?

- Se avanza **tarea por tarea**, y cada tarea se da por terminada solo cuando el dueño del proyecto confirma que la app compila y las pruebas automáticas pasan.
- Cada cambio queda registrado como un paso pequeño en el historial del proyecto, con un mensaje en español que explica qué se hizo y a nombre del dueño del repositorio.
- El asistente que ayuda a programar sube los cambios solo a la rama `rangel`, con la cuenta del dueño, y únicamente cuando la app compila y las pruebas pasan. Llevar los cambios a `main` lo decide y lo hace el equipo.

## Cómo ver la app funcionando

La forma más simple es instalar la versión **demo** en un celular o emulador y entrar con el usuario de ejemplo `cliente.demo@notariax.test` (clave `demo1234`). No necesita internet. Todos los datos que se ven son inventados.

---

## Estado al 15-12-2026 (entrega final)

- ✅ Fase 0 completa.
- ✅ Fase 1 completa (tema, piezas visuales, inicio y bienvenida, nombre e ícono, animaciones).
- ✅ Fase 2 completa (etapas del trámite, historial, documentos con reglas, visor y pantalla de detalle). Falta que el equipo cree en Xano lo que está en la receta.
- ✅ Fase 3 terminada: inicio con resumen y barra de navegación, "Mis trámites" con pestañas, buscador y filtros, el asistente "Nuevo trámite" de 5 pasos con catálogo de formatos, el PDF que se arma solo desde el formato, el guardado automático como borrador, la corrección tras observaciones y el perfil.
- ✅ Fase 4 completa: firma simple con grosor, tinta, deshacer y vista previa en el documento (F4-T1); firma avanzada simulada con certificado de prueba y PIN `1234`, e-token con código de vinculación que expira, y compra simulada de la firma (F4-T2); firma notariada con validación de identidad simulada, sin cámara ni imágenes del rostro, y revisión obligatoria del notario (F4-T3); y al enviar, un comprobante con el código `NX-XXXXXX`, su QR, botón para compartirlo sin datos personales y acceso al trámite (F4-T4).
- ✅ Fase 5 simple: inicio del notario con bandeja y revisión (aprobar, devolver con observaciones por documento, rechazar); el administrador tiene un panel con métricas generales, el catálogo de formatos y los usuarios (F5-T4).
- ✅ Fase 6 completa: verificador público con código NX o QR, avisos cuando cambia un trámite, desbloqueo con huella simulado, varios firmantes para empresas, descarga del documento final sellado y boleta simulada.
- ✅ Fase 7 completa: sesión cifrada, mensajes de error claros con «Reintentar», versión de release liviana, accesibilidad, tablets (lista y detalle lado a lado), rendimiento y revisión automática del estilo del código.
- ✅ Fase 8 completa: pruebas automáticas, usuarios demo, casos de prueba, revisión automática en GitHub, documentación y kit de venta con el video de la app.
- ✅ Fase 9 completa (comentarios de NotariaX sobre la entrega): ya se puede **guardar la firma en el perfil** y ponerla con un toque al firmar, y **ubicar la firma dentro del documento** (arrastrarla y cambiarle el tamaño; si el cliente subió un PDF, se envía una copia firmada). También se **separó la cuenta de los trámites**: al registrarse se entra de inmediato y se propone guardar la firma, el paso «Antecedentes» parte con los datos de la cuenta y el inicio muestra las dos etapas. El [video de la app](https://www.youtube.com/watch?v=JLtzH28NCbc) explica el objetivo de cada proceso y se preparó la presentación del Hito 3.
- ✅ Arreglo (06-12-2026): el teclado ya no tapa los campos donde se escribe (asistente de trámite, registro y demás pantallas con texto).
- ✅ Pruebas en un teléfono real (12-12-2026): se recorrieron los casos de prueba con la versión final; las capturas están en `docs/evidencias/`. Quedan por probar a mano la lectura con TalkBack y letra al 200 % (CP-10) y el rechazo de un archivo muy grande dentro de la app (CE-03).
- ✅ Versión 1.0.0 publicada en [Releases](https://github.com/GabFloresLuna/notariax-movil/releases/latest) con dos instaladores: la demo (sin internet) y la conectada a Xano.
- Pendiente menor: la app usa letras equivalentes del sistema en vez de Playfair Display y Montserrat.
- El plan completo está en `docs/PLAN_MEJORA_NOTARIAX.md`.
