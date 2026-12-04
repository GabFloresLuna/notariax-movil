# NotariaX Móvil — trámites notariales digitales, desde el teléfono

*Propuesta del equipo DSY1105 (Duoc UC) para NotariaX · MVP académico con datos ficticios y firmas simuladas.*

## El problema

- Un trámite notarial digital hoy combina **varios documentos, distintos tipos de firma y etapas de revisión**, y a veces obliga a cambiar de dispositivo.
- El cliente **no siempre sabe en qué va** su trámite ni qué debe corregir; el notario recibe solicitudes incompletas o con errores.
- Cada devolución por un dato mal escrito es tiempo perdido para las dos partes.

## La solución

Una app Android que cubre el **ciclo completo** del trámite:

1. **Crear** desde un formato del catálogo o con documentos propios, en un asistente de 5 pasos que valida cada dato (RUT, archivos, campos obligatorios) y guarda el borrador solo.
2. **Firmar** con firma simple, avanzada (e-token o certificado) o notariada con validación de identidad, hoy **simuladas** y listas para conectarse a un proveedor acreditado.
3. **Revisar:** el notario trabaja en una bandeja con filtros y checklist; aprueba, devuelve con observaciones concretas o rechaza con motivo.
4. **Corregir:** el cliente ve qué observó el notario, lo corrige y reenvía, sin poder saltarse ninguna observación.
5. **Verificar:** el documento final lleva un código NX y un QR que cualquiera puede comprobar, sin cuenta.

## Beneficios

| Para el cliente | Para el notario | Para NotariaX |
|---|---|---|
| Sabe siempre en qué va su trámite (estados claros, historial y avisos). | Recibe trámites completos: el asistente evita omisiones y errores de formato. | Menos idas y vueltas: menos tiempo por trámite. |
| Hace todo desde el teléfono, incluso retomando un borrador. | Bandeja ordenada, checklist y observaciones por documento. | **Trazabilidad**: cada cambio de estado queda registrado con fecha, hora y responsable. |
| Puede compartir y verificar su documento con un QR. | En tablet ve la lista y el detalle a la vez. | Verificación pública de documentos: más confianza en el servicio. |

## Cómo está hecha

Kotlin y Jetpack Compose (Material 3), arquitectura MVVM con reglas de negocio probadas (cobertura de más del 95 % en la lógica), integración continua, modo demo que funciona sin internet, token cifrado, accesibilidad para lectores de pantalla y la identidad visual negro y dorado de NotariaX.

## Hoja de ruta

| Etapa | Qué incluye |
|---|---|
| **Hoy (MVP)** | Ciclo completo con firmas, pagos y validación de identidad simulados; backend de prueba en Xano. |
| **Siguiente** | Integración de firma electrónica avanzada por API con un proveedor acreditado; notificaciones push; almacenamiento de archivos en la nube. |
| **Después** | Pagos y boleta electrónica reales; validación de identidad real con consentimiento; asignación de trámites a notarios y métricas. |
| **Producción** | Documento final firmado por el servidor con verificación de integridad; publicación en Google Play. |

*Todo lo mostrado usa datos inventados. El MVP no realiza ni valida trámites notariales reales.*
