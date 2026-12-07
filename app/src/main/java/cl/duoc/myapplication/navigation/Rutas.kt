package cl.duoc.myapplication.navigation

import kotlinx.serialization.Serializable

// Rutas tipadas de la app: cada pantalla y cada grafo es una clase u objeto @Serializable.
// Si una ruta necesita datos (ej: el id de un trámite), se agregan como propiedades de la clase.

// --- Sueltas ---
@Serializable data object Onboarding

@Serializable data object MainMenu

// --- Autenticación ---
@Serializable data object AuthGraph

@Serializable data object Login

@Serializable data object Register

@Serializable data object ForgotPassword

// --- Cliente ---
@Serializable data object ClienteGraph

// grupo: nombre de un GrupoTramites para abrir esa pestaña (null = En curso)
@Serializable data class MisTramites(val grupo: String? = null)

@Serializable data class DetalleTramite(val id: String)

// F5-T3: revisión del notario (se abre desde la bandeja)
@Serializable data class RevisarTramite(val id: String)

// F3-T6: corregir un trámite OBSERVADO y reenviarlo
@Serializable data class CorregirTramite(val id: String)

// --- Pestañas aún en construcción (F6-T1 verificar, F3-T7 perfil) ---
@Serializable data object Verificar

// F6-T1: verificador sin sesión (desde el login), sin barra de pestañas
@Serializable data object VerificarPublico

@Serializable data object Perfil

// F9-T1: firma guardada en el perfil; despuesDelRegistro muestra "Listo" para seguir al inicio
@Serializable data class MiFirma(val despuesDelRegistro: Boolean = false)

// --- Nuevo trámite (sub-grafo del cliente) ---
// idBorrador: continuar un borrador del servidor (F3-T5); null = asistente nuevo o el que quedó en el teléfono
@Serializable data class NuevoTramiteGraph(val idBorrador: String? = null)

@Serializable data object NuevoTramite

@Serializable data object FirmaSimple

@Serializable data object FirmaAvanzada

// F4-T3: validación de identidad simulada antes de la firma notariada
@Serializable data object VerificarIdentidad

// F4-T4: comprobante de firma con código NX y QR
@Serializable data object ComprobanteFirma

// --- Documentos ---
@Serializable data class VisorDocumento(val uri: String, val nombre: String, val mimeType: String? = null)
