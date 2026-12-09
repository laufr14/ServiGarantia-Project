package com.nalix.servigarantia.presentacion.panel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nalix.servigarantia.R
import com.nalix.servigarantia.dominio.modelo.Cliente
import com.nalix.servigarantia.dominio.modelo.EstadoGarantia
import com.nalix.servigarantia.dominio.modelo.EventoGarantia
import com.nalix.servigarantia.dominio.modelo.ExpedienteGarantia
import com.nalix.servigarantia.dominio.modelo.MotivoIncidenciaReembolso
import com.nalix.servigarantia.dominio.modelo.MotivoEspera
import com.nalix.servigarantia.dominio.modelo.Producto
import com.nalix.servigarantia.dominio.modelo.RolUsuario
import com.nalix.servigarantia.dominio.modelo.Usuario
import com.nalix.servigarantia.dominio.modelo.Ubicacion
import com.nalix.servigarantia.ui.componentes.EtiquetaEstadoGarantia
import com.nalix.servigarantia.ui.componentes.BotonServi
import com.nalix.servigarantia.presentacion.panel.ActividadRecientePanel
import com.nalix.servigarantia.ui.componentes.nombreEstadoGarantia
import com.nalix.servigarantia.ui.theme.AmbarContenedor
import com.nalix.servigarantia.ui.theme.AmbarSobreContenedor
import com.nalix.servigarantia.ui.theme.FormaContenedorIcono
import com.nalix.servigarantia.ui.theme.FormaEtiqueta
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun PantallaPanel(
    viewModel: PanelViewModel,
    usuarioId: String,
    rol: RolUsuario?,
    alGestionarGarantias: () -> Unit,
    alVerMetricas: () -> Unit,
    alVerDetalleGarantia: (String) -> Unit,
    alContinuarIntervencion: (String) -> Unit,
    alCerrarSesion: () -> Unit,
    alCambiarCuenta: suspend (String, String) -> Result<Usuario>
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val colores = MaterialTheme.colorScheme
    val lifecycleOwner = LocalLifecycleOwner.current
    var incidenciaSeleccionada by remember { mutableStateOf<ExpedienteGarantia?>(null) }
    var reembolsoCompletado by remember { mutableStateOf(false) }
    var observacionIncidencia by remember { mutableStateOf("") }

    DisposableEffect(lifecycleOwner, usuarioId, rol) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && usuarioId.isNotBlank()) {
                viewModel.cargarPanel(usuarioId, rol)
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Scaffold(
        containerColor = colores.background
    ) { paddingValues ->
        when {
            estado.cargando && (rol == RolUsuario.TECNICO || estado.resumen == null) -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            estado.error != null && (rol == RolUsuario.TECNICO || estado.resumen == null) -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    TarjetaSimple {
                        Text(
                            text = "No se ha podido cargar el panel",
                            style = MaterialTheme.typography.titleMedium,
                            color = colores.onSurface,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = estado.error.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colores.onSurfaceVariant
                        )
                    }
                }
            }

            else -> {
                val resumen = estado.resumen
                val usuario = estado.usuario
                val nombreUsuario = usuario?.nombre?.takeIf { it.isNotBlank() } ?: "Usuario"
                val iniciales = iniciales(nombreUsuario)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(
                        start = 22.dp,
                        end = 22.dp,
                        top = 26.dp,
                        bottom = 112.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (rol == RolUsuario.TECNICO) {
                        val trabajo = estado.trabajoAsignado
                        item {
                            EncabezadoTrabajoTecnico(
                                nombre = usuario?.nombre.orEmpty(),
                                usuario = usuario,
                                rol = rol,
                                cuentasDisponibles = estado.cuentasDisponibles,
                                alCerrarSesion = alCerrarSesion,
                                alCambiarCuenta = alCambiarCuenta
                            )
                        }
                        item {
                            EncabezadoSeccion(
                                titulo = "Trabajo actual",
                                accion = "${trabajo.size} asignados",
                                accionColor = colores.primary
                            )
                        }
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                TarjetaMetrica(
                                    valor = trabajo.count {
                                        it.estado == EstadoGarantia.RECEIVED_BY_SERVICE
                                    }.toString(),
                                    etiqueta = "Pendientes de diagnóstico",
                                    icono = Icons.Default.AccessTime,
                                    colorIcono = colores.primary,
                                    colorFondoIcono = colores.primaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TarjetaMetrica(
                                    valor = trabajo.count {
                                        it.estado == EstadoGarantia.IN_REPAIR
                                    }.toString(),
                                    etiqueta = "En reparación",
                                    icono = Icons.Default.VerifiedUser,
                                    colorIcono = colores.tertiary,
                                    colorFondoIcono = colores.tertiaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        if (trabajo.isEmpty()) {
                            item {
                                TarjetaSimple {
                                    Text(
                                        text = "No tienes expedientes asignados.",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colores.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Cuando se te asigne un expediente, aparecerá aquí.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colores.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            items(trabajo, key = { "tecnico-${it.id}" }) { expediente ->
                                TarjetaTrabajoTecnico(
                                    expediente = expediente,
                                    producto = estado.productos.firstOrNull {
                                        it.id == expediente.productoId
                                    },
                                    ubicacion = estado.ubicaciones.firstOrNull {
                                        it.id == expediente.ubicacionActualId
                                    },
                                    alContinuar = {
                                        alContinuarIntervencion(expediente.id)
                                    }
                                )
                            }
                        }

                        item {
                            EncabezadoSeccion(
                                titulo = "Incidencias escaladas",
                                accion = estado.incidenciasReembolso.size.toString(),
                                accionColor = colores.onSurfaceVariant
                            )
                        }
                        if (estado.incidenciasReembolso.isEmpty()) {
                            item {
                                TarjetaSimple {
                                    Text(
                                        "No tienes incidencias pendientes de revisión.",
                                        modifier = Modifier.align(Alignment.CenterHorizontally),
                                        color = colores.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            items(
                                estado.incidenciasReembolso,
                                key = { "incidencia-tecnico-${it.expediente.id}" }
                            ) { incidencia ->
                                TarjetaCasoSupervision(
                                    expediente = incidencia.expediente,
                                    clientes = estado.clientes,
                                    productos = estado.productos,
                                    detalle = "Consulta de incidencia escalada al Responsable.",
                                    textoAccion = null,
                                    eventoIncidencia = incidencia.eventoEscalado,
                                    alPulsar = { alVerDetalleGarantia(incidencia.expediente.id) }
                                )
                            }
                        }
                    } else {
                    item {
                        EncabezadoDashboard(
                            nombreUsuario = nombreUsuario,
                            iniciales = iniciales,
                            rol = rol,
                            usuario = usuario,
                            cuentasDisponibles = estado.cuentasDisponibles,
                            alCerrarSesion = alCerrarSesion,
                            alCambiarCuenta = alCambiarCuenta
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            TarjetaMetrica(
                                valor = if (rol == RolUsuario.RESPONSABLE) {
                                    resumen?.totalExpedientes?.toString() ?: "—"
                                } else {
                                    resumen?.expedientesAbiertos?.toString()
                                        ?: estado.expedientesAbiertos?.toString()
                                        ?: "—"
                                },
                                etiqueta = if (rol == RolUsuario.RESPONSABLE) {
                                    "Expedientes totales"
                                } else {
                                    "Expedientes abiertos"
                                },
                                icono = Icons.Default.AccessTime,
                                colorIcono = colores.primary,
                                colorFondoIcono = colores.primaryContainer,
                                modifier = Modifier.weight(1f)
                            )

                            TarjetaMetrica(
                                valor = if (rol == RolUsuario.RESPONSABLE) {
                                    resumen?.expedientesAbiertos?.toString() ?: "—"
                                } else {
                                    resumen?.expedientesCerrados?.toString()
                                        ?: estado.expedientesCerrados?.toString()
                                        ?: "—"
                                },
                                etiqueta = if (rol == RolUsuario.RESPONSABLE) {
                                    "Expedientes abiertos"
                                } else {
                                    "Expedientes cerrados"
                                },
                                icono = Icons.Default.CheckCircle,
                                colorIcono = colores.tertiary,
                                colorFondoIcono = colores.tertiaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (rol == RolUsuario.ATENCION_CLIENTE) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                TarjetaMetrica(
                                    valor = estado.pendientesRecepcionFisica.toString(),
                                    etiqueta = "Pendientes de recepción física",
                                    icono = Icons.Default.AccessTime,
                                    colorIcono = colores.primary,
                                    colorFondoIcono = colores.primaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TarjetaMetrica(
                                    valor = estado.pendientesComunicacion.toString(),
                                    etiqueta = "Pendientes de comunicación",
                                    icono = Icons.Default.Warning,
                                    colorIcono = colores.tertiary,
                                    colorFondoIcono = colores.tertiaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        item {
                            TarjetaMetrica(
                                valor = estado.reembolsosPendientes.size.toString(),
                                etiqueta = "Reembolsos pendientes",
                                icono = Icons.Default.CheckCircle,
                                colorIcono = colores.primary,
                                colorFondoIcono = colores.primaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else if (rol == RolUsuario.RESPONSABLE) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                TarjetaMetrica(
                                    valor = resumen?.expedientesCerrados?.toString() ?: "—",
                                    etiqueta = "Expedientes cerrados",
                                    icono = Icons.Default.CheckCircle,
                                    colorIcono = colores.tertiary,
                                    colorFondoIcono = colores.tertiaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TarjetaMetrica(
                                    valor = estado.casosRequierenAtencion.toString(),
                                    etiqueta = "Requieren atención",
                                    icono = Icons.Default.Warning,
                                    colorIcono = colores.error,
                                    colorFondoIcono = colores.errorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    if (rol == RolUsuario.RESPONSABLE) {
                        item {
                            EncabezadoSeccion(
                                titulo = "Incidencias de reembolso",
                                accion = estado.incidenciasReembolso.size.toString(),
                                accionColor = if (estado.incidenciasReembolso.isEmpty()) {
                                    colores.onSurfaceVariant
                                } else {
                                    colores.error
                                }
                            )
                            Text(
                                text = "Casos que requieren supervisión del Responsable.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colores.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }

                        if (estado.incidenciasReembolso.isEmpty()) {
                            item {
                                TarjetaSimple {
                                    Text(
                                        "Sin incidencias pendientes de resolución.",
                                        modifier = Modifier.align(Alignment.CenterHorizontally),
                                        color = colores.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            items(
                                items = estado.incidenciasReembolso,
                                key = { "incidencia-reembolso-${it.expediente.id}" }
                            ) { incidencia ->
                                TarjetaCasoSupervision(
                                    expediente = incidencia.expediente,
                                    clientes = estado.clientes,
                                    productos = estado.productos,
                                    detalle = null,
                                    eventoIncidencia = incidencia.eventoEscalado,
                                    textoAccion = "Resolver incidencia",
                                    alPulsar = {
                                        alVerDetalleGarantia(incidencia.expediente.id)
                                    },
                                    alPulsarAccion = {
                                        reembolsoCompletado = false
                                        observacionIncidencia = ""
                                        incidenciaSeleccionada = incidencia.expediente
                                    }
                                )
                            }
                        }

                        item {
                            EncabezadoSeccion(
                                titulo = "Casos en espera",
                                accion = estado.casosEnEspera.size.toString(),
                                accionColor = if (estado.casosEnEspera.isEmpty()) {
                                    colores.onSurfaceVariant
                                } else {
                                    colores.tertiary
                                }
                            )
                        }

                        if (estado.casosEnEspera.isEmpty()) {
                            item {
                                TarjetaSimple {
                                    Text(
                                        "No hay casos en espera.",
                                        modifier = Modifier.align(Alignment.CenterHorizontally),
                                        color = colores.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            items(
                                items = estado.casosEnEspera,
                                key = { "espera-responsable-${it.id}" }
                            ) { expediente ->
                                TarjetaCasoSupervision(
                                    expediente = expediente,
                                    clientes = estado.clientes,
                                    productos = estado.productos,
                                    detalle = "${etiquetaMotivoResponsable(expediente.motivoEspera)} · ${expediente.observacionEspera.orEmpty()}"
                                        .trimEnd(' ', '·'),
                                    textoAccion = null,
                                    alPulsar = { alVerDetalleGarantia(expediente.id) }
                                )
                            }
                        }

                        item {
                            EncabezadoSeccion(
                                titulo = "Reembolsos pendientes",
                                accion = estado.reembolsosPendientes.size.toString(),
                                accionColor = if (estado.reembolsosPendientes.isEmpty()) {
                                    colores.onSurfaceVariant
                                } else {
                                    colores.tertiary
                                }
                            )
                        }

                        if (estado.reembolsosPendientes.isEmpty()) {
                            item {
                                TarjetaSimple {
                                    Text(
                                        "No hay reembolsos pendientes.",
                                        modifier = Modifier.align(Alignment.CenterHorizontally),
                                        color = colores.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            items(
                                items = estado.reembolsosPendientes,
                                key = { "reembolso-pendiente-${it.id}" }
                            ) { expediente ->
                                TarjetaCasoSupervision(
                                    expediente = expediente,
                                    clientes = estado.clientes,
                                    productos = estado.productos,
                                    detalle = null,
                                    textoAccion = null,
                                    alPulsar = { alVerDetalleGarantia(expediente.id) }
                                )
                            }
                        }
                    }

                    item {
                        if (rol == RolUsuario.RESPONSABLE) {
                            AccionRapida(
                                titulo = "Buscar expedientes",
                                descripcion = "Ver todos los casos",
                                icono = Icons.Default.Search,
                                alPulsar = alGestionarGarantias,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (rol == RolUsuario.ATENCION_CLIENTE) {
                    item {
                        EncabezadoSeccion(
                            titulo = "Cola de trabajo",
                            accion = "${estado.colaTrabajoAtencion.size} casos",
                            accionColor = colores.primary
                        )
                    }
                    if (estado.colaTrabajoAtencion.isEmpty()) {
                        item {
                            TarjetaSimple {
                                Text(
                                    "No hay expedientes que requieran seguimiento.",
                                    modifier = Modifier.align(Alignment.CenterHorizontally),
                                    color = colores.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(estado.colaTrabajoAtencion, key = { "cola-atencion-${it.id}" }) { expediente ->
                            val incidencia = estado.incidenciasReembolso
                                .firstOrNull { it.expediente.id == expediente.id }
                            val alerta = estado.alertasSinActividad.firstOrNull { it.expediente.id == expediente.id }
                            TarjetaCasoSupervision(
                                expediente = expediente,
                                clientes = estado.clientes,
                                productos = estado.productos,
                                detalle = buildString {
                                    alerta?.let { append("Sin actividad: ${it.horasSinActividad} h · ") }
                                    append(
                                        if (incidencia != null) {
                                            "Incidencia escalada · seguimiento del Responsable"
                                        } else {
                                            siguienteActuacionAtencion(expediente.estado)
                                        }
                                    )
                                },
                                textoAccion = null,
                                eventoIncidencia = incidencia?.eventoEscalado,
                                alPulsar = { alVerDetalleGarantia(expediente.id) }
                            )
                        }
                    }

                    item {
                        EncabezadoSeccion(
                            titulo = "Actividad reciente",
                            accion = "${estado.actividadReciente.size} actuaciones",
                            accionColor = colores.primary
                        )
                    }
                    if (estado.actividadReciente.isEmpty()) {
                        item {
                            TarjetaSimple {
                                Text(
                                    "Todavía no hay actuaciones recientes.",
                                    modifier = Modifier.align(Alignment.CenterHorizontally),
                                    color = colores.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(estado.actividadReciente, key = { "actividad-${it.expediente.id}-${it.evento.id}" }) { actividad ->
                            TarjetaActividadReciente(
                                actividad = actividad,
                                productos = estado.productos,
                                cuentas = estado.cuentasDisponibles + listOfNotNull(estado.usuario),
                                alPulsar = { alVerDetalleGarantia(actividad.expediente.id) }
                            )
                        }
                    }

                    }

                    if (rol == RolUsuario.RESPONSABLE) {
                        item {
                            AccionAncha(
                                titulo = "Ver métricas completas",
                                descripcion = "Consultar tiempos, actividad y expedientes pendientes",
                                icono = Icons.Default.VerifiedUser,
                                alPulsar = alVerMetricas
                            )
                        }
                    }
                    }
                }
            }
        }
    }

    incidenciaSeleccionada?.let { expediente ->
        val producto = estado.productos.firstOrNull { it.id == expediente.productoId }
        val cliente = estado.clientes.firstOrNull { it.id == expediente.clienteId }
        val nombreProducto = producto?.nombreVisible() ?: "Producto sin identificar"
        AlertDialog(
            onDismissRequest = {
                if (!estado.cargando) incidenciaSeleccionada = null
            },
            title = { Text("Resolver incidencia de reembolso") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 430.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = colores.surfaceVariant
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                nombreProducto,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colores.onSurfaceVariant
                            )
                            Text(
                                cliente?.nombre ?: "Cliente no disponible",
                                style = MaterialTheme.typography.bodySmall,
                                color = colores.onSurfaceVariant
                            )
                            Text(
                                "Expediente · ${referenciaExpediente(expediente.id)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colores.onSurfaceVariant
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            "Decisión del Responsable",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Selecciona cómo debe continuar la gestión administrativa.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colores.onSurfaceVariant
                        )
                    }
                    OpcionResolucionReembolso(
                        titulo = "Reanudar la gestión",
                        descripcion = "Devuelve el expediente a Atención al cliente.",
                        resultado = "Estado siguiente · Reembolso pendiente",
                        seleccionada = !reembolsoCompletado,
                        habilitada = !estado.cargando,
                        alSeleccionar = { reembolsoCompletado = false }
                    )
                    OpcionResolucionReembolso(
                        titulo = "Marcar como completado",
                        descripcion = "La gestión administrativa se considera terminada.",
                        resultado = "Estado siguiente · Reembolso completado",
                        seleccionada = reembolsoCompletado,
                        habilitada = !estado.cargando,
                        alSeleccionar = { reembolsoCompletado = true }
                    )
                    OutlinedTextField(
                        value = observacionIncidencia,
                        onValueChange = { observacionIncidencia = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Observación de resolución *") },
                        placeholder = { Text("Explica brevemente la decisión") },
                        supportingText = {
                            Text("El registro no ejecuta un pago ni una transferencia.")
                        },
                        minLines = 3,
                        enabled = !estado.cargando
                    )
                    estado.error?.let { error ->
                        Text(
                            text = error,
                            color = colores.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resolverIncidenciaReembolso(
                            expediente = expediente,
                            usuarioId = usuarioId,
                            reembolsoCompletado = reembolsoCompletado,
                            observacion = observacionIncidencia.trim()
                        ) {
                            incidenciaSeleccionada = null
                            observacionIncidencia = ""
                        }
                    },
                    enabled = !estado.cargando && observacionIncidencia.isNotBlank()
                ) {
                    Text(
                        when {
                            estado.cargando -> "Registrando…"
                            reembolsoCompletado -> "Marcar reembolso completado"
                            else -> "Reanudar gestión"
                        }
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { incidenciaSeleccionada = null },
                    enabled = !estado.cargando
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun OpcionResolucionReembolso(
    titulo: String,
    descripcion: String,
    resultado: String,
    seleccionada: Boolean,
    habilitada: Boolean,
    alSeleccionar: () -> Unit
) {
    val colores = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(enabled = habilitada, onClick = alSeleccionar),
        shape = MaterialTheme.shapes.large,
        color = if (seleccionada) colores.primaryContainer else colores.surface,
        border = BorderStroke(
            1.dp,
            if (seleccionada) colores.primary else colores.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = seleccionada,
                onClick = alSeleccionar,
                enabled = habilitada
            )
            Column(
                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    titulo,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colores.onSurface
                )
                Text(
                    descripcion,
                    style = MaterialTheme.typography.bodySmall,
                    color = colores.onSurfaceVariant
                )
                Text(
                    resultado,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (seleccionada) colores.primary else colores.onSurfaceVariant
                )
            }
        }
    }
}

private fun referenciaExpediente(id: String): String =
    id.takeLast(8).uppercase().let { "…$it" }

private fun siguienteActuacionAtencion(estado: EstadoGarantia): String = when (estado) {
    EstadoGarantia.RECEIVED -> "Iniciar revisión"
    EstadoGarantia.UNDER_REVIEW -> "Resolver revisión"
    EstadoGarantia.APPROVED -> "Enviar al servicio técnico"
    EstadoGarantia.SENT_TO_SERVICE -> "Pendiente de recepción física en SAT"
    EstadoGarantia.REPAIRED, EstadoGarantia.REFUND_COMPLETED -> "Enviar producto a tienda"
    EstadoGarantia.REJECTED, EstadoGarantia.REPLACED, EstadoGarantia.RETURNED_TO_STORE ->
        "Registrar comunicación con el cliente"
    EstadoGarantia.CUSTOMER_NOTIFIED -> "Cerrar expediente"
    EstadoGarantia.REPLACEMENT_PENDING -> "Completar sustitución"
    EstadoGarantia.REFUND_PENDING -> "Registrar reembolso"
    EstadoGarantia.REFUND_INCIDENT -> "Seguimiento del Responsable"
    else -> "Consultar expediente"
}

@Composable
private fun TarjetaActividadReciente(
    actividad: ActividadRecientePanel,
    productos: List<Producto>,
    cuentas: List<Usuario>,
    alPulsar: () -> Unit
) {
    val colores = MaterialTheme.colorScheme
    val producto = productos.firstOrNull { it.id == actividad.expediente.productoId }
    val actor = cuentas.firstOrNull { it.id == actividad.evento.usuarioId }?.nombre ?: "Usuario"
    val actuacion = nombreActuacionActividadReciente(actividad.evento.tipoActuacion)

    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = alPulsar),
        shape = MaterialTheme.shapes.large,
        color = colores.surface,
        border = BorderStroke(1.dp, colores.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(actuacion, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                "${producto?.nombreVisible() ?: "Producto sin identificar"} · ${actividad.expediente.id}",
                style = MaterialTheme.typography.bodySmall,
                color = colores.onSurfaceVariant
            )
            Text(
                "$actor · ${formatearFecha(actividad.evento.fechaHora)}",
                style = MaterialTheme.typography.bodySmall,
                color = colores.onSurfaceVariant
            )
            actividad.evento.estadoAnterior?.let { anterior ->
                Text(
                    "${nombreEstadoGarantia(anterior)} → ${nombreEstadoGarantia(actividad.evento.estado)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colores.primary
                )
            }
        }
    }
}

/** Traduce en pantalla los códigos nuevos y los títulos históricos de Firestore. */
private fun nombreActuacionActividadReciente(tipoActuacion: String?): String {
    val clave = tipoActuacion
        ?.trim()
        ?.replace('_', ' ')
        ?.lowercase(Locale.forLanguageTag("es-ES"))
        ?.replace(Regex("\\s+"), " ")
        ?: return "Actualización de expediente"

    return when (clave) {
        "refund incident resolved" -> "Incidencia de reembolso resuelta"
        "refund incident reported", "refund incident registered" ->
            "Incidencia de reembolso registrada"
        "refund pending" -> "Reembolso pendiente"
        "derivacion reembolso", "derivación reembolso", "derivacion a reembolso",
        "derivación a reembolso" -> "Derivación a reembolso"
        "diagnostico", "diagnóstico" -> "Diagnóstico"
        "state changed", "cambio de estado" -> "Cambio de estado"
        "inicio reparacion", "repair started", "repair start" -> "Inicio de reparación"
        "reparacion completada", "repair completed" -> "Reparación completada"
        "sustitucion pendiente", "replacement pending" -> "Sustitución pendiente"
        "sustitucion completada", "replacement completed" -> "Sustitución completada"
        "inicio espera", "wait started", "waiting started" -> "Inicio de espera"
        "fin espera", "wait ended", "waiting ended" -> "Fin de espera"
        "reembolso completado", "refund completed" -> "Reembolso completado"
        "sustitucion gestionada", "replacement managed" -> "Sustitución gestionada"
        "devolucion a tienda", "returned to store", "return to store" ->
            "Devolución a tienda"
        "cliente notificado", "customer notified" -> "Cliente notificado"
        "expediente cerrado", "case closed" -> "Expediente cerrado"
        "actuacion tecnica", "technical action" -> "Actuación técnica"
        else -> clave.replaceFirstChar { it.titlecase(Locale.forLanguageTag("es-ES")) }
    }
}

@Composable
private fun EncabezadoTrabajoTecnico(
    nombre: String,
    usuario: Usuario?,
    rol: RolUsuario?,
    cuentasDisponibles: List<Usuario>,
    alCerrarSesion: () -> Unit,
    alCambiarCuenta: suspend (String, String) -> Result<Usuario>
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ImagenPerfil(rol = rol, modifier = Modifier.size(56.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Mi trabajo",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Consulta tus tareas y continúa donde lo dejaste.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (nombre.isNotBlank()) {
                Text(
                    text = nombre,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        AccesoCuenta(
            usuario = usuario,
            rol = rol,
            cuentasDisponibles = cuentasDisponibles,
            alCerrarSesion = alCerrarSesion,
            alCambiarCuenta = alCambiarCuenta
        )
    }
}

@Composable
private fun TarjetaTrabajoTecnico(
    expediente: ExpedienteGarantia,
    producto: Producto?,
    ubicacion: Ubicacion?,
    alContinuar: () -> Unit
) {
    TarjetaSimple {
        Text(
            text = producto?.nombreVisible() ?: "Producto sin identificar",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = expediente.id,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        EtiquetaEstadoGarantia(estado = expediente.estado, compacta = true)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = expediente.descripcion.ifBlank { "Sin descripción del problema." },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Prioridad ${expediente.prioridad} · ${ubicacion?.nombre ?: "Ubicación sin registrar"}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "Actualizado ${formatearFecha(expediente.fechaActualizacion)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        BotonServi(
            texto = "Continuar intervención",
            alPulsar = alContinuar,
            modifier = Modifier.fillMaxWidth(),
            icono = { Icon(Icons.Default.KeyboardArrowRight, contentDescription = null) }
        )
    }
}

@Composable
private fun TarjetaCasoSupervision(
    expediente: ExpedienteGarantia,
    clientes: List<Cliente>,
    productos: List<Producto>,
    detalle: String?,
    textoAccion: String?,
    eventoIncidencia: EventoGarantia? = null,
    alPulsar: () -> Unit,
    alPulsarAccion: () -> Unit = {}
) {
    val colores = MaterialTheme.colorScheme
    val producto = productos.firstOrNull { it.id == expediente.productoId }
    val cliente = clientes.firstOrNull { it.id == expediente.clienteId }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = alPulsar),
        shape = MaterialTheme.shapes.large,
        color = colores.surface,
        border = BorderStroke(1.dp, colores.outlineVariant),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = producto?.nombreVisible() ?: expediente.productoId,
                        style = MaterialTheme.typography.titleSmall,
                        color = colores.onSurface,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${cliente?.nombre ?: expediente.clienteId} · ${expediente.id}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (expediente.estado == EstadoGarantia.REFUND_INCIDENT) {
                    EtiquetaIncidenciaPendiente()
                } else {
                    EtiquetaEstadoGarantia(estado = expediente.estado, compacta = true)
                }
            }

            if (expediente.estado == EstadoGarantia.REFUND_INCIDENT) {
                if (eventoIncidencia == null) {
                    Text(
                        "Datos de la incidencia no disponibles.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.onSurfaceVariant
                    )
                } else {
                    Text(
                        textoOrigenIncidencia(eventoIncidencia.estadoAnterior),
                        style = MaterialTheme.typography.labelSmall,
                        color = colores.onSurfaceVariant
                    )
                    Text(
                        etiquetaMotivoIncidencia(eventoIncidencia.motivoIncidenciaReembolso),
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.error
                    )
                    Text(
                        "Anterior: ${eventoIncidencia.estadoAnterior?.let(::nombreEstadoGarantia) ?: "No disponible"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.onSurfaceVariant
                    )
                    Text(
                        "Fecha: ${formatearFecha(eventoIncidencia.fechaHora)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.onSurfaceVariant
                    )
                    eventoIncidencia.observacion
                        .takeIf { it.isNotBlank() }
                        ?.let { observacion ->
                            Text(
                                "Observación: $observacion",
                                style = MaterialTheme.typography.bodySmall,
                                color = colores.onSurfaceVariant
                            )
                        }
                }
            }

            if (!detalle.isNullOrBlank()) {
                Text(
                    text = detalle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (expediente.estado == EstadoGarantia.WAITING) {
                        AmbarSobreContenedor
                    } else {
                        colores.onSurfaceVariant
                    }
                )
            }

            if (textoAccion != null) {
                androidx.compose.material3.HorizontalDivider(color = colores.outlineVariant)
                Button(
                    onClick = alPulsarAccion
                ) {
                    Text(textoAccion)
                }
            }
        }
    }
}

@Composable
private fun EtiquetaIncidenciaPendiente() {
    val colores = MaterialTheme.colorScheme
    Surface(
        shape = FormaEtiqueta,
        color = colores.errorContainer
    ) {
        Text(
            text = "Pendiente de revisión",
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelSmall,
            color = colores.onErrorContainer,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private fun textoOrigenIncidencia(estadoAnterior: EstadoGarantia?): String = when (estadoAnterior) {
    EstadoGarantia.DIAGNOSIS -> "Planteada por el Técnico"
    EstadoGarantia.REFUND_PENDING -> "Planteada por Atención al cliente"
    else -> "Perfil de origen no disponible"
}

private fun etiquetaMotivoIncidencia(
    motivo: MotivoIncidenciaReembolso?
): String = when (motivo) {
    MotivoIncidenciaReembolso.DOCUMENTATION_INCOMPLETE ->
        "Documentación o datos incompletos"
    MotivoIncidenciaReembolso.REFUND_ELIGIBILITY_DOUBT ->
        "Duda sobre la elegibilidad del reembolso"
    MotivoIncidenciaReembolso.AMOUNT_OR_PAYMENT_METHOD_MISMATCH ->
        "El importe o medio de pago no coincide"
    MotivoIncidenciaReembolso.CUSTOMER_CONFIRMATION_MISSING ->
        "Falta confirmación del cliente"
    MotivoIncidenciaReembolso.REFUND_UNCONFIRMED ->
        "El reembolso figura realizado, pero no está confirmado"
    MotivoIncidenciaReembolso.OTHER -> "Otro motivo"
    null -> "Motivo no disponible"
}

@Composable
private fun EncabezadoDashboard(
    nombreUsuario: String,
    iniciales: String,
    rol: RolUsuario?,
    usuario: Usuario?,
    cuentasDisponibles: List<Usuario>,
    alCerrarSesion: () -> Unit,
    alCambiarCuenta: suspend (String, String) -> Result<Usuario>
) {
    val colores = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        ImagenPerfil(rol = rol, modifier = Modifier.size(56.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "Buenas tardes,",
                style = MaterialTheme.typography.bodyMedium,
                color = colores.onSurfaceVariant
            )

            Text(
                text = nombreUsuario,
                style = MaterialTheme.typography.headlineSmall,
                color = colores.onBackground,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Surface(
                shape = FormaEtiqueta,
                color = colores.primaryContainer,
                contentColor = colores.primary
            ) {
                Text(
                    text = nombreRol(rol),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        AccesoCuenta(
            usuario = usuario,
            rol = rol,
            cuentasDisponibles = cuentasDisponibles,
            alCerrarSesion = alCerrarSesion,
            alCambiarCuenta = alCambiarCuenta
        )
    }
}

@Composable
private fun ImagenPerfil(
    rol: RolUsuario?,
    modifier: Modifier = Modifier
) {
    val (recurso, descripcion) = when (rol) {
        RolUsuario.ATENCION_CLIENTE ->
            R.drawable.atencion_al_cliente to "Ilustración del perfil de Atención al Cliente"
        RolUsuario.TECNICO ->
            R.drawable.tecnico to "Ilustración del perfil Técnico"
        RolUsuario.RESPONSABLE ->
            R.drawable.responsable to "Ilustración del perfil Responsable"
        null -> R.drawable.icono_original to "ServiGarantía"
    }

    Image(
        painter = painterResource(id = recurso),
        contentDescription = descripcion,
        modifier = modifier,
        contentScale = ContentScale.Fit
    )
}

@Composable
private fun AccesoCuenta(
    usuario: Usuario?,
    rol: RolUsuario?,
    cuentasDisponibles: List<Usuario>,
    alCerrarSesion: () -> Unit,
    alCambiarCuenta: suspend (String, String) -> Result<Usuario>
) {
    var menuVisible by remember { mutableStateOf(false) }
    var confirmarCierre by remember { mutableStateOf(false) }
    var cuentasExpandidas by remember { mutableStateOf(false) }
    var cuentaSeleccionada by remember { mutableStateOf<Usuario?>(null) }
    var rolSinCuenta by remember { mutableStateOf<RolUsuario?>(null) }
    var perfilVisible by remember { mutableStateOf(false) }
    val nombre = usuario?.nombre.orEmpty()
    val inicialesAvatar = iniciales(nombre)
    val cuentasMenu = (cuentasDisponibles + listOfNotNull(usuario)).distinctBy { it.id }

    Box {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .clickable { menuVisible = true },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(inicialesAvatar, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
            }
            Icon(Icons.Default.ExpandMore, contentDescription = "Abrir menú de usuario", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.clickable { menuVisible = !menuVisible })
        }

        DropdownMenu(
            expanded = menuVisible,
            onDismissRequest = { menuVisible = false; cuentasExpandidas = false },
            modifier = Modifier.widthIn(min = 260.dp, max = 320.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ImagenPerfil(rol = rol, modifier = Modifier.size(46.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            nombre.ifBlank { "Usuario" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            nombreRolCuenta(rol),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            usuario?.correo.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            DropdownMenuItem(
                leadingIcon = {
                    Icon(
                        Icons.Default.PersonOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                text = { Text("Mi perfil") },
                onClick = { perfilVisible = true; menuVisible = false }
            )
            DropdownMenuItem(
                leadingIcon = { Icon(Icons.Default.Sync, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                text = { Text("Cambiar cuenta", color = MaterialTheme.colorScheme.primary) },
                trailingIcon = { Icon(Icons.Default.ExpandMore, contentDescription = null) },
                onClick = { cuentasExpandidas = !cuentasExpandidas }
            )
            androidx.compose.animation.AnimatedVisibility(visible = cuentasExpandidas) {
                Column(Modifier.fillMaxWidth().heightIn(max = 280.dp).verticalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
                    Column(
                        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large)
                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.28f))
                            .padding(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        RolUsuario.entries.forEach { rolCuenta ->
                            val cuenta = cuentasMenu.firstOrNull { it.id == usuario?.id && it.rol == rolCuenta }
                                ?: cuentasMenu.firstOrNull { it.rol == rolCuenta }
                            val activa = cuenta?.id == usuario?.id && usuario != null
                            val cuentaConfigurada = cuenta != null
                            Surface(
                                modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
                                    .clickable(enabled = !activa) {
                                        menuVisible = false
                                        cuentasExpandidas = false
                                        if (cuentaConfigurada) cuentaSeleccionada = cuenta
                                        else rolSinCuenta = rolCuenta
                                    },
                                shape = MaterialTheme.shapes.medium,
                                color = if (activa) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
                                } else {
                                    Color.Transparent
                                }
                            ) {
                                Row(Modifier.padding(horizontal = 8.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(shape = CircleShape, color = colorAvatar(rolCuenta), modifier = Modifier.size(30.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(cuenta?.let { iniciales(it.nombre) } ?: inicialesRol(rolCuenta), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White)
                                        }
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(
                                            cuenta?.nombre?.takeIf { it.isNotBlank() }
                                                ?: "Cuenta no disponible",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            nombreRolCuenta(rolCuenta),
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (activa) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = "Cuenta activa",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(top = 4.dp))
            DropdownMenuItem(
                modifier = Modifier
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)),
                leadingIcon = { Icon(Icons.Default.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                text = { Text("Cerrar sesión", color = MaterialTheme.colorScheme.error) },
                onClick = {
                    menuVisible = false
                    cuentasExpandidas = false
                    confirmarCierre = true
                }
            )
        }
    }

    cuentaSeleccionada?.let { cuenta ->
        DialogoCambiarCuenta(
            usuario = cuenta,
            alCancelar = { cuentaSeleccionada = null },
            alAcceder = { contrasena -> alCambiarCuenta(cuenta.correo, contrasena) },
            alCompletar = { cuentaSeleccionada = null; menuVisible = false }
        )
    }

    if (perfilVisible) {
        DialogoMiPerfil(
            usuario = usuario,
            rol = rol,
            alCerrar = { perfilVisible = false }
        )
    }

    rolSinCuenta?.let { rolFaltante ->
        AlertDialog(
            onDismissRequest = { rolSinCuenta = null },
            title = { Text("Cuenta no disponible") },
            text = { Text("No hay un usuario de ${nombreRolCuenta(rolFaltante)} configurado en Firebase. Añade su registro de usuario y su cuenta de acceso para poder cambiar a este perfil.") },
            confirmButton = { TextButton(onClick = { rolSinCuenta = null }) { Text("Entendido") } }
        )
    }

    if (confirmarCierre) {
        AlertDialog(
            onDismissRequest = { confirmarCierre = false },
            title = { Text("¿Cerrar sesión?") },
            text = {
                Text("Tendrás que volver a iniciar sesión para acceder a la aplicación.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarCierre = false
                        alCerrarSesion()
                    }
                ) {
                    Text("Cerrar sesión")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarCierre = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun DialogoMiPerfil(
    usuario: Usuario?,
    rol: RolUsuario?,
    alCerrar: () -> Unit
) {
    val colores = MaterialTheme.colorScheme
    androidx.compose.ui.window.Dialog(onDismissRequest = alCerrar) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 400.dp),
            shape = MaterialTheme.shapes.large,
            color = colores.background,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Mi perfil", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = colores.onBackground)
                    androidx.compose.material3.IconButton(onClick = alCerrar, modifier = Modifier.align(Alignment.CenterEnd).size(34.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar perfil", tint = colores.primary)
                    }
                }
                Surface(shape = CircleShape, color = colores.primary, modifier = Modifier.size(64.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(iniciales(usuario?.nombre.orEmpty()), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = colores.onPrimary)
                    }
                }
                Text(usuario?.nombre?.ifBlank { "Usuario" } ?: "Usuario", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colores.onBackground)
                Surface(shape = MaterialTheme.shapes.extraLarge, color = colores.primaryContainer, contentColor = colores.primary) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(14.dp))
                        Text(nombreRolCuenta(rol), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    shape = MaterialTheme.shapes.medium,
                    color = colores.surface,
                    border = BorderStroke(1.dp, colores.outlineVariant)
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.MailOutline, contentDescription = null, tint = colores.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            Text(usuario?.correo.orEmpty(), style = MaterialTheme.typography.bodySmall, color = colores.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        rol?.let { Text(descripcionRol(it), style = MaterialTheme.typography.bodySmall, color = colores.primary) }
                    }
                }

            }
        }
    }
}

@Composable
private fun DialogoCambiarCuenta(
    usuario: Usuario,
    alCancelar: () -> Unit,
    alAcceder: suspend (String) -> Result<Usuario>,
    alCompletar: () -> Unit
) {
    var contrasena by remember(usuario.id) { mutableStateOf("") }
    var mostrarContrasena by remember { mutableStateOf(false) }
    var cargando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    androidx.compose.ui.window.Dialog(onDismissRequest = { if (!cargando) alCancelar() }) {
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp, modifier = Modifier.fillMaxWidth().widthIn(max = 380.dp)) {
            Column(Modifier.padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Spacer(Modifier.size(24.dp))
                    Text("Cambiar cuenta", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    androidx.compose.material3.IconButton(onClick = alCancelar, enabled = !cargando) { Icon(Icons.Default.Close, contentDescription = "Cerrar") }
                }
                Surface(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f), shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(shape = CircleShape, color = colorAvatar(usuario.rol), modifier = Modifier.size(38.dp)) {
                            Box(contentAlignment = Alignment.Center) { Text(iniciales(usuario.nombre), color = Color.White, fontWeight = FontWeight.Bold) }
                        }
                        Column {
                            Text(usuario.nombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(nombreRolCuenta(usuario.rol), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                Text("Email", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(value = usuario.correo, onValueChange = {}, readOnly = true, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Contraseña", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = contrasena,
                    onValueChange = { contrasena = it; error = null },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Introduce la contraseña") },
                    visualTransformation = if (mostrarContrasena) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = { androidx.compose.material3.IconButton(onClick = { mostrarContrasena = !mostrarContrasena }) { Icon(if (mostrarContrasena) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = if (mostrarContrasena) "Ocultar contraseña" else "Mostrar contraseña") } }
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                Button(onClick = {
                    if (contrasena.isBlank()) error = "Introduce la contraseña." else {
                        cargando = true
                        error = null
                        scope.launch {
                            alAcceder(contrasena)
                                .onSuccess { alCompletar() }
                                .onFailure { excepcion ->
                                    error = when {
                                        excepcion.message?.contains("password", ignoreCase = true) == true ||
                                            excepcion.message?.contains("credential", ignoreCase = true) == true ->
                                            "La contraseña no es correcta. Inténtalo de nuevo."
                                        else -> excepcion.message ?: "No se ha podido cambiar de cuenta."
                                    }
                                    cargando = false
                                }
                        }
                    }
                }, enabled = !cargando && contrasena.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                    if (cargando) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("Acceder")
                }
                TextButton(onClick = alCancelar, enabled = !cargando, modifier = Modifier.fillMaxWidth()) { Text("Cancelar") }
            }
        }
    }
}

private fun nombreRolCuenta(rol: RolUsuario?): String = when (rol) {
    RolUsuario.ATENCION_CLIENTE -> "Atención al cliente"
    RolUsuario.TECNICO -> "Técnico"
    RolUsuario.RESPONSABLE -> "Responsable"
    null -> "Perfil"
}

private fun inicialesRol(rol: RolUsuario): String = when (rol) {
    RolUsuario.ATENCION_CLIENTE -> "AC"
    RolUsuario.TECNICO -> "T"
    RolUsuario.RESPONSABLE -> "R"
}

private fun descripcionRol(rol: RolUsuario): String = when (rol) {
    RolUsuario.ATENCION_CLIENTE -> "Ana García"
    RolUsuario.TECNICO -> "Carlos Martin"
    RolUsuario.RESPONSABLE -> "Marta Pérez"
}

@Composable
private fun colorAvatar(rol: RolUsuario): Color = when (rol) {
    RolUsuario.ATENCION_CLIENTE -> MaterialTheme.colorScheme.primary
    RolUsuario.TECNICO -> Color(0xFF4B9A8C)
    RolUsuario.RESPONSABLE -> Color(0xFF158A70)
}

@Composable
private fun TarjetaMetrica(
    valor: String,
    etiqueta: String,
    icono: ImageVector,
    colorIcono: Color,
    colorFondoIcono: Color,
    modifier: Modifier = Modifier
) {
    val colores = MaterialTheme.colorScheme

    Surface(
        modifier = modifier.height(146.dp),
        shape = MaterialTheme.shapes.large,
        color = colores.surface,
        border = BorderStroke(1.dp, colores.outlineVariant),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                modifier = Modifier.size(42.dp),
                shape = FormaContenedorIcono,
                color = colorFondoIcono,
                contentColor = colorIcono
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icono,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column {
                Text(
                    text = valor,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colores.onSurface,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = etiqueta,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colores.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AccionRapida(
    titulo: String,
    descripcion: String,
    icono: ImageVector,
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = MaterialTheme.colorScheme

    Surface(
        modifier = modifier
            .height(76.dp)
            .clickable(onClick = alPulsar),
        shape = MaterialTheme.shapes.large,
        color = colores.surface,
        border = BorderStroke(1.dp, colores.outlineVariant),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = FormaContenedorIcono,
                color = colores.primaryContainer,
                contentColor = colores.primary
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icono,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleSmall,
                    color = colores.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = descripcion,
                    style = MaterialTheme.typography.bodySmall,
                    color = colores.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AccionAncha(
    titulo: String,
    descripcion: String,
    icono: ImageVector,
    alPulsar: () -> Unit
) {
    val colores = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = alPulsar),
        shape = MaterialTheme.shapes.large,
        color = colores.surface,
        border = BorderStroke(1.dp, colores.outlineVariant),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(42.dp),
                shape = FormaContenedorIcono,
                color = colores.primaryContainer,
                contentColor = colores.primary
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icono,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleSmall,
                    color = colores.onSurface,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = descripcion,
                    style = MaterialTheme.typography.bodySmall,
                    color = colores.onSurfaceVariant
                )
            }

            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                contentDescription = null,
                tint = colores.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EncabezadoSeccion(
    titulo: String,
    accion: String,
    accionColor: Color,
    alPulsarAccion: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = accion,
            modifier = if (alPulsarAccion != null) {
                Modifier.clickable(onClick = alPulsarAccion)
            } else {
                Modifier
            },
            style = MaterialTheme.typography.bodyMedium,
            color = accionColor,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun TarjetaAlerta(
    expediente: ExpedienteGarantia,
    horasSinActividad: Long,
    productos: List<Producto>,
    ubicaciones: List<Ubicacion>,
    alPulsar: () -> Unit
) {
    val colores = MaterialTheme.colorScheme
    val producto = productos.firstOrNull { it.id == expediente.productoId }
    val ubicacion = ubicaciones.firstOrNull { it.id == expediente.ubicacionActualId }
    val nombreProducto = producto?.nombreVisible() ?: expediente.productoId

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = alPulsar),
        shape = MaterialTheme.shapes.large,
        color = colores.surface,
        border = BorderStroke(1.dp, colores.outlineVariant),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(42.dp),
                shape = FormaContenedorIcono,
                color = colores.errorContainer,
                contentColor = colores.error
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = null,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = nombreProducto,
                        style = MaterialTheme.typography.titleSmall,
                        color = colores.onSurface,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        text = "hace ${formatearDias(horasSinActividad)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colores.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = expediente.id,
                    style = MaterialTheme.typography.bodySmall,
                    color = colores.onSurfaceVariant,
                    maxLines = 1
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = colores.onSurfaceVariant
                    )

                    Text(
                        text = ubicacion?.nombre ?: expediente.ubicacionActualId,
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            EtiquetaEstadoGarantia(
                estado = expediente.estado,
                compacta = true
            )

            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                contentDescription = null,
                tint = colores.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TarjetaExpediente(
    expediente: ExpedienteGarantia,
    clientes: List<Cliente>,
    productos: List<Producto>,
    ubicaciones: List<Ubicacion>,
    alPulsar: () -> Unit
) {
    val colores = MaterialTheme.colorScheme
    val cliente = clientes.firstOrNull { it.id == expediente.clienteId }
    val producto = productos.firstOrNull { it.id == expediente.productoId }
    val ubicacion = ubicaciones.firstOrNull { it.id == expediente.ubicacionActualId }
    val nombreProducto = producto?.nombreVisible() ?: expediente.productoId
    val inicialesProducto = producto?.inicialesProducto() ?: expediente.productoId.take(2).uppercase()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = alPulsar),
        shape = MaterialTheme.shapes.large,
        color = colores.surface,
        border = BorderStroke(1.dp, colores.outlineVariant),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                modifier = Modifier.size(54.dp),
                shape = FormaContenedorIcono,
                color = colores.primaryContainer,
                contentColor = colores.primary
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = inicialesProducto,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = nombreProducto,
                            style = MaterialTheme.typography.titleSmall,
                            color = colores.onSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = cliente?.nombre ?: expediente.clienteId,
                            style = MaterialTheme.typography.bodySmall,
                            color = colores.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Icon(
                        imageVector = Icons.Default.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colores.onSurfaceVariant
                    )
                }

                EtiquetaEstadoGarantia(
                    estado = expediente.estado,
                    compacta = true
                )

                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colores.outlineVariant)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = colores.onSurfaceVariant
                    )

                    Text(
                        text = ubicacion?.nombre ?: expediente.ubicacionActualId,
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        text = "${expediente.id} · ${formatearFecha(expediente.fechaActualizacion)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaSimple(
    contenido: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = contenido
        )
    }
}

private fun nombreRol(rol: RolUsuario?): String {
    return when (rol) {
        RolUsuario.ATENCION_CLIENTE -> "Atención al cliente"
        RolUsuario.TECNICO -> "Área técnica"
        RolUsuario.RESPONSABLE -> "Responsable"
        null -> "Sin rol"
    }
}

private fun etiquetaMotivoResponsable(motivo: MotivoEspera?): String = when (motivo) {
    MotivoEspera.PART_PENDING -> "Esperando pieza de recambio"
    MotivoEspera.AUTHORIZATION_PENDING -> "Esperando autorización"
    MotivoEspera.CUSTOMER_RESPONSE_PENDING -> "Esperando respuesta del cliente"
    MotivoEspera.SERVICE_PENDING -> "Esperando acción del servicio técnico"
    MotivoEspera.OTHER -> "Otro motivo"
    null -> "Motivo no especificado"
}

private fun iniciales(nombre: String): String {
    return nombre
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "SG" }
}

private fun Producto.nombreVisible(): String {
    return listOf(marca, modelo)
        .filter { it.isNotBlank() }
        .joinToString(" ")
        .ifBlank { id }
}

private fun Producto.inicialesProducto(): String {
    val base = if (marca.isNotBlank()) marca else modelo
    return base
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .take(2)
        .ifBlank { "PR" }
}

private fun formatearDias(horas: Long): String {
    val dias = horas / 24L
    return if (dias > 0L) "${dias}d" else "${horas}h"
}

private fun formatearFecha(timestamp: Long): String {
    if (timestamp <= 0L) return "Sin fecha"

    return SimpleDateFormat(
        "dd MMM, HH:mm",
        Locale("es", "ES")
    ).format(Date(timestamp))
}
