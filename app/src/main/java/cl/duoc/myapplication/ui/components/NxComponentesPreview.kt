package cl.duoc.myapplication.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.ui.theme.Dimens
import cl.duoc.myapplication.ui.theme.NotariaxmovilTheme
import cl.duoc.myapplication.ui.theme.NxTheme

// Vistas previas de los componentes de la marca, cada una en tema oscuro y claro

@Composable
private fun EnAmbosTemas(contenido: @Composable () -> Unit) {
    Column {
        listOf(true, false).forEach { oscuro ->
            NotariaxmovilTheme(darkTheme = oscuro) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column(modifier = Modifier.padding(Dimens.EspacioM)) { contenido() }
                }
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 560)
@Composable
private fun PreviewBotones() = EnAmbosTemas {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
        NxPrimaryButton(text = "Iniciar trámite", onClick = {})
        NxSecondaryButton(text = "Ver estado", onClick = {})
        NxPrimaryButton(text = "Enviando", onClick = {}, isLoading = true)
        NxTextButton(text = "Olvidé mi contraseña", onClick = {})
    }
}

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun PreviewCampos() = EnAmbosTemas {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
        NxTextField(
            value = "ana@notariax.test", onValueChange = {}, label = "Correo",
            leadingIcon = Icons.Filled.Email, helperText = "Usa el correo con el que te registraste", maxLength = 40
        )
        NxTextField(
            value = "12345678-9", onValueChange = {}, label = "RUT",
            errorMessage = "El dígito verificador no corresponde"
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Preview(showBackground = true, heightDp = 560)
@Composable
private fun PreviewTarjetaYChips() = EnAmbosTemas {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
        ProcedureCard(
            procedure = Procedure(
                id = "1", rut = "11111111-1", nombreCompleto = "Ana Demostración",
                tipoPersona = "Persona natural", tipoFirma = TipoFirma.SIMPLE, estado = ProcedureStatus.EN_REVISION,
                creadoEn = 1_764_700_000_000L
            )
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS),
            verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)
        ) {
            ProcedureStatus.entries.forEach { StatusChip(estado = it) }
        }
        val colores = NxTheme.estados
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
            StatusChip(texto = "Observado", colores = colores.atencion)
            StatusChip(texto = "Finalizado", colores = colores.dorado)
            StatusChip(texto = "Cancelado", colores = colores.neutro)
        }
    }
}

@Preview(showBackground = true, heightDp = 560)
@Composable
private fun PreviewTopBarYBanner() = EnAmbosTemas {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
        NxTopBar(title = "Ingresar trámite", onBackClick = {})
        SimulationBanner()
    }
}

@Preview(showBackground = true, heightDp = 760)
@Composable
private fun PreviewEstadosDePantalla() = EnAmbosTemas {
    Column {
        EmptyState(
            icono = Icons.Filled.Description, titulo = "Aún no tienes trámites",
            mensaje = "Cuando inicies uno, lo verás aquí con su estado.",
            textoAccion = "Iniciar trámite", onAccion = {}
        )
        ErrorState(mensaje = "Sin conexión con el servidor", onReintentar = {})
    }
}

@Preview(showBackground = true, heightDp = 520)
@Composable
private fun PreviewEsqueleto() = EnAmbosTemas { LoadingSkeleton(tarjetas = 2) }

@Preview(showBackground = true, heightDp = 560)
@Composable
private fun PreviewPasosYTimeline() = EnAmbosTemas {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.EspacioL)) {
        StepIndicator(pasos = listOf("Datos", "Documentos", "Firma"), pasoActual = 1)
        Timeline(
            eventos = listOf(
                EventoDeTimeline("Enviado", "Tu trámite llegó al notario", "02/12/2026 10:30"),
                EventoDeTimeline("En revisión", "El notario lo está revisando", "02/12/2026 11:05", EstadoDeEvento.ACTUAL),
                EventoDeTimeline("Finalizado", estado = EstadoDeEvento.PENDIENTE)
            )
        )
    }
}

@Preview(showBackground = true, heightDp = 420)
@Composable
private fun PreviewDialogoYHoja() = EnAmbosTemas {
    Column {
        ConfirmDialog(
            titulo = "¿Cancelar el trámite?", mensaje = "Esta acción no se puede deshacer.",
            textoConfirmar = "Cancelar trámite", onConfirmar = {}, onCancelar = {}, destructivo = true
        )
        ContenidoDeHojaDeAcciones(
            titulo = "Trámite 15",
            acciones = listOf(
                AccionDeHoja("Ver detalle", Icons.Filled.Visibility, {}),
                AccionDeHoja("Descargar", Icons.Filled.Download, {}),
                AccionDeHoja("Cancelar trámite", Icons.Filled.Delete, {}, destructiva = true)
            ),
            onElegida = {}
        )
    }
}

@Preview(showBackground = true, heightDp = 360)
@Composable
private fun PreviewMicrointeracciones() = EnAmbosTemas {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.EspacioS)) {
        NxCheckAnimado()
        NxProgresoVerificacion(pasos = listOf("Buscando el e-token…", "Leyendo el certificado…", "Validando…"))
    }
}
