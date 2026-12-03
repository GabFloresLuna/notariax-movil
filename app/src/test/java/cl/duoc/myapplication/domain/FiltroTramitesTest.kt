package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.TipoFirma
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FiltroTramitesTest {

    private fun tramite(
        id: String,
        estado: ProcedureStatus = ProcedureStatus.ENVIADO,
        nombre: String = "Demo Prueba",
        rut: String = "11.111.111-1",
        firma: TipoFirma = TipoFirma.SIMPLE,
        persona: String = "Persona natural",
        creado: Long = id.toLong(),
        codigo: String? = null
    ) = Procedure(
        id = id, rut = rut, nombreCompleto = nombre, tipoPersona = persona, tipoFirma = firma,
        estado = estado, creadoEn = creado, codigoVerificacion = codigo
    )

    private val lista = listOf(
        tramite("1", nombre = "Poder simple Demo", firma = TipoFirma.SIMPLE),
        tramite("2", nombre = "Empresa Demo SpA", persona = "Empresa", firma = TipoFirma.AVANZADA, rut = "76.543.210-3"),
        tramite("3", estado = ProcedureStatus.OBSERVADO, firma = TipoFirma.NOTARIADA),
        tramite("4", estado = ProcedureStatus.FINALIZADO, codigo = "NX-AB12CD"),
        tramite("5", estado = ProcedureStatus.BORRADOR),
        tramite("6", estado = ProcedureStatus.EN_REVISION, firma = TipoFirma.NOTARIADA, persona = "Empresa")
    )

    @Test
    fun porDefecto_muestraLaPestanaEnCursoDeLaMasRecienteALaMasAntigua() {
        assertEquals(listOf("6", "2", "1"), FiltroTramites().aplicar(lista).map { it.id })
    }

    @Test
    fun ordenAntiguos_invierteElOrden() {
        val filtro = FiltroTramites(orden = OrdenFecha.ANTIGUOS)
        assertEquals(listOf("1", "2", "6"), filtro.aplicar(lista).map { it.id })
    }

    @Test
    fun cadaPestanaMuestraSuGrupo() {
        assertEquals(listOf("3"), FiltroTramites(grupo = GrupoTramites.REQUIEREN_ACCION).aplicar(lista).map { it.id })
        assertEquals(listOf("4"), FiltroTramites(grupo = GrupoTramites.FINALIZADOS).aplicar(lista).map { it.id })
        assertEquals(listOf("5"), FiltroTramites(grupo = GrupoTramites.BORRADORES).aplicar(lista).map { it.id })
    }

    @Test
    fun buscaPorNombreSinImportarMayusculas() {
        assertEquals(listOf("1"), FiltroTramites(texto = "poder").aplicar(lista).map { it.id })
    }

    @Test
    fun buscaPorCodigoNx() {
        val filtro = FiltroTramites(grupo = GrupoTramites.FINALIZADOS, texto = "nx-ab12")
        assertEquals(listOf("4"), filtro.aplicar(lista).map { it.id })
    }

    @Test
    fun buscaPorRutConOSinPuntos() {
        assertEquals(listOf("2"), FiltroTramites(texto = "76543210").aplicar(lista).map { it.id })
        assertEquals(listOf("2"), FiltroTramites(texto = "76.543").aplicar(lista).map { it.id })
    }

    @Test
    fun buscaPorNumeroDeTramite() {
        assertEquals(listOf("6"), FiltroTramites(texto = "#6").aplicar(lista).map { it.id })
    }

    @Test
    fun filtrosSeCombinan() {
        val filtro = FiltroTramites(
            tiposFirma = setOf(TipoFirma.AVANZADA, TipoFirma.NOTARIADA),
            tiposCliente = setOf(TipoCliente.EMPRESA)
        )
        assertEquals(listOf("6", "2"), filtro.aplicar(lista).map { it.id })

        val conTexto = filtro.copy(texto = "SpA")
        assertEquals(listOf("2"), conTexto.aplicar(lista).map { it.id })
    }

    @Test
    fun contarPorGrupo_respetaLosFiltrosPeroNoLaPestana() {
        val conteo = FiltroTramites(tiposFirma = setOf(TipoFirma.NOTARIADA)).contarPorGrupo(lista)

        assertEquals(1, conteo[GrupoTramites.EN_CURSO])
        assertEquals(1, conteo[GrupoTramites.REQUIEREN_ACCION])
        assertEquals(0, conteo[GrupoTramites.FINALIZADOS])
        assertEquals(0, conteo[GrupoTramites.BORRADORES])
    }

    @Test
    fun hayFiltrosActivos_ignoraPestanaYOrden() {
        assertFalse(FiltroTramites(grupo = GrupoTramites.FINALIZADOS, orden = OrdenFecha.ANTIGUOS).hayFiltrosActivos)
        assertTrue(FiltroTramites(texto = "x").hayFiltrosActivos)
        assertTrue(FiltroTramites(tiposCliente = setOf(TipoCliente.PERSONA)).hayFiltrosActivos)
    }
}
