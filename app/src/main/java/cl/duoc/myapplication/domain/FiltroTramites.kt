package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.Procedure
import cl.duoc.myapplication.model.TipoFirma

/** Orden de la lista de "Mis trámites" según la fecha del último movimiento. */
enum class OrdenFecha(val etiqueta: String) {
    RECIENTES("Más recientes"),
    ANTIGUOS("Más antiguos")
}

/** Filtro por tipo de cliente. El valor coincide con [Procedure.tipoPersona]. */
enum class TipoCliente(val etiqueta: String, val valor: String) {
    PERSONA("Persona", "Persona natural"),
    EMPRESA("Empresa", "Empresa")
}

/**
 * Filtros combinables de "Mis trámites" (F3-T2): pestaña (grupo de estados), búsqueda por
 * texto, tipos de firma, tipo de cliente y orden. Un conjunto vacío significa "todos".
 * (El filtro por categoría de formato se agrega cuando existan los formatos, F3-T3.)
 */
data class FiltroTramites(
    val grupo: GrupoTramites = GrupoTramites.EN_CURSO,
    val texto: String = "",
    val tiposFirma: Set<TipoFirma> = emptySet(),
    val tiposCliente: Set<TipoCliente> = emptySet(),
    val orden: OrdenFecha = OrdenFecha.RECIENTES
) {
    /** true si hay algo más que la pestaña y el orden (sirve para mostrar "Limpiar filtros"). */
    val hayFiltrosActivos: Boolean
        get() = texto.isNotBlank() || tiposFirma.isNotEmpty() || tiposCliente.isNotEmpty()

    /** Trámites de la pestaña actual que cumplen todos los filtros, ya ordenados. */
    fun aplicar(tramites: List<Procedure>): List<Procedure> {
        val filtrados = tramites.filter { GrupoTramites.de(it.estado) == grupo && cumpleFiltros(it) }
        val fecha: (Procedure) -> Long = { it.actualizadoEn ?: it.creadoEn ?: Long.MIN_VALUE }
        return when (orden) {
            OrdenFecha.RECIENTES -> filtrados.sortedByDescending(fecha)
            OrdenFecha.ANTIGUOS -> filtrados.sortedBy(fecha)
        }
    }

    /** Cuántos trámites quedarían en cada pestaña con los filtros actuales. */
    fun contarPorGrupo(tramites: List<Procedure>): Map<GrupoTramites, Int> {
        val conteo = tramites.filter(::cumpleFiltros).groupingBy { GrupoTramites.de(it.estado) }.eachCount()
        return GrupoTramites.entries.associateWith { conteo[it] ?: 0 }
    }

    private fun cumpleFiltros(tramite: Procedure): Boolean =
        coincideTexto(tramite) &&
            (tiposFirma.isEmpty() || tramite.tipoFirma in tiposFirma) &&
            (tiposCliente.isEmpty() || tiposCliente.any { it.valor.equals(tramite.tipoPersona, ignoreCase = true) })

    // Busca en el código NX, el número del trámite, el nombre y el RUT (sin puntos ni guion)
    private fun coincideTexto(tramite: Procedure): Boolean {
        val buscado = texto.trim()
        if (buscado.isEmpty()) return true
        val rutBuscado = soloRut(buscado)
        return tramite.nombreCompleto.contains(buscado, ignoreCase = true) ||
            tramite.codigoVerificacion?.contains(buscado, ignoreCase = true) == true ||
            tramite.id.equals(buscado.removePrefix("#"), ignoreCase = true) ||
            (rutBuscado.length >= 3 && soloRut(tramite.rut).contains(rutBuscado))
    }

    private fun soloRut(texto: String) = texto.filter { it.isDigit() || it == 'k' || it == 'K' }.uppercase()
}
