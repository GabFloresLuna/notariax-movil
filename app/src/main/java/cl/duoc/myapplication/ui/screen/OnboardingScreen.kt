package cl.duoc.myapplication.ui.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.myapplication.R
import cl.duoc.myapplication.di.AppViewModelProvider
import cl.duoc.myapplication.ui.components.NxPrimaryButton
import cl.duoc.myapplication.ui.components.NxTextButton
import cl.duoc.myapplication.ui.components.SimulationBanner
import cl.duoc.myapplication.ui.theme.Dimens
import cl.duoc.myapplication.viewmodel.OnboardingEvento
import cl.duoc.myapplication.viewmodel.OnboardingViewModel
import kotlinx.coroutines.launch

private data class PaginaDeOnboarding(
    val icono: ImageVector,
    val titulo: String,
    val descripcion: String
)

// Los tres pasos de "Cómo funciona"
private val paginasDeOnboarding = listOf(
    PaginaDeOnboarding(
        icono = Icons.Filled.UploadFile,
        titulo = "Adjunta o elige un formato",
        descripcion = "Sube tu documento desde el celular o parte de un formato listo para usar."
    ),
    PaginaDeOnboarding(
        icono = Icons.Filled.Draw,
        titulo = "Firma con el nivel que necesitas",
        descripcion = "Firma simple, avanzada o notariada: elige según la importancia de tu documento."
    ),
    PaginaDeOnboarding(
        icono = Icons.Filled.VerifiedUser,
        titulo = "Sigue tu trámite y verifica con código",
        descripcion = "Revisa en qué etapa va tu trámite y comprueba cualquier documento con su código NX."
    )
)

/**
 * Presentación de tres páginas que se muestra solo la primera vez que se abre la app.
 * "Saltar" y "Comenzar" la dan por vista.
 */
@Composable
fun OnboardingScreen(
    onTerminar: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val alTerminar by rememberUpdatedState(onTerminar)
    LaunchedEffect(Unit) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                OnboardingEvento.Terminado -> alTerminar()
            }
        }
    }

    val paginas = remember { paginasDeOnboarding }
    val pager = rememberPagerState(pageCount = { paginas.size })
    val scope = rememberCoroutineScope()
    val esUltima = pager.currentPage == paginas.lastIndex

    // Surface fija el color del contenido (onBackground): sin él, los textos sin color propio
    // (como el título de cada página) salían negros sobre el fondo negro del tema oscuro
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding() // F7-T5: también respeta el recorte de cámara en horizontal
                .padding(horizontal = Dimens.EspacioL, vertical = Dimens.EspacioM)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(Dimens.AreaTactilMinima),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!esUltima) {
                    NxTextButton(text = "Saltar", onClick = viewModel::onTerminar)
                }
            }

            Image(
                painter = painterResource(id = R.drawable.logo_editado),
                contentDescription = "NotariaX",
                modifier = Modifier
                    .width(200.dp)
                    .align(Alignment.CenterHorizontally)
            )

            HorizontalPager(
                state = pager,
                modifier = Modifier.weight(1f)
            ) { indice ->
                Pagina(paginas[indice])
            }

            IndicadorDePaginas(
                total = paginas.size,
                actual = pager.currentPage,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Spacer(Modifier.height(Dimens.EspacioL))

            if (esUltima) {
                SimulationBanner()
                Spacer(Modifier.height(Dimens.EspacioM))
            }

            NxPrimaryButton(
                text = if (esUltima) "Comenzar" else "Siguiente",
                onClick = {
                    if (esUltima) {
                        viewModel.onTerminar()
                    } else {
                        scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                    }
                }
            )
        }
    }
}

@Composable
private fun Pagina(pagina: PaginaDeOnboarding) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = Dimens.EspacioS),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.EspacioM, Alignment.CenterVertically)
    ) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = pagina.icono,
                contentDescription = null,
                modifier = Modifier.size(56.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Text(
            text = pagina.titulo,
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = pagina.descripcion,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun IndicadorDePaginas(total: Int, actual: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.semantics { contentDescription = "Página ${actual + 1} de $total" },
        horizontalArrangement = Arrangement.spacedBy(Dimens.EspacioS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(total) { indice ->
            val seleccionada = indice == actual
            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(if (seleccionada) 24.dp else 8.dp)
                    .clip(CircleShape)
                    .background(
                        if (seleccionada) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant
                    )
            )
        }
    }
}
