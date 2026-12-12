package cl.duoc.myapplication.data.repository

import cl.duoc.myapplication.data.archivos.FakeArchivos
import cl.duoc.myapplication.data.local.FakeProcedureDao
import cl.duoc.myapplication.data.local.FakeUsuarioDao
import cl.duoc.myapplication.data.remote.ApiClient
import cl.duoc.myapplication.data.remote.ApiService
import cl.duoc.myapplication.data.session.FakeSessionManager
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.Rol
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * F8-T1: repositorios con Retrofit, Gson y los interceptores reales contra un servidor HTTP falso
 * (MockWebServer). Comprueba rutas, JSON de Xano y la conversión de errores a mensajes en español.
 */
class RepositoriosConServidorTest {

    private val servidor = MockWebServer()
    private lateinit var sesion: FakeSessionManager
    private lateinit var api: ApiService

    @Before
    fun iniciarServidor() {
        servidor.start()
        sesion = FakeSessionManager()
        api = ApiClient.crear(sesion, esDebug = false, baseUrl = servidor.url("/").toString())
    }

    @After
    fun detenerServidor() {
        servidor.shutdown()
    }

    private fun json(cuerpo: String, codigo: Int = 200) = MockResponse().setResponseCode(codigo).setBody(cuerpo)

    @Test
    fun login_guardaTokenYRolLeyendoElJsonDeXano() = runBlocking {
        servidor.enqueue(json("""{"authToken":"tok-demo"}"""))
        servidor.enqueue(
            json(
                """{"email":"notario.demo@notariax.test","id":3,"name":"Notario","apellidos":"Demo",
                   "rut":"22.222.222-2","role":"NOTARIO","tipo":"PERSONA"}"""
            )
        )
        val repositorio = AuthRepositoryImpl(api, FakeUsuarioDao(), sesion)

        val resultado = repositorio.login("notario.demo@notariax.test", "demo1234")

        assertTrue(resultado.isSuccess)
        assertEquals("tok-demo", sesion.token)
        assertEquals(Rol.NOTARIO, sesion.rol)
        val login = servidor.takeRequest()
        assertEquals("/auth/login", login.path)
        assertTrue(login.body.readUtf8().contains("\"email\":\"notario.demo@notariax.test\""))
        val me = servidor.takeRequest()
        assertEquals("/auth/me", me.path)
        assertEquals("Bearer tok-demo", me.getHeader("Authorization"))
    }

    @Test
    fun login_rechazado_noAbreSesion() = runBlocking {
        servidor.enqueue(json("""{"message":"Invalid Credentials."}""", 403))
        val repositorio = AuthRepositoryImpl(api, FakeUsuarioDao(), sesion)

        val resultado = repositorio.login("cliente.demo@notariax.test", "mala")

        assertEquals("Correo o contraseña incorrectos", resultado.exceptionOrNull()?.message)
        assertNull(sesion.token)
    }

    @Test
    fun getProcedures_convierteLaListaYLaGuardaParaVerSinInternet() = runBlocking {
        sesion.token = "tok-demo"
        servidor.enqueue(
            json(
                """[
                  {"id":7,"created_at":1764806400000,"rut":"11.111.111-1","nombre_completo":"Cliente Demo",
                   "tipo_persona":"Persona natural","tipo_firma":"Firma simple","estado":"EN_REVISION",
                   "direccion":"","representante":"","mecanismo_firma":"","codigo_verificacion":"NX-AB12CD"},
                  {"id":9,"created_at":1764892800000,"rut":"76.543.210-3","nombre_completo":"Empresa Demo SpA",
                   "tipo_persona":"Empresa","tipo_firma":"Firma notariada","estado":"PENDIENTE",
                   "direccion":"Calle Ficticia 123","representante":"Representante Demo","mecanismo_firma":""}
                ]"""
            )
        )
        val dao = FakeProcedureDao()
        val repositorio = ProcedureRepositoryImpl(api, sesion, dao, FakeArchivos())

        val tramites = repositorio.getProcedures().getOrThrow()

        // El más nuevo primero; el estado legado "PENDIENTE" se lee como ENVIADO
        assertEquals(listOf("9", "7"), tramites.map { it.id })
        assertEquals("Empresa Demo SpA", tramites[0].nombreCompleto)
        assertEquals(ProcedureStatus.ENVIADO, tramites[0].estado)
        assertEquals(ProcedureStatus.EN_REVISION, tramites[1].estado)
        assertEquals("NX-AB12CD", tramites[1].codigoVerificacion)
        assertEquals(2, repositorio.getCachedProcedures().size)
        assertEquals("/procedure", servidor.takeRequest().path)
    }

    @Test
    fun tokenVencido_cierraLaSesionYDevuelveSesionExpirada() = runBlocking {
        sesion.token = "tok-vencido"
        servidor.enqueue(json("""{"message":"Unauthorized"}""", 401))
        val repositorio = ProcedureRepositoryImpl(api, sesion, FakeProcedureDao(), FakeArchivos())

        val resultado = repositorio.getProcedures()

        assertTrue(resultado.exceptionOrNull() is SesionExpiradaException)
        assertEquals(1, sesion.vecesExpirada)
    }

    @Test
    fun sinConexion_devuelveUnMensajeComprensible() = runBlocking {
        sesion.token = "tok-demo"
        servidor.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        val repositorio = ProcedureRepositoryImpl(api, sesion, FakeProcedureDao(), FakeArchivos())

        val resultado = repositorio.getProcedures()

        assertTrue(resultado.exceptionOrNull() is SinConexionException)
        assertEquals("Sin conexión con el servidor", mensajeParaUsuario(resultado.exceptionOrNull()))
    }
}
