package cl.duoc.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.myapplication.data.archivos.ArchivosRepository
import cl.duoc.myapplication.data.repository.ProcedureRepository
import cl.duoc.myapplication.domain.ValidadorArchivos
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.ProcedureUiState
import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.model.TipoPersona
import cl.duoc.myapplication.validation.Validators
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

sealed interface NuevoTramiteEvento {
    /** El formulario es válido: hay que pasar a la pantalla de firma. */
    data class IrAFirmar(val tipoFirma: TipoFirma) : NuevoTramiteEvento
}

class NewProcedureViewModel(
    private val repository: ProcedureRepository,
    private val archivos: ArchivosRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProcedureUiState())
    val uiState: StateFlow<ProcedureUiState> = _uiState.asStateFlow()

    private val _eventos = Channel<NuevoTramiteEvento>(Channel.BUFFERED)
    val eventos = _eventos.receiveAsFlow()

    fun onTipoPersonaChange(tipo: String) {
        if (tipo == _uiState.value.tipoPersona) return

        _uiState.value = ProcedureUiState(
            tipoPersona = tipo,
            tipoFirma = _uiState.value.tipoFirma,
            documentos = _uiState.value.documentos
        )
    }

    fun onRutChange(rut: String) {
        _uiState.value = _uiState.value.copy(rut = rut, rutError = null)
    }

    fun onNombreChange(nombre: String) {
        _uiState.value = _uiState.value.copy(nombre = nombre, nombreError = null)
    }

    fun onApellidoChange(apellido: String) {
        _uiState.value = _uiState.value.copy(apellido = apellido, apellidoError = null)
    }

    fun onRazonSocialChange(razonSocial: String) {
        _uiState.value = _uiState.value.copy(razonSocial = razonSocial, razonSocialError = null)
    }

    fun onDireccionChange(direccion: String) {
        _uiState.value = _uiState.value.copy(direccion = direccion, direccionError = null)
    }

    fun onRepresentanteChange(representante: String) {
        _uiState.value = _uiState.value.copy(representante = representante, representanteError = null)
    }

    fun onTipoFirmaChange(firma: TipoFirma) {
        _uiState.value = _uiState.value.copy(tipoFirma = firma)
    }

    /** Archivos elegidos con el selector del sistema: se describen (nombre, tipo, peso) y se validan. */
    fun onArchivosElegidos(uris: List<String>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            agregarValidados(uris.map { archivos.describir(it) })
        }
    }

    /** Foto recién tomada con la cámara: se comprime antes de validarla. */
    fun onFotoTomada(uri: String) {
        viewModelScope.launch {
            val foto = archivos.describir(uri, nombrePorDefecto = "Foto del trámite.jpg")
            agregarValidados(listOf(archivos.comprimirFoto(foto)))
        }
    }

    // Agrega los que cumplen las reglas (tipo, peso, cantidad) y explica por qué se dejó fuera el resto
    private fun agregarValidados(nuevos: List<Documento>) {
        val actuales = _uiState.value.documentos
        val errores = mutableListOf<String>()
        val aceptados = mutableListOf<Documento>()
        nuevos.filter { nuevo -> actuales.none { it.uri == nuevo.uri } }.forEach { documento ->
            val error = ValidadorArchivos.validar(documento.nombre, documento.mimeType, documento.tamanoBytes)
                ?: ValidadorArchivos.validarCantidad(actuales.size + aceptados.size, 1)
            if (error == null) aceptados += documento else if (error !in errores) errores += error
        }

        _uiState.value = _uiState.value.copy(
            documentos = actuales + aceptados,
            documentosError = errores.joinToString("\n").ifEmpty { null }
        )
    }

    fun onDocumentoQuitado(documento: Documento) {
        _uiState.value = _uiState.value.copy(documentos = _uiState.value.documentos - documento)
    }

    fun onIniciarClick() {
        val esEmpresa = _uiState.value.tipoPersona == TipoPersona.EMPRESA

        val estadoConDocumentos = _uiState.value.copy(
            documentosError = Validators.validarDocumentos(_uiState.value.documentos.size)
        )

        val newState = if (esEmpresa) {
            estadoConDocumentos.copy(
                rutError = Validators.validarRut(_uiState.value.rut),
                razonSocialError = Validators.validarRazonSocial(_uiState.value.razonSocial),
                direccionError = Validators.validarDireccion(_uiState.value.direccion),
                representanteError = Validators.validarNombre(_uiState.value.representante)
            )
        } else {
            estadoConDocumentos.copy(
                rutError = Validators.validarRut(_uiState.value.rut),
                nombreError = Validators.validarNombre(_uiState.value.nombre),
                apellidoError = Validators.validarNombre(_uiState.value.apellido)
            )
        }

        val hasError = listOf(
            newState.rutError,
            newState.nombreError,
            newState.apellidoError,
            newState.razonSocialError,
            newState.direccionError,
            newState.representanteError,
            newState.documentosError
        ).any { it != null }

        if (hasError) {
            _uiState.value = newState
            return
        }

        _uiState.value = newState
        _eventos.trySend(NuevoTramiteEvento.IrAFirmar(newState.tipoFirma))
    }

    fun onFirmaCompletada(mecanismoFirma: String) {
        val esEmpresa = _uiState.value.tipoPersona == TipoPersona.EMPRESA

        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

        viewModelScope.launch {
            val nombreCompleto = if (esEmpresa) {
                _uiState.value.razonSocial
            } else {
                "${_uiState.value.nombre} ${_uiState.value.apellido}"
            }

            val result = repository.createProcedure(
                rut = _uiState.value.rut,
                nombreCompleto = nombreCompleto,
                tipoPersona = _uiState.value.tipoPersona,
                tipoFirma = _uiState.value.tipoFirma,
                direccion = _uiState.value.direccion,
                representante = _uiState.value.representante,
                documentos = _uiState.value.documentos,
                mecanismoFirma = mecanismoFirma
            )

            if (result.isSuccess) {
                _uiState.value = _uiState.value.copy(isLoading = false, isSuccess = true)
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = result.exceptionOrNull()?.message ?: "Error al crear el trámite"
                )
            }
        }
    }

    fun onTramiteConfirmado() {
        _uiState.value = ProcedureUiState()
    }
}