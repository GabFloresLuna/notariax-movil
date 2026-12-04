package cl.duoc.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.myapplication.data.repository.AdminRepository
import cl.duoc.myapplication.data.repository.ProcedureRepository
import cl.duoc.myapplication.data.repository.mensajeParaUsuario
import cl.duoc.myapplication.domain.Formato
import cl.duoc.myapplication.domain.MetricasAdmin
import cl.duoc.myapplication.domain.PanelAdmin
import cl.duoc.myapplication.domain.UsuarioResumen
import cl.duoc.myapplication.model.Rol
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PestanaAdmin(val etiqueta: String) {
    RESUMEN("Resumen"),
    FORMATOS("Formatos"),
    USUARIOS("Usuarios")
}

/** Estado del panel de administración (F5-T4). Cada sección guarda su propio error. */
data class PanelAdminUiState(
    val pestana: PestanaAdmin = PestanaAdmin.RESUMEN,
    val cargando: Boolean = true,
    val metricas: MetricasAdmin? = null,
    val errorMetricas: String? = null,
    val formatos: List<Formato> = emptyList(),
    val errorFormatos: String? = null,
    val usuarios: List<UsuarioResumen> = emptyList(),
    val errorUsuarios: String? = null,
    val busquedaUsuario: String = "",
    val filtroRol: Rol? = null
) {
    val usuariosVisibles: List<UsuarioResumen>
        get() = PanelAdmin.filtrarUsuarios(usuarios, busquedaUsuario, filtroRol)

    /** Cantidad de usuarios por rol (para los filtros). */
    val usuariosPorRol: Map<Rol, Int>
        get() = usuarios.groupingBy { it.rol }.eachCount()
}

class PanelAdminViewModel(
    private val admin: AdminRepository,
    private val tramites: ProcedureRepository,
    private val ahora: () -> Long = System::currentTimeMillis
) : ViewModel() {

    private val _uiState = MutableStateFlow(PanelAdminUiState())
    val uiState: StateFlow<PanelAdminUiState> = _uiState.asStateFlow()

    init {
        cargar()
    }

    /** Pide las tres secciones a la vez; si una falla, las otras se muestran igual. */
    fun cargar() {
        _uiState.update { it.copy(cargando = true) }
        viewModelScope.launch {
            val tramitesPedidos = async { admin.getTodosLosTramites() }
            val formatosPedidos = async { tramites.getFormatos() }
            val usuariosPedidos = async { admin.getUsuarios() }
            val listaTramites = tramitesPedidos.await()
            val listaFormatos = formatosPedidos.await()
            val listaUsuarios = usuariosPedidos.await()
            _uiState.update { estado ->
                estado.copy(
                    cargando = false,
                    metricas = listaTramites.getOrNull()?.let { PanelAdmin.metricas(it, ahora()) } ?: estado.metricas,
                    errorMetricas = listaTramites.exceptionOrNull()?.let { mensaje(it, "las métricas") },
                    formatos = listaFormatos.getOrNull()?.sortedWith(compareBy({ it.categoria }, { it.nombre })) ?: estado.formatos,
                    errorFormatos = listaFormatos.exceptionOrNull()?.let { mensaje(it, "los formatos") },
                    usuarios = listaUsuarios.getOrNull()?.sortedWith(compareBy({ it.rol.ordinal }, { it.nombre })) ?: estado.usuarios,
                    errorUsuarios = listaUsuarios.exceptionOrNull()?.let { mensaje(it, "los usuarios") }
                )
            }
        }
    }

    fun onPestana(pestana: PestanaAdmin) = _uiState.update { it.copy(pestana = pestana) }

    fun onBusquedaUsuario(texto: String) = _uiState.update { it.copy(busquedaUsuario = texto) }

    /** Elegir el rol ya elegido lo quita (vuelve a "todos"). */
    fun onFiltroRol(rol: Rol?) = _uiState.update { it.copy(filtroRol = if (it.filtroRol == rol) null else rol) }

    fun onLimpiarFiltrosUsuario() = _uiState.update { it.copy(busquedaUsuario = "", filtroRol = null) }

    private fun mensaje(error: Throwable, que: String): String =
        mensajeParaUsuario(error, "No se pudieron cargar $que")
}
