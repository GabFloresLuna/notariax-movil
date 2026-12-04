package cl.duoc.myapplication.ui.screen

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarDuration
import cl.duoc.myapplication.ui.components.NxBoleta
import cl.duoc.myapplication.domain.Checkout
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Context
import androidx.core.content.FileProvider
import java.io.File
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Groups
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import cl.duoc.myapplication.ui.components.NxTextButton
import cl.duoc.myapplication.ui.components.SimulationBanner
import cl.duoc.myapplication.ui.components.NxFilaFirmante
import cl.duoc.myapplication.ui.components.NxProgresoFirmantes
import cl.duoc.myapplication.model.ProcedureStatus
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.myapplication.di.AppViewModelProvider
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.EventoTramite
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.Rol
import cl.duoc.myapplication.model.etiqueta
import cl.duoc.myapplication.ui.components.ConfirmDialog
import cl.duoc.myapplication.ui.components.ErrorState
import cl.duoc.myapplication.ui.components.EstadoDeEvento
import cl.duoc.myapplication.ui.components.EventoDeTimeline
import cl.duoc.myapplication.ui.components.LoadingSkeleton
import cl.duoc.myapplication.ui.components.NxCard
import cl.duoc.myapplication.ui.components.NxPrimaryButton
import cl.duoc.myapplication.ui.components.NxSecondaryButton
import cl.duoc.myapplication.ui.components.NxSeccionColapsable
import cl.duoc.myapplication.ui.components.NxTopBar
import cl.duoc.myapplication.ui.components.StatusChip
import cl.duoc.myapplication.ui.components.Timeline
import cl.duoc.myapplication.ui.components.elementoCompartido
import cl.duoc.myapplication.ui.format.formatearFechaHora
import cl.duoc.myapplication.ui.theme.Dimens
import cl.duoc.myapplication.ui.theme.NxTheme
import cl.duoc.myapplication.viewmodel.DetalleEvento
import cl.duoc.myapplication.viewmodel.DetalleTramiteUiState
import cl.duoc.myapplication.viewmodel.DetalleTramiteViewModel

/**
 * Detalle del trámite: cabecera (código, estado, firma), secciones colapsables y las acciones
 * que la máquina de estados permite al rol actual (cancelar, corregir y reenviar, compartir código).
 */
@Composable
fun DetalleTramiteScreen(
    procedureId: String,
    onNavigateBack: () -> Unit,
    onVerDocumento: (Documento) -> Unit,
    onContinuarBorrador: (String) -> Unit = {},
    onCorregir: (String) -> Unit = {},
    tramiteCorregido: Boolean = false,
    onCorreccionVista: () -> Unit = {},
    viewModel: DetalleTramiteViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    LaunchedEffect(procedureId) { viewModel.cargar(procedureId) }
    // Al volver de corregir (F3-T6): se recarga para mostrar el estado ENVIADO y el nuevo evento
    LaunchedEffect(tramiteCorregido) {
        if (tramiteCorregido) {
            onCorreccionVista()
            viewModel.onTramiteCorregido()
        }
    }
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val vibracion = LocalHapticFeedback.current
    var confirmarCancelacion by rememberSaveable { mutableStateOf(false) }
    val contexto = LocalContext.current
    // F6-T5: "Guardar como" del sistema; no necesita permisos de almacenamiento
    val guardarComo = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        viewModel.guardarDocumentoEn(uri?.toString())
    }

    LaunchedEffect(Unit) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is DetalleEvento.Mensaje -> {
                    vibracion.performHapticFeedback(HapticFeedbackType.Confirm)
                    val reintentar = evento.reintentar
                    val resultado = snackbar.showSnackbar(
                        message = evento.texto,
                        actionLabel = if (reintentar != null) "Reintentar" else null,
                        withDismissAction = reintentar != null,
                        duration = if (reintentar != null) SnackbarDuration.Long else SnackbarDuration.Short
                    )
                    if (resultado == SnackbarResult.ActionPerformed) reintentar?.invoke()
                }
                is DetalleEvento.ElegirDondeGuardar -> guardarComo.launch(evento.nombreArchivo)
                is DetalleEvento.CompartirArchivo -> compartirArchivo(contexto, File(evento.ruta), evento.texto)
            }
        }
    }

    if (confirmarCancelacion) {
        ConfirmDialog(
            titulo = "¿Cancelar el trámite?",
            mensaje = "El trámite quedará cancelado y no podrá continuar. Esta acción no se puede deshacer.",
            textoConfirmar = "Cancelar trámite",
            textoCancelar = "Volver",
            destructivo = true,
            onConfirmar = { confirmarCancelacion = false; viewModel.cancelar() },
            onCancelar = { confirmarCancelacion = false }
        )
    }

    Scaffold(
        topBar = { NxTopBar(title = "Trámite N° $procedureId", onBackClick = onNavigateBack) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { relleno ->
        Box(Modifier.padding(relleno).fillMaxSize()) {
            val tramite = estado.tramite
            when {
                estado.isLoading && tramite == null -> LoadingSkeleton(Modifier.padding(Dimens.EspacioM), tarjetas = 4)
                tramite == null -> ErrorState(
                    mensaje = estado.errorMessage ?: "No se pudo cargar el trámite",
                    onReintentar = viewModel::recargar,
                    modifier = Modifier.align(Alignment.Center)
                )
                else -> ContenidoDetalle(
                    tramite = tramite,
                    estado = estado,
                    onVerDocumento = onVerDocumento,
                    onCancelar = { confirmarCancelacion = true },
                    onCorregir = { onCorregir(tramite.id) },
                    onContinuarBorrador = { onContinuarBorrador(tramite.id) },
                    onSimularFirma = viewModel::simularFirma,
                    onDescargarDocumento = viewModel::descargarDocumento,
                    onCompartirDocumento = viewModel::compartirDocumento
                )
            }
        }
    }
}

/**
 * F6-T4: avance de las firmas de un trámite de empresa. Mientras falten firmas, el cliente puede
 * simular la de cada firmante (no se envían correos reales).
 */
@Composable
private fun SeccionFirmantes(tramite: Procedure, estado: DetalleTramiteUiState, onSimularFirma: (String) -> Unit) {
    NxSeccionColapsable(
        titulo = "Firmantes",
        icono = Icons.Filled.Groups,
        resumen = "${tramite.firmantes.count { it.firmo }}/${tramite.firmantes.size}",
        abiertaAlInicio = estado.puedeSimularFirmas
    ) {
        if (estado.puedeSimularFirmas) SimulationBanner()
        val representante = tramite.representante.ifBlank { "Representante legal" }
        Dato("Representante legal", if (tramite.mecanismoFirma.isNotBlank()) "$representante · firmó" else "$representante · pendiente")
        NxProgresoFirmantes(tramite.firmantes)
        tramite.firmantes.forEach { firmante ->
            NxFilaFirmante(
                firmante,
                accion = if (estado.puedeSimularFirmas && !firmante.firmo) {
                    {
                        NxTextButton(
                            text = "Simular firma",
                            onClick = { onSimularFirma(firmante.correo) },
                            enabled = !estado.accionEnCurso,
                            modifier = Modifier.semantics { contentDescription = "Simular la firma de ${firmante.nombre}" }
                        )
                    }
                } else {
                    null
                }
            )
        }
        if (tramite.estado == ProcedureStatus.PENDIENTE_FIRMA) {
            Text(
                "El trámite se enviará al notario cuando todos hayan firmado.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ContenidoDetalle(
    tramite: Procedure,
    estado: DetalleTramiteUiState,
    onVerDocumento: (Documento) -> Unit,
    onCancelar: () -> Unit,
    onCorregir: () -> Unit,
    onContinuarBorrador: () -> Unit,
    onSimularFirma: (String) -> Unit = {},
    onDescargarDocumento: () -> Unit = {},
    onCompartirDocumento: () -> Unit = {}
) {
    val contexto = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.EspacioM),
        verticalArrangement = Arrangement.spacedBy(Dimens.EspacioM)
    ) {
        estado.aviso?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }

        Cabecera(tramite)

        if (estado.observacionesPendientes.isNotEmpty()) {
            AvisoObservaciones(estado.observacionesPendientes.size)
        }

        NxSeccionColapsable(titulo = "Antecedentes", icono = Icons.Filled.Badge) {
            Dato("Nombre o razón social", tramite.nombreCompleto)
            Dato("RUT", tramite.rut)
            Dato("Tipo de persona", tramite.tipoPersona)
            if (tramite.direccion.isNotBlank()) Dato("Dirección", tramite.direccion)
            if (tramite.representante.isNotBlank()) Dato("Representante legal", tramite.representante)
        }

        if (tramite.firmantes.isNotEmpty()) {
            SeccionFirmantes(tramite, estado, onSimularFirma)
        }

        NxSeccionColapsable(
            titulo = "Documentos",
            icono = Icons.Filled.Description,
            resumen = if (tramite.documentosCargados) tramite.documentos.size.toString() else null
        ) {
            if (tramite.documentos.isEmpty()) {
                Text("Este trámite no tiene documentos adjuntos.", style = MaterialTheme.typography.bodyMedium)
            }
            tramite.documentos.forEach { documento ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(onClickLabel = "Abrir documento", role = Role.Button) { onVerDocumento(documento) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)
                ) {
                    Icon(Icons.Filled.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(documento.nombre, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (documento.version > 1) Text("v${documento.version}", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        NxSeccionColapsable(titulo = "Firma", icono = Icons.Filled.Draw, abiertaAlInicio = false) {
            Dato("Tipo de firma", tramite.tipoFirma.etiqueta)
            Dato("Mecanismo", tramite.mecanismoFirma.ifBlank { "Aún sin firmar" })
            Dato("Fecha de firma", estado.firmadoEn?.let { formatearFechaHora(it) } ?: "Aún sin firmar")
        }

        // F6-T6: boleta simulada del trámite ya firmado (precio de referencia, sin cobro real)
        if (tramite.mecanismoFirma.isNotBlank()) {
            NxSeccionColapsable(titulo = "Boleta (simulada)", icono = Icons.Filled.ReceiptLong, abiertaAlInicio = false) {
                NxBoleta(Checkout.boleta(tramite.tipoFirma), titulo = "Boleta N.º SIM-${tramite.id.padStart(6, '0')}")
            }
        }

        NxSeccionColapsable(
            titulo = "Observaciones",
            icono = Icons.Filled.ReportProblem,
            abiertaAlInicio = estado.observacionesPendientes.isNotEmpty(),
            resumen = estado.observaciones.size.toString()
        ) {
            if (estado.observaciones.isEmpty()) {
                Text("El notario no ha dejado observaciones.", style = MaterialTheme.typography.bodyMedium)
            }
            estado.observaciones.sortedBy { it.resuelta }.forEach { observacion ->
                val colores = if (observacion.resuelta) NxTheme.estados.neutro else NxTheme.estados.atencion
                Surface(color = colores.contenedor, contentColor = colores.contenido, shape = MaterialTheme.shapes.small) {
                    Column(Modifier.fillMaxWidth().padding(Dimens.EspacioS)) {
                        Text(
                            if (observacion.resuelta) "Atendida" else "Pendiente",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(observacion.texto, style = MaterialTheme.typography.bodyMedium)
                        observacion.documentoNombre?.let { Text("Documento: $it", style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
        }

        NxSeccionColapsable(titulo = "Historial", icono = Icons.Filled.History, resumen = estado.eventos.size.toString()) {
            estado.avisoHistorial?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
            Timeline(eventos = estado.eventos.paraTimeline())
        }

        // Acciones permitidas por la máquina de estados para este rol
        if (estado.puedeContinuarBorrador) {
            NxPrimaryButton(text = "Continuar borrador", onClick = onContinuarBorrador, icon = Icons.Filled.EditNote)
        }
        if (estado.puedeReenviar) {
            // F3-T6: se corrige en su propia pantalla; ahí no se puede reenviar con observaciones sin atender
            NxPrimaryButton(
                text = "Corregir y reenviar",
                onClick = onCorregir,
                enabled = !estado.accionEnCurso,
                icon = Icons.AutoMirrored.Filled.Send
            )
        }
        if (estado.puedeDescargarDocumento) {
            DocumentoFinalizado(estado.preparandoDocumento, onDescargarDocumento, onCompartirDocumento)
        }
        if (estado.puedeCompartirCodigo) {
            NxSecondaryButton(
                text = "Compartir código ${tramite.codigoVerificacion}",
                icon = Icons.Filled.Share,
                onClick = {
                    val texto = "Verifica mi trámite NotariaX con el código ${tramite.codigoVerificacion} (documento ficticio, MVP académico)."
                    val envio = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, texto)
                    contexto.startActivity(Intent.createChooser(envio, "Compartir código"))
                }
            )
        }
        if (estado.puedeCancelar) {
            NxSecondaryButton(text = "Cancelar trámite", onClick = onCancelar, enabled = !estado.accionEnCurso)
        }
    }
}

/** F6-T5: el documento con su código y QR en el pie, para guardarlo o enviarlo. */
@Composable
private fun DocumentoFinalizado(preparando: Boolean, onDescargar: () -> Unit, onCompartir: () -> Unit) {
    NxCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dimens.EspacioM), verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
            Text("Documento finalizado", style = MaterialTheme.typography.titleMedium)
            Text(
                "Incluye el código de verificación y su QR en el pie de cada página.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            NxPrimaryButton(text = "Descargar documento", onClick = onDescargar, isLoading = preparando, enabled = !preparando, icon = Icons.Filled.Download)
            NxSecondaryButton(text = "Compartir documento", onClick = onCompartir, enabled = !preparando, icon = Icons.Filled.Share)
        }
    }
}

// Menú de compartir de Android con el PDF (vía FileProvider, solo lectura para la app elegida)
private fun compartirArchivo(contexto: Context, archivo: File, texto: String) {
    val uri = FileProvider.getUriForFile(contexto, "${contexto.packageName}.fileprovider", archivo)
    val envio = Intent(Intent.ACTION_SEND)
        .setType("application/pdf")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .putExtra(Intent.EXTRA_TEXT, texto)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    contexto.startActivity(Intent.createChooser(envio, "Compartir documento"))
}

@Composable
private fun Cabecera(tramite: Procedure) {
    // Mismo "elemento compartido" que la tarjeta de la lista: la tarjeta crece hasta aquí
    NxCard(modifier = Modifier.fillMaxWidth().elementoCompartido("tramite-${tramite.id}")) {
        Column(Modifier.padding(Dimens.EspacioM), verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
                Text(
                    tramite.nombreCompleto,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f).semantics { heading() },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                StatusChip(estado = tramite.estado)
            }
            Text(
                tramite.codigoVerificacion?.let { "Código de verificación: $it" } ?: "El código de verificación se genera al finalizar",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "Firma ${tramite.tipoFirma.etiqueta.lowercase()} · Creado: ${formatearFechaHora(tramite.creadoEn)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            tramite.actualizadoEn?.let {
                Text("Último cambio: ${formatearFechaHora(it)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun AvisoObservaciones(cantidad: Int) {
    val colores = NxTheme.estados.atencion
    Surface(color = colores.contenedor, contentColor = colores.contenido, shape = MaterialTheme.shapes.medium) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(Dimens.EspacioM),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)
        ) {
            Icon(Icons.Filled.ReportProblem, contentDescription = null)
            Text(
                if (cantidad == 1) "Tienes 1 observación pendiente. Corrígela y reenvía el trámite."
                else "Tienes $cantidad observaciones pendientes. Corrígelas y reenvía el trámite.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun Dato(etiqueta: String, valor: String) {
    Column {
        Text(etiqueta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Cada evento del historial como paso de la línea de tiempo; el último es el estado actual. */
internal fun List<EventoTramite>.paraTimeline(): List<EventoDeTimeline> = mapIndexed { indice, evento ->
    val quien = when (evento.actorRol) {
        Rol.SISTEMA -> evento.actorNombre.ifBlank { "Sistema" }
        else -> evento.actorNombre.ifBlank { evento.actorRol.name.lowercase().replaceFirstChar { it.uppercase() } }
    }
    EventoDeTimeline(
        titulo = evento.estadoNuevo.etiqueta(),
        detalle = listOfNotNull("Por $quien", evento.comentario).joinToString(" · "),
        fecha = formatearFechaHora(evento.creadoEn),
        estado = if (indice == lastIndex) EstadoDeEvento.ACTUAL else EstadoDeEvento.COMPLETADO
    )
}
