package cl.duoc.myapplication.viewmodel

import cl.duoc.myapplication.data.repository.mensajeParaUsuario
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.myapplication.data.archivos.ArchivosRepository
import cl.duoc.myapplication.model.Documento
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

enum class TipoVisor { PDF, IMAGEN, NO_SOPORTADO }

sealed interface VisorUiState {
    data object Cargando : VisorUiState
    data class Listo(val archivo: File, val tipo: TipoVisor) : VisorUiState
    data class Error(val mensaje: String) : VisorUiState
}

/** Texto de la marca de agua que se dibuja sobre todo documento en el visor. */
const val MARCA_DE_AGUA = "DOCUMENTO FICTICIO — DEMO"

/**
 * Qué visor usar: manda la extensión del archivo local (la demo entrega PDF aunque el nombre
 * diga .jpg); si no la tiene, el tipo informado.
 */
fun tipoDeVisor(archivo: File, mimeType: String?): TipoVisor =
    when (archivo.extension.lowercase()) {
        "pdf" -> TipoVisor.PDF
        "jpg", "jpeg", "png" -> TipoVisor.IMAGEN
        else -> when {
            mimeType == "application/pdf" -> TipoVisor.PDF
            mimeType?.startsWith("image/") == true -> TipoVisor.IMAGEN
            else -> TipoVisor.NO_SOPORTADO
        }
    }

class VisorDocumentoViewModel(
    private val archivos: ArchivosRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<VisorUiState>(VisorUiState.Cargando)
    val uiState: StateFlow<VisorUiState> = _uiState.asStateFlow()

    private var documentoActual: Documento? = null

    /** Prepara el documento (copia, descarga o genera el archivo local). Solo la primera vez. */
    fun abrir(documento: Documento) {
        if (documento == documentoActual && _uiState.value is VisorUiState.Listo) return
        documentoActual = documento
        _uiState.value = VisorUiState.Cargando
        viewModelScope.launch {
            _uiState.value = try {
                val archivo = archivos.abrirLocal(documento)
                when (val tipo = tipoDeVisor(archivo, documento.mimeType)) {
                    TipoVisor.NO_SOPORTADO -> VisorUiState.Error("Este tipo de archivo no se puede mostrar. Solo PDF, JPG y PNG.")
                    else -> VisorUiState.Listo(archivo, tipo)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                VisorUiState.Error(mensajeParaUsuario(e, "No se pudo abrir el documento"))
            }
        }
    }

    fun reintentar() {
        documentoActual?.let { documentoActual = null; abrir(it) }
    }
}
