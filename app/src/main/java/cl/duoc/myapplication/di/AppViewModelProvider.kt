package cl.duoc.myapplication.di

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.myapplication.NotariaXApp
import cl.duoc.myapplication.viewmodel.AdvancedSignatureViewModel
import cl.duoc.myapplication.viewmodel.BandejaNotarioViewModel
import cl.duoc.myapplication.viewmodel.CandadoAppViewModel
import cl.duoc.myapplication.viewmodel.CorreccionTramiteViewModel
import cl.duoc.myapplication.viewmodel.DetalleTramiteViewModel
import cl.duoc.myapplication.viewmodel.ForgotPasswordViewModel
import cl.duoc.myapplication.viewmodel.InicioViewModel
import cl.duoc.myapplication.viewmodel.LoginViewModel
import cl.duoc.myapplication.viewmodel.MainViewModel
import cl.duoc.myapplication.viewmodel.MiFirmaViewModel
import cl.duoc.myapplication.viewmodel.MisTramitesViewModel
import cl.duoc.myapplication.viewmodel.NewProcedureViewModel
import cl.duoc.myapplication.viewmodel.OnboardingViewModel
import cl.duoc.myapplication.viewmodel.PanelAdminViewModel
import cl.duoc.myapplication.viewmodel.PerfilViewModel
import cl.duoc.myapplication.viewmodel.RegisterViewModel
import cl.duoc.myapplication.viewmodel.RevisionTramiteViewModel
import cl.duoc.myapplication.viewmodel.VerificadorViewModel
import cl.duoc.myapplication.viewmodel.VisorDocumentoViewModel

/**
 * Fábrica de ViewModels: les entrega los repositorios del AppContainer por constructor.
 * Uso en una pantalla: `viewModel(factory = AppViewModelProvider.Factory)`.
 * SimpleSignatureViewModel no tiene dependencias y usa `viewModel()`.
 */
object AppViewModelProvider {

    val Factory = viewModelFactory {
        initializer { InicioViewModel(contenedor().preferenciasApp, contenedor().sessionManager) }
        initializer { OnboardingViewModel(contenedor().preferenciasApp) }
        initializer { LoginViewModel(contenedor().authRepository) }
        initializer { RegisterViewModel(contenedor().authRepository) }
        initializer { ForgotPasswordViewModel(contenedor().authRepository) }
        initializer {
            MainViewModel(
                contenedor().authRepository, contenedor().procedureRepository, contenedor().sessionManager,
                contenedor().borradorLocal
            )
        }
        initializer { MisTramitesViewModel(contenedor().procedureRepository) }
        initializer {
            val contenedor = contenedor()
            NewProcedureViewModel(
                contenedor.procedureRepository, contenedor.archivos, contenedor.borradorLocal,
                perfilCuenta = { contenedor.authRepository.getPerfil().getOrNull() }
            )
        }
        initializer { VisorDocumentoViewModel(contenedor().archivos) }
        initializer { DetalleTramiteViewModel(contenedor().procedureRepository, contenedor().sessionManager, contenedor().archivos) }
        initializer { PerfilViewModel(contenedor().authRepository, contenedor().preferenciasApp, contenedor().revisorDeTramites) }
        initializer { BandejaNotarioViewModel(contenedor().procedureRepository) }
        initializer { RevisionTramiteViewModel(contenedor().procedureRepository) }
        initializer { CorreccionTramiteViewModel(contenedor().procedureRepository, contenedor().archivos) }
        initializer { AdvancedSignatureViewModel(contenedor().proveedorFirma) }
        initializer { PanelAdminViewModel(contenedor().adminRepository, contenedor().procedureRepository) }
        initializer { VerificadorViewModel(contenedor().procedureRepository) }
        initializer { CandadoAppViewModel(contenedor().preferenciasApp, contenedor().sessionManager) }
        initializer { MiFirmaViewModel(contenedor().firmaGuardada) }
    }
}

// Saca el contenedor de la clase Application que Android entrega al crear el ViewModel
private fun CreationExtras.contenedor(): AppContainer =
    (this[APPLICATION_KEY] as NotariaXApp).container
