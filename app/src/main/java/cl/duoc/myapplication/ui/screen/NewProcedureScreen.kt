package cl.duoc.myapplication.ui.screen

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.myapplication.di.AppViewModelProvider
import cl.duoc.myapplication.domain.AsistenteTramite
import cl.duoc.myapplication.domain.CampoFormato
import cl.duoc.myapplication.domain.Formato
import cl.duoc.myapplication.domain.OrigenTramite
import cl.duoc.myapplication.domain.PasoAsistente
import cl.duoc.myapplication.domain.TipoCampo
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.EstadoGuardado
import cl.duoc.myapplication.model.ProcedureUiState
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.ui.components.ConfirmDialog
import cl.duoc.myapplication.ui.components.LoadingSkeleton
import cl.duoc.myapplication.ui.components.NxCard
import cl.duoc.myapplication.ui.components.NxPrimaryButton
import cl.duoc.myapplication.ui.components.NxSecondaryButton
import cl.duoc.myapplication.ui.components.NxTextButton
import cl.duoc.myapplication.ui.components.NxTopBar
import cl.duoc.myapplication.ui.components.StepIndicator
import cl.duoc.myapplication.ui.components.rellenoConTeclado
import cl.duoc.myapplication.ui.theme.Dimens
import cl.duoc.myapplication.ui.theme.NotariaxmovilTheme
import cl.duoc.myapplication.viewmodel.NewProcedureViewModel
import cl.duoc.myapplication.viewmodel.NuevoTramiteEvento
import java.io.File

/**
 * Asistente "Nuevo trámite" en 5 pasos (F3-T3), con progreso visible y validación por paso.
 * Atrás (flecha o gesto del sistema) retrocede un paso sin perder datos; en el primero, sale
 * pidiendo confirmación si ya se ingresó algo.
 */
@Composable
fun NewProcedureScreen(
    viewModel: NewProcedureViewModel = viewModel(factory = AppViewModelProvider.Factory),
    onNavigateBack: () -> Unit,
    onNavigateToSignature: (TipoFirma) -> Unit,
    onVerDocumento: (Documento) -> Unit = {},
    idBorrador: String? = null, // F3-T5: borrador del servidor que se quiere continuar
    modifier: Modifier = Modifier
) {
    val estado = viewModel.uiState.collectAsStateWithLifecycle().value
    val context = LocalContext.current
    val vibracion = LocalHapticFeedback.current
    var confirmarSalida by rememberSaveable { mutableStateOf(false) }
    var confirmarDescarte by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(idBorrador) { idBorrador?.let(viewModel::abrirBorrador) }

    // Al pasar a segundo plano (la app puede cerrarse) se guarda lo escrito
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onPausa() }

    val selectorDeDocumentos = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        viewModel.onArchivosElegidos(uris.map { it.toString() })
    }

    // Ruta de la foto que se está tomando, para usarla cuando la cámara responde
    var fotoPendiente by rememberSaveable { mutableStateOf<String?>(null) }

    // Cámara del sistema: guarda la foto en el archivo que le pasamos
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { fotoTomada ->
        val ruta = fotoPendiente
        if (ruta != null) {
            val archivo = File(ruta)
            if (fotoTomada) {
                viewModel.onFotoTomada(Uri.fromFile(archivo).toString())
            } else {
                archivo.delete() // El usuario canceló: no dejamos un archivo vacío
            }
        }
        fotoPendiente = null
    }

    LaunchedEffect(Unit) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                is NuevoTramiteEvento.IrAFirmar -> onNavigateToSignature(evento.tipoFirma)
            }
        }
    }

    val atras: () -> Unit = {
        if (!viewModel.onAtras()) {
            if (viewModel.hayDatosIngresados()) confirmarSalida = true else onNavigateBack()
        }
    }
    BackHandler(onBack = atras)

    val acciones = AccionesAsistente(
        onOrigen = viewModel::onOrigenElegido,
        onBuscarFormato = viewModel::onBusquedaFormato,
        onCategoria = viewModel::onCategoriaFormato,
        onFormato = viewModel::onFormatoElegido,
        onReintentarFormatos = viewModel::cargarFormatos,
        onTipoPersona = viewModel::onTipoPersonaChange,
        onRut = viewModel::onRutChange,
        onNombre = viewModel::onNombreChange,
        onApellido = viewModel::onApellidoChange,
        onRazonSocial = viewModel::onRazonSocialChange,
        onDireccion = viewModel::onDireccionChange,
        onRepresentante = viewModel::onRepresentanteChange,
        onNombreFirmante = viewModel::onNombreFirmanteChange,
        onCorreoFirmante = viewModel::onCorreoFirmanteChange,
        onAgregarFirmante = viewModel::onAgregarFirmante,
        onQuitarFirmante = viewModel::onQuitarFirmante,
        onCampoFormato = viewModel::onCampoFormatoChange,
        onAdjuntar = { selectorDeDocumentos.launch(arrayOf("application/pdf", "image/jpeg", "image/png")) },
        onTomarFoto = {
            val archivo = crearArchivoDeFoto(context)
            fotoPendiente = archivo.absolutePath
            camara.launch(obtenerUriDeFoto(context, archivo))
        },
        onVerDocumento = onVerDocumento,
        onQuitarDocumento = viewModel::onDocumentoQuitado,
        onMoverDocumento = viewModel::onDocumentoMovido,
        onTipoFirma = viewModel::onTipoFirmaChange,
        onDeclaracion = viewModel::onDeclaracionChange,
        onEditarPaso = viewModel::irAPaso
    )

    ContenidoAsistente(
        estado = estado,
        acciones = acciones,
        onEmpezarDeNuevo = { confirmarDescarte = true },
        onAtras = atras,
        onContinuar = {
            if (AsistenteTramite.pendientes(estado).isNotEmpty()) {
                vibracion.performHapticFeedback(HapticFeedbackType.Reject)
            }
            viewModel.onContinuar()
        },
        modifier = modifier
    )

    if (confirmarSalida) {
        ConfirmDialog(
            titulo = "¿Salir del trámite?",
            mensaje = "Tu avance queda guardado como borrador: podrás continuarlo desde el inicio o desde \"Mis trámites\".",
            textoConfirmar = "Salir",
            textoCancelar = "Seguir aquí",
            onConfirmar = {
                confirmarSalida = false
                viewModel.onPausa()
                onNavigateBack()
            },
            onCancelar = { confirmarSalida = false }
        )
    }

    if (confirmarDescarte) {
        ConfirmDialog(
            titulo = "¿Empezar de nuevo?",
            mensaje = "Se borrará el trámite sin terminar, también del servidor. Esta acción no se puede deshacer.",
            textoConfirmar = "Borrar y empezar",
            textoCancelar = "Volver",
            destructivo = true,
            onConfirmar = {
                confirmarDescarte = false
                viewModel.onDescartarBorrador()
            },
            onCancelar = { confirmarDescarte = false }
        )
    }
}

@Composable
private fun ContenidoAsistente(
    estado: ProcedureUiState,
    acciones: AccionesAsistente,
    onEmpezarDeNuevo: () -> Unit,
    onAtras: () -> Unit,
    onContinuar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pendientes = AsistenteTramite.pendientes(estado)

    Scaffold(
        topBar = { NxTopBar(title = "Nuevo trámite", onBackClick = onAtras) },
        bottomBar = {
            BarraDeAcciones(
                paso = estado.paso,
                textoPendientes = AsistenteTramite.textoPendientes(pendientes),
                resaltarPendientes = estado.intentoAvanzar,
                onAtras = onAtras,
                onContinuar = onContinuar
            )
        },
        modifier = modifier
    ) { padding ->
        Column(
            modifier = Modifier
                .rellenoConTeclado(padding)
                .fillMaxSize()
        ) {
            StepIndicator(
                pasos = PasoAsistente.entries.map { it.corto },
                pasoActual = estado.paso.ordinal,
                modifier = Modifier.padding(horizontal = Dimens.EspacioS, vertical = Dimens.EspacioS)
            )
            EstadoDelBorrador(estado = estado, onEmpezarDeNuevo = onEmpezarDeNuevo)
            if (estado.cargandoBorrador) {
                LoadingSkeleton(modifier = Modifier.padding(Dimens.EspacioM), tarjetas = 3)
                return@Column
            }
            // Avanzar desliza hacia la izquierda; retroceder, hacia la derecha
            AnimatedContent(
                targetState = estado.paso,
                transitionSpec = {
                    val avanza = targetState.ordinal > initialState.ordinal
                    slideInHorizontally { ancho -> if (avanza) ancho else -ancho } togetherWith
                        slideOutHorizontally { ancho -> if (avanza) -ancho else ancho }
                },
                label = "pasoAsistente",
                modifier = Modifier.weight(1f)
            ) { paso ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(Dimens.EspacioM),
                    verticalArrangement = Arrangement.spacedBy(Dimens.EspacioM)
                ) {
                    Text(paso.titulo, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
                    when (paso) {
                        PasoAsistente.ORIGEN -> PasoOrigen(estado, acciones)
                        PasoAsistente.ANTECEDENTES -> PasoAntecedentes(estado, acciones)
                        PasoAsistente.DOCUMENTOS -> PasoDocumentos(estado, acciones)
                        PasoAsistente.FIRMA -> PasoFirma(estado, acciones)
                        PasoAsistente.RESUMEN -> PasoResumen(estado, acciones)
                    }
                }
            }
        }
    }
}

/**
 * Bajo los pasos: dónde quedó guardado el avance y, si se retomó un trámite sin terminar, el
 * aviso con la opción de empezar de nuevo (F3-T5).
 */
@Composable
private fun EstadoDelBorrador(estado: ProcedureUiState, onEmpezarDeNuevo: () -> Unit) {
    Column(
        modifier = Modifier.padding(horizontal = Dimens.EspacioM),
        verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)
    ) {
        estado.errorBorrador?.let { error ->
            Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        if (estado.borradorRecuperado) {
            NxCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(start = Dimens.EspacioM, end = Dimens.EspacioXs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Retomaste un trámite sin terminar",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    NxTextButton(text = "Empezar de nuevo", onClick = onEmpezarDeNuevo)
                }
            }
        }
        estado.guardado.texto?.let { texto ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioXs)) {
                Icon(
                    imageVector = if (estado.guardado == EstadoGuardado.EN_SERVIDOR) Icons.Filled.CloudDone else Icons.Filled.Save,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = texto,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
        }
    }
}

/** Botones fijos abajo; si falta algo, se dice qué ("Falta: RUT y Nombre"). */
@Composable
private fun BarraDeAcciones(
    paso: PasoAsistente,
    textoPendientes: String?,
    resaltarPendientes: Boolean,
    onAtras: () -> Unit,
    onContinuar: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        // Con navegación por botones la barra del sistema tapaba "Continuar": el fondo llega
        // hasta el borde, pero los botones quedan por encima de esa barra
        Column(Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Dimens.EspacioM),
                verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)
            ) {
                if (textoPendientes != null) {
                    Text(
                        text = textoPendientes,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (resaltarPendientes) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        // TalkBack lo lee al cambiar, así se entera de qué falta
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
                    if (paso != PasoAsistente.ORIGEN) {
                        NxSecondaryButton(text = "Atrás", onClick = onAtras, modifier = Modifier.weight(1f))
                    }
                    NxPrimaryButton(
                        text = if (paso == PasoAsistente.RESUMEN) "Ir a firmar" else "Continuar",
                        onClick = onContinuar,
                        modifier = Modifier.weight(if (paso == PasoAsistente.ORIGEN) 1f else 1.4f)
                    )
                }
            }
        }
    }
}

// Crea el archivo vacío donde la cámara va a guardar la foto
private fun crearArchivoDeFoto(context: Context): File {
    val carpeta = File(context.filesDir, "fotos").apply { mkdirs() }
    return File(carpeta, "foto_tramite_${System.currentTimeMillis()}.jpg")
}

// Uri segura (FileProvider) para que la cámara pueda escribir en nuestro archivo
private fun obtenerUriDeFoto(context: Context, archivo: File): Uri {
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
}

// --- Vistas previas ---

private val formatoDemo = Formato(
    id = "2", codigo = "PODER-SIMPLE", nombre = "Poder simple", categoria = "Personal",
    descripcion = "Autoriza a otra persona a realizar un trámite en tu nombre.",
    campos = listOf(
        CampoFormato("mandatario", "Nombre del mandatario", TipoCampo.TEXTO),
        CampoFormato("rut_mandatario", "RUT del mandatario", TipoCampo.RUT),
        CampoFormato("vigencia_hasta", "Vigente hasta", TipoCampo.FECHA)
    ),
    tiposFirmaPermitidos = setOf(TipoFirma.SIMPLE, TipoFirma.AVANZADA), precioReferencia = 2_990
)

@Composable
private fun PreviewAsistente(estado: ProcedureUiState, oscuro: Boolean) {
    NotariaxmovilTheme(darkTheme = oscuro) {
        ContenidoAsistente(estado = estado, acciones = AccionesAsistente(), onEmpezarDeNuevo = {}, onAtras = {}, onContinuar = {})
    }
}

@Preview(name = "Paso 1 oscuro", heightDp = 800)
@Composable
private fun PreviewOrigenOscuro() = PreviewAsistente(
    ProcedureUiState(origen = OrigenTramite.FORMATO, formatos = listOf(formatoDemo), formato = formatoDemo),
    oscuro = true
)

@Preview(name = "Paso 2 claro (con errores)", heightDp = 900)
@Composable
private fun PreviewAntecedentesClaro() = PreviewAsistente(
    ProcedureUiState(
        paso = PasoAsistente.ANTECEDENTES, origen = OrigenTramite.FORMATO, formato = formatoDemo,
        rutError = "Campo obligatorio", intentoAvanzar = true
    ),
    oscuro = false
)

@Preview(name = "Paso 4 oscuro", heightDp = 900)
@Composable
private fun PreviewFirmaOscuro() = PreviewAsistente(
    ProcedureUiState(
        paso = PasoAsistente.FIRMA, origen = OrigenTramite.FORMATO, formato = formatoDemo,
        borradorRecuperado = true, guardado = EstadoGuardado.EN_SERVIDOR
    ),
    oscuro = true
)

@Preview(name = "Paso 5 claro", heightDp = 900)
@Composable
private fun PreviewResumenClaro() = PreviewAsistente(
    ProcedureUiState(
        paso = PasoAsistente.RESUMEN, origen = OrigenTramite.PROPIO, rut = "11.111.111-1",
        nombre = "Cliente", apellido = "Demo", documentos = listOf(Documento("demo://1", "Poder demo.pdf", "application/pdf", 120_000))
    ),
    oscuro = false
)
