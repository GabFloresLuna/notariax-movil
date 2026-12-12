package cl.duoc.myapplication.ui.format

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// Formateo de fechas para la UI: siempre con la hora de Chile continental

val ZONA_CHILE: ZoneId = ZoneId.of("America/Santiago")

private val FORMATO_FECHA_HORA = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")
private val FORMATO_FECHA = DateTimeFormatter.ofPattern("dd-MM-yyyy")

/** "02-12-2026 14:35", o "Sin fecha" si no hay. */
fun formatearFechaHora(millis: Long?, zona: ZoneId = ZONA_CHILE): String =
    millis?.let { FORMATO_FECHA_HORA.format(Instant.ofEpochMilli(it).atZone(zona)) } ?: "Sin fecha"

/** "02-12-2026", o "Sin fecha" si no hay. */
fun formatearFecha(millis: Long?, zona: ZoneId = ZONA_CHILE): String =
    millis?.let { FORMATO_FECHA.format(Instant.ofEpochMilli(it).atZone(zona)) } ?: "Sin fecha"
