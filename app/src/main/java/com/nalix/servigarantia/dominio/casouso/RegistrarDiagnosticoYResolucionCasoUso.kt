package com.nalix.servigarantia.dominio.casouso

import com.nalix.servigarantia.dominio.modelo.EstadoGarantia
import com.nalix.servigarantia.dominio.modelo.EventoGarantia
import com.nalix.servigarantia.dominio.modelo.ExpedienteGarantia
import com.nalix.servigarantia.dominio.modelo.ResultadoTecnico
import com.nalix.servigarantia.dominio.modelo.RolUsuario
import com.nalix.servigarantia.dominio.repositorio.RepositorioGarantia

class RegistrarDiagnosticoYResolucionCasoUso(
    private val repositorioGarantia: RepositorioGarantia,
    private val validarPerfilUsuarioCasoUso: ValidarPerfilUsuarioCasoUso
) {

    suspend fun registrarDiagnostico(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        ubicacionId: String,
        diagnostico: String
    ): Result<ExpedienteGarantia> {

        return cambiarEstado(
            expediente = expediente,
            nuevoEstado = EstadoGarantia.DIAGNOSIS,
            usuarioId = usuarioId,
            ubicacionId = ubicacionId,
            observacion = diagnostico,
            estadoEsperado = EstadoGarantia.RECEIVED_BY_SERVICE
        )
    }

    suspend fun iniciarReparacion(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        ubicacionId: String,
        observacion: String
    ): Result<ExpedienteGarantia> {

        return cambiarEstado(
            expediente = expediente,
            nuevoEstado = EstadoGarantia.IN_REPAIR,
            usuarioId = usuarioId,
            ubicacionId = ubicacionId,
            observacion = observacion,
            estadoEsperado = EstadoGarantia.DIAGNOSIS,
            resultadoTecnico = ResultadoTecnico.REPAIR
        )
    }

    suspend fun registrarSustitucion(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        ubicacionId: String,
        observacion: String
    ): Result<ExpedienteGarantia> {

        return cambiarEstado(
            expediente = expediente,
            nuevoEstado = EstadoGarantia.REPLACEMENT_PENDING,
            usuarioId = usuarioId,
            ubicacionId = ubicacionId,
            observacion = observacion,
            estadoEsperado = EstadoGarantia.DIAGNOSIS,
            resultadoTecnico = ResultadoTecnico.REPLACEMENT
        )
    }

    suspend fun derivarAReembolso(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        ubicacionId: String,
        observacion: String
    ): Result<ExpedienteGarantia> {
        return cambiarEstado(
            expediente = expediente,
            nuevoEstado = EstadoGarantia.REFUND_PENDING,
            usuarioId = usuarioId,
            ubicacionId = ubicacionId,
            observacion = observacion,
            estadoEsperado = EstadoGarantia.DIAGNOSIS,
            resultadoTecnico = ResultadoTecnico.REFUND
        )
    }
    suspend fun marcarComoReparado(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        ubicacionId: String,
        observacion: String
    ): Result<ExpedienteGarantia> {

        return cambiarEstado(
            expediente = expediente,
            nuevoEstado = EstadoGarantia.REPAIRED,
            usuarioId = usuarioId,
            ubicacionId = ubicacionId,
            observacion = observacion,
            estadoEsperado = EstadoGarantia.IN_REPAIR,
            resultadoTecnico = ResultadoTecnico.REPAIR
        )
    }

    private suspend fun cambiarEstado(
        expediente: ExpedienteGarantia,
        nuevoEstado: EstadoGarantia,
        usuarioId: String,
        ubicacionId: String,
        observacion: String,
        estadoEsperado: EstadoGarantia,
        resultadoTecnico: ResultadoTecnico? = expediente.resultadoTecnico
    ): Result<ExpedienteGarantia> {

        if (expediente.id.isBlank()) {
            return Result.failure(
                IllegalArgumentException("El expediente no es válido.")
            )
        }

        if (usuarioId.isBlank()) {
            return Result.failure(
                IllegalArgumentException("El usuario no es válido.")
            )
        }

        validarPerfilUsuarioCasoUso(usuarioId, RolUsuario.TECNICO)
            .getOrElse { return Result.failure(it) }

        if (expediente.tecnicoAsignadoId != null && expediente.tecnicoAsignadoId != usuarioId) {
            return Result.failure(
                SecurityException("Este expediente está asignado a otro técnico.")
            )
        }

        if (ubicacionId.isBlank()) {
            return Result.failure(
                IllegalArgumentException("La ubicación no es válida.")
            )
        }

        if (observacion.isBlank()) {
            return Result.failure(
                IllegalArgumentException("La información es obligatoria.")
            )
        }

        if (expediente.estado != estadoEsperado) {
            return Result.failure(
                IllegalStateException(
                    "No se puede pasar de ${expediente.estado} a $nuevoEstado."
                )
            )
        }

        val ahora = System.currentTimeMillis()

        val expedienteActualizado = expediente.copy(
            estado = nuevoEstado,
            ubicacionActualId = ubicacionId,
            tecnicoAsignadoId = expediente.tecnicoAsignadoId ?: usuarioId,
            resultadoTecnico = resultadoTecnico,
            fechaActualizacion = ahora
        )

        val evento = EventoGarantia(
            estado = nuevoEstado,
            usuarioId = usuarioId,
            ubicacionId = ubicacionId,
            observacion = observacion.trim(),
            fechaHora = ahora,
            tipoActuacion = when (nuevoEstado) {
                EstadoGarantia.DIAGNOSIS -> "DIAGNOSTICO"
                EstadoGarantia.IN_REPAIR -> "INICIO_REPARACION"
                EstadoGarantia.REPAIRED -> "REPARACION_COMPLETADA"
                EstadoGarantia.REPLACEMENT_PENDING -> "SUSTITUCION_PENDIENTE"
                EstadoGarantia.REPLACED -> "SUSTITUCION_COMPLETADA"
                EstadoGarantia.REFUND_PENDING -> "DERIVACION_REEMBOLSO"
                else -> "ACTUACION_TECNICA"
            },
            estadoAnterior = expediente.estado,
            resultado = resultadoTecnico?.name
        )

        return repositorioGarantia
            .actualizarExpedienteConEvento(
                expediente = expedienteActualizado,
                evento = evento
            )
    }
}
