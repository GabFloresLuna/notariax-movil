package cl.duoc.myapplication.ui.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.myapplication.R
import cl.duoc.myapplication.di.AppViewModelProvider
import cl.duoc.myapplication.ui.components.AppHeader
import cl.duoc.myapplication.ui.components.ButtonType
import cl.duoc.myapplication.ui.components.CustomButton
import cl.duoc.myapplication.ui.components.NxEtiquetaDemo
import cl.duoc.myapplication.ui.components.esVersionDemo
import cl.duoc.myapplication.ui.theme.Dimens
import cl.duoc.myapplication.viewmodel.LoginEvento
import cl.duoc.myapplication.viewmodel.LoginViewModel

@Composable
fun LoginScreen(
    modifier: Modifier = Modifier,
    viewModel: LoginViewModel = viewModel(factory = AppViewModelProvider.Factory),
    onBackClick: (() -> Unit)? = null, // null = el login es la primera pantalla: sin flecha atrás
    onNavigateToRegisterScreen: () -> Unit = {},
    onNavigateToForgotPassword: () -> Unit = {},
    onVerificarDocumento: () -> Unit = {},
    onLoginSuccess: () -> Unit = {}
) {
    val uiState = viewModel.uiState.collectAsStateWithLifecycle().value  // conectado con el LoginUiState

    // El efecto vive mientras la pantalla esté abierta: usa siempre la última versión del callback
    val alIngresar by rememberUpdatedState(onLoginSuccess)
    LaunchedEffect(Unit) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                LoginEvento.Exitoso -> alIngresar()
            }
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            AppHeader(
                title = "Iniciar Sesión",
                onBackClick = onBackClick
            )
        }
    ) { paddingValues ->

        // Desplazable y con ancho máximo: en horizontal, en tablets, con letra grande o con el teclado
        // abierto, los botones de abajo ("Crear usuario", "Verificar un documento") siguen al alcance
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding()
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier.widthIn(max = Dimens.AnchoMaximoFormulario).fillMaxWidth().padding(vertical = Dimens.EspacioM),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.logo_editado),
                    contentDescription = "Logo de Notaría X",
                    modifier = Modifier
                        .size(200.dp)
                        .padding(bottom = 32.dp)
                )

                // Solo en la versión demo: que nadie la confunda con la conectada al servidor
                if (esVersionDemo()) {
                    NxEtiquetaDemo(modifier = Modifier.padding(bottom = Dimens.EspacioM))
                }

                Column(
                    modifier = Modifier.padding(10.dp)
                ) {
                    Text(text = "Correo")
                    OutlinedTextField(
                        value = uiState.correo,
                        onValueChange = { viewModel.onCorreoChange(it) },
                        label = { Text("Ingrese su correo") },
                        isError = uiState.correoError != null,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (uiState.correoError != null) {
                        Text(text = uiState.correoError!!, color = MaterialTheme.colorScheme.error)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(text = "Contraseña")

                    OutlinedTextField(
                        value = uiState.password,
                        onValueChange = { viewModel.onPasswordChange(it) },
                        label = { Text("Ingrese su contraseña") },
                        visualTransformation = PasswordVisualTransformation(),
                        isError = uiState.passwordError != null,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (uiState.passwordError != null) {
                        Text(text = uiState.passwordError!!, color = MaterialTheme.colorScheme.error)
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    CustomButton(
                        text = "Iniciar Sesión",
                        onClick = { viewModel.onLoginClick() },
                        type = ButtonType.PRIMARY,
                        isLoading = uiState.isLoading
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CustomButton(
                            text = "¿Olvidó su contraseña?",
                            onClick = onNavigateToForgotPassword,
                            type = ButtonType.TEXT
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // La app exige cuenta desde el inicio: crearla debe verse tan claro como ingresar
                        Text(
                            text = "¿Aún no tienes cuenta?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        CustomButton(
                            text = "Crear mi cuenta",
                            onClick = onNavigateToRegisterScreen,
                            type = ButtonType.SECONDARY
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // F6-T1: verificar un documento no requiere cuenta
                        CustomButton(
                            text = "Verificar un documento",
                            onClick = onVerificarDocumento,
                            type = ButtonType.TEXT
                        )
                    }
                }
            }
        }
    }
}
