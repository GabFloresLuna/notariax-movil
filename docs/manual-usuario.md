# Manual de usuario — NotariaX Móvil

> MVP académico: los datos son ficticios y las firmas, validaciones de identidad, pagos y certificados son **simulados**. Ningún trámite hecho en la app tiene validez legal.

Para probar sin servidor, instala la **versión demo** y entra con uno de los usuarios demo (clave `demo1234`): `cliente.demo@notariax.test`, `empresa.demo@notariax.test`, `notario.demo@notariax.test` o `admin.demo@notariax.test`.

## Primeros pasos

1. **Bienvenida.** La primera vez se muestran tres pantallas: «Adjunta o elige un formato», «Firma con el nivel que necesitas» y «Sigue tu trámite y verifica con código». Puedes tocar **Saltar**.
2. **Iniciar sesión o crear tu cuenta.** La app pide una cuenta desde el inicio. Escribe tu correo y tu contraseña y toca **Iniciar Sesión**, o toca **Crear mi cuenta** si aún no tienes una. Desde esa pantalla también puedes recuperar la clave (**¿Olvidó su contraseña?**) o **Verificar un documento** sin iniciar sesión. Al cerrar sesión vuelves a esta pantalla.
   - **Al crear tu cuenta** entras de inmediato (no tienes que volver a escribir la clave) y la app te propone **Guardar mi firma**: la cuenta se prepara una sola vez; los trámites los creas cada vez que los necesites. Si prefieres, toca **Ir al inicio** y guarda la firma después desde **Perfil › Mi firma**.
3. La app abre el inicio que corresponde a tu perfil: cliente, notario o administrador.

## Cliente

La barra inferior tiene cinco pestañas: **Inicio**, **Mis trámites**, **Nuevo** (botón central), **Verificar** y **Perfil**.

### Inicio

Saludo, «Así van tus trámites notariales» con el resumen por grupo y tus trámites recientes (**Ver todos** abre la lista). Si dejaste un trámite a medias en el asistente, aparece una tarjeta para **Continuar**. Los trámites observados o pendientes de firma se agrupan en **Requieren acción**. La franja **1 Tu cuenta (una vez) → 2 Tus trámites (cada vez)** recuerda las dos etapas: tocar la primera abre tu perfil y la segunda, un trámite nuevo.

### Crear un trámite (pestaña Nuevo)

El asistente tiene 5 pasos y guarda el avance solo: si sales, puedes retomarlo después.

1. **¿Cómo quieres empezar?** Elige **Usar un formato** (catálogo con buscador: declaración jurada, poder simple, contrato de arriendo, etc.) o **Subir mis documentos**.
2. **Antecedentes.** Son los datos de **quien solicita el trámite**, no un registro: vienen completados con los datos de tu cuenta. Si el trámite es para otra persona o empresa, cámbialos ahí (tu cuenta no cambia). El RUT se valida con su dígito verificador y los campos con error se marcan en rojo. Las empresas pueden **Agregar firmante** para que firmen varias personas.
3. **Documentos.** Con un formato, el documento se genera a partir de tus datos. Con documentos propios, toca **Adjuntar** (PDF, JPG o PNG) o **Tomar foto**; máximo 3 archivos de hasta 2 MB cada uno. Puedes reordenarlos o quitarlos.
4. **Tipo de firma.** Simple, avanzada o notariada, con lo que incluye cada una, el tiempo estimado y el precio de referencia.
5. **Resumen y confirmación.** Revisa todo; con **Editar** vuelves a cualquier paso. Toca **Ir a firmar**.

El botón **Continuar** solo avanza cuando el paso está completo; si falta algo, se indica qué falta.

### Firmar

- **Firma simple:** dibuja tu firma con el dedo (o toca **Usar mi firma guardada** si la guardaste en tu perfil), toca **Vista previa en el documento** para **ubicar tu firma**: arrástrala sobre la última página hasta donde quieras que quede, ajusta su tamaño o muévela con las flechas (**Restablecer** la deja donde estaba sugerida). Si subiste un PDF, se envía una copia «(firmado)» con tu firma en ese lugar. Marca **Guardar esta firma en mi perfil** para usarla en tus próximos trámites.
- **Firma avanzada (simulada):** elige el mecanismo:
  - **e-token:** toca **Generar código de vinculación**; en un trámite real se confirmaría desde el computador con el e-token conectado. La demo simula la confirmación (y también el caso en que no confirmas a tiempo).
  - **Certificado digital:** ingresa un PIN de prueba con **Verificar con PIN**.
  - **Comprar firma avanzada:** **Simular compra** de una firma de prueba de 1 año.
- **Firma notariada:** antes de firmar se pide una **validación de identidad simulada** (**Comenzar validación**). La demo permite **Simular verificación exitosa** o **fallida**. No se usa ni se guarda tu rostro ni tu huella.

Al terminar se muestra el **comprobante**, con el número de trámite, el **código de verificación NX** y su QR. Puedes **Compartir código**, **Ver trámite** o **Activar avisos** para saber cuando el notario lo revise. También verás una **boleta simulada**.

### Mis trámites

Pestañas por grupo (**Requieren acción**, **En curso**, **Borradores**, **Finalizados**…) y un buscador por **código NX, nombre o RUT**. Al abrir un trámite verás:

- **Estado** (chip de color) y fecha del último cambio.
- **Antecedentes**, **Documentos** (se pueden abrir), **Firma** y **Boleta (simulada)**.
- **Firmantes**, si el trámite tiene varios.
- **Observaciones** del notario, si las hay.
- **Historial:** cada cambio de estado con fecha y hora de Chile.
- Acciones según el estado: **Continuar borrador**, **Corregir y reenviar** (si está observado), **Cancelar trámite** (antes de la revisión), **Descargar documento** y **Compartir documento** (si está finalizado).

### Corregir un trámite observado

1. Abre el trámite y toca **Corregir y reenviar**.
2. Lee cada observación. Si corresponde, **Reemplaza** el documento indicado o edita los datos del trámite.
3. Marca cada observación con **Marcar como atendida**.
4. Toca **Reenviar al notario**. Si falta alguna observación por atender, la app te lo indica y no reenvía.

### Verificar un documento

Pestaña **Verificar** (o **Verificar un documento** desde el inicio de sesión): escribe el código NX y toca **Verificar**, o toca **Escanear código QR**. El resultado puede ser:

- **Documento válido:** el trámite fue firmado y aprobado por el notario.
- **Aún no está finalizado** o **Documento no válido:** existe pero no se debe usar como documento final.
- **Código no encontrado:** revisa que esté bien escrito.

### Perfil

Tus datos, **Mi firma** (dibuja tu firma una vez y queda guardada solo en este teléfono para usarla al firmar; la puedes cambiar o borrar), **Preferencias** (tema oscuro, claro o del sistema; notificaciones; desbloqueo con huella **simulado**), **Ayuda**, **Contacto**, **Acerca de** y **Cerrar sesión**.

## Notario

El inicio del notario es la **Bandeja de revisión**.

1. Arriba hay contadores y filtros: **Todos**, **Por revisar**, **En revisión**, **Esperando corrección**, más filtros por tipo de firma.
2. Abre un trámite. En un teléfono se abre en otra pantalla; en una tablet o pantalla ancha se muestra al lado de la lista.
3. Si está **Enviado**, toca **Comenzar revisión**: el cliente verá que está en revisión.
4. Revisa **Antecedentes**, **Documentos**, **Observaciones anteriores** e **Historial**, y marca cada punto del checklist de **Verificación**.
5. Decide:
   - **Aprobar** (se habilita con el checklist completo): el trámite queda aprobado y el sistema lo finaliza con un código NX.
   - **Devolver con observaciones:** escribe en **Qué debe corregir** (puedes asociar un documento y **Agregar otra observación**) y toca **Enviar observaciones al cliente**.
   - **Rechazar trámite:** pide un motivo y es definitivo.

## Administrador

El **Panel de administración** muestra métricas generales de los trámites, el catálogo de formatos y la lista de usuarios. El administrador no cambia el estado de los trámites.

## Preguntas frecuentes

- **¿Funciona sin internet?** La versión demo, sí. La versión conectada muestra la última lista guardada con el aviso «Sin conexión con el servidor» y permite **Reintentar**.
- **Me salió «Tu sesión expiró».** Vuelve a iniciar sesión; es una medida de seguridad.
- **¿Se guarda mi firma o mi huella?** La firma dibujada se usa solo para el documento del trámite. La huella y el rostro nunca se capturan: el desbloqueo y la validación de identidad son simulados.
