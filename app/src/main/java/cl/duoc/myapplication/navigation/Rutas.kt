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

// --- Pestañas aún en construcción (F6-T1 verificar, F3-T7 perfil, F3-T3 catálogo de formatos) ---
@Serializable data object Verificar
@Serializable data object Perfil
@Serializable data object Formatos

// --- Nuevo trámite (sub-grafo del cliente) ---
@Serializable data object NuevoTramiteGraph
@Serializable data object NuevoTramite
@Serializable data object FirmaSimple
@Serializable data object FirmaAvanzada

// --- Documentos ---
@Serializable data class VisorDocumento(val uri: String, val nombre: String, val mimeType: String? = null)
