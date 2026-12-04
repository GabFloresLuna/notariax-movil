package cl.duoc.myapplication.ui.screen

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.duoc.myapplication.data.avisos.NotificacionesTramites
import cl.duoc.myapplication.domain.Comprobante
import cl.duoc.myapplication.domain.MultiFirma
import cl.duoc.myapplication.model.MecanismoFirma
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.model.TipoPersona
import cl.duoc.myapplication.ui.components.AppHeader
import cl.duoc.myapplication.ui.components.NxCard
import cl.duoc.myapplication.ui.components.NxCheckAnimado
import cl.duoc.myapplication.ui.components.NxCodigoQr
import cl.duoc.myapplication.ui.components.NxPrimaryButton
import cl.duoc.myapplication.ui.components.NxSecondaryButton
import cl.duoc.myapplication.ui.components.NxTextButton
import cl.duoc.myapplication.ui.components.SimulationBanner
import cl.duoc.myapplication.ui.components.StatusChip
import cl.duoc.myapplication.ui.format.formatearFechaHora
import cl.duoc.myapplication.ui.theme.Dimens
import cl.duoc.myapplication.ui.theme.NotariaxmovilTheme

/**
 * Comprobante de firma (F4-T4): se muestra al enviar un trámite firmado. Tiene el código NX con su
 * QR, para compartirlo, y los accesos a ver el trámite o volver al inicio. "Atrás" vuelve al inicio.
 */
@Composable
fun ComprobanteFirmaScreen(
    tramite: Procedure?,
    onVerTramite: (String) -> Unit,
    onVolverAlInicio: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onVolverAlInicio)
    val contexto = LocalContext.current
    val compartir: (String) -> Unit = { texto ->
        val envio = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, texto)
        }
        contexto.startActivity(Intent.createChooser(envio, "Compartir código de verificación"))
    }

    // F6-T2: buen momento para pedir el permiso de notificaciones: el cliente espera la revisión
    var faltaPermiso by remember { mutableStateOf(NotificacionesTramites.necesitaPermiso(contexto)) }
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        faltaPermiso = !concedido
    }

    Scaffold(
        topBar = { AppHeader(title = "Comprobante de firma", onBackClick = onVolverAlInicio) },
        modifier = modifier
    ) { paddingValues ->
        ContenidoComprobante(
            tramite = tramite,
            onCompartir = compartir,
            onVerTramite = onVerTramite,
            onVolverAlInicio = onVolverAlInicio,
            ofrecerAvisos = faltaPermiso && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
            onActivarAvisos = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
            },
            modifier = Modifier.padding(paddingValues)
        )
    }
}

@Composable
private fun ContenidoComprobante(
    tramite: Procedure?,
    onCompartir: (String) -> Unit,
    onVerTramite: (String) -> Unit,
    onVolverAlInicio: () -> Unit,
    modifier: Modifier = Modifier,
    ofrecerAvisos: Boolean = false,
    onActivarAvisos: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.EspacioM),
        verticalArrangement = Arrangement.spacedBy(Dimens.EspacioM),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SimulationBanner()
        NxCheckAnimado(tamano = 88.dp, descripcion = "Trámite firmado")
        // F6-T4: con otros firmantes pendientes, aún no llega al notario
        val faltan = tramite?.let { MultiFirma.pendientes(it.firmantes).size } ?: 0
        Text(
            if (faltan > 0) "¡Firmaste el trámite!" else "¡Trámite firmado y enviado!",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            if (faltan > 0) {
                "Falta la firma de $faltan persona(s). Cuando todos firmen se enviará al notario; " +
                    "sigue el avance en el detalle del trámite."
            } else {
                "El notario lo revisará. Puedes seguir su estado en \"Mis trámites\"."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        if (tramite != null) {
            DatosDelComprobante(tramite)
            val codigo = Comprobante.codigoDe(tramite)
            if (codigo != null) {
                CodigoConQr(codigo)
                Comprobante.textoCompartir(tramite)?.let { texto ->
                    NxSecondaryButton(text = "Compartir código", onClick = { onCompartir(texto) }, icon = Icons.Filled.Share)
                }
            } else {
                Text(
                    "Tu código de verificación se generará cuando el notario apruebe el trámite.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            NxPrimaryButton(text = "Ver trámite", onClick = { onVerTramite(tramite.id) }, icon = Icons.Filled.Description)
        }
        if (ofrecerAvisos) {
            NxCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(Dimens.EspacioM), verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
                    Text("¿Te avisamos cuando el notario lo revise?", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Te enviaremos una notificación si tu trámite es observado, aprobado o rechazado.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    NxSecondaryButton(text = "Activar avisos", onClick = onActivarAvisos, icon = Icons.Filled.NotificationsActive)
                }
            }
        }
        NxTextButton(text = "Volver al inicio", onClick = onVolverAlInicio, icon = Icons.Filled.Home)
    }
}

@Composable
private fun DatosDelComprobante(tramite: Procedure) {
    NxCard {
        Column(Modifier.padding(Dimens.EspacioM), verticalArrangement = Arrangement.spacedBy(Dimens.EspacioXs)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Trámite N.º ${tramite.id}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                StatusChip(tramite.estado)
            }
            Linea("Firma", tramite.tipoFirma.etiqueta)
            tramite.mecanismoFirma.takeIf { it.isNotBlank() }?.let { Linea("Firmado con", it) }
            Linea("Fecha y hora", formatearFechaHora(tramite.actualizadoEn ?: tramite.creadoEn) + " (hora de Chile)")
        }
    }
}

@Composable
private fun Linea(etiqueta: String, valor: String) {
    Column {
        Text(etiqueta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun CodigoConQr(codigo: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
        Text("Código de verificación", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            codigo,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            letterSpacing = 3.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { contentDescription = "Código de verificación " + codigo.toList().joinToString(" ") }
        )
        NxCodigoQr(texto = codigo, tamano = 180.dp, descripcion = "Código QR del código de verificación $codigo")
        Text(
            "Con este código cualquiera puede comprobar el estado del trámite, sin ver tus datos.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

// ---------- Vistas previas ----------

private val tramiteEjemplo = Procedure(
    id = "16", rut = "11.111.111-1", nombreCompleto = "Cliente Demo", tipoPersona = TipoPersona.NATURAL,
    tipoFirma = TipoFirma.NOTARIADA, estado = ProcedureStatus.ENVIADO, creadoEn = 1_796_300_000_000,
    mecanismoFirma = MecanismoFirma.MANUSCRITA_CON_IDENTIDAD, codigoVerificacion = "NX-4K7Q2M"
)

@Preview(name = "Comprobante oscuro", heightDp = 1300)
@Composable
private fun PreviewComprobanteOscuro() = NotariaxmovilTheme(darkTheme = true) {
    ContenidoComprobante(tramiteEjemplo, {}, {}, {}, ofrecerAvisos = true)
}

@Preview(name = "Comprobante sin código, claro", heightDp = 1000)
@Composable
private fun PreviewComprobanteSinCodigo() = NotariaxmovilTheme(darkTheme = false) {
    ContenidoComprobante(tramiteEjemplo.copy(codigoVerificacion = null, tipoFirma = TipoFirma.SIMPLE), {}, {}, {})
}
