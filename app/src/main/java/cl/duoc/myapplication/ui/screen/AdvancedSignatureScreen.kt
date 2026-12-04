package cl.duoc.myapplication.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.myapplication.data.firma.MockProveedorFirma
import cl.duoc.myapplication.di.AppViewModelProvider
import cl.duoc.myapplication.domain.CertificadoPrueba
import cl.duoc.myapplication.domain.FirmaAvanzada
import cl.duoc.myapplication.domain.ResultadoFirmaAvanzada
import cl.duoc.myapplication.domain.VinculacionEToken
import cl.duoc.myapplication.domain.formatearPesos
import cl.duoc.myapplication.model.AdvancedSignatureUiState
import cl.duoc.myapplication.model.EstadoEToken
import cl.duoc.myapplication.model.MecanismoFirma
import cl.duoc.myapplication.ui.components.AppHeader
import cl.duoc.myapplication.ui.components.CustomRadioGroup
import cl.duoc.myapplication.ui.components.NxCard
import cl.duoc.myapplication.ui.components.NxDialogoExito
import cl.duoc.myapplication.ui.components.NxPrimaryButton
import cl.duoc.myapplication.ui.components.NxProgresoVerificacion
import cl.duoc.myapplication.ui.components.NxSecondaryButton
import cl.duoc.myapplication.ui.components.NxTextButton
import cl.duoc.myapplication.ui.components.NxTextField
import cl.duoc.myapplication.ui.components.SimulationBanner
import cl.duoc.myapplication.ui.theme.Dimens
import cl.duoc.myapplication.ui.theme.NotariaxmovilTheme
import cl.duoc.myapplication.viewmodel.AdvancedSignatureViewModel
import cl.duoc.myapplication.viewmodel.NewProcedureViewModel

/** Acciones de la pantalla de firma avanzada (para que el contenido no dependa del ViewModel). */
private class AccionesFirmaAvanzada(
    val onMecanismo: (String) -> Unit = {},
    val onCertificado: (String) -> Unit = {},
    val onPin: (String) -> Unit = {},
    val onVerificarCertificado: () -> Unit = {},
    val onGenerarCodigo: () -> Unit = {},
    val onSimularTiempoAgotado: () -> Unit = {},
    val onSimularCompra: () -> Unit = {},
    val onFirmar: () -> Unit = {}
)

@Composable
fun AdvancedSignatureScreen(
    procedureViewModel: NewProcedureViewModel,
    onNavigateBack: () -> Unit,
    onProcedureCreated: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AdvancedSignatureViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state = viewModel.uiState.collectAsStateWithLifecycle().value
    val procedureState = procedureViewModel.uiState.collectAsStateWithLifecycle().value
    val vibracion = LocalHapticFeedback.current

    // Vibración suave cuando la verificación simulada termina bien
    LaunchedEffect(state.verificacionExitosa) {
        if (state.verificacionExitosa) vibracion.performHapticFeedback(HapticFeedbackType.Confirm)
    }

    if (procedureState.isSuccess) {
        NxDialogoExito(
            titulo = "¡Trámite enviado!",
            mensaje = "Tu trámite fue firmado con firma avanzada (simulada) y enviado al notario para su revisión.",
            onAceptar = {
                procedureViewModel.onTramiteConfirmado()
                onProcedureCreated()
            }
        )
    }

    Scaffold(
        topBar = { AppHeader(title = "Firma avanzada", onBackClick = onNavigateBack) },
        modifier = modifier
    ) { paddingValues ->
        ContenidoFirmaAvanzada(
            state = state,
            enviando = procedureState.isLoading,
            errorEnvio = procedureState.errorMessage,
            acciones = AccionesFirmaAvanzada(
                onMecanismo = viewModel::onMecanismoChange,
                onCertificado = viewModel::onCertificadoElegido,
                onPin = viewModel::onPinChange,
                onVerificarCertificado = viewModel::onVerificarCertificado,
                onGenerarCodigo = viewModel::onGenerarCodigo,
                onSimularTiempoAgotado = viewModel::onSimularTiempoAgotado,
                onSimularCompra = viewModel::onSimularCompra,
                onFirmar = {
                    if (viewModel.validarVerificacion()) procedureViewModel.onFirmaCompletada(viewModel.mecanismoFirmado())
                }
            ),
            modifier = Modifier.padding(paddingValues)
        )
    }
}

@Composable
private fun ContenidoFirmaAvanzada(
    state: AdvancedSignatureUiState,
    enviando: Boolean,
    errorEnvio: String?,
    acciones: AccionesFirmaAvanzada,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.EspacioM),
        verticalArrangement = Arrangement.spacedBy(Dimens.EspacioM)
    ) {
        SimulationBanner()

        Text("Elige cómo quieres firmar", style = MaterialTheme.typography.titleMedium)
        CustomRadioGroup(
            options = listOf(MecanismoFirma.CERTIFICADO, MecanismoFirma.E_TOKEN, MecanismoFirma.ADQUIRIR),
            selectedOption = state.mecanismo,
            onOptionSelected = acciones.onMecanismo,
            isHorizontal = false
        )

        when (state.mecanismo) {
            MecanismoFirma.CERTIFICADO -> SeccionCertificado(state, acciones)
            MecanismoFirma.E_TOKEN -> SeccionEToken(state, acciones)
            else -> SeccionAdquirir(state, acciones)
        }

        ResultadoVerificacion(state)

        (state.errorMessage ?: errorEnvio)?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }

        NxPrimaryButton(
            text = "Firmar y enviar",
            onClick = acciones.onFirmar,
            isLoading = enviando,
            enabled = !state.isVerificando
        )
    }
}

// ---------- Certificado digital ----------

@Composable
private fun SeccionCertificado(state: AdvancedSignatureUiState, acciones: AccionesFirmaAvanzada) {
    Text(
        "Elige tu certificado digital e ingresa su PIN. Aquí los certificados son de prueba.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    if (state.cargandoCertificados) {
        CircularProgressIndicator(modifier = Modifier.size(32.dp))
        return
    }
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
        state.certificados.forEach { certificado ->
            FilaCertificado(
                certificado = certificado,
                elegido = certificado.id == state.certificadoId,
                habilitado = !state.isVerificando,
                onElegir = { acciones.onCertificado(certificado.id) }
            )
        }
    }
    NxTextField(
        value = state.pin,
        onValueChange = acciones.onPin,
        label = "PIN del certificado",
        isPassword = true,
        keyboardType = KeyboardType.NumberPassword,
        maxLength = FirmaAvanzada.LARGO_PIN,
        helperText = "PIN de prueba: ${FirmaAvanzada.PIN_PRUEBA}",
        errorMessage = state.errorPin,
        enabled = !state.isVerificando && !state.verificacionExitosa
    )
    if (state.isVerificando) {
        NxProgresoVerificacion(
            pasos = listOf("Abriendo el certificado de prueba…", "Comprobando el PIN y la vigencia…", "Firmando el documento (simulado)…"),
            duracionMs = MockProveedorFirma.PAUSA_FIRMA_MS.toInt()
        )
    }
    if (!state.verificacionExitosa) {
        NxSecondaryButton(
            text = "Verificar con PIN",
            onClick = acciones.onVerificarCertificado,
            isLoading = state.isVerificando
        )
    }
}

@Composable
private fun FilaCertificado(
    certificado: CertificadoPrueba,
    elegido: Boolean,
    habilitado: Boolean,
    onElegir: () -> Unit
) {
    NxCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.AreaTactilMinima)
                .selectable(selected = elegido, enabled = habilitado, role = Role.RadioButton, onClick = onElegir)
                .padding(Dimens.EspacioS),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)
        ) {
            RadioButton(selected = elegido, onClick = null, enabled = habilitado)
            Column(Modifier.weight(1f)) {
                Text(certificado.titular, style = MaterialTheme.typography.titleSmall)
                Text(
                    certificado.emisor,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    if (certificado.vigente) "Vigente hasta el ${certificado.venceEl}" else "Vencido el ${certificado.venceEl}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (certificado.vigente) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

// ---------- E-token ----------

@Composable
private fun SeccionEToken(state: AdvancedSignatureUiState, acciones: AccionesFirmaAvanzada) {
    Text(
        "El e-token se conecta a un computador. Genera un código y confírmalo en tu computador con el e-token conectado.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    val vinculacion = state.vinculacion
    when (state.estadoEToken) {
        EstadoEToken.SIN_CODIGO, EstadoEToken.GENERANDO ->
            NxSecondaryButton(
                text = "Generar código de vinculación",
                onClick = acciones.onGenerarCodigo,
                isLoading = state.estadoEToken == EstadoEToken.GENERANDO,
                icon = Icons.Filled.Computer
            )
        EstadoEToken.ESPERANDO -> if (vinculacion != null) {
            TarjetaVinculacion(vinculacion, state.segundosRestantes)
            NxTextButton(text = "Simular que no confirmo a tiempo", onClick = acciones.onSimularTiempoAgotado)
        }
        EstadoEToken.CONFIRMADO -> Unit // el resultado se muestra abajo
        EstadoEToken.EXPIRADO ->
            NxSecondaryButton(text = "Generar otro código", onClick = acciones.onGenerarCodigo, icon = Icons.Filled.Computer)
    }
}

@Composable
private fun TarjetaVinculacion(vinculacion: VinculacionEToken, segundosRestantes: Int) {
    NxCard {
        Column(
            modifier = Modifier.padding(Dimens.EspacioM),
            verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("En tu computador, entra a", style = MaterialTheme.typography.bodyMedium)
            Text(vinculacion.url, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text("e ingresa este código:", style = MaterialTheme.typography.bodyMedium)
            Text(
                text = vinculacion.codigo,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.sp,
                modifier = Modifier.semantics {
                    contentDescription = "Código de vinculación " + vinculacion.codigo.toList().joinToString(" ")
                }
            )
            LinearProgressIndicator(
                progress = { segundosRestantes.toFloat() / vinculacion.duracionSegundos },
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                "Expira en ${FirmaAvanzada.cuentaRegresiva(segundosRestantes)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Text("Esperando la confirmación del computador…", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

// ---------- Adquirir FEA ----------

@Composable
private fun SeccionAdquirir(state: AdvancedSignatureUiState, acciones: AccionesFirmaAvanzada) {
    NxCard {
        Column(Modifier.padding(Dimens.EspacioM), verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
            Text("Firma electrónica avanzada de prueba", style = MaterialTheme.typography.titleMedium)
            Text("• Vigencia de 1 año", style = MaterialTheme.typography.bodyMedium)
            Text("• Sirve para todos tus trámites con firma avanzada", style = MaterialTheme.typography.bodyMedium)
            Text("• Se usaría con un proveedor acreditado", style = MaterialTheme.typography.bodyMedium)
            Text(
                "Precio referencial: ${formatearPesos(FirmaAvanzada.PRECIO_FEA)} al año",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "No se cobra nada: la compra es una simulación.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    if (state.isVerificando) {
        NxProgresoVerificacion(
            pasos = listOf("Contactando al proveedor ficticio…", "Emitiendo la firma de prueba…", "Activando la firma…"),
            duracionMs = MockProveedorFirma.PAUSA_COMPRA_MS.toInt()
        )
    }
    if (!state.verificacionExitosa) {
        NxSecondaryButton(
            text = "Simular compra",
            onClick = acciones.onSimularCompra,
            isLoading = state.isVerificando,
            icon = Icons.Filled.ShoppingCart
        )
    }
}

// ---------- Resultado ----------

@Composable
private fun ResultadoVerificacion(state: AdvancedSignatureUiState) {
    val resultado = state.resultado ?: return
    if (resultado is ResultadoFirmaAvanzada.Exito) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(resultado.mensaje, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
        }
    } else {
        Text(resultado.mensaje, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
    }
}

// ---------- Vistas previas ----------

private val certificadosEjemplo = listOf(
    CertificadoPrueba("a", "Cliente Demo", "CA Demo NotariaX (ficticia)", "31-12-2027", true),
    CertificadoPrueba("b", "Cliente Demo (certificado antiguo)", "CA Demo NotariaX (ficticia)", "31-12-2024", false)
)

@Preview(name = "Firma avanzada · certificado · oscuro", heightDp = 1000)
@Composable
private fun PreviewCertificadoOscuro() = NotariaxmovilTheme(darkTheme = true) {
    ContenidoFirmaAvanzada(
        AdvancedSignatureUiState(
            certificados = certificadosEjemplo, cargandoCertificados = false, certificadoId = "a", pin = "12",
            resultado = ResultadoFirmaAvanzada.PinIncorrecto(2)
        ),
        enviando = false, errorEnvio = null, acciones = AccionesFirmaAvanzada()
    )
}

@Preview(name = "Firma avanzada · e-token · claro", heightDp = 1000)
@Composable
private fun PreviewETokenClaro() = NotariaxmovilTheme(darkTheme = false) {
    ContenidoFirmaAvanzada(
        AdvancedSignatureUiState(
            mecanismo = MecanismoFirma.E_TOKEN, cargandoCertificados = false,
            vinculacion = VinculacionEToken("482-913", FirmaAvanzada.URL_VINCULACION, 60),
            estadoEToken = EstadoEToken.ESPERANDO, segundosRestantes = 42
        ),
        enviando = false, errorEnvio = null, acciones = AccionesFirmaAvanzada()
    )
}
