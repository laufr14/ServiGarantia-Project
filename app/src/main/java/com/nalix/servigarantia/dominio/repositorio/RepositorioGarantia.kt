package com.nalix.servigarantia.dominio.repositorio

import com.nalix.servigarantia.dominio.modelo.EventoGarantia
import com.nalix.servigarantia.dominio.modelo.ExpedienteGarantia
import com.nalix.servigarantia.dominio.modelo.EstadoGarantia


interface RepositorioGarantia {

    suspend fun crearExpediente(
        expediente: ExpedienteGarantia,
        eventoInicial: EventoGarantia
    ): Result<ExpedienteGarantia>

    suspend fun actualizarExpedienteConEvento(
        expediente: ExpedienteGarantia,
        evento: EventoGarantia
    ): Result<ExpedienteGarantia>

    suspend fun eliminarExpediente(expedienteId: String): Result<Unit>

    suspend fun obtenerExpedientes(): Result<List<ExpedienteGarantia>>

    suspend fun obtenerEventos(
        expedienteId: String
    ): Result<List<EventoGarantia>>

    suspend fun obtenerEventosRecientes(
        limite: Int
    ): Result<List<Pair<String, EventoGarantia>>>

    suspend fun obtenerEventosPorEstado(
        estado: EstadoGarantia
    ): Result<List<Pair<String, EventoGarantia>>>

    suspend fun obtenerExpedientesPorProducto(
        productoId: String
    ): Result<List<ExpedienteGarantia>>

    suspend fun obtenerExpedientesAsignadosATecnico(
        tecnicoId: String
    ): Result<List<ExpedienteGarantia>>

    suspend fun obtenerExpedientesPorEstados(
        estados: Set<EstadoGarantia>
    ): Result<List<ExpedienteGarantia>>
}
