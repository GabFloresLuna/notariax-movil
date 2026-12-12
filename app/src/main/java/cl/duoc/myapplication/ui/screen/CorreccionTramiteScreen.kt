package cl.duoc.myapplication.ui.screen

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.myapplication.di.AppViewModelProvider
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.Observacion
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.ReemplazoDocumento
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.model.TipoPersona
import cl.duoc.myapplication.ui.components.ErrorState
import cl.duoc.myapplication.ui.components.LoadingSkeleton
import cl.duoc.myapplication.ui.components.NxCard
import cl.duoc.myapplication.ui.components.NxPrimaryButton
import cl.duoc.myapplication.ui.components.NxSeccionColapsable
import cl.duoc.myapplication.ui.components.NxTextButton
import cl.duoc.myapplication.ui.components.NxTextField
import cl.duoc.myapplication.ui.components.NxTopBar
import cl.duoc.myapplication.ui.components.rellenoConTeclado
import cl.duoc.myapplication.ui.theme.Dimens
import cl.duoc.myapplication.ui.theme.NotariaxmovilTheme
import cl.duoc.myapplication.ui.theme.NxTheme
import cl.duoc.myapplication.viewmodel.CampoCorreccion
import cl.duoc.myapplication.viewmodel.CorreccionEvento
import cl.duoc.myapplication.viewmodel.CorreccionTramiteViewModel
import cl.duoc.myapplication.viewmodel.CorreccionUiState

/** Acciones de la pantalla de corrección (por defecto no hacen nada: sirve para las vistas previas). */
data class AccionesCorreccion(
    val onAtendida: (Observacion, Boolean) -> Unit = { _, _ -> },
    val onReemplazar: (Documento) -> Unit = {},
    val onDeshacerReemplazo: (Documento) -> Unit = {},
    val onVerDocumento: (Documento) -> Unit = {},
    val onRut: (String) -> Unit = {},
    val onNombre: (String) -> Unit = {},
    val onDireccion: (String) -> Unit = {},
    val onRepresentante: (String) -> Unit = {},
    val onCampoFormato: (String, String) -> Unit = { _, _ -> },
    val onReenviar: () -> Unit = {}
)

/**
 * F3-T6: corregir un trámite OBSERVADO. Muestra cada observación pendiente, deja reemplazar
 * documentos (versión + 1) y editar datos, y solo reenvía cuando todas están marcadas como atendidas.
 */
@Composable
fun CorreccionTramiteScreen(
    procedureId: String,
    onNavigateBack: () -> Unit,
    onReenviado: () -> Unit,
    onVerDocumento: (Documento) -> Unit,
    viewModel: CorreccionTramiteViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    LaunchedEffect(procedureId) { viewModel.cargar(procedureId) }
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                CorreccionEvento.Reenviado -> onReenviado()
            }
        }
    }

    // Índice del documento que se va a reemplazar, para usarlo cuando el selector responde
    var reemplazando by rememberSaveable { mutableStateOf<Int?>(null) }
    val selector = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val documento = reemplazando?.let { estado.tramite?.documentos?.getOrNull(it) }
        if (uri != null && documento != null) viewModel.onReemplazoElegido(documento, uri.toString())
        reemplazando = null
    }

    val acciones = AccionesCorreccion(
        onAtendida = viewModel::onAtendida,
        onReemplazar = { documento ->
            reemplazando = estado.tramite?.documentos?.indexOf(documento)?.takeIf { it >= 0 }
            selector.launch(arrayOf("application/pdf", "image/jpeg", "image/png"))
        },
        onDeshacerReemplazo = viewModel::onDeshacerReemplazo,
        onVerDocumento = onVerDocumento,
        onRut = viewModel::onRutChange,
        onNombre = viewModel::onNombreChange,
        onDireccion = viewModel::onDireccionChange,
        onRepresentante = viewModel::onRepresentanteChange,
        onCampoFormato = viewModel::onCampoFormatoChange,
        onReenviar = viewModel::onReenviar
    )

    Scaffold(topBar = { NxTopBar(title = "Corregir trámite N° $procedureId", onBackClick = onNavigateBack) }) { relleno ->
        Box(Modifier.rellenoConTeclado(relleno).fillMaxSize()) {
            when {
                estado.cargando -> LoadingSkeleton(Modifier.padding(Dimens.EspacioM), tarjetas = 3)
                estado.tramite == null || estado.errorCarga != null -> ErrorState(
                    mensaje = estado.errorCarga ?: "No se pudo cargar el trámite",
                    onReintentar = viewModel::recargar,
                    modifier = Modifier.align(Alignment.Center)
                )
                else -> ContenidoCorreccion(estado, acciones)
            }
        }
    }
}

@Composable
private fun ContenidoCorreccion(estado: CorreccionUiState, acciones: AccionesCorreccion) {
    val tramite = estado.tramite ?: return
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.EspacioM),
        verticalArrangement = Arrangement.spacedBy(Dimens.EspacioM)
    ) {
        Text(
            "El notario revisó tu trámite y pidió correcciones. Corrige lo que indica cada observación, " +
                "márcala como atendida y reenvía.",
            style = MaterialTheme.typography.bodyMedium
        )

        Text("Observaciones (${estado.observaciones.size})", style = MaterialTheme.typography.titleMedium)
        if (estado.observaciones.isEmpty()) {
            Text("No hay observaciones pendientes. Puedes reenviar el trámite.", style = MaterialTheme.typography.bodyMedium)
        }
        estado.observaciones.forEach { observacion ->
            TarjetaObservacion(observacion, atendida = observacion.id in estado.atendidas, acciones = acciones)
        }

        Text("Documentos", style = MaterialTheme.typography.titleMedium)
        if (tramite.documentos.isEmpty()) {
            Text("Este trámite no tiene documentos adjuntos.", style = MaterialTheme.typography.bodyMedium)
        }
        tramite.documentos.forEach { documento ->
            FilaDocumentoCorregible(documento, estado.reemplazoDe(documento), acciones)
        }
        estado.errorDocumento?.let { TextoErrorCorreccion(it) }

        NxSeccionColapsable(
            titulo = "Editar datos del trámite",
            icono = Icons.Filled.EditNote,
            abiertaAlInicio = estado.errores.isNotEmpty()
        ) {
            CamposEditables(estado, acciones)
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        ) {
            estado.faltantes?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            estado.errorEnvio?.let { TextoErrorCorreccion(it) }
        }
        NxPrimaryButton(
            text = "Reenviar al notario",
            onClick = acciones.onReenviar,
            enabled = estado.puedeReenviar,
            isLoading = estado.enviando,
            icon = Icons.AutoMirrored.Filled.Send
        )
    }
}

@Composable
private fun TarjetaObservacion(observacion: Observacion, atendida: Boolean, acciones: AccionesCorreccion) {
    val colores = if (atendida) NxTheme.estados.neutro else NxTheme.estados.atencion
    NxCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dimens.EspacioM), verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
                Icon(Icons.Filled.ReportProblem, contentDescription = null, tint = colores.contenido)
                Text(observacion.texto, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            }
            observacion.documentoNombre?.let {
                Text("Documento: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.AreaTactilMinima)
                    .toggleable(value = atendida, role = Role.Checkbox, onValueChange = { acciones.onAtendida(observacion, it) }),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = atendida, onCheckedChange = null)
                Text(
                    "Marcar como atendida",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (atendida) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.padding(start = Dimens.EspacioS)
                )
            }
        }
    }
}

@Composable
private fun FilaDocumentoCorregible(documento: Documento, reemplazo: ReemplazoDocumento?, acciones: AccionesCorreccion) {
    NxCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dimens.EspacioM), verticalArrangement = Arrangement.spacedBy(Dimens.EspacioXs)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
                Icon(Icons.Filled.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(documento.nombre, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Text("v${documento.version}", style = MaterialTheme.typography.labelMedium)
            }
            if (reemplazo != null) {
                Text(
                    "Se reemplazará por «${reemplazo.nuevo.nombre}» (versión ${reemplazo.version})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
                    NxTextButton(text = "Ver nuevo", onClick = { acciones.onVerDocumento(reemplazo.nuevo) })
                    NxTextButton(text = "Deshacer", onClick = { acciones.onDeshacerReemplazo(documento) })
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
                    NxTextButton(text = "Ver", onClick = { acciones.onVerDocumento(documento) })
                    NxTextButton(text = "Reemplazar", onClick = { acciones.onReemplazar(documento) }, icon = Icons.Filled.FindReplace)
                }
            }
        }
    }
}

@Composable
private fun CamposEditables(estado: CorreccionUiState, acciones: AccionesCorreccion) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
        Text(
            "Cambia solo lo que pidió el notario. Usa únicamente datos inventados. Al reenviar, NotariaX actualiza el documento con los datos nuevos.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val errores = estado.errores
        if (estado.esEmpresa) {
            NxTextField(estado.rut, acciones.onRut, "RUT de la empresa", leadingIcon = Icons.Filled.Badge, errorMessage = errores[CampoCorreccion.RUT])
            NxTextField(estado.nombre, acciones.onNombre, "Razón social", leadingIcon = Icons.Filled.Business, errorMessage = errores[CampoCorreccion.NOMBRE])
            NxTextField(estado.direccion, acciones.onDireccion, "Dirección", leadingIcon = Icons.Filled.LocationOn, errorMessage = errores[CampoCorreccion.DIRECCION])
            NxTextField(estado.representante, acciones.onRepresentante, "Representante legal", leadingIcon = Icons.Filled.Person, errorMessage = errores[CampoCorreccion.REPRESENTANTE])
        } else {
            NxTextField(estado.rut, acciones.onRut, "RUT", leadingIcon = Icons.Filled.Badge, errorMessage = errores[CampoCorreccion.RUT])
            NxTextField(estado.nombre, acciones.onNombre, "Nombre completo", leadingIcon = Icons.Filled.Person, errorMessage = errores[CampoCorreccion.NOMBRE])
        }
        estado.formato?.let { formato ->
            HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.EspacioS), color = MaterialTheme.colorScheme.outlineVariant)
            Text("Datos del formato: ${formato.nombre}", style = MaterialTheme.typography.titleSmall)
            formato.campos.forEach { campo ->
                CampoDinamico(
                    campo = campo,
                    valor = estado.datosFormato[campo.clave].orEmpty(),
                    error = errores[campo.clave],
                    onCambio = { acciones.onCampoFormato(campo.clave, it) }
                )
            }
        }
    }
}

@Composable
private fun TextoErrorCorreccion(texto: String) {
    Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
}

// --- Vistas previas ---

private val documentoPreview = Documento("demo://anexo", "Anexo demo.pdf", "application/pdf", 120_000)

private val estadoPreview = CorreccionUiState(
    cargando = false,
    tramite = Procedure(
        id = "9", rut = "11.111.111-1", nombreCompleto = "Camila Sintética", tipoPersona = TipoPersona.NATURAL,
        tipoFirma = TipoFirma.SIMPLE, estado = ProcedureStatus.OBSERVADO, creadoEn = 0L,
        documentos = listOf(documentoPreview, Documento("demo://promesa", "Promesa demo.pdf", "application/pdf", 90_000))
    ),
    observaciones = listOf(
        Observacion("1", "9", "Falta la firma en la última página del anexo.", "Anexo demo.pdf", creadoEn = 0L),
        Observacion("2", "9", "La promesa no indica el monto pactado.", "Promesa demo.pdf", creadoEn = 0L)
    ),
    atendidas = setOf("1"),
    reemplazos = listOf(ReemplazoDocumento(documentoPreview, documentoPreview.copy(uri = "file://x", nombre = "Anexo firmado.pdf"))),
    rut = "11.111.111-1",
    nombre = "Camila Sintética"
)

@Preview(name = "Corrección oscuro", heightDp = 1100)
@Composable
private fun PreviewCorreccionOscuro() {
    NotariaxmovilTheme(darkTheme = true) { ContenidoCorreccion(estadoPreview, AccionesCorreccion()) }
}

@Preview(name = "Corrección claro (con error)", heightDp = 1100)
@Composable
private fun PreviewCorreccionClaro() {
    NotariaxmovilTheme(darkTheme = false) {
        ContenidoCorreccion(estadoPreview.copy(errorEnvio = "Falta marcar 1 observación como atendida antes de reenviar"), AccionesCorreccion())
    }
}
