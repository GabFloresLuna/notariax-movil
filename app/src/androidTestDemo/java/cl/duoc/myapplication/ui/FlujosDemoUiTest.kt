package cl.duoc.myapplication.ui

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Before
import org.junit.FixMethodOrder
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters

/**
 * Pruebas de UI de la app completa con la versión demo (F8-T1). Todo es ficticio y en memoria.
 * Requieren un teléfono, tablet o emulador conectado:
 *   ./gradlew connectedDemoDebugAndroidTest
 *
 * Los datos de la demo viven mientras dure el proceso, por eso los flujos que dependen uno de otro
 * (el notario observa → el cliente corrige) van en orden dentro de una misma prueba.
 */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class FlujosDemoUiTest {

    @get:Rule
    val regla = createEmptyComposeRule()

    private val app = AppDemoRobot(regla)

    @Before
    fun abrirApp() {
        app.abrirSinSesion()
    }

    @After
    fun cerrarApp() {
        app.cerrar()
    }

    @Test
    fun a_loginConClaveIncorrecta_muestraElError() {
        // La app parte en el login y deja claro que es la versión demo
        app.esperarTexto("VERSIÓN DEMO")
        app.escribir("Ingrese su correo", "cliente.demo@notariax.test")
        app.escribir("Ingrese su contraseña", "otra-clave")
        app.tocarBotonIngresar()

        app.esperarTexto("incorrect", parcial = true)
    }

    @Test
    fun b_cliente_iniciaSesionYVeSusTramites() {
        app.iniciarSesion("cliente.demo@notariax.test")

        app.esperarTexto("Hola", parcial = true)
        app.tocar("Mis trámites")
        // La lista abre en "En curso"; Elena tiene un trámite finalizado
        app.tocar("Finalizados", parcial = true)
        app.escribir("Buscar por código NX, nombre o RUT", "Elena Ejemplar")
        app.tocar("Elena Ejemplar")
        app.esperarTexto("Documento finalizado")
    }

    @Test
    fun c_verificador_codigoValidoYCodigoInexistente() {
        app.tocar("Verificar un documento")

        app.escribir("Código de verificación", "NX-4K7Q2M")
        app.tocar("Verificar")
        app.esperarTexto("Documento válido")

        app.escribir("Código de verificación", "NX-ZZZZZZ")
        app.tocar("Verificar")
        app.esperarTexto("Código no encontrado")
    }

    @Test
    fun d_notarioObserva_yElClienteCorrigeYReenvia() {
        // 1. El notario devuelve un trámite en revisión con una observación
        app.iniciarSesion("notario.demo@notariax.test")
        app.esperarTexto("Bandeja de revisión")
        app.bajarHasta("Pedro Prueba")
        app.tocar("Pedro Prueba")
        app.tocar("Devolver con observaciones")
        app.escribir("Qué debe corregir", "Falta la firma del apoderado en la página 2 (prueba)")
        app.tocar("Enviar observaciones al cliente")
        app.esperarTexto("Devuelto al cliente", parcial = true)

        // 2. El cliente ve la observación, la marca como atendida y reenvía
        app.abrirSinSesion()
        app.iniciarSesion("cliente.demo@notariax.test")
        app.tocar("Mis trámites")
        // Un trámite observado queda en "Requieren acción"
        app.tocar("Requieren acción", parcial = true)
        app.escribir("Buscar por código NX, nombre o RUT", "Pedro Prueba")
        app.tocar("Pedro Prueba")
        app.tocar("Corregir y reenviar")
        app.esperarTexto("Falta la firma del apoderado en la página 2 (prueba)")
        app.tocar("Marcar como atendida")
        app.tocar("Reenviar al notario")

        // Vuelve al detalle: ya no hay nada que corregir
        app.esperarTexto("Enviado")
    }

    @Test
    fun e_cliente_creaDesdeUnFormatoFirmaYVeElEstado() {
        app.iniciarSesion("cliente.demo@notariax.test")
        app.esperarTexto("Hola", parcial = true)

        // 1. Origen: un formato del catálogo
        app.tocar("Nuevo trámite")
        app.tocar("Usar un formato")
        app.tocar("Declaración jurada simple")
        app.tocar("Continuar")

        // 2. Antecedentes (datos ficticios; RUT con dígito verificador válido)
        app.escribir("RUT", "12345678-5")
        app.escribir("Nombre", "Cliente")
        app.escribir("Apellido", "Demo")
        app.escribir("Nombre del declarante", "Cliente Demo")
        app.escribir("RUT del declarante", "12345678-5")
        app.escribir("Hecho que declara", "Vivo en Calle Ficticia 123, Ciudad Demo")
        app.escribir("Fecha de la declaración", "01-12-2026")
        app.tocar("Continuar")

        // 3. Documentos: el formato genera el documento solo
        app.tocar("Continuar")

        // 4. Tipo de firma
        app.tocar("Firma simple", parcial = true)
        app.tocar("Continuar")

        // 5. Resumen y firma dibujada
        app.esperarTexto("Resumen y confirmación")
        app.tocar("Declaro que los datos ingresados son ficticios", parcial = true)
        app.tocar("Ir a firmar")
        app.dibujarFirma()
        app.tocar("Firmar y enviar")

        // Comprobante con código NX y el trámite queda enviado al notario
        app.esperarTexto("Código de verificación")
        app.tocar("Ver trámite")
        app.esperarTexto("Enviado")
    }
}
