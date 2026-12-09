package com.nalix.servigarantia.dominio.repositorio

import com.nalix.servigarantia.dominio.modelo.Usuario
import com.nalix.servigarantia.dominio.modelo.RolUsuario

interface RepositorioUsuario {

    //Función necesaria para obtener los datos de usuario
    suspend fun obtenerUsuario(
        id: String
    ): Result<Usuario>

    suspend fun obtenerTecnicoConfigurado(): Result<Usuario>

    suspend fun obtenerUsuariosPorRol(rol: RolUsuario): Result<List<Usuario>>
}
