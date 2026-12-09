package com.nalix.servigarantia.dominio.casouso

import com.nalix.servigarantia.dominio.modelo.RolUsuario
import com.nalix.servigarantia.dominio.repositorio.RepositorioUsuario

class ValidarPerfilUsuarioCasoUso(
    private val repositorioUsuario: RepositorioUsuario
) {
    suspend operator fun invoke(
        usuarioId: String,
        rolRequerido: RolUsuario
    ): Result<Unit> {
        if (usuarioId.isBlank()) {
            return Result.failure(
                IllegalArgumentException("No se ha podido identificar al usuario.")
            )
        }

        return repositorioUsuario.obtenerUsuario(usuarioId).mapCatching { usuario ->
            if (usuario.rol != rolRequerido) {
                throw SecurityException("El usuario no tiene el perfil requerido.")
            }
        }
    }
}
