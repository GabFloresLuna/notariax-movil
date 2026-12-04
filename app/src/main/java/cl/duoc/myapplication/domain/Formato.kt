package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.TipoFirma
import cl.duoc.myapplication.validation.Validators
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle

/** Tipo de dato de un campo de formato; decide el teclado y la validación. */
enum class TipoCampo {
    TEXTO,
    RUT,
    FECHA,
    MONTO,
    SELECCION;

    companion object {
        fun desdeTexto(texto: String?): TipoCampo =
            entries.firstOrNull { it.name.equals(texto?.trim(), ignoreCase = true) } ?: TEXTO
    }
}

/** Un campo del formulario dinámico de un formato (ej: "RUT del mandatario"). */
data class CampoFormato(
    val clave: String,
    val etiqueta: String,
    val tipo: TipoCampo,
    val obligatorio: Boolean = true,
    val opciones: List<String> = emptyList()
)

/** Plantilla de documento notarial del catálogo (ej: "Poder simple"). Datos ficticios. */
data class Formato(
    val id: String,
    val codigo: String,
    val nombre: String,
    val categoria: String,
    val descripcion: String,
    val campos: List<CampoFormato>,
    val tiposFirmaPermitidos: Set<TipoFirma>,
    val precioReferencia: Int
) {
    /** true si el texto aparece en el nombre, la descripción o la categoría (sin importar mayúsculas). */
    fun coincide(texto: String): Boolean {
        val buscado = texto.trim()
        return buscado.isEmpty() ||
            nombre.contains(buscado, ignoreCase = true) ||
            descripcion.contains(buscado, ignoreCase = true) ||
            categoria.contains(buscado, ignoreCase = true)
    }
}

/** Valida el valor de un campo según su tipo. Devuelve el mensaje de error o null si está bien. */
object ValidadorCampo {

    private val FORMATO_FECHA = DateTimeFormatter.ofPattern("dd-MM-uuuu").withResolverStyle(ResolverStyle.STRICT)

    fun validar(campo: CampoFormato, valor: String?): String? {
        val texto = valor?.trim().orEmpty()
        if (texto.isEmpty()) return if (campo.obligatorio) "Completa \"${campo.etiqueta}\"" else null

        return when (campo.tipo) {
            TipoCampo.TEXTO -> if (texto.length < 2) "Escribe al menos 2 caracteres" else null
            TipoCampo.RUT -> Validators.validarRut(texto)
            TipoCampo.FECHA -> validarFecha(texto)
            TipoCampo.MONTO -> validarMonto(texto)
            TipoCampo.SELECCION -> if (campo.opciones.isNotEmpty() && texto !in campo.opciones) "Elige una de las opciones" else null
        }
    }

    /** Fecha "dd-mm-aaaa" que exista en el calendario (acepta también "/" como separador). */
    private fun validarFecha(texto: String): String? = try {
        LocalDate.parse(texto.replace('/', '-'), FORMATO_FECHA)
        null
    } catch (e: DateTimeParseException) {
        "Usa el formato dd-mm-aaaa con una fecha que exista"
    }

    /** Monto en pesos: solo números (se aceptan puntos de miles y el signo $), mayor que 0. */
    private fun validarMonto(texto: String): String? {
        val limpio = texto.replace("$", "").replace(".", "").trim()
        if (limpio.isEmpty() || !limpio.all { it.isDigit() }) return "Escribe solo números (ej: 350.000)"
        return if (limpio.trimStart('0').isEmpty()) "El monto debe ser mayor que 0" else null
    }
}

/** Datos comparativos de cada tipo de firma para el asistente. Precios y plazos son referenciales (demo). */
data class InfoFirma(
    val tipo: TipoFirma,
    val resumen: String,
    val incluye: List<String>,
    val precioReferencia: Int,
    val tiempoEstimado: String
)

object CatalogoFirmas {
    val info: Map<TipoFirma, InfoFirma> = listOf(
        InfoFirma(
            TipoFirma.SIMPLE, "Firma manuscrita en la pantalla del teléfono.",
            listOf("Firma dibujada en el teléfono", "Revisión del notario", "Código NX de verificación"),
            precioReferencia = 2_990, tiempoEstimado = "24 horas hábiles"
        ),
        InfoFirma(
            TipoFirma.AVANZADA, "Firma electrónica avanzada (e-token o certificado, simulados).",
            listOf("E-token o certificado digital (simulado)", "Revisión del notario", "Código NX de verificación"),
            precioReferencia = 3_990, tiempoEstimado = "24 horas hábiles"
        ),
        InfoFirma(
            TipoFirma.NOTARIADA, "Firma con validación de identidad y revisión obligatoria del notario.",
            listOf("Validación de identidad (simulada)", "Revisión obligatoria del notario", "Código NX de verificación"),
            precioReferencia = 6_990, tiempoEstimado = "48 horas hábiles"
        )
    ).associateBy { it.tipo }
}

/** "$2.990" con puntos de miles, como se escriben los pesos chilenos. */
fun formatearPesos(monto: Int): String =
    "$" + monto.toString().reversed().chunked(3).joinToString(".").reversed()
