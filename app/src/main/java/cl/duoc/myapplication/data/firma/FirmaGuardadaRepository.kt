package cl.duoc.myapplication.data.firma

import cl.duoc.myapplication.domain.FirmaDibujada

/**
 * F9-T1: la firma que el usuario deja guardada en su perfil para usarla en trámites futuros.
 * Se guarda solo en este teléfono y por cuenta: otra persona que inicie sesión aquí no la ve.
 */
interface FirmaGuardadaRepository {

    /** La firma guardada de la cuenta con sesión abierta, o null si no hay sesión o no guardó ninguna. */
    suspend fun obtener(): FirmaDibujada?

    /** Guarda (o reemplaza) la firma de la cuenta con sesión abierta. */
    suspend fun guardar(firma: FirmaDibujada): Result<Unit>

    /** Borra la firma guardada de la cuenta con sesión abierta. */
    suspend fun borrar(): Result<Unit>
}
