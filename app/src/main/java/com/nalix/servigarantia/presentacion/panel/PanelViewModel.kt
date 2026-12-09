package com.nalix.servigarantia.presentacion.panel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nalix.servigarantia.dominio.casouso.ConsultarMetricasCasoUso
import com.nalix.servigarantia.dominio.casouso.RegistrarDevolucionYCierreCasoUso
import com.nalix.servigarantia.dominio.repositorio.RepositorioCliente
import com.nalix.servigarantia.dominio.repositorio.RepositorioGarantia
import com.nalix.servigarantia.dominio.repositorio.RepositorioProducto
import com.nalix.servigarantia.dominio.repositorio.RepositorioUbicacion
import com.nalix.servigarantia.dominio.repositorio.RepositorioUsuario
import com.nalix.servigarantia.dominio.modelo.EstadoGarantia
import com.nalix.servigarantia.dominio.modelo.ExpedienteGarantia
import com.nalix.servigarantia.dominio.modelo.ExpedienteSinActividad
import com.nalix.servigarantia.dominio.modelo.RolUsuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PanelViewModel(
    private val repositorioUsuario: RepositorioUsuario,
    private val repositorioGarantia: RepositorioGarantia,
    private val repositorioCliente: RepositorioCliente,
    private val repositorioProducto: RepositorioProducto,
    private val repositorioUbicacion: RepositorioUbicacion,
    private val consultarMetricasCasoUso: ConsultarMetricasCasoUso,
    private val registrarDevolucionYCierreCasoUso: RegistrarDevolucionYCierreCasoUso
) : ViewModel() {

    private companion object {
        const val UMBRAL_INACTIVIDAD_HORAS = 48L
        const val MILISEGUNDOS_POR_HORA = 3_600_000L
    }

    private val _estado = MutableStateFlow(EstadoPanel())

    val estado: StateFlow<EstadoPanel> = _estado.asStateFlow()

    fun cargarPanel(usuarioId: String, rol: RolUsuario?) {
        if (_estado.value.cargando) return

        _estado.value = _estado.value.copy(
            cargando = true,
            error = null
        )

        viewModelScope.launch {
            try {
                val usuario = runCatching {
                    repositorioUsuario.obtenerUsuario(usuarioId).getOrNull()
                }.getOrNull()
                val cuentasDisponibles = RolUsuario.entries.flatMap { rolCuenta ->
                    repositorioUsuario.obtenerUsuariosPorRol(rolCuenta).getOrDefault(emptyList())
                }

                val resultadoExpedientes = when (rol) {
                    RolUsuario.TECNICO ->
                        repositorioGarantia.obtenerExpedientesAsignadosATecnico(usuarioId)

                    RolUsuario.ATENCION_CLIENTE ->
                        repositorioGarantia.obtenerExpedientesPorEstados(
                            setOf(
                                EstadoGarantia.RECEIVED,
                                EstadoGarantia.UNDER_REVIEW,
                                EstadoGarantia.APPROVED,
                                EstadoGarantia.REJECTED,
                                EstadoGarantia.SENT_TO_SERVICE,
                                EstadoGarantia.REPAIRED,
                                EstadoGarantia.REPLACED,
                                EstadoGarantia.REFUND_PENDING,
                                EstadoGarantia.REFUND_COMPLETED,
                                EstadoGarantia.REFUND_INCIDENT,
                                EstadoGarantia.REPLACEMENT_PENDING,
                                EstadoGarantia.WAITING,
                                EstadoGarantia.RETURNED_TO_STORE,
                                EstadoGarantia.CUSTOMER_NOTIFIED,
                                EstadoGarantia.CLOSED
                            )
                        )

                    RolUsuario.RESPONSABLE ->
                        repositorioGarantia.obtenerExpedientesPorEstados(
                            setOf(
                                EstadoGarantia.REFUND_INCIDENT,
                                EstadoGarantia.WAITING,
                                EstadoGarantia.REFUND_PENDING
                            )
                        )

                    null -> null
                }
                val expedientes = resultadoExpedientes?.getOrElse { throw it }.orEmpty()

                val clientes = runCatching {
                    repositorioCliente.obtenerClientes().getOrDefault(emptyList())
                }.getOrDefault(emptyList())

                val productos = runCatching {
                    repositorioProducto.obtenerProductos().getOrDefault(emptyList())
                }.getOrDefault(emptyList())

                val ubicaciones = runCatching {
                    repositorioUbicacion.obtenerUbicaciones().getOrDefault(emptyList())
                }.getOrDefault(emptyList())

                val expedientesParaContadores = if (rol == RolUsuario.ATENCION_CLIENTE) {
                    repositorioGarantia.obtenerExpedientes().getOrElse { throw it }
                } else {
                    emptyList()
                }

                val eventosIncidencia = if (
                    rol in setOf(
                        RolUsuario.ATENCION_CLIENTE,
                        RolUsuario.TECNICO,
                        RolUsuario.RESPONSABLE
                    )
                ) {
                    repositorioGarantia
                        .obtenerEventosPorEstado(EstadoGarantia.REFUND_INCIDENT)
                        .getOrElse { throw it }
                } else {
                    emptyList()
                }

                val eventoIncidenciaPorExpediente = eventosIncidencia
                    .groupBy { it.first }
                    .mapValues { (_, eventos) ->
                        eventos.maxByOrNull { it.second.fechaHora }?.second
                    }

                val incidenciasReembolso = expedientes
                    .filter { it.estado == EstadoGarantia.REFUND_INCIDENT }
                    .mapNotNull { expediente ->
                        val evento = eventoIncidenciaPorExpediente[expediente.id]
                        if (rol == RolUsuario.TECNICO && evento?.usuarioId != usuarioId) {
                            null
                        } else {
                            IncidenciaReembolsoPanel(expediente, evento)
                        }
                    }
                    .sortedByDescending {
                        it.eventoEscalado?.fechaHora
                            ?.takeIf { fecha -> fecha > 0L }
                            ?: it.expediente.fechaActualizacion
                    }

                val colaTrabajoAtencion = if (rol == RolUsuario.ATENCION_CLIENTE) {
                    expedientes
                        .filter { it.estado in setOf(
                            EstadoGarantia.RECEIVED,
                            EstadoGarantia.UNDER_REVIEW,
                            EstadoGarantia.APPROVED,
                            EstadoGarantia.SENT_TO_SERVICE,
                            EstadoGarantia.REPAIRED,
                            EstadoGarantia.REPLACED,
                            EstadoGarantia.RETURNED_TO_STORE,
                            EstadoGarantia.CUSTOMER_NOTIFIED,
                            EstadoGarantia.REPLACEMENT_PENDING,
                            EstadoGarantia.REFUND_PENDING,
                            EstadoGarantia.REFUND_COMPLETED,
                            EstadoGarantia.REFUND_INCIDENT,
                            EstadoGarantia.REJECTED
                        ) }
                        .sortedByDescending { it.fechaActualizacion }
                } else {
                    emptyList()
                }

                val actividadReciente = if (rol == RolUsuario.ATENCION_CLIENTE) {
                    val expedientesPorId = expedientesParaContadores.associateBy { it.id }
                    repositorioGarantia
                        .obtenerEventosRecientes(8)
                        .getOrElse { throw it }
                        .mapNotNull { (expedienteId, evento) ->
                            expedientesPorId[expedienteId]?.let {
                                ActividadRecientePanel(it, evento)
                            }
                        }
                } else {
                    emptyList()
                }

                val resumen = if (rol == RolUsuario.RESPONSABLE) {
                    runCatching {
                        consultarMetricasCasoUso(usuarioId).getOrNull()
                    }.getOrNull()
                } else {
                    null
                }

                val ahora = System.currentTimeMillis()
                val alertasSinActividad = when (rol) {
                    RolUsuario.ATENCION_CLIENTE -> calcularAlertasSinActividad(
                        expedientes = expedientes,
                        ahora = ahora
                    )

                    RolUsuario.RESPONSABLE -> resumen?.expedientesSinActividad.orEmpty()
                    RolUsuario.TECNICO, null -> emptyList()
                }

                val trabajoAsignado = if (rol == RolUsuario.TECNICO) {
                    expedientes
                        .filter {
                            it.estado in setOf(
                                EstadoGarantia.RECEIVED_BY_SERVICE,
                                EstadoGarantia.DIAGNOSIS,
                                EstadoGarantia.IN_REPAIR,
                                EstadoGarantia.WAITING
                            )
                        }
                        .sortedWith(
                            compareBy<ExpedienteGarantia> {
                                when (it.prioridad.lowercase()) {
                                    "alta" -> 0
                                    "media" -> 1
                                    else -> 2
                                }
                            }.thenBy { it.fechaActualizacion }
                        )
                } else {
                    emptyList()
                }

                val casosRequierenAtencion = expedientes.count {
                    it.estado != EstadoGarantia.CLOSED
                }

                _estado.value = EstadoPanel(
                    usuario = usuario,
                    cuentasDisponibles = cuentasDisponibles.distinctBy { it.id },
                    resumen = resumen,
                    expedientesAbiertos = if (rol == RolUsuario.ATENCION_CLIENTE) {
                        expedientesParaContadores.count {
                            it.estado != EstadoGarantia.CLOSED
                        }
                    } else {
                        null
                    },
                    expedientesCerrados = if (rol == RolUsuario.ATENCION_CLIENTE) {
                        expedientesParaContadores.count {
                            it.estado == EstadoGarantia.CLOSED
                        }
                    } else {
                        null
                    },
                    alertasSinActividad = alertasSinActividad,
                    casosRequierenAtencion = casosRequierenAtencion,
                    expedientesRecientes = expedientes
                        .sortedByDescending { it.fechaActualizacion }
                        .take(5),
                    trabajoAsignado = trabajoAsignado,
                    clientes = clientes,
                    productos = productos,
                    ubicaciones = ubicaciones,
                    expedientesClienteNotificado = if (
                        rol == RolUsuario.ATENCION_CLIENTE
                    ) {
                        expedientes
                            .filter { it.estado == EstadoGarantia.CUSTOMER_NOTIFIED }
                            .sortedByDescending { it.fechaActualizacion }
                    } else {
                        emptyList()
                    },
                    colaTrabajoAtencion = colaTrabajoAtencion,
                    pendientesRecepcionFisica = if (rol == RolUsuario.ATENCION_CLIENTE) {
                        expedientes.count {
                            it.estado == EstadoGarantia.SENT_TO_SERVICE
                        }
                    } else 0,
                    pendientesComunicacion = if (rol == RolUsuario.ATENCION_CLIENTE) {
                        expedientes.count {
                            it.estado in setOf(
                                EstadoGarantia.REJECTED,
                                EstadoGarantia.REPLACED,
                                EstadoGarantia.RETURNED_TO_STORE
                            )
                        }
                    } else 0,
                    actividadReciente = actividadReciente,
                    incidenciasReembolso = incidenciasReembolso,
                    casosEnEspera = expedientes.filter {
                        it.estado == EstadoGarantia.WAITING
                    }.sortedByDescending { it.fechaActualizacion },
                    reembolsosPendientes = expedientes.filter {
                        it.estado == EstadoGarantia.REFUND_PENDING
                    }.sortedByDescending { it.fechaActualizacion },
                    cargando = false,
                    error = null
                )
            } catch (excepcion: Exception) {
                _estado.value = _estado.value.copy(
                    cargando = false,
                    error = excepcion.message
                        ?: "Se ha producido un error inesperado al cargar el panel."
                )
            }
        }
    }

    fun recargar(usuarioId: String, rol: RolUsuario?) {
        _estado.value = EstadoPanel()
        cargarPanel(usuarioId, rol)
    }

    fun resolverIncidenciaReembolso(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        reembolsoCompletado: Boolean,
        observacion: String,
        alCompletar: () -> Unit
    ) {
        if (_estado.value.cargando) return

        _estado.value = _estado.value.copy(cargando = true, error = null)
        viewModelScope.launch {
            registrarDevolucionYCierreCasoUso.resolverIncidenciaReembolso(
                expediente = expediente,
                usuarioId = usuarioId,
                rolUsuario = RolUsuario.RESPONSABLE,
                reembolsoCompletado = reembolsoCompletado,
                observacion = observacion
            ).onSuccess {
                _estado.value = _estado.value.copy(cargando = false, error = null)
                alCompletar()
                cargarPanel(usuarioId, RolUsuario.RESPONSABLE)
            }.onFailure { excepcion ->
                _estado.value = _estado.value.copy(
                    cargando = false,
                    error = excepcion.message
                        ?: "No se ha podido resolver la incidencia del reembolso."
                )
            }
        }
    }

    private fun calcularAlertasSinActividad(
        expedientes: List<ExpedienteGarantia>,
        ahora: Long
    ): List<ExpedienteSinActividad> {
        val umbralMilisegundos = UMBRAL_INACTIVIDAD_HORAS * MILISEGUNDOS_POR_HORA

        return expedientes.mapNotNull { expediente ->
            if (expediente.estado == EstadoGarantia.CLOSED || expediente.fechaActualizacion <= 0L) {
                return@mapNotNull null
            }

            val transcurrido = (ahora - expediente.fechaActualizacion).coerceAtLeast(0L)
            if (transcurrido <= umbralMilisegundos) {
                return@mapNotNull null
            }

            ExpedienteSinActividad(
                expediente = expediente,
                fechaUltimoEvento = expediente.fechaActualizacion,
                horasSinActividad = transcurrido / MILISEGUNDOS_POR_HORA
            )
        }.sortedByDescending { it.horasSinActividad }
    }
}
