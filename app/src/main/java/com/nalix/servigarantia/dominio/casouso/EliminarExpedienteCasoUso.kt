package com.nalix.servigarantia.dominio.casouso

import com.nalix.servigarantia.dominio.modelo.RolUsuario
import com.nalix.servigarantia.dominio.repositorio.RepositorioGarantia

class EliminarExpedienteCasoUso(
    private val repositorioGarantia: RepositorioGarantia,
    private val validarPerfilUsuarioCasoUso: ValidarPerfilUsuarioCasoUso
) {
    suspend operator fun invoke(
        expedienteId: String,
        usuarioId: String
    ): Result<Unit> {
        if (expedienteId.isBlank()) {
            return Result.failure(
                IllegalArgumentException("El identificador del expediente es obligatorio.")
            )
        }

        return validarPerfilUsuarioCasoUso(
            usuarioId = usuarioId,
            rolRequerido = RolUsuario.RESPONSABLE
        ).fold(
            onSuccess = { repositorioGarantia.eliminarExpediente(expedienteId) },
            onFailure = { Result.failure(it) }
        )
    }
}
