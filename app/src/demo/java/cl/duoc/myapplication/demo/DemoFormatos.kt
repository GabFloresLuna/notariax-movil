package cl.duoc.myapplication.demo

import cl.duoc.myapplication.domain.CampoFormato
import cl.duoc.myapplication.domain.Formato
import cl.duoc.myapplication.domain.TipoCampo
import cl.duoc.myapplication.model.TipoFirma

/**
 * Catálogo ficticio de formatos (plan, sección 4.3). Es el mismo que se carga en Xano
 * (docs/prompt-xano-agent.md, parte 4): 12 formatos en 4 categorías, con 3 a 6 campos cada uno.
 */
internal object DemoFormatos {

    private val S = TipoFirma.SIMPLE
    private val A = TipoFirma.AVANZADA
    private val N = TipoFirma.NOTARIADA

    private fun texto(clave: String, etiqueta: String, obligatorio: Boolean = true) =
        CampoFormato(clave, etiqueta, TipoCampo.TEXTO, obligatorio)
    private fun rut(clave: String, etiqueta: String) = CampoFormato(clave, etiqueta, TipoCampo.RUT)
    private fun fecha(clave: String, etiqueta: String) = CampoFormato(clave, etiqueta, TipoCampo.FECHA)
    private fun monto(clave: String, etiqueta: String) = CampoFormato(clave, etiqueta, TipoCampo.MONTO)
    private fun seleccion(clave: String, etiqueta: String, vararg opciones: String) =
        CampoFormato(clave, etiqueta, TipoCampo.SELECCION, opciones = opciones.toList())

    val catalogo: List<Formato> = listOf(
        Formato(
            "1", "DJ-SIMPLE", "Declaración jurada simple", "Personal",
            "Declara bajo juramento un hecho personal ante notario.",
            listOf(
                texto("declarante", "Nombre del declarante"), rut("rut_declarante", "RUT del declarante"),
                texto("hecho_declarado", "Hecho que declara"), fecha("fecha_declaracion", "Fecha de la declaración")
            ),
            setOf(S, A, N), 2_990
        ),
        Formato(
            "2", "PODER-SIMPLE", "Poder simple", "Personal",
            "Autoriza a otra persona a realizar un trámite en tu nombre.",
            listOf(
                rut("rut_mandante", "RUT de quien otorga el poder"), texto("mandatario", "Nombre del mandatario"),
                rut("rut_mandatario", "RUT del mandatario"), texto("tramite_autorizado", "Trámite que autoriza"),
                fecha("vigencia_hasta", "Vigente hasta")
            ),
            setOf(S, A, N), 2_990
        ),
        Formato(
            "3", "AUT-VIAJE", "Autorización de viaje de menor", "Personal",
            "Permiso de un padre o madre para que un menor viaje (datos ficticios).",
            listOf(
                texto("nombre_menor", "Nombre del menor"), rut("rut_menor", "RUT del menor"),
                texto("acompanante", "Acompañante"), texto("destino", "País de destino"),
                fecha("fecha_salida", "Fecha de salida"), fecha("fecha_regreso", "Fecha de regreso")
            ),
            setOf(N), 6_990
        ),
        Formato(
            "4", "DECL-RESIDENCIA", "Declaración de residencia", "Personal",
            "Acredita el domicilio en que vives.",
            listOf(
                rut("rut_declarante", "RUT del declarante"), texto("direccion", "Dirección declarada"),
                texto("comuna", "Comuna"), fecha("residencia_desde", "Vive ahí desde")
            ),
            setOf(S, A), 2_990
        ),
        Formato(
            "5", "ARRIENDO", "Contrato de arriendo", "Arriendo",
            "Contrato entre arrendador y arrendatario de una propiedad.",
            listOf(
                rut("rut_arrendador", "RUT del arrendador"), rut("rut_arrendatario", "RUT del arrendatario"),
                texto("direccion_propiedad", "Dirección de la propiedad"), monto("renta_mensual", "Renta mensual ($)"),
                fecha("fecha_inicio", "Fecha de inicio"), seleccion("duracion", "Duración", "6 meses", "1 año", "2 años")
            ),
            setOf(A, N), 3_990
        ),
        Formato(
            "6", "TERMINO-ARRIENDO", "Término de contrato de arriendo", "Arriendo",
            "Pone fin de común acuerdo a un contrato de arriendo vigente.",
            listOf(
                rut("rut_arrendador", "RUT del arrendador"), rut("rut_arrendatario", "RUT del arrendatario"),
                texto("direccion_propiedad", "Dirección de la propiedad"), fecha("fecha_termino", "Fecha de término")
            ),
            setOf(A, N), 3_990
        ),
        Formato(
            "7", "PROMESA-CV", "Promesa de compraventa", "Arriendo",
            "Compromiso de comprar y vender una propiedad en una fecha futura.",
            listOf(
                rut("rut_promitente_vendedor", "RUT del promitente vendedor"),
                rut("rut_promitente_comprador", "RUT del promitente comprador"),
                texto("direccion_propiedad", "Dirección de la propiedad"), monto("precio", "Precio ($)"),
                fecha("fecha_escritura", "Fecha de la escritura")
            ),
            setOf(N), 6_990
        ),
        Formato(
            "8", "CONTRATO-TRABAJO", "Contrato de trabajo", "Laboral",
            "Contrato entre un empleador y un trabajador.",
            listOf(
                rut("rut_empleador", "RUT del empleador"), rut("rut_trabajador", "RUT del trabajador"),
                texto("cargo", "Cargo"), monto("sueldo", "Sueldo bruto ($)"), fecha("fecha_inicio", "Fecha de inicio"),
                seleccion("jornada", "Jornada", "Completa", "Parcial")
            ),
            setOf(S, A), 2_990
        ),
        Formato(
            "9", "ANEXO-CONTRATO", "Anexo de contrato", "Laboral",
            "Modifica una cláusula de un contrato de trabajo vigente.",
            listOf(
                rut("rut_empleador", "RUT del empleador"), rut("rut_trabajador", "RUT del trabajador"),
                texto("clausula_modificada", "Cláusula que se modifica"), fecha("fecha_vigencia", "Vigente desde")
            ),
            setOf(S, A), 2_990
        ),
        Formato(
            "10", "FINIQUITO", "Finiquito", "Laboral",
            "Término de la relación laboral y pago de lo adeudado.",
            listOf(
                rut("rut_empleador", "RUT del empleador"), rut("rut_trabajador", "RUT del trabajador"),
                fecha("fecha_termino", "Fecha de término"),
                seleccion("causal", "Causal", "Renuncia voluntaria", "Mutuo acuerdo", "Necesidades de la empresa"),
                monto("monto_pago", "Monto a pagar ($)")
            ),
            setOf(A, N), 3_990
        ),
        Formato(
            "11", "ACTA-DIRECTORIO", "Acta de sesión de directorio", "Empresa",
            "Deja constancia de los acuerdos de una sesión de directorio.",
            listOf(
                texto("razon_social", "Razón social"), rut("rut_empresa", "RUT de la empresa"),
                fecha("fecha_sesion", "Fecha de la sesión"), texto("acuerdos", "Acuerdos tomados")
            ),
            setOf(A, N), 3_990
        ),
        Formato(
            "12", "PODER-EMPRESA", "Poder especial empresa", "Empresa",
            "La empresa autoriza a un apoderado para actuar en su nombre.",
            listOf(
                texto("razon_social", "Razón social"), rut("rut_empresa", "RUT de la empresa"),
                texto("apoderado", "Nombre del apoderado"), rut("rut_apoderado", "RUT del apoderado"),
                texto("facultades", "Facultades que se otorgan")
            ),
            setOf(N), 6_990
        )
    )
}
