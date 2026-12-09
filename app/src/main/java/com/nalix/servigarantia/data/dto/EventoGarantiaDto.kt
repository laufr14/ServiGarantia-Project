package com.nalix.servigarantia.data.dto

data class EventoGarantiaDto(
    val id: String = "",
    val estado: String = "RECEIVED",
    val usuarioId: String = "",
    val ubicacionId: String = "",
    val observacion: String = "",
    val fechaHora: Long = 0L,
    val tipoActuacion: String? = null,
    val motivoEspera: String? = null,
    val estadoAnterior: String? = null,
    val canalComunicacion: String? = null,
    val resultado: String? = null,
    val motivoIncidenciaReembolso: String? = null
)
