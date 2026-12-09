package com.nalix.servigarantia.presentacion.garantias

import com.nalix.servigarantia.dominio.modelo.Cliente
import com.nalix.servigarantia.dominio.modelo.EventoGarantia
import com.nalix.servigarantia.dominio.modelo.ExpedienteGarantia
import com.nalix.servigarantia.dominio.modelo.Producto
import com.nalix.servigarantia.dominio.modelo.RolUsuario
import com.nalix.servigarantia.dominio.modelo.Ubicacion

data class EventoInformePdf(
    val evento: EventoGarantia,
    val nombreUsuario: String,
    val nombreUbicacion: String?
)

data class DatosInformeExpediente(
    val expediente: ExpedienteGarantia,
    val cliente: Cliente?,
    val producto: Producto?,
    val ubicacionActual: Ubicacion?,
    val eventos: List<EventoInformePdf>
)

internal fun puedeGenerarInformePdf(
    expediente: ExpedienteGarantia,
    usuarioId: String,
    rol: RolUsuario
): Boolean {
    if (usuarioId.isBlank() || expediente.estado.name != "CLOSED") return false

    return when (rol) {
        RolUsuario.ATENCION_CLIENTE,
        RolUsuario.RESPONSABLE -> true

        RolUsuario.TECNICO ->
            expediente.tecnicoAsignadoId == usuarioId
    }
}

internal fun nombreArchivoInformePdf(expedienteId: String): String {
    val idSeguro = expedienteId.replace(Regex("[^A-Za-z0-9_-]"), "_")
    return "ServiGarantia_Expediente_$idSeguro.pdf"
}