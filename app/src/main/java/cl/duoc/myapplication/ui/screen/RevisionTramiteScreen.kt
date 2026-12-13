package cl.duoc.myapplication.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.myapplication.di.AppViewModelProvider
import cl.duoc.myapplication.domain.PuntoRevision
import cl.duoc.myapplication.domain.RevisionTramite
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.NuevaObservacion
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.model.etiqueta
import cl.duoc.myapplication.ui.components.ErrorState
import cl.duoc.myapplication.ui.components.LoadingSkeleton
import cl.duoc.myapplication.ui.components.NxCard
import cl.duoc.myapplication.ui.components.NxPrimaryButton
import cl.duoc.myapplication.ui.components.NxSeccionColapsable
import cl.duoc.myapplication.ui.components.NxSecondaryButton
import cl.duoc.myapplication.ui.components.NxTextButton
import cl.duoc.myapplication.ui.components.NxTextField
import cl.duoc.myapplication.ui.components.NxTopBar
import cl.duoc.myapplication.ui.components.StatusChip
import cl.duoc.myapplication.ui.components.Timeline
import cl.duoc.myapplication.ui.components.rellenoConTeclado
import cl.duoc.myapplication.ui.format.formatearFechaHora
import cl.duoc.myapplication.ui.theme.Dimens
import cl.duoc.myapplication.ui.theme.NotariaxmovilTheme
import cl.duoc.myapplication.ui.theme.NxTheme
import cl.duoc.myapplication.viewmodel.DialogoRevision
import cl.duoc.myapplication.viewmodel.RevisionEvento
import cl.duoc.myapplication.viewmodel.RevisionTramiteViewModel
import cl.duoc.myapplication.viewmodel.RevisionUiState

/** Revisión de un trámite por el notario (F5-T3). Se abre desde la bandeja. */
@Composable
fun RevisionTramiteScreen(
    procedureId: String,
    onNavigateBack: () -> Unit,
    onVerDocumento: (Documento) -> Unit,
    viewModel: RevisionTramiteViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    LaunchedEffect(procedureId) { viewModel.cargar(procedureId) }
    val estado = viewModel.uiState.collectAsStateWithLifecycle().value
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is RevisionEvento.Mensaje -> snackbar.showSnackbar(evento.texto)
            }
        }
    }

    Scaffold(
        topBar = { NxTopBar(title = "Revisión del trámite", onBackClick = onNavigateBack) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { relleno ->
        val modificador = Modifier.rellenoConTeclado(relleno).fillMaxSize()
        val tramite = estado.tramite
        when {
            estado.cargando -> LoadingSkeleton(modifier = modificador.padding(Dimens.EspacioM), tarjetas = 3)
            tramite == null -> Box(modificador, contentAlignment = Alignment.Center) {
                ErrorState(mensaje = estado.errorCarga ?: "No se pudo cargar el trámite", onReintentar = viewModel::recargar)
            }
            else -> ContenidoRevision(
                tramite = tramite,
                estado = estado,
                modifier = modificador,
                acciones = AccionesRevision(
                    onVerDocumento = onVerDocumento,
                    onTomar = viewModel::onTomar,
                    onMarcar = viewModel::onMarcar,
                    onAbrirDevolucion = viewModel::onAbrirDevolucion,
                    onCerrarDevolucion = viewModel::onCerrarDevolucion,
                    onAgregarObservacion = viewModel::onAgregarObservacion,
                    onTextoObservacion = viewModel::onTextoObservacion,
                    onDocumentoObservacion = viewModel::onDocumentoObservacion,
                    onQuitarObservacion = viewModel::onQuitarObservacion,
                    onEnviarDevolucion = viewModel::onEnviarDevolucion,
                    onPedirAprobacion = viewModel::onPedirAprobacion,
                    onPedirRechazo = viewModel::onPedirRechazo
                )
            )
        }
    }

    when (estado.dialogo) {
        DialogoRevision.APROBAR -> DialogoConTexto(
            titulo = "¿Aprobar el trámite?",
            mensaje = "Se aprueba y se finaliza enseguida: el sistema genera el código de verificación NX y el cliente podrá compartirlo.",
            etiqueta = "Comentario para el cliente (opcional)",
            valor = estado.comentarioAprobacion,
            error = null,
            textoConfirmar = "Aprobar",
            enCurso = estado.accionEnCurso,
            onValor = viewModel::onComentarioAprobacion,
            onConfirmar = viewModel::onConfirmarAprobacion,
            onCancelar = viewModel::onCerrarDialogo
        )
        DialogoRevision.RECHAZAR -> DialogoConTexto(
            titulo = "¿Rechazar el trámite?",
            mensaje = "El rechazo es definitivo: el cliente no podrá corregirlo y tendrá que iniciar uno nuevo.",
            etiqueta = "Motivo del rechazo (obligatorio)",
            valor = estado.motivoRechazo,
            error = estado.errorRechazo,
            textoConfirmar = "Rechazar",
            enCurso = estado.accionEnCurso,
            onValor = viewModel::onMotivoRechazo,
            onConfirmar = viewModel::onConfirmarRechazo,
            onCancelar = viewModel::onCerrarDialogo
        )
        null -> Unit
    }
}

/** Agrupa los callbacks de la pantalla para no pasar doce parámetros sueltos. */
private class AccionesRevision(
    val onVerDocumento: (Documento) -> Unit = {},
    val onTomar: () -> Unit = {},
    val onMarcar: (PuntoRevision, Boolean) -> Unit = { _, _ -> },
    val onAbrirDevolucion: () -> Unit = {},
    val onCerrarDevolucion: () -> Unit = {},
    val onAgregarObservacion: () -> Unit = {},
    val onTextoObservacion: (Int, String) -> Unit = { _, _ -> },
    val onDocumentoObservacion: (Int, String) -> Unit = { _, _ -> },
    val onQuitarObservacion: (Int) -> Unit = {},
    val onEnviarDevolucion: () -> Unit = {},
    val onPedirAprobacion: () -> Unit = {},
    val onPedirRechazo: () -> Unit = {}
)

@Composable
private fun ContenidoRevision(tramite: Procedure, estado: RevisionUiState, modifier: Modifier = Modifier, acciones: AccionesRevision) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(Dimens.EspacioM),
        verticalArrangement = Arrangement.spacedBy(Dimens.EspacioM)
    ) {
        CabeceraRevision(tramite)

        NxSeccionColapsable(titulo = "Antecedentes", icono = Icons.Filled.Badge) {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
                DatoRevision("Nombre o razón social", tramite.nombreCompleto)
                DatoRevision("RUT", tramite.rut)
                DatoRevision("Tipo de persona", tramite.tipoPersona)
                if (tramite.direccion.isNotBlank()) DatoRevision("Dirección", tramite.direccion)
                if (tramite.representante.isNotBlank()) DatoRevision("Representante legal", tramite.representante)
                estado.formato?.let { formato ->
                    DatoRevision("Formato", formato.nombre)
                    formato.campos.forEach { campo ->
                        DatoRevision(campo.etiqueta, tramite.datosFormato[campo.clave]?.takeIf { it.isNotBlank() } ?: "Sin completar")
                    }
                }
            }
        }

        NxSeccionColapsable(titulo = "Documentos", icono = Icons.Filled.Description, resumen = tramite.documentos.size.toString()) {
            if (tramite.documentos.isEmpty()) Text("El cliente no adjuntó documentos.", style = MaterialTheme.typography.bodyMedium)
            tramite.documentos.forEach { documento ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(onClickLabel = "Abrir documento", role = Role.Button) { acciones.onVerDocumento(documento) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)
                ) {
                    Icon(Icons.Filled.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(documento.nombre, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (documento.version > 1) Text("v${documento.version}", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (estado.observacionesAnteriores.isNotEmpty()) {
            NxSeccionColapsable(
                titulo = "Observaciones anteriores",
                icono = Icons.Filled.ReportProblem,
                abiertaAlInicio = false,
                resumen = estado.observacionesAnteriores.size.toString()
            ) {
                estado.observacionesAnteriores.forEach { observacion ->
                    Text(
                        (if (observacion.resuelta) "✓ " else "• ") + observacion.texto +
                            (observacion.documentoNombre?.let { " ($it)" } ?: ""),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        NxSeccionColapsable(titulo = "Historial", icono = Icons.Filled.History, abiertaAlInicio = false, resumen = estado.eventos.size.toString()) {
            Timeline(eventos = estado.eventos.paraTimeline())
        }

        estado.errorAccion?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }

        when {
            estado.puedeTomar -> {
                Text(
                    "Este trámite espera revisión. Al comenzar, el cliente verá que está en revisión.",
                    style = MaterialTheme.typography.bodyMedium
                )
                NxPrimaryButton(
                    text = "Comenzar revisión",
                    onClick = acciones.onTomar,
                    isLoading = estado.accionEnCurso,
                    enabled = !estado.accionEnCurso,
                    icon = Icons.Filled.PlayArrow
                )
            }
            estado.enRevision && estado.devolviendo -> EditorObservaciones(tramite, estado, acciones)
            estado.enRevision -> {
                Checklist(estado, acciones.onMarcar)
                NxPrimaryButton(
                    text = textoBotonAprobar(estado.pendientesChecklist),
                    onClick = acciones.onPedirAprobacion,
                    enabled = estado.checklistCompleto && !estado.accionEnCurso,
                    icon = Icons.Filled.CheckCircle
                )
                NxSecondaryButton(
                    text = "Devolver con observaciones",
                    onClick = acciones.onAbrirDevolucion,
                    enabled = !estado.accionEnCurso,
                    icon = Icons.AutoMirrored.Filled.Undo
                )
                NxTextButton(
                    text = "Rechazar trámite",
                    onClick = acciones.onPedirRechazo,
                    enabled = !estado.accionEnCurso,
                    icon = Icons.Filled.Block,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            else -> Text(
                when (tramite.estado) {
                    ProcedureStatus.OBSERVADO -> "Devuelto al cliente: esperando su corrección. Volverá a la bandeja cuando la reenvíe."
                    ProcedureStatus.FINALIZADO -> "Trámite aprobado y finalizado" + (tramite.codigoVerificacion?.let { ". Código $it" } ?: "")
                    else -> "Este trámite está ${tramite.estado.etiqueta().lowercase()}: no requiere acciones del notario."
                },
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
private fun CabeceraRevision(tramite: Procedure) {
    NxCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dimens.EspacioM), verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
                Text(
                    tramite.nombreCompleto, style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f).semantics {
                        heading()
                    },
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                StatusChip(estado = tramite.estado)
            }
            Text(
                "N.º ${tramite.id} · Firma ${tramite.tipoFirma.etiqueta.lowercase()} · Recibido: ${formatearFechaHora(tramite.creadoEn)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (tramite.mecanismoFirma.isNotBlank()) {
                Text("Firmado con: ${tramite.mecanismoFirma}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun DatoRevision(etiqueta: String, valor: String) {
    Column {
        Text(etiqueta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor.ifBlank { "—" }, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun Checklist(estado: RevisionUiState, onMarcar: (PuntoRevision, Boolean) -> Unit) {
    NxCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dimens.EspacioM)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
                Icon(Icons.Filled.FactCheck, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Verificación", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                "Marca cada punto que revisaste. Para aprobar deben estar todos.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            estado.checklist.forEach { punto ->
                val marcado = punto.id in estado.marcados
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .toggleable(value = marcado, role = Role.Checkbox, onValueChange = { onMarcar(punto, it) }),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = marcado, onCheckedChange = null)
                    Text(punto.texto, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = Dimens.EspacioS))
                }
            }
        }
    }
}

@Composable
private fun EditorObservaciones(tramite: Procedure, estado: RevisionUiState, acciones: AccionesRevision) {
    val colores = NxTheme.estados.atencion
    Surface(color = colores.contenedor, contentColor = colores.contenido, shape = MaterialTheme.shapes.medium) {
        Text(
            "Escribe qué debe corregir el cliente. Si una observación es sobre un documento, elígelo: así el cliente sabe cuál reemplazar.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(Dimens.EspacioM)
        )
    }
    estado.nuevasObservaciones.forEachIndexed { indice, observacion ->
        NxCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Dimens.EspacioM), verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Observación ${indice + 1}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    if (estado.nuevasObservaciones.size > 1) {
                        IconButton(onClick = { acciones.onQuitarObservacion(indice) }) {
                            Icon(Icons.Filled.Close, contentDescription = "Quitar observación ${indice + 1}")
                        }
                    }
                }
                NxTextField(
                    value = observacion.texto,
                    onValueChange = { acciones.onTextoObservacion(indice, it) },
                    label = "Qué debe corregir",
                    singleLine = false,
                    maxLength = 300
                )
                if (tramite.documentos.isNotEmpty()) {
                    Text("Documento (opcional)", style = MaterialTheme.typography.labelMedium)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
                        tramite.documentos.forEach { documento ->
                            FilterChip(
                                selected = observacion.documentoNombre == documento.nombre,
                                onClick = { acciones.onDocumentoObservacion(indice, documento.nombre) },
                                label = { Text(documento.nombre, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
            }
        }
    }
    estado.errorDevolucion?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
    NxTextButton(text = "Agregar otra observación", onClick = acciones.onAgregarObservacion, icon = Icons.Filled.Add)
    NxPrimaryButton(
        text = "Enviar observaciones al cliente",
        onClick = acciones.onEnviarDevolucion,
        isLoading = estado.accionEnCurso,
        enabled = !estado.accionEnCurso,
        icon = Icons.AutoMirrored.Filled.Undo
    )
    NxSecondaryButton(text = "Volver a la verificación", onClick = acciones.onCerrarDevolucion, enabled = !estado.accionEnCurso)
}

@Composable
private fun DialogoConTexto(
    titulo: String,
    mensaje: String,
    etiqueta: String,
    valor: String,
    error: String?,
    textoConfirmar: String,
    enCurso: Boolean,
    onValor: (String) -> Unit,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!enCurso) onCancelar() },
        title = { Text(titulo) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
                Text(mensaje)
                NxTextField(value = valor, onValueChange = onValor, label = etiqueta, errorMessage = error, singleLine = false, maxLength = 300)
            }
        },
        confirmButton = { TextButton(onClick = onConfirmar, enabled = !enCurso) { Text(textoConfirmar) } },
        dismissButton = { TextButton(onClick = onCancelar, enabled = !enCurso) { Text("Cancelar") } }
    )
}

private val tramiteEjemplo = Procedure(
    id = "12", rut = "11.111.111-1", nombreCompleto = "Cliente Demo", tipoPersona = "Persona natural",
    tipoFirma = TipoFirma.NOTARIADA, estado = ProcedureStatus.EN_REVISION, creadoEn = 1_796_300_000_000,
    documentos = listOf(Documento(uri = "", nombre = "poder.pdf")), mecanismoFirma = "Firma manuscrita digital"
)

@Preview(name = "Revisión oscuro", heightDp = 1100)
@Composable
private fun PreviewRevisionOscuro() = NotariaxmovilTheme(darkTheme = true) {
    ContenidoRevision(
        tramiteEjemplo,
        RevisionUiState(cargando = false, tramite = tramiteEjemplo, checklist = RevisionTramite.checklist(tramiteEjemplo, null), marcados = setOf("rut")),
        Modifier,
        AccionesRevision()
    )
}

@Preview(name = "Devolver claro", heightDp = 900)
@Composable
private fun PreviewDevolverClaro() = NotariaxmovilTheme(darkTheme = false) {
    ContenidoRevision(
        tramiteEjemplo,
        RevisionUiState(
            cargando = false, tramite = tramiteEjemplo, devolviendo = true,
            nuevasObservaciones = listOf(NuevaObservacion("La página 2 no se lee", "poder.pdf"))
        ),
        Modifier,
        AccionesRevision()
    )
}

/** Texto del botón de aprobar: en singular cuando queda un solo punto del checklist. */
internal fun textoBotonAprobar(pendientes: Int): String = when {
    pendientes <= 0 -> "Aprobar"
    pendientes == 1 -> "Aprobar (falta 1 punto)"
    else -> "Aprobar (faltan $pendientes puntos)"
}
