package com.nalix.servigarantia.dominio.modelo

data class EventoGarantia(
    val id: String = "",
    val estado: EstadoGarantia = EstadoGarantia.RECEIVED,
    val usuarioId: String = "",
    val ubicacionId: String = "",
    val observacion: String = "",
    val fechaHora: Long = 0L,
    val tipoActuacion: String? = null,
    val motivoEspera: MotivoEspera? = null,
    val estadoAnterior: EstadoGarantia? = null,
    val canalComunicacion: String? = null,
    val resultado: String? = null,
    val motivoIncidenciaReembolso: MotivoIncidenciaReembolso? = null
)
