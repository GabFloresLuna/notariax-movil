package cl.duoc.myapplication.demo

import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.Firmante
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma

/**
 * Datos 100 % ficticios de la versión demo: nombres inventados, correos @notariax.test
 * y RUT con dígito verificador válido pero que no pertenecen a nadie.
 */
internal object DemoData {

    const val PASSWORD_DEMO = "demo1234"

    val correosDemo = listOf(
        CORREO_CLIENTE,
        CORREO_EMPRESA,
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

    private const val DIA_MS = 24L * 60 * 60 * 1000

    /** Momento de hace [dias] días (en milisegundos), para que la demo siempre se vea reciente. */
    fun haceDias(dias: Long, ahora: Long = System.currentTimeMillis()): Long = ahora - dias * DIA_MS

    private fun documentos(vararg nombres: String) =
        nombres.map { Documento(uri = "demo://documento/$it", nombre = it) }

    /** 15 trámites repartidos en los 9 estados del ciclo de vida. */
    fun tramitesIniciales(ahora: Long = System.currentTimeMillis()): List<Procedure> {
        fun t(
            id: Int, cuerpoRut: Int, nombre: String, tipoPersona: String, tipoFirma: TipoFirma,
            estado: ProcedureStatus, dias: Long, mecanismo: String, docs: List<Documento>,
            direccion: String = "", representante: String = "", codigo: String? = null,
            firmantes: List<Firmante> = emptyList()
        ) = Procedure(
            id = id.toString(), rut = rut(cuerpoRut), nombreCompleto = nombre, tipoPersona = tipoPersona,
            tipoFirma = tipoFirma, estado = estado, creadoEn = haceDias(dias, ahora),
            direccion = direccion, representante = representante, documentos = docs, mecanismoFirma = mecanismo,
            // El último cambio fue medio día después de crearlo (sin pasar de "ahora")
            actualizadoEn = minOf(haceDias(dias, ahora) + DIA_MS / 2, ahora),
            codigoVerificacion = codigo,
            firmantes = firmantes
        )

        val persona = "Persona natural"
        val empresa = "Empresa"
        val manuscrita = "Firma manuscrita digital"
        val etoken = "E-token (simulado)"
        val certificado = "Certificado digital (simulado)"
        val notariada = "Firma notariada (simulada)"
        val sinFirmar = ""
        val S = TipoFirma.SIMPLE
        val A = TipoFirma.AVANZADA
        val N = TipoFirma.NOTARIADA

        return listOf(
            t(15, 11111111, "Ana Demostración", persona, S, ProcedureStatus.BORRADOR, 0, sinFirmar, documentos("Poder simple demo.pdf")),
            // F6-T4: el representante ya firmó; de los otros dos firmantes falta uno (la socia firmó antes del último cambio)
            t(
                14, 22222222, "Empresa Demo SpA", empresa, A, ProcedureStatus.PENDIENTE_FIRMA, 1, certificado, documentos("Acta de directorio demo.pdf", "Poder especial demo.pdf"), "Calle Ficticia 123, Ciudad Demo", "Rep. Legal Demo",
                firmantes = listOf(
                    Firmante("Socia Demo Uno", "socia.uno@notariax.test", firmadoEn = haceDias(1, ahora) + DIA_MS / 4),
                    Firmante("Socio Demo Dos", "socio.dos@notariax.test")
                )
            ),
            t(13, 12345678, "Luis Ficticio", persona, S, ProcedureStatus.ENVIADO, 2, manuscrita, documentos("Declaración jurada demo.pdf")),
            t(12, 13131313, "Marta Simulada", persona, N, ProcedureStatus.ENVIADO, 3, notariada, documentos("Contrato de arriendo demo.pdf")),
            t(11, 14141414, "Comercial Ejemplo Ltda", empresa, A, ProcedureStatus.EN_REVISION, 4, certificado, documentos("Finiquito demo.pdf"), "Avenida Inventada 456, Ciudad Demo", "Gerente Demo"),
            t(10, 15151515, "Pedro Prueba", persona, N, ProcedureStatus.EN_REVISION, 5, notariada, documentos("Autorización de viaje demo.pdf")),
            t(9, 16161616, "Camila Sintética", persona, A, ProcedureStatus.OBSERVADO, 6, etoken, documentos("Promesa de compraventa demo.pdf", "Anexo demo.pdf")),
            t(8, 17171717, "Servicios Prueba SpA", empresa, S, ProcedureStatus.OBSERVADO, 7, manuscrita, documentos("Contrato de trabajo demo.pdf"), "Pasaje Imaginario 789, Ciudad Demo", "Apoderado Demo"),
            t(7, 18181818, "Jorge Inventado", persona, S, ProcedureStatus.APROBADO, 9, manuscrita, documentos("Declaración de residencia demo.pdf")),
            t(6, 19191919, "Elena Ejemplar", persona, A, ProcedureStatus.FINALIZADO, 12, certificado, documentos("Término de arriendo demo.pdf"), codigo = "NX-4K7Q2M"),
            t(5, 20202020, "Inversiones Demo SpA", empresa, N, ProcedureStatus.FINALIZADO, 15, notariada, documentos("Acta de sesión demo.pdf"), "Camino Falso 321, Ciudad Demo", "Presidente Demo", codigo = "NX-8H3T6W"),
            t(4, 21212121, "Rosa Ficticia", persona, S, ProcedureStatus.FINALIZADO, 20, manuscrita, documentos("Poder simple demo 2.pdf"), codigo = "NX-2P9V5C"),
            t(3, 23232323, "Tomás Supuesto", persona, S, ProcedureStatus.RECHAZADO, 22, manuscrita, documentos("Documento ilegible demo.jpg")),
            t(2, 24242424, "Constructora Muestra Ltda", empresa, A, ProcedureStatus.RECHAZADO, 25, etoken, documentos("Poder especial demo 2.pdf"), "Ruta Irreal 654, Ciudad Demo", "Rep. Demo Dos"),
            t(1, 25252525, "Vera Aparente", persona, A, ProcedureStatus.CANCELADO, 30, sinFirmar, documentos("Anexo de contrato demo.pdf"))
        )
    }

    // Dueños de los trámites de ejemplo (ver DemoProcedureRepository)
    const val CORREO_CLIENTE = "cliente.demo@notariax.test"
    const val CORREO_EMPRESA = "empresa.demo@notariax.test"
}
