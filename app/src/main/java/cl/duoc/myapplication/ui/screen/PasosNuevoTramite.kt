package cl.duoc.myapplication.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cl.duoc.myapplication.domain.AsistenteTramite
import cl.duoc.myapplication.domain.CampoFormato
import cl.duoc.myapplication.domain.CatalogoFirmas
import cl.duoc.myapplication.domain.Checkout
import cl.duoc.myapplication.domain.Formato
import cl.duoc.myapplication.domain.MultiFirma
import cl.duoc.myapplication.domain.OrigenTramite
import cl.duoc.myapplication.domain.PasoAsistente
import cl.duoc.myapplication.domain.TipoCampo
import cl.duoc.myapplication.domain.ValidadorArchivos
import cl.duoc.myapplication.domain.formatearPesos
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.ProcedureUiState
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.model.TipoPersona
import cl.duoc.myapplication.model.categoriasFormato
import cl.duoc.myapplication.model.formatosVisibles
import cl.duoc.myapplication.ui.components.CustomRadioGroup
import cl.duoc.myapplication.ui.components.EmptyState
import cl.duoc.myapplication.ui.components.ErrorState
import cl.duoc.myapplication.ui.components.LoadingSkeleton
import cl.duoc.myapplication.ui.components.NxBoleta
import cl.duoc.myapplication.ui.components.NxCard
import cl.duoc.myapplication.ui.components.NxFilaFirmante
import cl.duoc.myapplication.ui.components.NxQuitarFirmante
import cl.duoc.myapplication.ui.components.NxSecondaryButton
import cl.duoc.myapplication.ui.components.NxTextButton
import cl.duoc.myapplication.ui.components.NxTextField
import cl.duoc.myapplication.ui.components.SimulationBanner
import cl.duoc.myapplication.ui.theme.Dimens

// Contenido de cada paso del asistente "Nuevo trámite" (F3-T3). Son composables sin estado:
// reciben el estado y avisan con callbacks; el ViewModel decide.

/** Acciones que los pasos le piden al ViewModel. */
internal class AccionesAsistente(
    val onOrigen: (OrigenTramite) -> Unit = {},
    val onBuscarFormato: (String) -> Unit = {},
    val onCategoria: (String?) -> Unit = {},
    val onFormato: (Formato) -> Unit = {},
    val onReintentarFormatos: () -> Unit = {},
    val onTipoPersona: (String) -> Unit = {},
    val onRut: (String) -> Unit = {},
    val onNombre: (String) -> Unit = {},
    val onApellido: (String) -> Unit = {},
    val onRazonSocial: (String) -> Unit = {},
    val onDireccion: (String) -> Unit = {},
    val onRepresentante: (String) -> Unit = {},
    val onNombreFirmante: (String) -> Unit = {},
    val onCorreoFirmante: (String) -> Unit = {},
    val onAgregarFirmante: () -> Unit = {},
    val onQuitarFirmante: (String) -> Unit = {},
    val onCampoFormato: (String, String) -> Unit = { _, _ -> },
    val onAdjuntar: () -> Unit = {},
    val onTomarFoto: () -> Unit = {},
    val onVerDocumento: (Documento) -> Unit = {},
    val onQuitarDocumento: (Documento) -> Unit = {},
    val onMoverDocumento: (Documento, Boolean) -> Unit = { _, _ -> },
    val onTipoFirma: (TipoFirma) -> Unit = {},
    val onDeclaracion: (Boolean) -> Unit = {},
    val onEditarPaso: (PasoAsistente) -> Unit = {}
)

@Composable
private fun TituloSeccion(texto: String, modifier: Modifier = Modifier) {
    Text(
        text = texto,
        style = MaterialTheme.typography.titleMedium,
        modifier = modifier.semantics { heading() }
    )
}

@Composable
private fun Ayuda(texto: String) {
    Text(text = texto, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun TextoError(texto: String?) {
    if (texto != null) Text(text = texto, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
}

/** Tarjeta elegible (opción de radio): borde dorado e ícono de check cuando está elegida. */
@Composable
private fun TarjetaElegible(
    seleccionada: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitada: Boolean = true,
    contenido: @Composable () -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (habilitada) 1f else 0.5f)
            .selectable(selected = seleccionada, enabled = habilitada, role = Role.RadioButton, onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = if (seleccionada) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            if (seleccionada) 2.dp else Dimens.AnchoBorde,
            if (seleccionada) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(Dimens.EspacioM),
            horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS + Dimens.EspacioXs)
        ) {
            Icon(
                imageVector = if (seleccionada) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (seleccionada) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.EspacioXs)) {
                contenido()
            }
        }
    }
}

// --- Paso 1: origen ---

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PasoOrigen(estado: ProcedureUiState, acciones: AccionesAsistente) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS + Dimens.EspacioXs)) {
        Column(modifier = Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
            TarjetaElegible(
                seleccionada = estado.origen == OrigenTramite.FORMATO,
                onClick = { acciones.onOrigen(OrigenTramite.FORMATO) }
            ) {
                Text("Usar un formato", style = MaterialTheme.typography.titleMedium)
                Ayuda("Elige una plantilla del catálogo y completa sus datos; NotariaX arma el documento.")
            }
            TarjetaElegible(
                seleccionada = estado.origen == OrigenTramite.PROPIO,
                onClick = { acciones.onOrigen(OrigenTramite.PROPIO) }
            ) {
                Text("Subir mis documentos", style = MaterialTheme.typography.titleMedium)
                Ayuda("Ya tienes el documento listo: adjúntalo en PDF o tómale una foto.")
            }
        }

        if (estado.origen == OrigenTramite.FORMATO) {
            TituloSeccion("Catálogo de formatos", Modifier.padding(top = Dimens.EspacioS))
            OutlinedTextField(
                value = estado.busquedaFormato,
                onValueChange = acciones.onBuscarFormato,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Buscar formato (ej: poder, arriendo)") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (estado.busquedaFormato.isNotEmpty()) {
                        IconButton(onClick = { acciones.onBuscarFormato("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Borrar búsqueda")
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.large
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
                ChipOpcion("Todas", estado.categoriaFormato == null) { acciones.onCategoria(null) }
                estado.categoriasFormato.forEach { categoria ->
                    ChipOpcion(categoria, estado.categoriaFormato == categoria) { acciones.onCategoria(categoria) }
                }
            }
            when {
                estado.cargandoFormatos && estado.formatos.isEmpty() -> LoadingSkeleton(tarjetas = 2)
                estado.errorFormatos != null && estado.formatos.isEmpty() ->
                    ErrorState(mensaje = estado.errorFormatos, onReintentar = acciones.onReintentarFormatos)
                estado.formatosVisibles.isEmpty() -> EmptyState(
                    icono = Icons.Outlined.Article,
                    titulo = "Sin formatos",
                    mensaje = "Ningún formato coincide con la búsqueda. Prueba con otra palabra o categoría."
                )
                else -> Column(
                    modifier = Modifier.selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)
                ) {
                    estado.formatosVisibles.forEach { formato ->
                        TarjetaFormato(formato, estado.formato?.id == formato.id) { acciones.onFormato(formato) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChipOpcion(texto: String, seleccionado: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = seleccionado,
        onClick = onClick,
        label = { Text(texto) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    )
}

@Composable
private fun TarjetaFormato(formato: Formato, seleccionado: Boolean, onClick: () -> Unit) {
    TarjetaElegible(seleccionada = seleccionado, onClick = onClick) {
        Text(formato.nombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Ayuda(formato.descripcion)
        Text(
            text = "${formato.categoria} · Firma ${formato.tiposFirmaPermitidos.sortedBy { it.ordinal }.joinToString(", ") { it.etiqueta.lowercase() }}" +
                " · desde ${formatearPesos(formato.precioReferencia)}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

// --- Paso 2: antecedentes ---

@Composable
internal fun PasoAntecedentes(estado: ProcedureUiState, acciones: AccionesAsistente) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS + Dimens.EspacioXs)) {
        TituloSeccion("Solicitante del trámite")
        // F9-T3: deja claro que no es un registro; la cuenta ya existe
        Ayuda(
            estado.solicitanteDeLaCuenta?.let {
                "Usamos los datos de tu cuenta ($it). Si el trámite es para otra persona o empresa, cámbialos aquí: tu cuenta no cambia."
            } ?: "Ingresa los datos de la persona o empresa que pide este trámite. No es un registro: tu cuenta ya está creada."
        )
        CustomRadioGroup(
            options = listOf(TipoPersona.NATURAL, TipoPersona.EMPRESA),
            selectedOption = estado.tipoPersona,
            onOptionSelected = acciones.onTipoPersona
        )
        if (estado.tipoPersona == TipoPersona.EMPRESA) {
            NxTextField(
                estado.rut, acciones.onRut, "RUT de la empresa", placeholder = "76.123.456-0",
                leadingIcon = Icons.Filled.Badge, errorMessage = estado.rutError
            )
            NxTextField(
                estado.razonSocial, acciones.onRazonSocial, "Razón social",
                leadingIcon = Icons.Filled.Business, errorMessage = estado.razonSocialError
            )
            NxTextField(
                estado.direccion, acciones.onDireccion, "Dirección",
                leadingIcon = Icons.Filled.LocationOn, errorMessage = estado.direccionError
            )
            NxTextField(
                estado.representante, acciones.onRepresentante, "Representante legal",
                leadingIcon = Icons.Filled.Person, errorMessage = estado.representanteError
            )
            OtrosFirmantes(estado, acciones)
        } else {
            NxTextField(
                estado.rut, acciones.onRut, "RUT", placeholder = "12.345.678-5",
                leadingIcon = Icons.Filled.Badge, errorMessage = estado.rutError
            )
            NxTextField(
                estado.nombre, acciones.onNombre, "Nombre",
                leadingIcon = Icons.Filled.Person, errorMessage = estado.nombreError
            )
            NxTextField(
                estado.apellido, acciones.onApellido, "Apellido",
                leadingIcon = Icons.Filled.Person, errorMessage = estado.apellidoError
            )
        }

        estado.formato?.let { formato ->
            HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.EspacioS), color = MaterialTheme.colorScheme.outlineVariant)
            TituloSeccion("Datos del formato: ${formato.nombre}")
            Ayuda("Usa solo datos inventados: es una demostración.")
            formato.campos.forEach { campo ->
                CampoDinamico(
                    campo = campo,
                    valor = estado.datosFormato[campo.clave].orEmpty(),
                    error = estado.erroresFormato[campo.clave],
                    onCambio = { acciones.onCampoFormato(campo.clave, it) }
                )
            }
        }
    }
}

/**
 * F6-T4: personas de la empresa que también deben firmar ("invita a tus trabajadores a firmar").
 * El trámite llega al notario cuando firman todas; sus firmas se simulan desde el detalle.
 */
@Composable
private fun OtrosFirmantes(estado: ProcedureUiState, acciones: AccionesAsistente) {
    HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.EspacioS), color = MaterialTheme.colorScheme.outlineVariant)
    TituloSeccion("Otros firmantes (opcional)")
    Ayuda(
        "Agrega a quienes también deben firmar. El trámite se enviará al notario cuando todos firmen. " +
            "No se envían correos: es una simulación, usa correos de prueba (.test)."
    )
    estado.firmantes.forEach { firmante ->
        NxFilaFirmante(firmante, accion = { NxQuitarFirmante(firmante) { acciones.onQuitarFirmante(firmante.correo) } })
    }
    if (estado.firmantes.size < MultiFirma.MAXIMO) {
        NxTextField(
            estado.nombreFirmante, acciones.onNombreFirmante, "Nombre del firmante",
            leadingIcon = Icons.Filled.Person, errorMessage = estado.nombreFirmanteError
        )
        NxTextField(
            estado.correoFirmante, acciones.onCorreoFirmante, "Correo del firmante",
            placeholder = "nombre@notariax.test", leadingIcon = Icons.Filled.Email,
            keyboardType = KeyboardType.Email, errorMessage = estado.correoFirmanteError
        )
        NxSecondaryButton(text = "Agregar firmante", onClick = acciones.onAgregarFirmante, icon = Icons.Filled.PersonAdd)
    } else {
        Ayuda("Llegaste al máximo de ${MultiFirma.MAXIMO} firmantes.")
    }
}

/** Campo del formulario dinámico: el teclado, el ícono y la ayuda dependen del tipo. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CampoDinamico(campo: CampoFormato, valor: String, error: String?, onCambio: (String) -> Unit) {
    val etiqueta = if (campo.obligatorio) campo.etiqueta else "${campo.etiqueta} (opcional)"
    if (campo.tipo == TipoCampo.SELECCION) {
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.EspacioXs)) {
            Text(etiqueta, style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
                campo.opciones.forEach { opcion -> ChipOpcion(opcion, valor == opcion) { onCambio(opcion) } }
            }
            TextoError(error)
        }
        return
    }
    val (icono, teclado, ayuda) = when (campo.tipo) {
        TipoCampo.RUT -> Triple(Icons.Filled.Badge, KeyboardType.Text, "Ej: 12.345.678-5")
        TipoCampo.FECHA -> Triple(Icons.Filled.CalendarMonth, KeyboardType.Number, "dd-mm-aaaa")
        TipoCampo.MONTO -> Triple(Icons.Filled.Payments, KeyboardType.Number, "En pesos, ej: 350.000")
        else -> Triple(Icons.Filled.Description, KeyboardType.Text, null)
    }
    NxTextField(
        value = valor, onValueChange = onCambio, label = etiqueta,
        placeholder = ayuda, leadingIcon = icono, keyboardType = teclado, errorMessage = error
    )
}

// --- Paso 3: documentos ---

@Composable
internal fun PasoDocumentos(estado: ProcedureUiState, acciones: AccionesAsistente) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS + Dimens.EspacioXs)) {
        NxCard {
            Column(modifier = Modifier.padding(Dimens.EspacioM), verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
                TituloSeccion("Documentos requeridos")
                if (estado.origen == OrigenTramite.FORMATO) {
                    ItemChecklist("Documento «${estado.formato?.nombre.orEmpty()}»: lo arma NotariaX con tus datos", cumplido = true)
                    ItemChecklist("Antecedentes de respaldo (opcional)", cumplido = estado.documentos.isNotEmpty(), opcional = true)
                } else {
                    ItemChecklist("Al menos un documento del trámite", cumplido = estado.documentos.isNotEmpty())
                }
                Ayuda("PDF, JPG o PNG; hasta ${AsistenteTramite.maximoAdjuntos(estado)} archivos de ${ValidadorArchivos.MAX_BYTES / (1024 * 1024)} MB. Usa solo documentos de prueba, sin datos reales.")
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
            NxSecondaryButton(text = "Adjuntar", onClick = acciones.onAdjuntar, modifier = Modifier.weight(1f), icon = Icons.Filled.UploadFile)
            NxSecondaryButton(text = "Tomar foto", onClick = acciones.onTomarFoto, modifier = Modifier.weight(1f), icon = Icons.Filled.CameraAlt)
        }

        estado.documentos.forEachIndexed { indice, documento ->
            FilaDocumento(
                documento = documento,
                esPrimero = indice == 0,
                esUltimo = indice == estado.documentos.lastIndex,
                acciones = acciones
            )
        }
        TextoError(estado.documentosError)
    }
}

@Composable
private fun ItemChecklist(texto: String, cumplido: Boolean, opcional: Boolean = false) {
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) {
            stateDescription = when {
                cumplido -> "Listo"
                opcional -> "Opcional"
                else -> "Pendiente"
            }
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)
    ) {
        Icon(
            imageVector = if (cumplido) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (cumplido) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Text(texto, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun FilaDocumento(documento: Documento, esPrimero: Boolean, esUltimo: Boolean, acciones: AccionesAsistente) {
    val esPdf = documento.mimeType == "application/pdf" || documento.nombre.endsWith(".pdf", ignoreCase = true)
    NxCard(onClick = { acciones.onVerDocumento(documento) }) {
        Row(
            modifier = Modifier.padding(start = Dimens.EspacioM, top = Dimens.EspacioXs, bottom = Dimens.EspacioXs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Miniatura por tipo de archivo
            Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.primaryContainer) {
                Icon(
                    imageVector = if (esPdf) Icons.Filled.PictureAsPdf else Icons.Filled.Image,
                    contentDescription = if (esPdf) "PDF" else "Imagen",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(Dimens.EspacioS)
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = Dimens.EspacioS + Dimens.EspacioXs)
            ) {
                Text(documento.nombre, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = (if (esPrimero) "Principal · " else "") + formatearPeso(documento.tamanoBytes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = { acciones.onMoverDocumento(documento, true) }, enabled = !esPrimero) {
                Icon(Icons.Filled.ArrowUpward, contentDescription = "Subir ${documento.nombre}")
            }
            IconButton(onClick = { acciones.onMoverDocumento(documento, false) }, enabled = !esUltimo) {
                Icon(Icons.Filled.ArrowDownward, contentDescription = "Bajar ${documento.nombre}")
            }
            IconButton(onClick = { acciones.onQuitarDocumento(documento) }) {
                Icon(Icons.Filled.Close, contentDescription = "Quitar ${documento.nombre}")
            }
        }
    }
}

/** "1,2 MB" o "340 KB"; vacío si no se conoce el peso. */
internal fun formatearPeso(bytes: Long?): String = when {
    bytes == null || bytes <= 0 -> "Peso desconocido"
    bytes >= 1024 * 1024 -> String.format(java.util.Locale.forLanguageTag("es-CL"), "%.1f MB", bytes / (1024.0 * 1024.0))
    else -> "${(bytes + 1023) / 1024} KB"
}

// --- Paso 4: tipo de firma ---

@Composable
internal fun PasoFirma(estado: ProcedureUiState, acciones: AccionesAsistente) {
    val permitidos = estado.formato?.tiposFirmaPermitidos ?: TipoFirma.entries.toSet()
    Column(
        modifier = Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS + Dimens.EspacioXs)
    ) {
        Ayuda("Las tres firmas pasan por la revisión del notario. Precios y plazos son referenciales.")
        TipoFirma.entries.forEach { tipo ->
            val info = CatalogoFirmas.info.getValue(tipo)
            val habilitada = tipo in permitidos
            TarjetaElegible(
                seleccionada = estado.tipoFirma == tipo,
                habilitada = habilitada,
                onClick = { acciones.onTipoFirma(tipo) }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Firma ${tipo.etiqueta.lowercase()}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text(formatearPesos(info.precioReferencia), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                }
                Ayuda(info.resumen)
                info.incluye.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                Text("Tiempo estimado: ${info.tiempoEstimado}", style = MaterialTheme.typography.labelMedium)
                if (!habilitada) {
                    Text(
                        "No disponible para «${estado.formato?.nombre.orEmpty()}»",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
        if (estado.tipoFirma != TipoFirma.SIMPLE) SimulationBanner()
    }
}

// --- Paso 5: resumen ---

@Composable
internal fun PasoResumen(estado: ProcedureUiState, acciones: AccionesAsistente) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS + Dimens.EspacioXs)) {
        SeccionResumen("Origen", PasoAsistente.ORIGEN, acciones) {
            Linea(if (estado.origen == OrigenTramite.FORMATO) "Formato: ${estado.formato?.nombre.orEmpty()}" else "Documentos propios")
        }
        SeccionResumen("Antecedentes", PasoAsistente.ANTECEDENTES, acciones) {
            Linea(estado.tipoPersona)
            if (estado.tipoPersona == TipoPersona.EMPRESA) {
                Linea("${estado.razonSocial} · RUT ${estado.rut}")
                Linea("Dirección: ${estado.direccion}")
                Linea("Representante: ${estado.representante}")
                if (estado.firmantes.isNotEmpty()) {
                    Linea("Otros firmantes (${estado.firmantes.size}): " + estado.firmantes.joinToString { it.nombre })
                    Linea("Se enviará al notario cuando todos firmen")
                }
            } else {
                Linea("${estado.nombre} ${estado.apellido} · RUT ${estado.rut}")
            }
            estado.formato?.campos?.forEach { campo ->
                val valor = estado.datosFormato[campo.clave]?.takeIf { it.isNotBlank() } ?: "—"
                Linea("${campo.etiqueta}: $valor")
            }
        }
        SeccionResumen("Documentos", PasoAsistente.DOCUMENTOS, acciones) {
            if (estado.origen == OrigenTramite.FORMATO) Linea("Documento del formato (lo arma NotariaX)")
            if (estado.documentos.isEmpty() && estado.origen != OrigenTramite.FORMATO) Linea("Sin documentos")
            estado.documentos.forEach { Linea("${it.nombre} (${formatearPeso(it.tamanoBytes)})") }
        }
        SeccionResumen("Firma", PasoAsistente.FIRMA, acciones) {
            val info = CatalogoFirmas.info.getValue(estado.tipoFirma)
            Linea("Firma ${estado.tipoFirma.etiqueta.lowercase()} · ${formatearPesos(info.precioReferencia)} (referencial)")
            Linea("Tiempo estimado: ${info.tiempoEstimado}")
        }
        // F6-T6: cobro simulado, tipo boleta (no hay pagos reales)
        NxBoleta(Checkout.boleta(estado.tipoFirma, estado.formato?.nombre.takeIf { estado.origen == OrigenTramite.FORMATO }))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.AreaTactilMinima)
                .toggleable(value = estado.declaracionAceptada, role = Role.Checkbox, onValueChange = acciones.onDeclaracion),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = estado.declaracionAceptada, onCheckedChange = null)
            Text(
                "Declaro que los datos ingresados son ficticios (demo) y que revisé el resumen.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = Dimens.EspacioS)
            )
        }
        TextoError(estado.declaracionError)
        SimulationBanner()
    }
}

@Composable
private fun SeccionResumen(titulo: String, paso: PasoAsistente, acciones: AccionesAsistente, contenido: @Composable () -> Unit) {
    NxCard {
        Column(modifier = Modifier.padding(start = Dimens.EspacioM, end = Dimens.EspacioXs, bottom = Dimens.EspacioM)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TituloSeccion(titulo, Modifier.weight(1f))
                NxTextButton(text = "Editar", onClick = { acciones.onEditarPaso(paso) })
            }
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.EspacioXs)) { contenido() }
        }
    }
}

@Composable
private fun Linea(texto: String) {
    Text(texto, style = MaterialTheme.typography.bodyMedium)
}
