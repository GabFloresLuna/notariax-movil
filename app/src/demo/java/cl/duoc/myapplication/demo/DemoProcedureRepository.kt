package cl.duoc.myapplication.demo

import cl.duoc.myapplication.data.archivos.ArchivosRepository
import cl.duoc.myapplication.data.repository.NoEncontradoException
import cl.duoc.myapplication.data.repository.ProcedureRepository
import cl.duoc.myapplication.data.repository.SinPermisoException
import cl.duoc.myapplication.data.repository.SinSesionException
import cl.duoc.myapplication.domain.CodigoVerificacion
import cl.duoc.myapplication.domain.Formato
import cl.duoc.myapplication.domain.MultiFirma
import cl.duoc.myapplication.domain.ProcedureStateMachine
import cl.duoc.myapplication.domain.TransicionInvalidaException
import cl.duoc.myapplication.domain.ValidadorArchivos
import cl.duoc.myapplication.model.DatosTramite
import cl.duoc.myapplication.model.Documento
import cl.duoc.myapplication.model.EventoTramite
import cl.duoc.myapplication.model.Firmante
import cl.duoc.myapplication.model.NuevaObservacion
import cl.duoc.myapplication.model.Observacion
import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.ProcedureStatus
import cl.duoc.myapplication.model.ReemplazoDocumento
import cl.duoc.myapplication.model.ResultadoVerificacion
import cl.duoc.myapplication.model.Rol
import cl.duoc.myapplication.model.TipoFirma
import kotlinx.coroutines.delay

/**
 * Trámites de demostración: viven en memoria y parten con datos ficticios en todos los estados.
 * Hace de "servidor": valida cada cambio con [ProcedureStateMachine] según el rol de la sesión
 * y registra un evento de historial por cada uno, igual que lo debe hacer Xano.
 */
class DemoProcedureRepository(
    private val sesion: DemoSessionManager,
    private val ahora: () -> Long = System::currentTimeMillis,
    private val esperaMs: Long = SIMULACION_MS,
    // null en las pruebas: los documentos se guardan tal cual
    private val archivos: ArchivosRepository? = null
) : ProcedureRepository {

    private val candado = Any()
    private val tramites = DemoData.tramitesIniciales().toMutableList()
    private val eventos = DemoHistorial.historialInicial(tramites).toMutableList()
    private val observaciones = DemoHistorial.observacionesIniciales(tramites).toMutableList()
    private var siguienteId = tramites.maxOf { it.id.toInt() } + 1
    private var siguienteEvento = eventos.size + 1
    private var siguienteObservacion = observaciones.size + 1

    // Dueño (correo) de cada trámite: cada cliente ve solo los suyos, como en Xano. Los de ejemplo
    // son de las cuentas demo; los que crea una cuenta nueva, solo de esa cuenta.
    private val duenos: MutableMap<String, String> = tramites.associate { tramite ->
        tramite.id to if (tramite.tipoPersona == "Empresa") DemoData.CORREO_EMPRESA else DemoData.CORREO_CLIENTE
    }.toMutableMap()

    /** Quién consulta: el notario y el admin ven todos; el cliente, los suyos y los que debe firmar. */
    private class Lector(val correo: String?, val rol: Rol)

    private suspend fun lector() = Lector(sesion.correoActual(), sesion.rolActual())

    // Llamar solo dentro de synchronized(candado)
    private fun Lector.ve(tramite: Procedure): Boolean =
        rol != Rol.CLIENTE || duenos[tramite.id] == correo || tramite.firmantes.any { it.correo == correo }

    // Llamar solo dentro de synchronized(candado)
    private fun buscarPara(lector: Lector, id: String): Procedure? =
        tramites.firstOrNull { it.id == id && lector.ve(it) }

    override suspend fun createProcedure(
        rut: String,
        nombreCompleto: String,
        tipoPersona: String,
        tipoFirma: TipoFirma,
        direccion: String,
        representante: String,
        documentos: List<Documento>,
        mecanismoFirma: String,
        formatoId: String?,
        datosFormato: Map<String, String>,
        firmantes: List<Firmante>
    ): Result<Procedure> {
        if (!sesion.haySesion()) return Result.failure(SinSesionException())
        ValidadorArchivos.validarCantidad(
            0,
            ValidadorArchivos.cuentanParaElMaximo(
                documentos.map {
                    it.nombre
                }
            )
        )?.let { return Result.failure(IllegalArgumentException(it)) }
        delay(esperaMs)
        val guardados = documentos.map { archivos?.guardarCopiaLocal(it) ?: it }

        val momento = ahora()
        val nombre = sesion.nombreActual()
        val dueno = sesion.correoActual().orEmpty()
        return synchronized(candado) {
            // Se crea ya firmado: queda enviado al notario, salvo que falten otros firmantes (F6-T4)
            val estado = MultiFirma.estadoTrasFirmaDelRepresentante(firmantes)
            val nuevo = Procedure(
                id = (siguienteId++).toString(),
                rut = rut,
                nombreCompleto = nombreCompleto,
                tipoPersona = tipoPersona,
                tipoFirma = tipoFirma,
                estado = estado,
                creadoEn = momento,
                direccion = direccion,
                representante = representante,
                documentos = guardados,
                mecanismoFirma = mecanismoFirma,
                actualizadoEn = momento,
                formatoId = formatoId,
                datosFormato = if (formatoId != null) datosFormato else emptyMap(),
                // F4-T4: el código nace al firmar (va en el comprobante) y se conserva al finalizar
                codigoVerificacion = CodigoVerificacion.generar(),
                firmantes = firmantes
            )
            tramites.add(0, nuevo)
            duenos[nuevo.id] = dueno
            registrar(nuevo.id, Rol.CLIENTE, nombre, null, ProcedureStatus.BORRADOR, "Trámite creado", momento)
            registrarFirmaDelRepresentante(nuevo.id, nombre, ProcedureStatus.BORRADOR, mecanismoFirma, firmantes, momento)
            Result.success(nuevo)
        }
    }

    // --- Borradores (F3-T5): mismas reglas que en Xano ---

    override suspend fun guardarBorrador(id: String?, datos: DatosTramite): Result<Procedure> {
        if (!sesion.haySesion()) return Result.failure(SinSesionException())
        delay(esperaMs)
        val momento = ahora()
        val nombre = sesion.nombreActual()
        val lector = lector()
        return synchronized(candado) {
            if (id == null) {
                val nuevo = Procedure(
                    id = (siguienteId++).toString(), rut = "", nombreCompleto = "", tipoPersona = "",
                    tipoFirma = datos.tipoFirma, estado = ProcedureStatus.BORRADOR, creadoEn = momento
                ).conDatos(datos, momento)
                tramites.add(0, nuevo)
                duenos[nuevo.id] = lector.correo.orEmpty()
                registrar(nuevo.id, Rol.CLIENTE, nombre, null, ProcedureStatus.BORRADOR, "Borrador creado", momento)
                Result.success(nuevo)
            } else {
                val tramite = buscarPara(lector, id) ?: return@synchronized Result.failure(NoEncontradoException())
                if (tramite.estado !in EDITABLES) return@synchronized Result.failure(Exception(NO_EDITABLE))
                val actualizado = tramite.conDatos(datos, momento)
                reemplazar(actualizado)
                Result.success(actualizado)
            }
        }
    }

    override suspend fun enviarBorrador(
        id: String,
        datos: DatosTramite,
        documentos: List<Documento>,
        mecanismoFirma: String
    ): Result<Procedure> {
        if (!sesion.haySesion()) return Result.failure(SinSesionException())
        ValidadorArchivos.validarCantidad(
            0,
            ValidadorArchivos.cuentanParaElMaximo(
                documentos.map {
                    it.nombre
                }
            )
        )?.let { return Result.failure(IllegalArgumentException(it)) }
        delay(esperaMs)
        val guardados = documentos.map { archivos?.guardarCopiaLocal(it) ?: it }
        val momento = ahora()
        val nombre = sesion.nombreActual()
        val lector = lector()
        return synchronized(candado) {
            val tramite = buscarPara(lector, id) ?: return@synchronized Result.failure(NoEncontradoException())
            if (tramite.estado != ProcedureStatus.BORRADOR && tramite.estado != ProcedureStatus.PENDIENTE_FIRMA) {
                return@synchronized Result.failure(Exception(NO_EDITABLE))
            }
            // Un intento anterior pudo dejar firmas registradas: se conservan
            val firmantes = datos.firmantes.map { nuevo -> tramite.firmantes.firstOrNull { it.correo == nuevo.correo } ?: nuevo }
            registrarFirmaDelRepresentante(id, nombre, tramite.estado, mecanismoFirma, firmantes, momento)
            val enviado = tramite.conDatos(datos, momento).copy(
                estado = MultiFirma.estadoTrasFirmaDelRepresentante(firmantes), firmantes = firmantes,
                documentos = guardados, mecanismoFirma = mecanismoFirma,
                codigoVerificacion = tramite.codigoVerificacion ?: CodigoVerificacion.generar()
            )
            reemplazar(enviado)
            Result.success(enviado)
        }
    }

    // Llamar solo dentro de synchronized(candado). Sin otros firmantes pendientes llega a ENVIADO.
    private fun registrarFirmaDelRepresentante(
        id: String, nombre: String, desde: ProcedureStatus, mecanismoFirma: String, firmantes: List<Firmante>, momento: Long
    ) {
        val pendientes = MultiFirma.pendientes(firmantes).size
        if (desde == ProcedureStatus.BORRADOR) {
            val comentario = if (pendientes == 0) "Datos y documentos completos"
            else "Firmó el representante ($mecanismoFirma); faltan $pendientes firmante(s)"
            registrar(id, Rol.CLIENTE, nombre, ProcedureStatus.BORRADOR, ProcedureStatus.PENDIENTE_FIRMA, comentario, momento)
        }
        if (pendientes == 0) {
            registrar(
                id, Rol.CLIENTE, nombre, ProcedureStatus.PENDIENTE_FIRMA, ProcedureStatus.ENVIADO, "Firmado: $mecanismoFirma", momento
            )
        }
    }

    // F6-T4: la firma de cada invitado se simula; con la del último, el trámite llega al notario
    override suspend fun firmarComoFirmante(id: String, correo: String): Result<Procedure> {
        if (!sesion.haySesion()) return Result.failure(SinSesionException())
        val rol = sesion.rolActual()
        if (rol != Rol.CLIENTE) return Result.failure(SinPermisoException())
        val nombre = sesion.nombreActual()
        val lector = lector()
        delay(esperaMs)
        return synchronized(candado) {
            val tramite = buscarPara(lector, id) ?: return@synchronized Result.failure(NoEncontradoException())
            if (tramite.estado != ProcedureStatus.PENDIENTE_FIRMA) {
                return@synchronized Result.failure(Exception("El trámite ya no espera firmas"))
            }
            val momento = ahora()
            MultiFirma.firmar(tramite.firmantes, correo, momento).mapCatching { firmantes ->
                val todos = MultiFirma.todosFirmaron(firmantes)
                val estado = if (todos) {
                    ProcedureStateMachine.transicionar(tramite.estado, ProcedureStatus.ENVIADO, rol).getOrThrow()
                } else {
                    tramite.estado
                }
                val actualizado = tramite.copy(firmantes = firmantes, estado = estado, actualizadoEn = momento)
                reemplazar(actualizado)
                if (todos) registrar(id, rol, nombre, tramite.estado, estado, MultiFirma.comentarioEnvio(firmantes), momento)
                actualizado
            }
        }
    }

    override suspend fun eliminarBorrador(id: String): Result<Unit> {
        if (!sesion.haySesion()) return Result.failure(SinSesionException())
        val lector = lector()
        return synchronized(candado) {
            val tramite = buscarPara(lector, id) ?: return@synchronized Result.failure(NoEncontradoException())
            if (tramite.estado != ProcedureStatus.BORRADOR) {
                return@synchronized Result.failure(Exception("Solo se pueden eliminar borradores; usa cancelar"))
            }
            tramites.remove(tramite)
            duenos.remove(id)
            eventos.removeAll { it.procedureId == id }
            Result.success(Unit)
        }
    }

    private fun Procedure.conDatos(datos: DatosTramite, momento: Long) = copy(
        rut = datos.rut, nombreCompleto = datos.nombreCompleto, tipoPersona = datos.tipoPersona,
        tipoFirma = datos.tipoFirma, direccion = datos.direccion, representante = datos.representante,
        formatoId = datos.formatoId, datosFormato = if (datos.formatoId != null) datos.datosFormato else emptyMap(),
        firmantes = datos.firmantes, actualizadoEn = momento
    )

    override suspend fun getFormatos(): Result<List<Formato>> {
        if (!sesion.haySesion()) return Result.failure(SinSesionException())
        delay(esperaMs)
        return Result.success(DemoFormatos.catalogo)
    }

    override suspend fun getProcedures(): Result<List<Procedure>> {
        if (!sesion.haySesion()) return Result.failure(SinSesionException())
        delay(esperaMs)
        return Result.success(visiblesPara(lector()))
    }

    override suspend fun getCachedProcedures(): List<Procedure> =
        if (sesion.haySesion()) visiblesPara(lector()) else emptyList()

    override suspend fun getProcedure(id: String): Result<Procedure> {
        if (!sesion.haySesion()) return Result.failure(SinSesionException())
        return buscar(lector(), id)?.let { Result.success(it) } ?: Result.failure(NoEncontradoException())
    }

    override suspend fun getEventos(id: String): Result<List<EventoTramite>> {
        if (!sesion.haySesion()) return Result.failure(SinSesionException())
        if (buscar(lector(), id) == null) return Result.failure(NoEncontradoException())
        return Result.success(synchronized(candado) { eventos.filter { it.procedureId == id }.sortedBy { it.creadoEn } })
    }

    override suspend fun getObservaciones(id: String): Result<List<Observacion>> {
        if (!sesion.haySesion()) return Result.failure(SinSesionException())
        if (buscar(lector(), id) == null) return Result.failure(NoEncontradoException())
        return Result.success(synchronized(candado) { observaciones.filter { it.procedureId == id } })
    }

    override suspend fun cancelar(id: String, motivo: String?): Result<Procedure> =
        cambiarEstado(id, ProcedureStatus.CANCELADO, motivo?.takeIf { it.isNotBlank() } ?: "Cancelado por el cliente")

    override suspend fun reenviar(id: String, comentario: String?): Result<Procedure> =
        cambiarEstado(id, ProcedureStatus.ENVIADO, comentario?.takeIf { it.isNotBlank() } ?: "Corregido y reenviado") {
            // Al reenviar, las observaciones quedan atendidas
            observaciones.replaceAll { if (it.procedureId == id) it.copy(resuelta = true) else it }
        }

    override suspend fun reenviarCorregido(
        id: String,
        datos: DatosTramite?,
        reemplazos: List<ReemplazoDocumento>,
        resumen: String
    ): Result<Procedure> {
        if (!sesion.haySesion()) return Result.failure(SinSesionException())
        if (sesion.rolActual() != Rol.CLIENTE) return Result.failure(SinPermisoException())
        val lector = lector()
        val copias = reemplazos.map { it to (archivos?.guardarCopiaLocal(it.nuevo) ?: it.nuevo) }
        val error: Exception? = synchronized(candado) {
            val tramite = buscarPara(lector, id) ?: return@synchronized NoEncontradoException()
            if (tramite.estado != ProcedureStatus.OBSERVADO) return@synchronized Exception(NO_EDITABLE)
            val documentos = tramite.documentos.map { documento ->
                copias.firstOrNull { it.first.anterior == documento }
                    ?.let { (reemplazo, copia) -> copia.copy(version = reemplazo.version) }
                    ?: documento
            }
            val corregido = datos?.let { tramite.conDatos(it, ahora()) } ?: tramite
            reemplazar(corregido.copy(documentos = documentos))
            null
        }
        if (error != null) return Result.failure(error)
        return reenviar(id, resumen)
    }

    override suspend fun getBandejaNotario(): Result<List<Procedure>> {
        if (!sesion.haySesion()) return Result.failure(SinSesionException())
        if (sesion.rolActual() != Rol.NOTARIO) return Result.failure(SinPermisoException())
        delay(esperaMs)
        val enBandeja = setOf(ProcedureStatus.ENVIADO, ProcedureStatus.EN_REVISION, ProcedureStatus.OBSERVADO)
        return Result.success(copiaDeLaLista().filter { it.estado in enBandeja }.sortedBy { it.creadoEn })
    }

    override suspend fun tomar(id: String): Result<Procedure> =
        cambiarEstado(id, ProcedureStatus.EN_REVISION, "El notario tomó el trámite")

    override suspend fun aprobar(id: String, comentario: String?): Result<Procedure> {
        val aprobado = cambiarEstado(id, ProcedureStatus.APROBADO, comentario?.takeIf { it.isNotBlank() } ?: "Documentos y firma conformes")
        if (aprobado.isFailure) return aprobado

        // El sistema finaliza enseguida; el código público es el mismo del comprobante de firma
        return synchronized(candado) {
            val tramite = tramites.first { it.id == id }
            val codigo = tramite.codigoVerificacion ?: CodigoVerificacion.generar()
            ProcedureStateMachine.transicionar(tramite.estado, ProcedureStatus.FINALIZADO, Rol.SISTEMA).map { nuevo ->
                val momento = ahora()
                val finalizado = tramite.copy(estado = nuevo, actualizadoEn = momento, codigoVerificacion = codigo)
                reemplazar(finalizado)
                registrar(id, Rol.SISTEMA, DemoHistorial.NOMBRE_SISTEMA, tramite.estado, nuevo, "Código de verificación $codigo", momento)
                finalizado
            }
        }
    }

    override suspend fun observar(id: String, observaciones: List<String>): Result<Procedure> =
        devolver(id, observaciones.map { NuevaObservacion(it) })

    // F5-T3: cada observación puede quedar asociada a un documento
    override suspend fun devolver(id: String, observaciones: List<NuevaObservacion>): Result<Procedure> {
        val validas = observaciones.map { it.copy(texto = it.texto.trim()) }.filter { it.texto.isNotEmpty() }
        if (validas.isEmpty()) return Result.failure(IllegalArgumentException("Agrega al menos una observación"))
        val resumen = if (validas.size == 1) "1 observación" else "${validas.size} observaciones"
        return cambiarEstado(id, ProcedureStatus.OBSERVADO, "Devuelto con $resumen") {
            val momento = ahora()
            validas.forEach { nueva ->
                this.observaciones.add(
                    Observacion(
                        id = (siguienteObservacion++).toString(), procedureId = id, texto = nueva.texto,
                        documentoNombre = nueva.documentoNombre, creadoEn = momento
                    )
                )
            }
        }
    }

    override suspend fun rechazar(id: String, motivo: String): Result<Procedure> {
        if (motivo.isBlank()) return Result.failure(IllegalArgumentException("El motivo del rechazo es obligatorio"))
        return cambiarEstado(id, ProcedureStatus.RECHAZADO, motivo.trim())
    }

    override suspend fun verificar(codigo: String): Result<ResultadoVerificacion> {
        val normalizado = CodigoVerificacion.normalizar(codigo)
        if (!CodigoVerificacion.esValido(normalizado)) {
            return Result.failure(IllegalArgumentException("El código debe tener la forma NX-XXXXXX"))
        }
        delay(esperaMs)
        val tramite = copiaDeLaLista().firstOrNull { it.codigoVerificacion == normalizado }
            ?: return Result.success(ResultadoVerificacion(codigo = normalizado, valido = false))
        // Solo datos públicos: nada de nombre, RUT ni documentos
        return Result.success(
            ResultadoVerificacion(
                codigo = normalizado,
                valido = tramite.estado == ProcedureStatus.FINALIZADO,
                estado = tramite.estado,
                tipoFirma = tramite.tipoFirma,
                fecha = tramite.actualizadoEn
            )
        )
    }

    /**
     * Valida la transición con la máquina de estados según el rol de la sesión, actualiza el
     * trámite y registra el evento. [ademas] corre dentro del mismo bloqueo (ej: guardar observaciones).
     */
    private suspend fun cambiarEstado(
        id: String,
        hacia: ProcedureStatus,
        comentario: String?,
        ademas: () -> Unit = {}
    ): Result<Procedure> {
        if (!sesion.haySesion()) return Result.failure(SinSesionException())
        val rol = sesion.rolActual()
        val nombre = sesion.nombreActual()
        val lector = lector()
        delay(esperaMs)

        return synchronized(candado) {
            val tramite = buscarPara(lector, id) ?: return@synchronized Result.failure(NoEncontradoException())
            ProcedureStateMachine.transicionar(tramite.estado, hacia, rol)
                .recoverCatching { error ->
                    // Igual que el servidor: sin permiso es un 403
                    throw if (error is TransicionInvalidaException && error.sinPermiso) SinPermisoException() else error
                }
                .map { nuevo ->
                    val momento = ahora()
                    val actualizado = tramite.copy(estado = nuevo, actualizadoEn = momento)
                    reemplazar(actualizado)
                    registrar(id, rol, nombre, tramite.estado, nuevo, comentario, momento)
                    ademas()
                    actualizado
                }
        }
    }

    // Llamar solo dentro de synchronized(candado)
    private fun registrar(
        procedureId: String, rol: Rol, nombre: String,
        desde: ProcedureStatus?, hacia: ProcedureStatus, comentario: String?, momento: Long
    ) {
        eventos.add(
            EventoTramite(
                id = (siguienteEvento++).toString(), procedureId = procedureId, actorRol = rol, actorNombre = nombre,
                estadoAnterior = desde, estadoNuevo = hacia, comentario = comentario, creadoEn = momento
            )
        )
    }

    private fun reemplazar(tramite: Procedure) {
        val indice = tramites.indexOfFirst { it.id == tramite.id }
        tramites[indice] = tramite
    }

    private fun buscar(lector: Lector, id: String): Procedure? = synchronized(candado) { buscarPara(lector, id) }

    private fun visiblesPara(lector: Lector): List<Procedure> = synchronized(candado) { tramites.filter { lector.ve(it) } }

    private fun copiaDeLaLista(): List<Procedure> = synchronized(candado) { tramites.toList() }

    private companion object {
        const val SIMULACION_MS = 400L
        const val NO_EDITABLE = "El trámite ya no permite este cambio en su estado actual"
        val EDITABLES = setOf(ProcedureStatus.BORRADOR, ProcedureStatus.PENDIENTE_FIRMA, ProcedureStatus.OBSERVADO)
    }
}
