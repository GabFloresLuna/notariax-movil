package cl.duoc.myapplication.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.myapplication.di.AppViewModelProvider
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.ResultadoVerificacion
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.model.etiqueta
import cl.duoc.myapplication.ui.components.NxBottomBar
import cl.duoc.myapplication.ui.components.NxCard
import cl.duoc.myapplication.ui.components.NxCheckAnimado
import cl.duoc.myapplication.ui.components.NxPrimaryButton
import cl.duoc.myapplication.ui.components.NxSecondaryButton
import cl.duoc.myapplication.ui.components.NxTextField
import cl.duoc.myapplication.ui.components.NxTopBar
import cl.duoc.myapplication.ui.components.PestanaCliente
import cl.duoc.myapplication.ui.components.SimulationBanner
import cl.duoc.myapplication.ui.components.StatusChip
import cl.duoc.myapplication.ui.components.rellenoConTeclado
import cl.duoc.myapplication.ui.format.formatearFechaHora
import cl.duoc.myapplication.ui.theme.Dimens
import cl.duoc.myapplication.ui.theme.NotariaxmovilTheme
import cl.duoc.myapplication.ui.theme.NxTheme
import cl.duoc.myapplication.viewmodel.TipoResultado
import cl.duoc.myapplication.viewmodel.VerificadorUiState
import cl.duoc.myapplication.viewmodel.VerificadorViewModel
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

/**
 * Verificador público de documentos (F6-T1): con el código NX o escaneando el QR del comprobante.
 * Funciona sin sesión (desde el login) y como pestaña del cliente. Solo muestra datos públicos.
 */
@Composable
fun VerificarDocumentoScreen(
    onNavigateBack: (() -> Unit)? = null,
    pestana: PestanaCliente? = null,
    onPestana: (PestanaCliente) -> Unit = {},
    viewModel: VerificadorViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado = viewModel.uiState.collectAsStateWithLifecycle().value
    val contexto = LocalContext.current
    // El lector lo abre Google Play services: la app no pide la cámara y solo recibe el texto del QR
    val escanear = {
        val opciones = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .enableAutoZoom()
            .build()
        GmsBarcodeScanning.getClient(contexto, opciones).startScan()
            .addOnSuccessListener { codigo -> viewModel.onQrLeido(codigo.rawValue.orEmpty()) }
            .addOnFailureListener {
                viewModel.onEscaneoFallido("No se pudo abrir el lector de QR. Escribe el código a mano.")
            }
        Unit
    }

    Scaffold(
        topBar = { NxTopBar(title = "Verificar documento", onBackClick = onNavigateBack) },
        bottomBar = { if (pestana != null) NxBottomBar(seleccionada = pestana, onSeleccionar = onPestana) }
    ) { relleno ->
        ContenidoVerificador(
            estado = estado,
            onCodigo = viewModel::onCodigoChange,
            onVerificar = viewModel::onVerificar,
            onEscanear = escanear,
            modifier = Modifier.rellenoConTeclado(relleno)
        )
    }
}

@Composable
private fun ContenidoVerificador(
    estado: VerificadorUiState,
    onCodigo: (String) -> Unit,
    onVerificar: () -> Unit,
    onEscanear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.EspacioM),
        verticalArrangement = Arrangement.spacedBy(Dimens.EspacioM)
    ) {
        SimulationBanner(texto = "Datos ficticios — MVP académico")
        Text(
            "Comprueba si un documento firmado en NotariaX es auténtico. Escribe el código que aparece en el comprobante o escanea su QR.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        NxTextField(
            value = estado.codigo,
            onValueChange = onCodigo,
            label = "Código de verificación",
            placeholder = "NX-4K7Q2M",
            errorMessage = estado.errorCodigo,
            maxLength = VerificadorViewModel.LARGO_MAXIMO,
            modifier = Modifier.fillMaxWidth()
        )
        NxPrimaryButton(
            text = "Verificar",
            onClick = onVerificar,
            isLoading = estado.verificando,
            enabled = !estado.verificando,
            icon = Icons.Filled.VerifiedUser
        )
        NxSecondaryButton(
            text = "Escanear código QR",
            onClick = onEscanear,
            enabled = !estado.verificando,
            icon = Icons.Filled.QrCodeScanner
        )

        estado.errorServidor?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        val resultado = estado.resultado
        val tipo = estado.tipoResultado
        if (resultado != null && tipo != null) {
            TarjetaResultado(resultado, tipo)
        }

        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            Text(
                "Por privacidad solo mostramos el estado, el tipo de firma y la fecha: nunca nombres, RUT ni documentos. " +
                    "El lector de QR lo abre Google Play services; la app no usa la cámara.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TarjetaResultado(resultado: ResultadoVerificacion, tipo: TipoResultado) {
    NxCard(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Column(
            Modifier.padding(Dimens.EspacioM).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)
        ) {
            when (tipo) {
                TipoResultado.VALIDO -> NxCheckAnimado(tamano = 72.dp, descripcion = "Documento válido")
                TipoResultado.NO_FINALIZADO -> IconoResultado(Icons.Filled.HourglassTop, NxTheme.estados.atencion.contenido)
                TipoResultado.NO_EXISTE -> IconoResultado(Icons.Filled.SearchOff, MaterialTheme.colorScheme.error)
            }
            Text(
                when (tipo) {
                    TipoResultado.VALIDO -> "Documento válido"
                    TipoResultado.NO_FINALIZADO -> if (resultado.estado == ProcedureStatus.RECHAZADO || resultado.estado == ProcedureStatus.CANCELADO) "Documento no válido" else "Aún no está finalizado"
                    TipoResultado.NO_EXISTE -> "Código no encontrado"
                },
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                when (tipo) {
                    TipoResultado.VALIDO -> "El trámite ${resultado.codigo} fue firmado y aprobado por el notario."
                    TipoResultado.NO_FINALIZADO -> "El trámite ${resultado.codigo} existe, pero el notario todavía no lo aprueba o no siguió adelante. No lo uses como documento final."
                    TipoResultado.NO_EXISTE -> "Ningún documento NotariaX tiene el código ${resultado.codigo}. Revisa que esté bien escrito."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (tipo != TipoResultado.NO_EXISTE) {
                resultado.estado?.let { StatusChip(it) }
                resultado.tipoFirma?.let { Text("Firma ${it.etiqueta.lowercase()}", style = MaterialTheme.typography.labelLarge) }
                resultado.fecha?.let {
                    Text(
                        (if (tipo == TipoResultado.VALIDO) "Finalizado el " else "Último cambio: ") + formatearFechaHora(it) + " (hora de Chile)",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun IconoResultado(icono: ImageVector, color: Color) {
    Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(64.dp))
}

// ---------- Vistas previas ----------

@Preview(name = "Verificador válido oscuro", heightDp = 1100)
@Composable
private fun PreviewVerificadorValido() = NotariaxmovilTheme(darkTheme = true) {
    ContenidoVerificador(
        VerificadorUiState(
            codigo = "NX-4K7Q2M",
            resultado = ResultadoVerificacion("NX-4K7Q2M", true, ProcedureStatus.FINALIZADO, TipoFirma.NOTARIADA, 1_796_300_000_000)
        ),
        {}, {}, {}
    )
}

@Preview(name = "Verificador no encontrado claro", heightDp = 1000)
@Composable
private fun PreviewVerificadorNoExiste() = NotariaxmovilTheme(darkTheme = false) {
    ContenidoVerificador(
        VerificadorUiState(codigo = "NX-AAAAAA", resultado = ResultadoVerificacion("NX-AAAAAA", false)),
        {}, {}, {}
    )
}
