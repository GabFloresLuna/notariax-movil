package cl.duoc.myapplication.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.myapplication.di.AppViewModelProvider
import cl.duoc.myapplication.ui.components.AppHeader
import cl.duoc.myapplication.ui.components.ButtonType
import cl.duoc.myapplication.ui.components.CustomButton
import cl.duoc.myapplication.ui.components.CustomTextField
import cl.duoc.myapplication.ui.components.rellenoConTeclado
import cl.duoc.myapplication.viewmodel.RegisterViewModel
import cl.duoc.myapplication.viewmodel.RegistroEvento

@Composable
public fun RegisterScreen(
    viewModel: RegisterViewModel = viewModel(factory = AppViewModelProvider.Factory),
    onNavigateBack: () -> Unit,
    onRegisterSuccess: () -> Unit,
    modifier: Modifier = Modifier,
    // F9-T3: la sesión quedó abierta; true = ir a guardar la firma, false = ir al inicio
    onCuentaLista: (Boolean) -> Unit = { onRegisterSuccess() }
) {
    val state = viewModel.uiState.collectAsStateWithLifecycle().value
    var showSuccessDialog by rememberSaveable { mutableStateOf(false) }
    var cuentaLista by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                RegistroEvento.Exitoso -> showSuccessDialog = true
                RegistroEvento.CuentaLista -> cuentaLista = true
            }
        }
    }

    if (cuentaLista) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(text = "¡Tu cuenta está lista!") },
            text = {
                Text(
                    text = "Ya iniciaste sesión. Tu cuenta se crea una sola vez; tus trámites los creas cuando los necesites.\n\n" +
                        "Paso recomendado: guarda tu firma para usarla con un toque en tus trámites. " +
                        "También puedes hacerlo después desde tu perfil."
                )
            },
            confirmButton = {
                CustomButton(text = "Guardar mi firma", onClick = { cuentaLista = false; onCuentaLista(true) })
            },
            dismissButton = {
                CustomButton(text = "Ir al inicio", onClick = { cuentaLista = false; onCuentaLista(false) }, type = ButtonType.SECONDARY)
            }
        )
    }

    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = {
                showSuccessDialog = false
            },
            title = { Text(text = "¡Registro Exitoso!") },
            text = { Text(text = "Tu cuenta ha sido creada correctamente. Ahora inicia sesión con tu correo y contraseña") },
            confirmButton = {
                CustomButton(
                    text = "Aceptar",
                    onClick = {
                        showSuccessDialog = false
                        onRegisterSuccess()
                    },
                    type = ButtonType.SECONDARY
                )
            }
        )
    }

    Scaffold(
        topBar = {
            AppHeader(title = "Creación de usuario", onBackClick = onNavigateBack)
        },
        modifier = modifier
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .rellenoConTeclado(paddingValues)
                .padding(16.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            CustomTextField(
                value = state.nombre,
                onValueChange = { viewModel.onNombreChange(it) },
                label = "Nombre",
                leadingIcon = Icons.Filled.Person,
                isError = state.nombreError != null,
                errorMessage = state.nombreError
            )

            Spacer(modifier = Modifier.height(16.dp))

            CustomTextField(
                value = state.apellidos,
                onValueChange = { viewModel.onApellidosChange(it) },
                label = "Apellidos",
                leadingIcon = Icons.Filled.Person,
                isError = state.apellidosError != null,
                errorMessage = state.apellidosError
            )

            Spacer(modifier = Modifier.height(16.dp))

            CustomTextField(
                value = state.rut,
                onValueChange = { viewModel.onRutChange(it) },
                label = "RUT",
                placeholder = "12.345.678-9",
                leadingIcon = Icons.Filled.Badge,
                isError = state.rutError != null,
                errorMessage = state.rutError
            )

            Spacer(modifier = Modifier.height(16.dp))

            CustomTextField(
                value = state.correo,
                onValueChange = { viewModel.onCorreoChange(it) },
                label = "Correo",
                leadingIcon = Icons.Filled.Email,
                keyboardType = KeyboardType.Email,
                isError = state.correoError != null,
                errorMessage = state.correoError
            )

            Spacer(modifier = Modifier.height(16.dp))

            CustomTextField(
                value = state.password,
                onValueChange = { viewModel.onPasswordChange(it) },
                label = "Contraseña",
                leadingIcon = Icons.Filled.Lock,
                isPassword = true,
                isError = state.passwordError != null,
                errorMessage = state.passwordError
            )

            Spacer(modifier = Modifier.height(24.dp))

            CustomButton(
                text = "Crear Usuario",
                onClick = { viewModel.onCrearUsuarioClick() },
                type = ButtonType.PRIMARY,
                isLoading = state.isLoading
            )
        }
    }
}
