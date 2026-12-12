package cl.duoc.myapplication.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.myapplication.di.AppViewModelProvider
import cl.duoc.myapplication.ui.components.AppHeader
import cl.duoc.myapplication.ui.components.ButtonType
import cl.duoc.myapplication.ui.components.CustomButton
import cl.duoc.myapplication.ui.theme.Dimens
import cl.duoc.myapplication.viewmodel.ForgotPasswordViewModel

@Composable
fun ForgotPasswordScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ForgotPasswordViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val uiState = viewModel.uiState.collectAsStateWithLifecycle().value

    Scaffold(
        modifier = modifier,
        topBar = {
            AppHeader(
                title = "Recuperar Contraseña",
                onBackClick = onBackClick
            )
        }
    ) { paddingValues ->
        // Desplazable, sobre el teclado y con ancho máximo (horizontal, tablets, letra grande)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = Dimens.AnchoMaximoFormulario),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "Ingresa tu correo para la recuperación.")

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = uiState.correo,
                    onValueChange = { viewModel.onCorreoChange(it) },
                    label = { Text("Correo electrónico") },
                    isError = uiState.correoError != null,
                    modifier = Modifier.fillMaxWidth()
                )
                if (uiState.correoError != null) {
                    Text(text = uiState.correoError, color = MaterialTheme.colorScheme.error)
                }

                Spacer(modifier = Modifier.height(24.dp))

                CustomButton(
                    text = "Enviar instrucciones",
                    onClick = { viewModel.onRecoverClick() },
                    type = ButtonType.PRIMARY,
                    isLoading = uiState.isLoading
                )

                if (uiState.mensaje != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = uiState.mensaje,
                        color = if (uiState.isSuccess) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
