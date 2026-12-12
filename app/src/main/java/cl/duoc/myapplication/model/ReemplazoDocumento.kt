package cl.duoc.myapplication.model

/**
 * Documento que el cliente cambia por otro al corregir un trámite observado (F3-T6).
 * El nuevo entra con la versión siguiente del que reemplaza, para que el notario vea qué cambió.
 */
data class ReemplazoDocumento(val anterior: Documento, val nuevo: Documento) {
    val version: Int get() = anterior.version + 1
}
