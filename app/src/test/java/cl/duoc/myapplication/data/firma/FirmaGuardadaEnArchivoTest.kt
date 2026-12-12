package cl.duoc.myapplication.data.firma

import cl.duoc.myapplication.domain.ColorTinta
import cl.duoc.myapplication.domain.FirmaDibujada
import cl.duoc.myapplication.domain.GrosorTrazo
import cl.duoc.myapplication.domain.PuntoFirma
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** F9-T1: firma guardada en el perfil, un archivo por cuenta dentro de la app. */
class FirmaGuardadaEnArchivoTest {

    @get:Rule val carpeta = TemporaryFolder()

    private var correo: String? = "cliente.demo@notariax.test"
    private val almacen by lazy { FirmaGuardadaEnArchivo(carpeta.root, { correo }) }

    private val firma = FirmaDibujada(
        trazos = listOf(listOf(PuntoFirma(0.1f, 0.7f), PuntoFirma(0.3f, 0.2f), PuntoFirma(0.6f, 0.8f), PuntoFirma(0.9f, 0.3f))),
        proporcion = 2.5f,
        grosor = GrosorTrazo.GRUESO,
        tinta = ColorTinta.AZUL
    )

    @Test
    fun guardaYLeeLaFirmaDeLaCuenta() = runBlocking {
        assertTrue(almacen.guardar(firma).isSuccess)

        assertEquals(firma, almacen.obtener())
    }

    @Test
    fun cadaCuentaTieneSuPropiaFirma() = runBlocking {
        almacen.guardar(firma)

        correo = "empresa.demo@notariax.test"
        assertNull(almacen.obtener())
    }

    @Test
    fun elNombreDelArchivoNoLlevaElCorreo() = runBlocking {
        almacen.guardar(firma)

        val archivos = File(carpeta.root, FirmaGuardadaEnArchivo.CARPETA).list()!!.toList()
        assertEquals(listOf(FirmaGuardadaEnArchivo.nombreArchivo("cliente.demo@notariax.test")), archivos)
        assertFalse(archivos.single().contains("notariax"))
        // Mayúsculas y espacios no cambian la cuenta
        assertEquals(archivos.single(), FirmaGuardadaEnArchivo.nombreArchivo("  Cliente.Demo@NotariaX.test "))
    }

    @Test
    fun sinSesion_noLeeNiGuarda() = runBlocking {
        correo = null

        assertNull(almacen.obtener())
        assertEquals("Inicia sesión para guardar tu firma", almacen.guardar(firma).exceptionOrNull()?.message)
    }

    @Test
    fun unaFirmaMuyCorta_noSeGuarda() = runBlocking {
        val raya = firma.copy(trazos = listOf(listOf(PuntoFirma(0.5f, 0.5f), PuntoFirma(0.52f, 0.5f))))

        assertTrue(almacen.guardar(raya).isFailure)
        assertNull(almacen.obtener())
    }

    @Test
    fun borrar_quitaLaFirma() = runBlocking {
        almacen.guardar(firma)

        assertTrue(almacen.borrar().isSuccess)
        assertNull(almacen.obtener())
    }

    @Test
    fun unArchivoDanado_seIgnora() = runBlocking {
        val archivo =
            File(File(carpeta.root, FirmaGuardadaEnArchivo.CARPETA).apply { mkdirs() }, FirmaGuardadaEnArchivo.nombreArchivo(correo!!))
        archivo.writeText("{\"proporcion\": 2.0}")

        assertNull(almacen.obtener())
    }
}
