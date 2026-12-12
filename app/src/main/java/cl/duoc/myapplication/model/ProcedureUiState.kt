package cl.duoc.myapplication.model

import cl.duoc.myapplication.domain.Formato
import cl.duoc.myapplication.domain.OrigenTramite
import cl.duoc.myapplication.domain.PasoAsistente
import cl.duoc.myapplication.domain.UbicacionFirma

/**
 * Opciones del tipo de persona que ingresa el trámite.
 */
object TipoPersona {
    const val NATURAL = "Persona natural"
    const val EMPRESA = "Empresa"
}

/**
 * Mecanismos de firma. La firma simple es manuscrita digital;
 * los de la firma avanzada se simulan en este MVP.
 */
object MecanismoFirma {
    const val MANUSCRITA = "Firma manuscrita digital"
    const val E_TOKEN = "E-token"
    const val CERTIFICADO = "Certificado digital"
    const val ADQUIRIR = "Adquirir firma electrónica avanzada"

    /** F4-T3: firma notariada = firma manuscrita tras la validación de identidad simulada. */
    const val MANUSCRITA_CON_IDENTIDAD = "Firma manuscrita digital · identidad verificada (simulada)"
}

/**
 * Estado del asistente "Nuevo trámite" (F3-T3): paso actual, origen (formato o documentos
 * propios), datos del solicitante, campos del formato, documentos, tipo de firma y declaración.
 * Vive en el ViewModel del sub-grafo, así volver atrás entre pasos no pierde nada.
 * Los campos cambian según el tipo de persona:
 * - Persona natural: rut, nombre y apellido.
 * - Empresa: rut (de la empresa), razón social, dirección y representante legal.
 *
 * @param tipoPersona Selección actual entre persona natural y empresa.
 * @param rut Texto ingresado en el campo RUT (de la persona o de la empresa).
 * @param nombre Texto ingresado en el campo Nombre (persona natural).
 * @param apellido Texto ingresado en el campo Apellido (persona natural).
 * @param razonSocial Texto ingresado en el campo Razón social (empresa).
 * @param direccion Texto ingresado en el campo Dirección (empresa).
 * @param representante Nombre del representante legal (empresa).
 * @param tipoFirma Selección actual entre firma simple y avanzada.
 * @param documentos Documentos adjuntos al trámite (por ejemplo, la hoja del trámite).
 *
 * @param rutError Mensaje de error si el RUT es inválido (null si es válido).
 * @param nombreError Mensaje de error si el nombre es inválido.
 * @param apellidoError Mensaje de error si el apellido es inválido.
 * @param razonSocialError Mensaje de error si la razón social es inválida.
 * @param direccionError Mensaje de error si la dirección es inválida.
 * @param representanteError Mensaje de error si el representante es inválido.
 * @param documentosError Mensaje de error si no se adjuntó ningún documento.
 * @param errorMessage Mensaje de error general si falla la creación del trámite.
 *
 * @param isLoading Indica si se está procesando el trámite (para mostrar el loader en el botón).
 * @param isSuccess Indica si el trámite se creó correctamente (para mostrar el modal de éxito).
 */
data class ProcedureUiState(
    // --- Asistente por pasos (F3-T3) ---
    val paso: PasoAsistente = PasoAsistente.ORIGEN,
    val origen: OrigenTramite? = null,
    val formatos: List<Formato> = emptyList(), // Catálogo completo
    val cargandoFormatos: Boolean = false,
    val errorFormatos: String? = null,
    val busquedaFormato: String = "",
    val categoriaFormato: String? = null, // null = todas las categorías
    val formato: Formato? = null, // Formato elegido (solo si origen = FORMATO)
    val datosFormato: Map<String, String> = emptyMap(), // clave del campo -> valor escrito
    val erroresFormato: Map<String, String> = emptyMap(), // clave del campo -> error (se muestran al intentar avanzar)
    val declaracionAceptada: Boolean = false,
    val declaracionError: String? = null,
    // Se intentó avanzar con datos faltantes: el botón muestra qué falta y los campos su error
    val intentoAvanzar: Boolean = false,

    // --- Datos del formulario ---
    val tipoPersona: String = TipoPersona.NATURAL, // Valor por defecto
    val rut: String = "",
    val nombre: String = "",
    val apellido: String = "",
    val razonSocial: String = "",
    val direccion: String = "",
    val representante: String = "",
    val tipoFirma: TipoFirma = TipoFirma.SIMPLE, // Valor por defecto
    val documentos: List<Documento> = emptyList(),
    // F6-T4: otros firmantes de la empresa y el que se está escribiendo
    val firmantes: List<Firmante> = emptyList(),
    val nombreFirmante: String = "",
    val correoFirmante: String = "",
    val nombreFirmanteError: String? = null,
    val correoFirmanteError: String? = null,

    // --- Manejo de errores (Validaciones) ---
    val rutError: String? = null,
    val nombreError: String? = null,
    val apellidoError: String? = null,
    val razonSocialError: String? = null,
    val direccionError: String? = null,
    val representanteError: String? = null,
    val documentosError: String? = null,
    val errorMessage: String? = null,

    // --- Estado de la UI ---
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    // F4-T1: vista previa de la firma sobre la última página (null = cerrada)
    val vistaPreviaFirma: VistaPreviaFirma? = null,
    // F9-T2: dónde dejó el usuario la firma sobre la última página (null = aún no la ubica)
    val ubicacionFirma: UbicacionFirma? = null,
    // F9-T3: nombre de la cuenta cuyos datos se usaron como solicitante (null = los escribió el usuario)
    val solicitanteDeLaCuenta: String? = null,
    // F4-T3: la firma notariada exige pasar antes por la validación de identidad (simulada)
    val identidadVerificada: Boolean = false,
    // F4-T4: el trámite tal como quedó en el servidor al enviarlo (para el comprobante)
    val tramiteEnviado: Procedure? = null,

    // --- Borrador (F3-T5) ---
    val idBorrador: String? = null, // id del trámite en BORRADOR en el servidor (null = aún no se crea)
    val guardado: EstadoGuardado = EstadoGuardado.SIN_GUARDAR,
    val borradorRecuperado: Boolean = false, // se retomó un trámite sin terminar (muestra el aviso)
    val cargandoBorrador: Boolean = false,
    val errorBorrador: String? = null
)

/** Dónde quedó guardado el avance del asistente (se muestra bajo los pasos). */
enum class EstadoGuardado(val texto: String?) {
    SIN_GUARDAR(null),
    EN_TELEFONO("Borrador guardado en este teléfono"),
    GUARDANDO("Guardando borrador…"),
    EN_SERVIDOR("Borrador guardado: puedes seguir desde otro dispositivo")
}

/** Categorías del catálogo, en el orden en que aparecen. */
val ProcedureUiState.categoriasFormato: List<String>
    get() = formatos.map { it.categoria }.distinct()

/** Formatos que coinciden con la búsqueda y la categoría elegida. */
val ProcedureUiState.formatosVisibles: List<Formato>
    get() = formatos.filter { (categoriaFormato == null || it.categoria == categoriaFormato) && it.coincide(busquedaFormato) }

/**
 * Vista previa de la firma simple (F4-T1). F9-T2: la firma se dibuja encima de la página y el
 * usuario la mueve y le cambia el tamaño; la ubicación queda en [ProcedureUiState.ubicacionFirma].
 * @param imagenPagina PNG de la última página del PDF (null = no hay PDF: se muestra una hoja en blanco).
 * @param proporcionPagina ancho / alto de esa página.
 * @param sugerida ubicación inicial (sobre la línea de firma o abajo a la derecha), para "Restablecer".
 */
data class VistaPreviaFirma(
    val cargando: Boolean = true,
    val imagenPagina: String? = null,
    val nombreDocumento: String? = null,
    val proporcionPagina: Float = 1f,
    val proporcionFirma: Float = 1f,
    val sugerida: UbicacionFirma? = null
)

/** F9-T2: imagen de la última página de un PDF, lista para ubicar la firma encima. */
data class PaginaParaFirmar(val imagen: String, val proporcion: Float, val sugerida: UbicacionFirma)
