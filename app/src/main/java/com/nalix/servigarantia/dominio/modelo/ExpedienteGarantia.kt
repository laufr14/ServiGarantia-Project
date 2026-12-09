package com.nalix.servigarantia.dominio.modelo

enum class MotivoEspera {
    PART_PENDING,
    AUTHORIZATION_PENDING,
    CUSTOMER_RESPONSE_PENDING,
    SERVICE_PENDING,
    OTHER
}

enum class ResultadoTecnico {
    REPAIR,
    REPLACEMENT,
    REFUND
}

data class ExpedienteGarantia(
    val id: String = "",
    val clienteId: String = "",
    val productoId: String = "",
    val estado: EstadoGarantia = EstadoGarantia.RECEIVED,
    val ubicacionActualId: String = "",
    val servicioTecnicoId: String? = null,
    val tecnicoAsignadoId: String? = null,
    val resultadoTecnico: ResultadoTecnico? = null,
    val motivoEspera: MotivoEspera? = null,
    val estadoAntesDeEspera: EstadoGarantia? = null,
    val esperaIniciadaPorUsuarioId: String? = null,
    val fechaInicioEspera: Long? = null,
    val observacionEspera: String? = null,
    val descripcion: String = "",
    val prioridad: String = "Media",
    val fechaApertura: Long = 0L,
    val fechaActualizacion: Long = 0L
)
