package cl.duoc.myapplication.demo

import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Datos 100 % ficticios de la versión demo: nombres inventados, correos @notariax.test
 * y RUT con dígito verificador válido pero que no pertenecen a nadie.
 */
internal object DemoData {

    const val PASSWORD_DEMO = "demo1234"

    val correosDemo = listOf(
        "cliente.demo@notariax.test",
        "empresa.demo@notariax.test",
        "notario.demo@notariax.test",
        "admin.demo@notariax.test"
    )

    /** Arma un RUT con su dígito verificador (módulo 11), p. ej. 11111111 -> "11111111-1". */
    fun rut(cuerpo: Int): String {
        var suma = 0
        var factor = 2
        for (digito in cuerpo.toString().reversed()) {
            suma += (digito - '0') * factor
            factor = if (factor == 7) 2 else factor + 1
        }
        val resto = 11 - suma % 11
        val dv = when (resto) {
            11 -> "0"
            10 -> "K"
            else -> resto.toString()
        }
        return "$cuerpo-$dv"
    }

    fun fechaHaceDias(dias: Long): String =
        LocalDate.now().minusDays(dias).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))

    private fun documentos(vararg nombres: String) =
        nombres.map { Documento(uri = "demo://documento/$it", nombre = it) }

    /** 15 trámites repartidos en todos los estados que existen hoy. */
    fun tramitesIniciales(): List<Procedure> {
        fun t(
            id: Int, cuerpoRut: Int, nombre: String, tipoPersona: String, tipoFirma: String,
            estado: ProcedureStatus, dias: Long, mecanismo: String, docs: List<Documento>,
            direccion: String = "", representante: String = ""
        ) = Procedure(
            id = id.toString(), rut = rut(cuerpoRut), nombreCompleto = nombre, tipoPersona = tipoPersona,
            tipoFirma = tipoFirma, estado = estado, fechaCreacion = fechaHaceDias(dias),
            direccion = direccion, representante = representante, documentos = docs, mecanismoFirma = mecanismo
        )

        val persona = "Persona natural"
        val empresa = "Empresa"
        val manuscrita = "Firma manuscrita digital"
        val etoken = "E-token (simulado)"
        val certificado = "Certificado digital (simulado)"

        return listOf(
            t(15, 11111111, "Ana Demostración", persona, "Simple", ProcedureStatus.PENDIENTE, 0, manuscrita, documentos("Poder simple demo.pdf")),
            t(14, 22222222, "Empresa Demo SpA", empresa, "Avanzada", ProcedureStatus.PENDIENTE, 1, etoken, documentos("Acta de directorio demo.pdf", "Poder especial demo.pdf"), "Calle Ficticia 123, Ciudad Demo", "Rep. Legal Demo"),
            t(13, 12345678, "Luis Ficticio", persona, "Simple", ProcedureStatus.PENDIENTE, 2, manuscrita, documentos("Declaración jurada demo.pdf")),
            t(12, 13131313, "Marta Simulada", persona, "Avanzada", ProcedureStatus.PENDIENTE, 3, certificado, documentos("Contrato de arriendo demo.pdf")),
            t(11, 14141414, "Comercial Ejemplo Ltda", empresa, "Avanzada", ProcedureStatus.EN_REVISION, 4, certificado, documentos("Finiquito demo.pdf"), "Avenida Inventada 456, Ciudad Demo", "Gerente Demo"),
            t(10, 15151515, "Pedro Prueba", persona, "Simple", ProcedureStatus.EN_REVISION, 5, manuscrita, documentos("Autorización de viaje demo.pdf")),
            t(9, 16161616, "Camila Sintética", persona, "Avanzada", ProcedureStatus.EN_REVISION, 6, etoken, documentos("Promesa de compraventa demo.pdf", "Anexo demo.pdf")),
            t(8, 17171717, "Servicios Prueba SpA", empresa, "Simple", ProcedureStatus.EN_REVISION, 7, manuscrita, documentos("Contrato de trabajo demo.pdf"), "Pasaje Imaginario 789, Ciudad Demo", "Apoderado Demo"),
            t(7, 18181818, "Jorge Inventado", persona, "Simple", ProcedureStatus.APROBADO, 9, manuscrita, documentos("Declaración de residencia demo.pdf")),
            t(6, 19191919, "Elena Ejemplar", persona, "Avanzada", ProcedureStatus.APROBADO, 12, certificado, documentos("Término de arriendo demo.pdf")),
            t(5, 20202020, "Inversiones Demo SpA", empresa, "Avanzada", ProcedureStatus.APROBADO, 15, etoken, documentos("Acta de sesión demo.pdf"), "Camino Falso 321, Ciudad Demo", "Presidente Demo"),
            t(4, 21212121, "Rosa Ficticia", persona, "Simple", ProcedureStatus.APROBADO, 20, manuscrita, documentos("Poder simple demo 2.pdf")),
            t(3, 23232323, "Tomás Supuesto", persona, "Simple", ProcedureStatus.RECHAZADO, 22, manuscrita, documentos("Documento ilegible demo.jpg")),
            t(2, 24242424, "Constructora Muestra Ltda", empresa, "Avanzada", ProcedureStatus.RECHAZADO, 25, etoken, documentos("Poder especial demo 2.pdf"), "Ruta Irreal 654, Ciudad Demo", "Rep. Demo Dos"),
            t(1, 25252525, "Vera Aparente", persona, "Avanzada", ProcedureStatus.RECHAZADO, 30, certificado, documentos("Anexo de contrato demo.pdf"))
        )
    }
}
