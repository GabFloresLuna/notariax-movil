package cl.duoc.myapplication.navigation

import android.widget.Toast
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import cl.duoc.myapplication.NotariaXApp
import cl.duoc.myapplication.data.avisos.ProgramadorRevisiones
import cl.duoc.myapplication.di.AppViewModelProvider
import cl.duoc.myapplication.domain.GrupoTramites
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.ui.components.DestinoAnimado
import cl.duoc.myapplication.ui.components.LocalAlcanceCompartido
import cl.duoc.myapplication.ui.components.NxBottomBar
import cl.duoc.myapplication.ui.components.PestanaCliente
import cl.duoc.myapplication.ui.screen.AdvancedSignatureScreen
import cl.duoc.myapplication.ui.screen.ComprobanteFirmaScreen
import cl.duoc.myapplication.ui.screen.CorreccionTramiteScreen
import cl.duoc.myapplication.ui.screen.DetalleTramiteScreen
import cl.duoc.myapplication.ui.screen.ForgotPasswordScreen
import cl.duoc.myapplication.ui.screen.LoginScreen
import cl.duoc.myapplication.ui.screen.MiFirmaScreen
import cl.duoc.myapplication.ui.screen.MisTramitesScreen
import cl.duoc.myapplication.ui.screen.NewProcedureScreen
import cl.duoc.myapplication.ui.screen.OnboardingScreen
import cl.duoc.myapplication.ui.screen.PerfilScreen
import cl.duoc.myapplication.ui.screen.RegisterScreen
import cl.duoc.myapplication.ui.screen.RevisionTramiteScreen
import cl.duoc.myapplication.ui.screen.SimpleSignatureScreen
import cl.duoc.myapplication.ui.screen.VerificacionIdentidadScreen
import cl.duoc.myapplication.ui.screen.VerificarDocumentoScreen
import cl.duoc.myapplication.ui.screen.VisorDocumentoScreen
import cl.duoc.myapplication.ui.screen.mainMenuScreen
import cl.duoc.myapplication.viewmodel.DestinoInicial
import cl.duoc.myapplication.viewmodel.NewProcedureViewModel

private const val DURACION_TRANSICION = 300

// Resultado que la corrección deja en el detalle del trámite (F3-T6)
private const val TRAMITE_CORREGIDO = "tramiteCorregido"

/**
 * Grafo de navegación de la app. Aquí se decide a qué pantalla va cada botón;
 * las pantallas solo avisan que se tocó algo mediante sus callbacks.
 *
 * Estructura (rutas tipadas en Rutas.kt):
 * - Onboarding (solo la primera vez) y MainMenu (inicio con barra inferior), sueltas.
 * - Pestañas de la barra inferior: MisTramites, Verificar y Perfil, siempre sobre el inicio.
 * - AuthGraph: Login, Register y ForgotPassword.
 * - ClienteGraph: MisTramites, DetalleTramite y el sub-grafo NuevoTramiteGraph
 *   (formulario + firma simple/avanzada, que comparten un mismo NewProcedureViewModel).
 * El grafo del notario se agrega cuando existan sus pantallas (fases 3 y 4 del plan).
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun appNavigation(
    inicio: DestinoInicial,
    tramiteDesdeAviso: String? = null,
    onTramiteAbierto: () -> Unit = {}
) {
    val navController = rememberNavController()

    // F6-T2: al tocar una notificación se abre el detalle de ese trámite
    LaunchedEffect(tramiteDesdeAviso) {
        val id = tramiteDesdeAviso ?: return@LaunchedEffect
        navController.navigate(DetalleTramite(id)) { launchSingleTop = true }
        onTramiteAbierto()
    }

    // Evento global: si el servidor rechaza el token, se avisa y se lleva al usuario al login
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        val contenedor = (context.applicationContext as NotariaXApp).container
        contenedor.sessionManager.sesionExpirada.collect {
            Toast.makeText(context, "Tu sesión expiró, inicia sesión nuevamente", Toast.LENGTH_LONG).show()
            navController.irAlLogin()
        }
    }

    // La transición compartida tarjeta → detalle necesita envolver toda la navegación
    SharedTransitionLayout {
        CompositionLocalProvider(LocalAlcanceCompartido provides this) {
            NavHost(
                navController = navController,
                startDestination = when (inicio) {
                    DestinoInicial.MOSTRAR_ONBOARDING -> Onboarding
                    DestinoInicial.IR_AL_LOGIN -> AuthGraph
                    DestinoInicial.IR_AL_MENU -> MainMenu
                },
                enterTransition = {
                    slideIntoContainer(
                        AnimatedContentTransitionScope.SlideDirection.Start,
                        tween(DURACION_TRANSICION)
                    )
                },
                exitTransition = {
                    slideOutOfContainer(
                        AnimatedContentTransitionScope.SlideDirection.Start,
                        tween(DURACION_TRANSICION)
                    )
                },
                popEnterTransition = {
                    slideIntoContainer(
                        AnimatedContentTransitionScope.SlideDirection.End,
                        tween(DURACION_TRANSICION)
                    )
                },
                popExitTransition = {
                    slideOutOfContainer(
                        AnimatedContentTransitionScope.SlideDirection.End,
                        tween(DURACION_TRANSICION)
                    )
                }
            ) {
                composable<Onboarding> {
                    OnboardingScreen(
                        onTerminar = {
                            // La app exige cuenta: tras el onboarding se pide ingresar o registrarse
                            navController.irAlLogin()
                        }
                    )
                }

                composable<MainMenu> {
                    DestinoAnimado {
                        mainMenuScreen(
                            onNavigateToLoginScreen = { navController.irAlLogin() },
                            onNuevoTramite = { navController.irAPestana(PestanaCliente.NUEVO) },
                            onMisTramites = { navController.irAPestana(PestanaCliente.MIS_TRAMITES) },
                            onMisTramitesGrupo = { navController.irAMisTramites(it) },
                            onVerificar = { navController.irAPestana(PestanaCliente.VERIFICAR) },
                            // El catálogo de formatos es el paso 1 del asistente
                            onFormatos = { navController.irAPestana(PestanaCliente.NUEVO) },
                            onPerfil = { navController.irAPestana(PestanaCliente.PERFIL) },
                            onAbrirTramite = { navController.navigate(DetalleTramite(it)) },
                            onRevisarTramite = { navController.navigate(RevisarTramite(it)) },
                            onVerDocumento = { navController.abrirVisor(it) }
                        )
                    }
                }

                // F6-T1: verificador de documentos (pestaña del cliente)
                composable<Verificar> {
                    VerificarDocumentoScreen(
                        pestana = PestanaCliente.VERIFICAR,
                        onPestana = { navController.irAPestana(it) }
                    )
                }

                // F6-T1: el mismo verificador sin sesión, desde el login
                composable<VerificarPublico> {
                    VerificarDocumentoScreen(onNavigateBack = { navController.popBackStack() })
                }

                composable<Perfil> {
                    PerfilScreen(
                        onPestana = { navController.irAPestana(it) },
                        onIniciarSesion = { navController.irAlLogin() },
                        onSesionCerrada = { navController.irAlLogin() },
                        onNavigateBack = { navController.volverAlMenu() },
                        onMiFirma = { navController.navigate(MiFirma()) }
                    )
                }

                composable<MiFirma> { entrada ->
                    val alInicio = {
                        navController.navigate(MainMenu) { popUpTo(navController.graph.id) { inclusive = true } }
                    }
                    if (entrada.toRoute<MiFirma>().despuesDelRegistro) {
                        MiFirmaScreen(onNavigateBack = alInicio, onListo = alInicio)
                    } else {
                        MiFirmaScreen(onNavigateBack = { navController.popBackStack() })
                    }
                }

                // Visor de documentos (PDF e imágenes), se abre desde el formulario y desde el detalle
                composable<VisorDocumento> { entrada ->
                    val ruta = entrada.toRoute<VisorDocumento>()
                    VisorDocumentoScreen(
                        documento = Documento(uri = ruta.uri, nombre = ruta.nombre, mimeType = ruta.mimeType),
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                // Inicio de sesión, registro y recuperación de contraseña
                navigation<AuthGraph>(startDestination = Login) {
                    composable<Login> {
                        LoginScreen(
                            // El login es la base de la app: "atrás" desde aquí la cierra (sin flecha)
                            onBackClick = null,
                            onNavigateToRegisterScreen = { navController.navigate(Register) },
                            onNavigateToForgotPassword = { navController.navigate(ForgotPassword) },
                            onVerificarDocumento = { navController.navigate(VerificarPublico) },
                            onLoginSuccess = {
                                // F6-T2: primera revisión de estados al entrar (base para los avisos)
                                ProgramadorRevisiones.revisarAhora(context)
                                navController.navigate(MainMenu) {
                                    popUpTo(navController.graph.id) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable<ForgotPassword> {
                        ForgotPasswordScreen(
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable<Register> {
                        RegisterScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onRegisterSuccess = { navController.popBackStack() },
                            // F9-T3: la sesión ya quedó abierta; la cuenta se completa con la firma
                            onCuentaLista = { guardarFirma ->
                                ProgramadorRevisiones.revisarAhora(context)
                                navController.navigate(if (guardarFirma) MiFirma(despuesDelRegistro = true) else MainMenu) {
                                    popUpTo(navController.graph.id) { inclusive = true }
                                }
                            }
                        )
                    }
                }

                // Pantallas del cliente
                navigation<ClienteGraph>(startDestination = MisTramites()) {
                    // "Mis trámites": reemplaza a las antiguas Status y OldStatus (F3-T2)
                    composable<MisTramites> { entrada ->
                        val grupo = entrada.toRoute<MisTramites>().grupo
                        DestinoAnimado {
                            MisTramitesScreen(
                                grupoInicial = GrupoTramites.entries.firstOrNull { it.name == grupo },
                                onAbrirTramite = { navController.navigate(DetalleTramite(it)) },
                                onNuevoTramite = { navController.irAPestana(PestanaCliente.NUEVO) },
                                onPestana = { navController.irAPestana(it) }
                            )
                        }
                    }

                    composable<DetalleTramite> { entrada ->
                        // La corrección (F3-T6) avisa aquí que reenvió, para recargar y mostrar el mensaje
                        val corregido by entrada.savedStateHandle.getStateFlow(TRAMITE_CORREGIDO, false).collectAsStateWithLifecycle()
                        DestinoAnimado {
                            DetalleTramiteScreen(
                                procedureId = entrada.toRoute<DetalleTramite>().id,
                                onNavigateBack = { navController.popBackStack() },
                                onContinuarBorrador = { id -> navController.navigate(NuevoTramiteGraph(idBorrador = id)) },
                                onCorregir = { id -> navController.navigate(CorregirTramite(id)) },
                                tramiteCorregido = corregido,
                                onCorreccionVista = { entrada.savedStateHandle[TRAMITE_CORREGIDO] = false },
                                onVerDocumento = { navController.abrirVisor(it) }
                            )
                        }
                    }

                    composable<RevisarTramite> { entrada ->
                        DestinoAnimado {
                            RevisionTramiteScreen(
                                procedureId = entrada.toRoute<RevisarTramite>().id,
                                onNavigateBack = { navController.popBackStack() },
                                onVerDocumento = { navController.abrirVisor(it) }
                            )
                        }
                    }

                    composable<CorregirTramite> { entrada ->
                        DestinoAnimado {
                            CorreccionTramiteScreen(
                                procedureId = entrada.toRoute<CorregirTramite>().id,
                                onNavigateBack = { navController.popBackStack() },
                                onReenviado = {
                                    navController.previousBackStackEntry?.savedStateHandle?.set(TRAMITE_CORREGIDO, true)
                                    navController.popBackStack()
                                },
                                onVerDocumento = { navController.abrirVisor(it) }
                            )
                        }
                    }

                    // Formulario de trámite y firma: comparten el ViewModel del sub-grafo,
                    // que se destruye al salir de él (al terminar o cancelar el trámite)
                    navigation<NuevoTramiteGraph>(startDestination = NuevoTramite) {
                        composable<NuevoTramite> { backStackEntry ->
                            val idBorrador = remember(backStackEntry) {
                                navController.getBackStackEntry<NuevoTramiteGraph>().toRoute<NuevoTramiteGraph>().idBorrador
                            }
                            val tramite = viewModelDelTramite(navController, backStackEntry)
                            NewProcedureScreen(
                                viewModel = tramite,
                                idBorrador = idBorrador,
                                onNavigateBack = { navController.popBackStack() },
                                onVerDocumento = { navController.abrirVisor(it) },
                                onNavigateToSignature = { tipoFirma ->
                                    when {
                                        tipoFirma == TipoFirma.AVANZADA -> navController.navigate(FirmaAvanzada)
                                        // La notariada valida la identidad (simulada) y después se firma a mano
                                        tipoFirma == TipoFirma.NOTARIADA && !tramite.uiState.value.identidadVerificada ->
                                            navController.navigate(VerificarIdentidad)
                                        else -> navController.navigate(FirmaSimple)
                                    }
                                }
                            )
                        }

                        composable<FirmaSimple> { backStackEntry ->
                            SimpleSignatureScreen(
                                procedureViewModel = viewModelDelTramite(navController, backStackEntry),
                                onNavigateBack = { navController.popBackStack() },
                                onProcedureCreated = { navController.abrirComprobante() }
                            )
                        }

                        composable<VerificarIdentidad> { backStackEntry ->
                            val tramite = viewModelDelTramite(navController, backStackEntry)
                            VerificacionIdentidadScreen(
                                onNavigateBack = { navController.popBackStack() },
                                onVerificada = {
                                    tramite.onIdentidadVerificada()
                                    // Atrás desde la firma vuelve al asistente, sin repetir la validación
                                    navController.navigate(FirmaSimple) { popUpTo<VerificarIdentidad> { inclusive = true } }
                                }
                            )
                        }

                        // F4-T4: comprobante con el código NX y su QR; "atrás" vuelve al inicio
                        composable<ComprobanteFirma> { backStackEntry ->
                            val tramite = viewModelDelTramite(navController, backStackEntry)
                            val enviado = tramite.uiState.collectAsStateWithLifecycle().value.tramiteEnviado
                            ComprobanteFirmaScreen(
                                tramite = enviado,
                                onVerTramite = { id ->
                                    navController.navigate(DetalleTramite(id)) { popUpTo<MainMenu> { inclusive = false } }
                                },
                                onVolverAlInicio = { navController.volverAlMenu() }
                            )
                        }

                        composable<FirmaAvanzada> { backStackEntry ->
                            AdvancedSignatureScreen(
                                procedureViewModel = viewModelDelTramite(navController, backStackEntry),
                                onNavigateBack = { navController.popBackStack() },
                                onProcedureCreated = { navController.abrirComprobante() }
                            )
                        }
                    }
                }
            }
        }
    }
}

// Abre el visor de un documento adjunto
internal fun NavController.abrirVisor(documento: Documento) {
    navigate(VisorDocumento(uri = documento.uri, nombre = documento.nombre, mimeType = documento.mimeType))
}

/**
 * Cambia de pestaña de la barra inferior. Las pestañas no se apilan: siempre quedan sobre el
 * inicio, así "atrás" desde cualquiera vuelve al inicio. "Nuevo" abre el asistente encima.
 */
private fun NavController.irAPestana(pestana: PestanaCliente) {
    when (pestana) {
        PestanaCliente.INICIO -> volverAlMenu()
        PestanaCliente.NUEVO -> navigate(NuevoTramiteGraph())
        else -> {
            val destino: Any = when (pestana) {
                PestanaCliente.MIS_TRAMITES -> MisTramites()
                PestanaCliente.VERIFICAR -> Verificar
                else -> Perfil
            }
            navigate(destino) {
                popUpTo<MainMenu> { inclusive = false }
                launchSingleTop = true
            }
        }
    }
}

// Abre "Mis trámites" en la pestaña de un grupo (ej: al tocar un contador del inicio)
private fun NavController.irAMisTramites(grupo: GrupoTramites) {
    navigate(MisTramites(grupo.name)) {
        popUpTo<MainMenu> { inclusive = false }
        launchSingleTop = true
    }
}

// Lleva al login dejándolo solo en el historial: sin sesión no se puede volver a otra pantalla
private fun NavController.irAlLogin() {
    navigate(AuthGraph) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}

// Vuelve al menú principal sacando del historial todo lo que se abrió después de él
private fun NavController.volverAlMenu() {
    popBackStack<MainMenu>(inclusive = false)
}

// Tras enviar, el comprobante queda sobre el asistente: la firma sale de la pila
private fun NavController.abrirComprobante() {
    navigate(ComprobanteFirma) { popUpTo<NuevoTramite> { inclusive = false } }
}

// ViewModel del formulario, ligado al sub-grafo NuevoTramiteGraph para compartirlo con la firma
@Composable
private fun viewModelDelTramite(
    navController: NavController,
    backStackEntry: NavBackStackEntry
): NewProcedureViewModel {
    val entradaDelGrafo = remember(backStackEntry) {
        navController.getBackStackEntry<NuevoTramiteGraph>()
    }
    return viewModel(
        viewModelStoreOwner = entradaDelGrafo,
        factory = AppViewModelProvider.Factory
    )
}
