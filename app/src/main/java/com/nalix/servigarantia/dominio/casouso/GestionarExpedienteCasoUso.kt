package com.nalix.servigarantia.dominio.casouso

import com.nalix.servigarantia.dominio.modelo.EstadoGarantia
import com.nalix.servigarantia.dominio.modelo.EventoGarantia
import com.nalix.servigarantia.dominio.modelo.ExpedienteGarantia
import com.nalix.servigarantia.dominio.modelo.RolUsuario
import com.nalix.servigarantia.dominio.repositorio.RepositorioGarantia
import com.nalix.servigarantia.dominio.modelo.MotivoEspera

class GestionarExpedienteCasoUso(
    private val repositorioGarantia: RepositorioGarantia,
    private val validarPerfilUsuarioCasoUso: ValidarPerfilUsuarioCasoUso
) {

    suspend operator fun invoke(
        expediente: ExpedienteGarantia,
        nuevoEstado: EstadoGarantia,
        usuarioId: String,
        ubicacionId: String,
        observacion: String = ""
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

        if (ubicacionId.isBlank()) {
            return Result.failure(
                IllegalArgumentException("La ubicación no es válida.")
            )
        }

        if (nuevoEstado == EstadoGarantia.REJECTED && observacion.isBlank()) {
            return Result.failure(
                IllegalArgumentException("La observación es obligatoria.")
            )
        }

        if (!transicionValida(
                estadoActual = expediente.estado,
                nuevoEstado = nuevoEstado
            )
        ) {
            return Result.failure(
                IllegalStateException(
                    "No se puede pasar de ${expediente.estado} a $nuevoEstado."
                )
            )
        }

        val rolRequerido = when (expediente.estado) {
            EstadoGarantia.RECEIVED,
            EstadoGarantia.UNDER_REVIEW,
            EstadoGarantia.APPROVED -> RolUsuario.ATENCION_CLIENTE

            EstadoGarantia.SENT_TO_SERVICE -> RolUsuario.TECNICO

            else -> return Result.failure(
                IllegalStateException("La transición solicitada no es válida.")
            )
        }

        validarPerfilUsuarioCasoUso(usuarioId, rolRequerido)
            .getOrElse { return Result.failure(it) }

        if (
            rolRequerido == RolUsuario.TECNICO &&
            expediente.tecnicoAsignadoId != null &&
            expediente.tecnicoAsignadoId != usuarioId
        ) {
            return Result.failure(
                SecurityException("Este expediente está asignado a otro técnico.")
            )
        }

        val ahora = System.currentTimeMillis()

        val expedienteActualizado = expediente.copy(
            estado = nuevoEstado,
            ubicacionActualId = ubicacionId,
            tecnicoAsignadoId = if (rolRequerido == RolUsuario.TECNICO) {
                expediente.tecnicoAsignadoId ?: usuarioId
            } else {
                expediente.tecnicoAsignadoId
            },
            fechaActualizacion = ahora
        )

        val evento = EventoGarantia(
            estado = nuevoEstado,
            usuarioId = usuarioId,
            ubicacionId = ubicacionId,
            observacion = observacion.trim().ifBlank {
                when (nuevoEstado) {
                    EstadoGarantia.UNDER_REVIEW -> "Expediente enviado a revisión."
                    EstadoGarantia.APPROVED -> "Garantía aprobada por Atención al cliente."
                    EstadoGarantia.SENT_TO_SERVICE -> "Expediente enviado al servicio técnico."
                    EstadoGarantia.RECEIVED_BY_SERVICE -> "Recepción confirmada por el servicio técnico."
                    else -> "Estado del expediente actualizado."
                }
            },
            fechaHora = ahora,
            tipoActuacion = "CAMBIO_ESTADO",
            estadoAnterior = expediente.estado
        )

        return repositorioGarantia
            .actualizarExpedienteConEvento(
                expediente = expedienteActualizado,
                evento = evento
            )
    }

    suspend fun iniciarEspera(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        ubicacionId: String,
        motivo: MotivoEspera,
        observacion: String
    ): Result<ExpedienteGarantia> {
        if (expediente.id.isBlank() || usuarioId.isBlank() || ubicacionId.isBlank()) {
            return Result.failure(
                IllegalArgumentException("Expediente, usuario y ubicación son obligatorios.")
            )
        }

        validarPerfilUsuarioCasoUso(usuarioId, RolUsuario.TECNICO)
            .getOrElse { return Result.failure(it) }

        if (expediente.tecnicoAsignadoId != null && expediente.tecnicoAsignadoId != usuarioId) {
            return Result.failure(
                SecurityException("Este expediente está asignado a otro técnico.")
            )
        }

        if (expediente.estado !in setOf(
                EstadoGarantia.DIAGNOSIS,
                EstadoGarantia.IN_REPAIR
            )
        ) {
            return Result.failure(
                IllegalStateException("Solo se puede iniciar una espera durante el diagnóstico o la reparación.")
            )
        }

        val ahora = System.currentTimeMillis()
        val expedienteActualizado = expediente.copy(
            estado = EstadoGarantia.WAITING,
            ubicacionActualId = ubicacionId,
            tecnicoAsignadoId = expediente.tecnicoAsignadoId ?: usuarioId,
            motivoEspera = motivo,
            estadoAntesDeEspera = expediente.estado,
            esperaIniciadaPorUsuarioId = usuarioId,
            fechaInicioEspera = ahora,
            observacionEspera = observacion.trim().ifBlank { null },
            fechaActualizacion = ahora
        )

        val evento = EventoGarantia(
            estado = EstadoGarantia.WAITING,
            usuarioId = usuarioId,
            ubicacionId = ubicacionId,
            observacion = observacion.trim().ifBlank { "Espera iniciada: ${motivo.name}." },
            fechaHora = ahora,
            tipoActuacion = "INICIO_ESPERA",
            motivoEspera = motivo,
            estadoAnterior = expediente.estado
        )

        return repositorioGarantia.actualizarExpedienteConEvento(
            expediente = expedienteActualizado,
            evento = evento
        )
    }

    suspend fun reanudarTrasEspera(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        ubicacionId: String,
        impedimentoResuelto: Boolean,
        observacion: String
    ): Result<ExpedienteGarantia> {
        if (expediente.id.isBlank() || usuarioId.isBlank() || ubicacionId.isBlank()) {
            return Result.failure(
                IllegalArgumentException("Expediente, usuario, ubicación y observación son obligatorios.")
            )
        }

        validarPerfilUsuarioCasoUso(usuarioId, RolUsuario.TECNICO)
            .getOrElse { return Result.failure(it) }

        if (expediente.tecnicoAsignadoId != null && expediente.tecnicoAsignadoId != usuarioId) {
            return Result.failure(
                SecurityException("Este expediente está asignado a otro técnico.")
            )
        }

        if (expediente.estado != EstadoGarantia.WAITING) {
            return Result.failure(
                IllegalStateException("El expediente no está en espera.")
            )
        }

        if (!impedimentoResuelto) {
            return Result.failure(
                IllegalStateException("No se puede reanudar mientras el impedimento siga activo.")
            )
        }

        val estadoAReanudar = expediente.estadoAntesDeEspera
            ?: return Result.failure(
                IllegalStateException("El expediente no conserva el estado anterior a la espera.")
            )

        val motivo = expediente.motivoEspera
            ?: return Result.failure(
                IllegalStateException("El expediente no conserva el motivo de la espera.")
            )

        val ahora = System.currentTimeMillis()
        val expedienteActualizado = expediente.copy(
            estado = estadoAReanudar,
            ubicacionActualId = ubicacionId,
            tecnicoAsignadoId = expediente.tecnicoAsignadoId ?: usuarioId,
            motivoEspera = null,
            estadoAntesDeEspera = null,
            esperaIniciadaPorUsuarioId = null,
            fechaInicioEspera = null,
            observacionEspera = null,
            fechaActualizacion = ahora
        )

        val evento = EventoGarantia(
            estado = estadoAReanudar,
            usuarioId = usuarioId,
            ubicacionId = ubicacionId,
            observacion = observacion.trim().ifBlank { "Impedimento resuelto; trabajo reanudado." },
            fechaHora = ahora,
            tipoActuacion = "FIN_ESPERA",
            motivoEspera = motivo,
            estadoAnterior = EstadoGarantia.WAITING,
            resultado = "ESPERA_RESUELTA"
        )

        return repositorioGarantia.actualizarExpedienteConEvento(
            expediente = expedienteActualizado,
            evento = evento
        )
    }

    private fun transicionValida(
        estadoActual: EstadoGarantia,
        nuevoEstado: EstadoGarantia
    ): Boolean {

        return when (estadoActual) {

            EstadoGarantia.RECEIVED ->
                nuevoEstado == EstadoGarantia.UNDER_REVIEW

            EstadoGarantia.UNDER_REVIEW ->
                nuevoEstado == EstadoGarantia.APPROVED ||
                        nuevoEstado == EstadoGarantia.REJECTED

            EstadoGarantia.APPROVED ->
                nuevoEstado == EstadoGarantia.SENT_TO_SERVICE

            EstadoGarantia.SENT_TO_SERVICE ->
                nuevoEstado == EstadoGarantia.RECEIVED_BY_SERVICE

            else -> false
        }
    }
}
