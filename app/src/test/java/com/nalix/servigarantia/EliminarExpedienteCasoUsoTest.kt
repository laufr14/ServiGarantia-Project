package com.nalix.servigarantia

import com.nalix.servigarantia.dominio.casouso.EliminarExpedienteCasoUso
import com.nalix.servigarantia.dominio.casouso.ValidarPerfilUsuarioCasoUso
import com.nalix.servigarantia.dominio.modelo.EstadoGarantia
import com.nalix.servigarantia.dominio.modelo.EventoGarantia
import com.nalix.servigarantia.dominio.modelo.ExpedienteGarantia
import com.nalix.servigarantia.dominio.modelo.RolUsuario
import com.nalix.servigarantia.dominio.modelo.Usuario
import com.nalix.servigarantia.dominio.repositorio.RepositorioGarantia
import com.nalix.servigarantia.dominio.repositorio.RepositorioUsuario
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EliminarExpedienteCasoUsoTest {

    @Test
    fun responsablePuedeSolicitarLaEliminacion() = runBlocking {
        val garantias = RepositorioGarantiaFalso()
        val casoUso = crearCasoUso(RolUsuario.RESPONSABLE, garantias)

        val resultado = casoUso("caso-1", "usuario-1")

        assertTrue(resultado.isSuccess)
        assertEquals(listOf("caso-1"), garantias.expedientesEliminados)
    }

    @Test
    fun tecnicoNoPuedeSolicitarLaEliminacion() = runBlocking {
        val garantias = RepositorioGarantiaFalso()
        val casoUso = crearCasoUso(RolUsuario.TECNICO, garantias)

        val resultado = casoUso("caso-1", "usuario-1")

        assertTrue(resultado.isFailure)
        assertTrue(garantias.expedientesEliminados.isEmpty())
    }

    @Test
    fun atencionAlClienteNoPuedeSolicitarLaEliminacion() = runBlocking {
        val garantias = RepositorioGarantiaFalso()
        val casoUso = crearCasoUso(RolUsuario.ATENCION_CLIENTE, garantias)

        val resultado = casoUso("caso-1", "usuario-1")

        assertTrue(resultado.isFailure)
        assertTrue(garantias.expedientesEliminados.isEmpty())
    }

    private fun crearCasoUso(
        rol: RolUsuario,
        garantias: RepositorioGarantiaFalso
    ) = EliminarExpedienteCasoUso(
        repositorioGarantia = garantias,
        validarPerfilUsuarioCasoUso = ValidarPerfilUsuarioCasoUso(
            RepositorioUsuarioFalso(rol)
        )
    )

    private class RepositorioUsuarioFalso(
        private val rol: RolUsuario
    ) : RepositorioUsuario {
        override suspend fun obtenerUsuario(id: String) = Result.success(
            Usuario(id = id, nombre = "Usuario de prueba", rol = rol)
        )

        override suspend fun obtenerTecnicoConfigurado(): Result<Usuario> =
            Result.failure(UnsupportedOperationException())

        override suspend fun obtenerUsuariosPorRol(
            rol: RolUsuario
        ): Result<List<Usuario>> = Result.success(emptyList())
    }

    private class RepositorioGarantiaFalso : RepositorioGarantia {
        val expedientesEliminados = mutableListOf<String>()

        override suspend fun crearExpediente(
            expediente: ExpedienteGarantia,
            eventoInicial: EventoGarantia
        ): Result<ExpedienteGarantia> = Result.failure(UnsupportedOperationException())

        override suspend fun actualizarExpedienteConEvento(
            expediente: ExpedienteGarantia,
            evento: EventoGarantia
        ): Result<ExpedienteGarantia> = Result.failure(UnsupportedOperationException())

        override suspend fun eliminarExpediente(expedienteId: String): Result<Unit> {
            expedientesEliminados += expedienteId
            return Result.success(Unit)
        }

        override suspend fun obtenerExpedientes(): Result<List<ExpedienteGarantia>> =
            Result.success(emptyList())

        override suspend fun obtenerEventos(
            expedienteId: String
        ): Result<List<EventoGarantia>> = Result.success(emptyList())

        override suspend fun obtenerEventosRecientes(
            limite: Int
        ): Result<List<Pair<String, EventoGarantia>>> = Result.success(emptyList())

        override suspend fun obtenerEventosPorEstado(
            estado: EstadoGarantia
        ): Result<List<Pair<String, EventoGarantia>>> = Result.success(emptyList())

        override suspend fun obtenerExpedientesPorProducto(
            productoId: String
        ): Result<List<ExpedienteGarantia>> = Result.success(emptyList())

        override suspend fun obtenerExpedientesAsignadosATecnico(
            tecnicoId: String
        ): Result<List<ExpedienteGarantia>> = Result.success(emptyList())

        override suspend fun obtenerExpedientesPorEstados(
            estados: Set<EstadoGarantia>
        ): Result<List<ExpedienteGarantia>> = Result.success(emptyList())
    }
}
