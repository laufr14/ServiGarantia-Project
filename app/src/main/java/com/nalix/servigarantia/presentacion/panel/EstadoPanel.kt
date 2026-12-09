package com.nalix.servigarantia.presentacion.panel

import com.nalix.servigarantia.dominio.modelo.Cliente
import com.nalix.servigarantia.dominio.modelo.ExpedienteGarantia
import com.nalix.servigarantia.dominio.modelo.ExpedienteSinActividad
import com.nalix.servigarantia.dominio.modelo.EventoGarantia
import com.nalix.servigarantia.dominio.modelo.Producto
import com.nalix.servigarantia.dominio.modelo.ResumenMetricas
import com.nalix.servigarantia.dominio.modelo.Ubicacion
import com.nalix.servigarantia.dominio.modelo.Usuario
import com.nalix.servigarantia.dominio.modelo.RolUsuario

data class IncidenciaReembolsoPanel(
    val expediente: ExpedienteGarantia,
    val eventoEscalado: EventoGarantia?
)

data class ActividadRecientePanel(
    val expediente: ExpedienteGarantia,
    val evento: EventoGarantia
)
data class EstadoPanel(
    val usuario: Usuario? = null,
    val cuentasDisponibles: List<Usuario> = emptyList(),
    val resumen: ResumenMetricas? = null,
    val expedientesAbiertos: Int? = null,
    val expedientesCerrados: Int? = null,
    val alertasSinActividad: List<ExpedienteSinActividad> = emptyList(),
    val casosRequierenAtencion: Int = 0,
    val expedientesRecientes: List<ExpedienteGarantia> = emptyList(),
    val trabajoAsignado: List<ExpedienteGarantia> = emptyList(),
    val clientes: List<Cliente> = emptyList(),
    val productos: List<Producto> = emptyList(),
    val ubicaciones: List<Ubicacion> = emptyList(),
    val expedientesClienteNotificado: List<ExpedienteGarantia> = emptyList(),
    val incidenciasReembolso: List<IncidenciaReembolsoPanel> = emptyList(),
    val casosEnEspera: List<ExpedienteGarantia> = emptyList(),
    val reembolsosPendientes: List<ExpedienteGarantia> = emptyList(),
    val colaTrabajoAtencion: List<ExpedienteGarantia> = emptyList(),
    val pendientesRecepcionFisica: Int = 0,
    val pendientesComunicacion: Int = 0,
    val actividadReciente: List<ActividadRecientePanel> = emptyList(),
    val cargando: Boolean = false,
    val error: String? = null
)
