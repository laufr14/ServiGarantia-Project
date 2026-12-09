package com.nalix.servigarantia.dominio.casouso

import com.nalix.servigarantia.dominio.modelo.EstadoGarantia
import com.nalix.servigarantia.dominio.modelo.EventoGarantia
import com.nalix.servigarantia.dominio.modelo.ExpedienteGarantia
import com.nalix.servigarantia.dominio.modelo.RolUsuario
import com.nalix.servigarantia.dominio.repositorio.RepositorioGarantia
import com.nalix.servigarantia.dominio.modelo.MotivoIncidenciaReembolso
import com.nalix.servigarantia.dominio.modelo.ResultadoTecnico

class RegistrarDevolucionYCierreCasoUso(
    private val repositorioGarantia: RepositorioGarantia,
    private val validarPerfilUsuarioCasoUso: ValidarPerfilUsuarioCasoUso
) {

    suspend fun completarReembolso(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        rolUsuario: RolUsuario,
        observacion: String = ""
    ): Result<ExpedienteGarantia> {
        if (rolUsuario != RolUsuario.ATENCION_CLIENTE) {
            return Result.failure(
                SecurityException("Solo Atención al cliente puede gestionar el reembolso.")
            )
        }

        validarPerfilUsuarioCasoUso(usuarioId, RolUsuario.ATENCION_CLIENTE)
            .getOrElse { return Result.failure(it) }

        if (expediente.estado != EstadoGarantia.REFUND_PENDING) {
            return Result.failure(
                IllegalStateException("El reembolso no está pendiente de gestión.")
            )
        }

        return cambiarEstado(
            expediente = expediente,
            nuevoEstado = EstadoGarantia.REFUND_COMPLETED,
            usuarioId = usuarioId,
            ubicacionId = expediente.ubicacionActualId,
            observacion = observacion
        )
    }

    suspend fun registrarIncidenciaReembolso(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        rolUsuario: RolUsuario,
        motivoIncidencia: MotivoIncidenciaReembolso,
        observacion: String = ""
    ): Result<ExpedienteGarantia> {
        val estadoOrigenRequerido = when (rolUsuario) {
            RolUsuario.TECNICO -> EstadoGarantia.DIAGNOSIS
            RolUsuario.ATENCION_CLIENTE -> EstadoGarantia.REFUND_PENDING
            RolUsuario.RESPONSABLE -> {
                return Result.failure(
                    SecurityException("El Responsable no puede plantear incidencias.")
                )
            }
        }

        if (usuarioId.isBlank()) {
            return Result.failure(
                IllegalArgumentException("El identificador del usuario es obligatorio.")
            )
        }

        if (expediente.estado != estadoOrigenRequerido) {
            return Result.failure(
                IllegalStateException(
                    "El perfil ${rolUsuario.name} no puede plantear una incidencia desde ${expediente.estado}."
                )
            )
        }

        validarPerfilUsuarioCasoUso(usuarioId, rolUsuario)
            .getOrElse { return Result.failure(it) }

        if (
            rolUsuario == RolUsuario.TECNICO &&
            expediente.tecnicoAsignadoId != null &&
            expediente.tecnicoAsignadoId != usuarioId
        ) {
            return Result.failure(
                SecurityException("Este expediente está asignado a otro técnico.")
            )
        }

        val expedienteParaEscalar = if (rolUsuario == RolUsuario.TECNICO) {
            expediente.copy(
                tecnicoAsignadoId = expediente.tecnicoAsignadoId ?: usuarioId,
                resultadoTecnico = ResultadoTecnico.REFUND
            )
        } else {
            expediente
        }

        return cambiarEstado(
            expediente = expedienteParaEscalar,
            nuevoEstado = EstadoGarantia.REFUND_INCIDENT,
            usuarioId = usuarioId,
            ubicacionId = expediente.ubicacionActualId,
            observacion = observacion,
            motivoIncidenciaReembolso = motivoIncidencia
        )
    }

    suspend fun resolverIncidenciaReembolso(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        rolUsuario: RolUsuario,
        reembolsoCompletado: Boolean,
        observacion: String
    ): Result<ExpedienteGarantia> {
        if (observacion.isBlank()) {
            return Result.failure(
                IllegalArgumentException("Describe la resolución de la incidencia.")
            )
        }

        if (rolUsuario != RolUsuario.RESPONSABLE) {
            return Result.failure(
                SecurityException("Solo el Responsable puede resolver la incidencia.")
            )
        }

        validarPerfilUsuarioCasoUso(usuarioId, RolUsuario.RESPONSABLE)
            .getOrElse { return Result.failure(it) }

        if (expediente.estado != EstadoGarantia.REFUND_INCIDENT) {
            return Result.failure(
                IllegalStateException("El expediente no tiene una incidencia de reembolso pendiente.")
            )
        }

        val estadoResolucion = if (reembolsoCompletado) {
            EstadoGarantia.REFUND_COMPLETED
        } else {
            EstadoGarantia.REFUND_PENDING
        }

        return cambiarEstado(
            expediente = expediente,
            nuevoEstado = estadoResolucion,
            usuarioId = usuarioId,
            ubicacionId = expediente.ubicacionActualId,
            observacion = observacion
        )
    }

    suspend fun completarSustitucion(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        ubicacionId: String,
        observacion: String = ""
    ): Result<ExpedienteGarantia> {
        validarPerfilUsuarioCasoUso(usuarioId, RolUsuario.ATENCION_CLIENTE)
            .getOrElse { return Result.failure(it) }

        if (expediente.estado != EstadoGarantia.REPLACEMENT_PENDING) {
            return Result.failure(
                IllegalStateException("La sustitución no está pendiente de gestión administrativa.")
            )
        }

        return cambiarEstado(
            expediente = expediente,
            nuevoEstado = EstadoGarantia.REPLACED,
            usuarioId = usuarioId,
            ubicacionId = ubicacionId,
            observacion = observacion
        )
    }

    suspend fun registrarDevolucion(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        ubicacionId: String,
        observacion: String = ""
    ): Result<ExpedienteGarantia> {

        validarPerfilUsuarioCasoUso(usuarioId, RolUsuario.ATENCION_CLIENTE)
            .getOrElse { return Result.failure(it) }

        if (
            expediente.estado != EstadoGarantia.REPAIRED &&
            expediente.estado != EstadoGarantia.REFUND_COMPLETED
        ) {
            return Result.failure(
                IllegalStateException(
                    "El expediente no está preparado para la devolución."
                )
            )
        }

        return cambiarEstado(
            expediente = expediente,
            nuevoEstado = EstadoGarantia.RETURNED_TO_STORE,
            usuarioId = usuarioId,
            ubicacionId = ubicacionId,
            observacion = observacion
        )
    }

    suspend fun notificarCliente(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        observacion: String = ""
    ): Result<ExpedienteGarantia> {

        validarPerfilUsuarioCasoUso(usuarioId, RolUsuario.ATENCION_CLIENTE)
            .getOrElse { return Result.failure(it) }

        if (expediente.estado !in setOf(
                EstadoGarantia.RETURNED_TO_STORE,
                EstadoGarantia.REJECTED,
                EstadoGarantia.REPLACED
            )
        ) {
            return Result.failure(
                IllegalStateException(
                    "El expediente debe estar devuelto a la tienda, rechazado o sustituido antes de notificar al cliente."
                )
            )
        }

        return cambiarEstado(
            expediente = expediente,
            nuevoEstado = EstadoGarantia.CUSTOMER_NOTIFIED,
            usuarioId = usuarioId,
            ubicacionId = expediente.ubicacionActualId,
            observacion = observacion
        )
    }

    suspend fun cerrarGarantia(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        observacion: String = ""
    ): Result<ExpedienteGarantia> {

        validarPerfilUsuarioCasoUso(usuarioId, RolUsuario.ATENCION_CLIENTE)
            .getOrElse { return Result.failure(it) }

        if (expediente.estado != EstadoGarantia.CUSTOMER_NOTIFIED) {
            return Result.failure(
                IllegalStateException(
                    "El expediente debe tener al cliente notificado antes de cerrarse."
                )
            )
        }

        return cambiarEstado(
            expediente = expediente,
            nuevoEstado = EstadoGarantia.CLOSED,
            usuarioId = usuarioId,
            ubicacionId = expediente.ubicacionActualId,
            observacion = observacion
        )
    }

    private suspend fun cambiarEstado(
        expediente: ExpedienteGarantia,
        nuevoEstado: EstadoGarantia,
        usuarioId: String,
        ubicacionId: String,
        observacion: String,
        motivoIncidenciaReembolso: MotivoIncidenciaReembolso? = null
    ): Result<ExpedienteGarantia> {

        if (expediente.id.isBlank()) {
            return Result.failure(
                IllegalArgumentException(
                    "El expediente no es válido."
                )
            )
        }

        if (usuarioId.isBlank()) {
            return Result.failure(
                IllegalArgumentException(
                    "El usuario no es válido."
                )
            )
        }

        if (ubicacionId.isBlank()) {
            return Result.failure(
                IllegalArgumentException(
                    "La ubicación no es válida."
                )
            )
        }

        val ahora = System.currentTimeMillis()

        val expedienteActualizado = expediente.copy(
            estado = nuevoEstado,
            ubicacionActualId = ubicacionId,
            fechaActualizacion = ahora
        )

        val evento = EventoGarantia(
            estado = nuevoEstado,
            usuarioId = usuarioId,
            ubicacionId = ubicacionId,
            observacion = observacion.trim().ifBlank {
                when (nuevoEstado) {
                    EstadoGarantia.REFUND_COMPLETED -> "Reembolso registrado como completado."
                    EstadoGarantia.REFUND_INCIDENT -> "Incidencia de reembolso registrada."
                    EstadoGarantia.REPLACED -> "Gestión administrativa de sustitución completada."
                    EstadoGarantia.RETURNED_TO_STORE -> "Producto devuelto a la tienda."
                    EstadoGarantia.CUSTOMER_NOTIFIED -> "Cliente notificado."
                    EstadoGarantia.CLOSED -> "Expediente cerrado."
                    else -> "Estado del expediente actualizado."
                }
            },
            fechaHora = ahora,
            tipoActuacion = when {
                expediente.estado == EstadoGarantia.REFUND_INCIDENT ->
                    "REFUND_INCIDENT_RESOLVED"

                nuevoEstado == EstadoGarantia.REFUND_COMPLETED ->
                    "REEMBOLSO_COMPLETADO"

                nuevoEstado == EstadoGarantia.REFUND_INCIDENT ->
                    "REFUND_INCIDENT_REPORTED"

                nuevoEstado == EstadoGarantia.REPLACED ->
                    "SUSTITUCION_GESTIONADA"

                nuevoEstado == EstadoGarantia.RETURNED_TO_STORE ->
                    "DEVOLUCION_A_TIENDA"

                nuevoEstado == EstadoGarantia.CUSTOMER_NOTIFIED ->
                    "CLIENTE_NOTIFICADO"

                nuevoEstado == EstadoGarantia.CLOSED ->
                    "EXPEDIENTE_CERRADO"

                else -> "CAMBIO_ESTADO"
            },
            estadoAnterior = expediente.estado,
            motivoIncidenciaReembolso = motivoIncidenciaReembolso
        )

        return repositorioGarantia
            .actualizarExpedienteConEvento(
                expediente = expedienteActualizado,
                evento = evento
            )
    }
}
