package com.nalix.servigarantia.data.repositorio

import com.nalix.servigarantia.data.dto.EventoGarantiaDto
import com.nalix.servigarantia.data.dto.ExpedienteGarantiaDto
import com.nalix.servigarantia.data.firebase.FuenteDatosFirestore
import com.nalix.servigarantia.dominio.modelo.EstadoGarantia
import com.nalix.servigarantia.dominio.modelo.EventoGarantia
import com.nalix.servigarantia.dominio.modelo.ExpedienteGarantia
import com.nalix.servigarantia.dominio.modelo.MotivoEspera
import com.nalix.servigarantia.dominio.modelo.MotivoIncidenciaReembolso
import com.nalix.servigarantia.dominio.modelo.ResultadoTecnico
import com.nalix.servigarantia.dominio.repositorio.RepositorioGarantia

class RepositorioGarantiaImpl(
    private val fuenteDatosFirestore: FuenteDatosFirestore
) : RepositorioGarantia {

    override suspend fun crearExpediente(
        expediente: ExpedienteGarantia,
        eventoInicial: EventoGarantia
    ): Result<ExpedienteGarantia> {

        val expedienteDto = expediente.toDto()

        val eventoDto = EventoGarantiaDto(
            id = eventoInicial.id,
            estado = eventoInicial.estado.name,
            usuarioId = eventoInicial.usuarioId,
            ubicacionId = eventoInicial.ubicacionId,
            observacion = eventoInicial.observacion,
            fechaHora = eventoInicial.fechaHora,
            tipoActuacion = eventoInicial.tipoActuacion,
            motivoEspera = eventoInicial.motivoEspera?.name,
            estadoAnterior = eventoInicial.estadoAnterior?.name,
            canalComunicacion = eventoInicial.canalComunicacion,
            resultado = eventoInicial.resultado,
            motivoIncidenciaReembolso = eventoInicial.motivoIncidenciaReembolso?.name
        )

        return fuenteDatosFirestore
            .crearExpedienteConEvento(
                expediente = expedienteDto,
                evento = eventoDto
            )
            .mapCatching { it.toDominio() }
    }

    override suspend fun actualizarExpedienteConEvento(
        expediente: ExpedienteGarantia,
        evento: EventoGarantia
    ): Result<ExpedienteGarantia> {

        val expedienteDto = expediente.toDto()

        val eventoDto = EventoGarantiaDto(
            id = evento.id,
            estado = evento.estado.name,
            usuarioId = evento.usuarioId,
            ubicacionId = evento.ubicacionId,
            observacion = evento.observacion,
            fechaHora = evento.fechaHora,
            tipoActuacion = evento.tipoActuacion,
            motivoEspera = evento.motivoEspera?.name,
            estadoAnterior = evento.estadoAnterior?.name,
            canalComunicacion = evento.canalComunicacion,
            resultado = evento.resultado,
            motivoIncidenciaReembolso = evento.motivoIncidenciaReembolso?.name
        )

        return fuenteDatosFirestore
            .actualizarExpedienteConEvento(
                expediente = expedienteDto,
                evento = eventoDto
            )
            .mapCatching { it.toDominio() }
    }

    override suspend fun eliminarExpediente(expedienteId: String): Result<Unit> =
        fuenteDatosFirestore.eliminarExpediente(expedienteId)

    override suspend fun obtenerExpedientes(): Result<List<ExpedienteGarantia>> {
        return fuenteDatosFirestore
            .obtenerExpedientes()
            .mapCatching { expedientesDto ->
                expedientesDto.map { it.toDominio() }
            }
    }

    override suspend fun obtenerExpedientesPorProducto(
        productoId: String
    ): Result<List<ExpedienteGarantia>> {
        return fuenteDatosFirestore
            .obtenerExpedientesPorProducto(productoId)
            .mapCatching { expedientes ->
                expedientes.map { it.toDominio() }
            }
    }

    override suspend fun obtenerExpedientesAsignadosATecnico(
        tecnicoId: String
    ): Result<List<ExpedienteGarantia>> {
        return fuenteDatosFirestore
            .obtenerExpedientesAsignadosATecnico(tecnicoId)
            .mapCatching { expedientesDto ->
                expedientesDto.map { it.toDominio() }
            }
    }

    override suspend fun obtenerExpedientesPorEstados(
        estados: Set<EstadoGarantia>
    ): Result<List<ExpedienteGarantia>> {
        if (estados.isEmpty()) {
            return Result.success(emptyList())
        }

        return fuenteDatosFirestore
            .obtenerExpedientesPorEstados(estados.map { it.name })
            .mapCatching { expedientesDto ->
                expedientesDto.map { it.toDominio() }
            }
    }

    override suspend fun obtenerEventos(
        expedienteId: String
    ): Result<List<EventoGarantia>> {
        return fuenteDatosFirestore
            .obtenerEventos(expedienteId)
            .mapCatching { eventosDto ->
                eventosDto.map { it.toDominio() }
            }
    }

    override suspend fun obtenerEventosRecientes(
        limite: Int
    ): Result<List<Pair<String, EventoGarantia>>> {
        return fuenteDatosFirestore
            .obtenerEventosRecientes(limite)
            .mapCatching { eventos ->
                eventos.map { (expedienteId, eventoDto) ->
                    expedienteId to eventoDto.toDominio()
                }
            }
    }

    override suspend fun obtenerEventosPorEstado(
        estado: EstadoGarantia
    ): Result<List<Pair<String, EventoGarantia>>> {
        return fuenteDatosFirestore
            .obtenerEventosPorEstado(estado.name)
            .mapCatching { eventos ->
                eventos.map { (expedienteId, eventoDto) ->
                    expedienteId to eventoDto.toDominio()
                }
            }
    }

    private fun ExpedienteGarantia.toDto(): ExpedienteGarantiaDto {
        return ExpedienteGarantiaDto(
            id = id,
            clienteId = clienteId,
            productoId = productoId,
            estado = estado.name,
            ubicacionActualId = ubicacionActualId,
            servicioTecnicoId = servicioTecnicoId,
            tecnicoAsignadoId = tecnicoAsignadoId,
            resultadoTecnico = resultadoTecnico?.name,
            motivoEspera = motivoEspera?.name,
            estadoAntesDeEspera = estadoAntesDeEspera?.name,
            esperaIniciadaPorUsuarioId = esperaIniciadaPorUsuarioId,
            fechaInicioEspera = fechaInicioEspera,
            observacionEspera = observacionEspera,
            descripcion = descripcion,
            prioridad = prioridad,
            fechaApertura = fechaApertura,
            fechaActualizacion = fechaActualizacion
        )
    }

    private fun ExpedienteGarantiaDto.toDominio(): ExpedienteGarantia {
        return ExpedienteGarantia(
            id = id,
            clienteId = clienteId,
            productoId = productoId,
            estado = estado.toEnumOrNull<EstadoGarantia>("estado")
                ?: throw IllegalStateException("El estado del expediente está vacío."),
            ubicacionActualId = ubicacionActualId,
            servicioTecnicoId = servicioTecnicoId,
            tecnicoAsignadoId = tecnicoAsignadoId,
            resultadoTecnico =
                resultadoTecnico.toEnumOrNull<ResultadoTecnico>("resultadoTecnico"),
            motivoEspera =
                motivoEspera.toEnumOrNull<MotivoEspera>("motivoEspera"),
            estadoAntesDeEspera =
                estadoAntesDeEspera.toEnumOrNull<EstadoGarantia>("estadoAntesDeEspera"),
            esperaIniciadaPorUsuarioId = esperaIniciadaPorUsuarioId,
            fechaInicioEspera = fechaInicioEspera,
            observacionEspera = observacionEspera,
            descripcion = descripcion,
            prioridad = prioridad,
            fechaApertura = fechaApertura,
            fechaActualizacion = fechaActualizacion
        )
    }

    private fun EventoGarantiaDto.toDominio(): EventoGarantia {
        return EventoGarantia(
            id = id,
            estado = estado.toEnumOrNull<EstadoGarantia>("estado")
                ?: throw IllegalStateException("El estado del evento está vacío."),
            usuarioId = usuarioId,
            ubicacionId = ubicacionId,
            observacion = observacion,
            fechaHora = fechaHora,
            tipoActuacion = tipoActuacion,
            motivoEspera = motivoEspera.toEnumOrNull<MotivoEspera>("motivoEspera"),
            estadoAnterior = estadoAnterior.toEnumOrNull<EstadoGarantia>("estadoAnterior"),
            canalComunicacion = canalComunicacion,
            resultado = resultado,
            motivoIncidenciaReembolso =
                motivoIncidenciaReembolso.toEnumOrNull<MotivoIncidenciaReembolso>(
                    "motivoIncidenciaReembolso"
                )
        )
    }

    private inline fun <reified T : Enum<T>> String?.toEnumOrNull(
        nombreCampo: String
    ): T? {
        val valor = this?.takeIf { it.isNotBlank() } ?: return null

        return enumValues<T>().firstOrNull { it.name == valor }
            ?: throw IllegalStateException(
                "El valor '$valor' no es válido para el campo '$nombreCampo'."
            )
    }
}
