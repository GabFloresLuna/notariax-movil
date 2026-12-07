package cl.duoc.myapplication.domain

import cl.duoc.myapplication.model.PerfilUsuario
import cl.duoc.myapplication.model.ProcedureUiState
import cl.duoc.myapplication.model.Rol
import cl.duoc.myapplication.model.TipoCuenta
import cl.duoc.myapplication.model.TipoPersona

/**
 * F9-T3: el solicitante del trámite parte con los datos de la cuenta, para que el paso
 * "Antecedentes" no parezca un segundo registro. Solo se completa lo que está vacío: si el
 * usuario ya escribió algo (o retomó un borrador), no se toca.
 */
object DatosDeLaCuenta {

    /** Tipo de solicitante que corresponde a la cuenta (persona natural o empresa). */
    fun tipoPersona(perfil: PerfilUsuario): String =
        if (perfil.tipo == TipoCuenta.EMPRESA) TipoPersona.EMPRESA else TipoPersona.NATURAL

    /**
     * @param cambiarTipo true al entrar al paso: si la cuenta es de empresa, el solicitante pasa a
     *   empresa. false cuando el usuario eligió el tipo a mano: solo se completa si coincide.
     */
    fun aplicar(estado: ProcedureUiState, perfil: PerfilUsuario?, cambiarTipo: Boolean = true): ProcedureUiState {
        if (perfil == null || perfil.rol != Rol.CLIENTE || perfil.rut.isBlank()) return estado
        val tipo = tipoPersona(perfil)
        if (!cambiarTipo && estado.tipoPersona != tipo) return estado
        val solicitanteVacio = estado.rut.isBlank() && estado.nombre.isBlank() && estado.apellido.isBlank() &&
            estado.razonSocial.isBlank()
        if (!solicitanteVacio) return estado
        val base = estado.copy(tipoPersona = tipo, solicitanteDeLaCuenta = perfil.nombreCompleto.trim())
        return if (tipo == TipoPersona.EMPRESA) {
            base.copy(rut = perfil.rut, razonSocial = perfil.nombreCompleto.trim())
        } else {
            base.copy(rut = perfil.rut, nombre = perfil.nombre.trim(), apellido = perfil.apellidos.trim())
        }
    }
}
