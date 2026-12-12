package cl.duoc.myapplication.data.borrador

import cl.duoc.myapplication.domain.BorradorAsistente
import cl.duoc.myapplication.model.ProcedureUiState
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Borrador del asistente guardado en un archivo (F3-T5); incluye la corrección del cierre por guardados simultáneos. */
class BorradorEnArchivoTest {

    @get:Rule val carpeta = TemporaryFolder()

    private val almacen by lazy { BorradorEnArchivo(carpeta.root) }

    private fun borrador(nombre: String) =
        BorradorAsistente.desde(ProcedureUiState(nombre = nombre, rut = "11111111-1"), ahora = 1_000L)

    @Test
    fun guardaYLeeElBorrador() = runBlocking {
        almacen.guardar(borrador("Ana"))

        assertEquals("Ana", almacen.leer()?.nombre)
    }

    @Test
    fun muchosGuardadosSimultaneosNoFallanYQuedaUnoValido() = runBlocking {
        (1..200).map { i -> async(kotlinx.coroutines.Dispatchers.IO) { almacen.guardar(borrador("Nombre $i")) } }.awaitAll()

        val leido = almacen.leer()
        assertEquals(true, leido?.nombre?.startsWith("Nombre "))
        assertFalse(java.io.File(carpeta.root, "borrador_asistente.json.tmp").exists())
    }

    @Test
    fun borrarDejaSinBorrador() = runBlocking {
        almacen.guardar(borrador("Ana"))
        almacen.borrar()

        assertNull(almacen.leer())
    }
}
