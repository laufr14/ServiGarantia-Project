package com.nalix.servigarantia.presentacion.garantias

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.nalix.servigarantia.dominio.casouso.CrearExpedienteCasoUso
import com.nalix.servigarantia.dominio.casouso.RegistrarDiagnosticoYResolucionCasoUso
import com.nalix.servigarantia.dominio.casouso.RegistrarDevolucionYCierreCasoUso
import com.nalix.servigarantia.dominio.casouso.ConsultarHistorialCasoUso
import com.nalix.servigarantia.dominio.casouso.EliminarExpedienteCasoUso
import com.nalix.servigarantia.dominio.repositorio.RepositorioCliente
import com.nalix.servigarantia.dominio.repositorio.RepositorioProducto
import com.nalix.servigarantia.dominio.repositorio.RepositorioUbicacion
import com.nalix.servigarantia.dominio.casouso.GestionarExpedienteCasoUso
import com.nalix.servigarantia.dominio.repositorio.RepositorioGarantia
import com.nalix.servigarantia.dominio.repositorio.RepositorioUsuario

class GarantiaViewModelFactory(
    private val crearExpedienteCasoUso: CrearExpedienteCasoUso,
    private val repositorioCliente: RepositorioCliente,
    private val repositorioProducto: RepositorioProducto,
    private val repositorioUbicacion: RepositorioUbicacion,
    private val gestionarExpedienteCasoUso: GestionarExpedienteCasoUso,
    private val registrarDiagnosticoYResolucionCasoUso: RegistrarDiagnosticoYResolucionCasoUso,
    private val registrarDevolucionYCierreCasoUso: RegistrarDevolucionYCierreCasoUso,
    private val consultarHistorialCasoUso: ConsultarHistorialCasoUso,
    private val eliminarExpedienteCasoUso: EliminarExpedienteCasoUso,
    private val repositorioGarantia: RepositorioGarantia,
    private val repositorioUsuario: RepositorioUsuario
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {

        if (modelClass.isAssignableFrom(GarantiaViewModel::class.java)) {
            return GarantiaViewModel(
                crearExpedienteCasoUso = crearExpedienteCasoUso,
                gestionarExpedienteCasoUso = gestionarExpedienteCasoUso,
                registrarDiagnosticoYResolucionCasoUso =
                    registrarDiagnosticoYResolucionCasoUso,
                consultarHistorialCasoUso =
                    consultarHistorialCasoUso,
                eliminarExpedienteCasoUso = eliminarExpedienteCasoUso,
                registrarDevolucionYCierreCasoUso =
                    registrarDevolucionYCierreCasoUso,
                repositorioCliente = repositorioCliente,
                repositorioProducto = repositorioProducto,
                repositorioUbicacion = repositorioUbicacion,
                repositorioGarantia = repositorioGarantia,
                repositorioUsuario = repositorioUsuario

            ) as T
        }

        throw IllegalArgumentException(
            "ViewModel desconocido: ${modelClass.name}"
        )
    }
}
