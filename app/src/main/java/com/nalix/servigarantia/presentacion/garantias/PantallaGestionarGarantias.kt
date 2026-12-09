package com.nalix.servigarantia.presentacion.garantias


import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nalix.servigarantia.dominio.modelo.EstadoGarantia
import com.nalix.servigarantia.dominio.modelo.ExpedienteGarantia
import com.nalix.servigarantia.dominio.modelo.MotivoEspera
import com.nalix.servigarantia.dominio.modelo.Ubicacion
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.nalix.servigarantia.dominio.modelo.Cliente
import com.nalix.servigarantia.dominio.modelo.Producto
import com.nalix.servigarantia.dominio.modelo.RolUsuario
import com.nalix.servigarantia.ui.componentes.EtiquetaEstadoGarantia
import com.nalix.servigarantia.ui.componentes.TarjetaServi
import com.nalix.servigarantia.ui.componentes.nombreEstadoGarantia
import java.text.SimpleDateFormat
import java.text.Normalizer
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaGestionarGarantias(
    viewModel: GarantiaViewModel,
    usuarioId: String,
    rol: RolUsuario,
    expedienteInicialId: String? = null,
    alVolver: () -> Unit,
    alVerDetalle: (String) -> Unit,
    alVerHistorial: (String) -> Unit
) {

    val estado by viewModel.estado.collectAsState()

    var busqueda by remember { mutableStateOf("") }
    var estadoFiltro by remember { mutableStateOf<EstadoGarantia?>(null) }

    val consulta = normalizarBusqueda(busqueda)
    val expedientesFiltrados = estado.expedientes
        .filter { expediente ->
            val cliente = estado.clientes.firstOrNull {
                it.id == expediente.clienteId
            }
            val producto = estado.productos.firstOrNull {
                it.id == expediente.productoId
            }
            val coincideEstado =
                estadoFiltro == null || expediente.estado == estadoFiltro
            val camposBusqueda = listOfNotNull(
                expediente.id,
                expediente.clienteId,
                expediente.productoId,
                cliente?.nombre,
                cliente?.correo,
                cliente?.telefono,
                producto?.marca,
                producto?.modelo,
                producto?.numeroSerie
            )
            val coincideBusqueda = consulta.isBlank() ||
                camposBusqueda.any { normalizarBusqueda(it).contains(consulta) }

            coincideEstado && coincideBusqueda
        }
        .sortedWith(
            compareByDescending<ExpedienteGarantia> { it.fechaActualizacion }
                .thenByDescending { it.fechaApertura }
        )

    var nuevoEstado by remember {
        mutableStateOf<EstadoGarantia?>(null)
    }

    var nuevaUbicacion by remember {
        mutableStateOf<Ubicacion?>(null)
    }

    var observacion by remember {
        mutableStateOf("")
    }
    var expedienteParaIncidencia by remember {
        mutableStateOf<ExpedienteGarantia?>(null)
    }
    var observacionEspera by remember { mutableStateOf("") }
    var motivoEsperaSeleccionado by remember { mutableStateOf<MotivoEspera?>(null) }
    var mostrarDialogoEspera by remember { mutableStateOf(false) }
    var desplegarMotivosEspera by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(Unit) {
        viewModel.cargarDatosGestion()
    }
    DisposableEffect(lifecycleOwner) {
        var yaEstabaActiva = lifecycleOwner.lifecycle.currentState
            .isAtLeast(Lifecycle.State.RESUMED)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (yaEstabaActiva) viewModel.cargarDatosGestion()
                else yaEstabaActiva = true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(estado.expedientes, expedienteInicialId) {
        val expedienteInicial = estado.expedientes.firstOrNull {
            it.id == expedienteInicialId
        }
        if (expedienteInicial != null) {
            viewModel.seleccionarExpediente(expedienteInicial)
        }
    }

    val expedienteSeleccionado = estado.expedienteSeleccionado?.takeIf { seleccionado ->
        expedientesFiltrados.any { it.id == seleccionado.id }
    }
    LaunchedEffect(
        expedienteSeleccionado?.estado,
        expedienteSeleccionado?.esperaIniciadaPorUsuarioId
    ) {
        if (expedienteSeleccionado?.estado == EstadoGarantia.WAITING) {
            expedienteSeleccionado.esperaIniciadaPorUsuarioId
                ?.takeIf(String::isNotBlank)
                ?.let(viewModel::cargarUsuarioEspera)
        }
    }
    val puedeConfirmarCambio = when (rol) {
        RolUsuario.ATENCION_CLIENTE -> expedienteSeleccionado?.estado in setOf(
            EstadoGarantia.RECEIVED,
            EstadoGarantia.UNDER_REVIEW,
            EstadoGarantia.APPROVED
        )
        RolUsuario.TECNICO -> expedienteSeleccionado?.estado == EstadoGarantia.SENT_TO_SERVICE
        RolUsuario.RESPONSABLE -> false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Gestionar expedientes")
                },
                navigationIcon = {
                    IconButton(
                        onClick = alVolver
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                }
            )
        },
        bottomBar = {
            if (puedeConfirmarCambio) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    Button(
                        onClick = {
                            val expediente = expedienteSeleccionado ?: return@Button
                            val estadoDestino = nuevoEstado ?: return@Button
                            viewModel.cambiarEstado(
                                expediente = expediente,
                                nuevoEstado = estadoDestino,
                                usuarioId = usuarioId,
                                ubicacionId = nuevaUbicacion?.id
                                    ?: expediente.ubicacionActualId,
                                observacion = observacion
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        enabled = nuevoEstado != null &&
                            (nuevoEstado != EstadoGarantia.REJECTED || observacion.isNotBlank()) &&
                            !estado.cargando
                    ) {
                        if (estado.cargando) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Confirmar cambio")
                        }
                    }
                }
            }
        }
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            OutlinedTextField(
                value = busqueda,
                onValueChange = { busqueda = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Buscar garantías") },
                placeholder = { Text("Cliente, producto, serie o expediente") },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null)
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = estadoFiltro == null,
                    onClick = { estadoFiltro = null },
                    label = { Text("Todos") }
                )

                EstadoGarantia.entries.forEach { opcion ->
                    FilterChip(
                        selected = estadoFiltro == opcion,
                        onClick = {
                            estadoFiltro =
                                if (estadoFiltro == opcion) null else opcion
                        },
                        label = { Text(nombreEstadoGarantia(opcion)) }
                    )
                }
            }

            if (estado.cargando) {

                CircularProgressIndicator()

            } else if (estado.expedientes.isEmpty()) {

                Text(
                    text = "No hay expedientes disponibles."
                )

            } else {

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    if (expedientesFiltrados.isEmpty()) {
                        item {
                            Text(
                                text = "No hay garantías que coincidan con la búsqueda y el estado.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(
                            items = expedientesFiltrados,
                            key = { it.id }
                        ) { expediente ->
                            ExpedienteItem(
                                expediente = expediente,
                                cliente = estado.clientes.firstOrNull {
                                    it.id == expediente.clienteId
                                },
                                producto = estado.productos.firstOrNull {
                                    it.id == expediente.productoId
                                },
                                ubicacion = estado.ubicaciones.firstOrNull {
                                    it.id == expediente.ubicacionActualId
                                },
                                seleccionado =
                                    expediente.id ==
                                            estado.expedienteSeleccionado?.id,
                                alSeleccionar = {
                                    alVerDetalle(expediente.id)
                                }
                            )
                        }
                    }
                }

                val expediente = expedienteSeleccionado

                if (expediente != null) {

                    Text(
                        text = "Gestionar expediente"
                    )

                    Text(text = "Estado actual: ${nombreEstadoGarantia(expediente.estado)}")

                    Button(
                        onClick = {
                            alVerHistorial(expediente.id)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Ver historial")
                    }

                    when (expediente.estado) {

                        // -------------------------------------------------
                        // REGISTRAR DIAGNÓSTICO
                        // RECEIVED_BY_SERVICE → DIAGNOSIS
                        // -------------------------------------------------

                        EstadoGarantia.RECEIVED_BY_SERVICE -> {
                            if (rol == RolUsuario.TECNICO) {
                                OutlinedTextField(
                                    value = observacion,
                                    onValueChange = { observacion = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Diagnóstico") },
                                    minLines = 4
                                )

                                Button(
                                    onClick = {
                                        viewModel.registrarDiagnostico(
                                            expediente = expediente,
                                            usuarioId = usuarioId,
                                            ubicacionId = expediente.ubicacionActualId,
                                            diagnostico = observacion
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = observacion.isNotBlank() && !estado.cargando
                                ) {
                                    Text("Registrar diagnóstico")
                                }
                            } else {
                                Text("El diagnóstico corresponde al Técnico.")
                            }
                        }

                        // -------------------------------------------------
                        // RESOLUCIÓN
                        // DIAGNOSIS → IN_REPAIR / REPLACED
                        // -------------------------------------------------

                        EstadoGarantia.DIAGNOSIS -> {
                            if (rol == RolUsuario.TECNICO) {
                                OutlinedTextField(
                                    value = observacion,
                                    onValueChange = { observacion = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Diagnóstico y decisión técnica") },
                                    minLines = 3
                                )

                                Button(
                                    onClick = {
                                        viewModel.iniciarReparacion(
                                            expediente = expediente,
                                            usuarioId = usuarioId,
                                            ubicacionId = expediente.ubicacionActualId,
                                            observacion = observacion
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = observacion.isNotBlank() && !estado.cargando
                                ) {
                                    Text("Iniciar reparación")
                                }

                                Button(
                                    onClick = {
                                        viewModel.registrarSustitucion(
                                            expediente = expediente,
                                            usuarioId = usuarioId,
                                            ubicacionId = expediente.ubicacionActualId,
                                            observacion = observacion
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = observacion.isNotBlank() && !estado.cargando
                                ) {
                                    Text("Recomendar sustitución")
                                }

                                Button(
                                    onClick = {
                                        viewModel.derivarAReembolso(
                                            expediente = expediente,
                                            usuarioId = usuarioId,
                                            ubicacionId = expediente.ubicacionActualId,
                                            observacion = observacion
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = observacion.isNotBlank() && !estado.cargando
                                ) {
                                    Text("Recomendar reembolso")
                                }

                                OutlinedButton(
                                    onClick = { expedienteParaIncidencia = expediente },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !estado.cargando
                                ) {
                                    Text("Plantear incidencia")
                                }
                            } else {
                                Text("La evaluación y recomendación técnica corresponde al Técnico.")
                            }
                        }

                        EstadoGarantia.IN_REPAIR -> {
                            if (rol == RolUsuario.TECNICO) {
                                OutlinedTextField(
                                    value = observacion,
                                    onValueChange = { observacion = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Resultado de la reparación") },
                                    minLines = 3
                                )

                                Button(
                                    onClick = {
                                        viewModel.marcarComoReparado(
                                            expediente = expediente,
                                            usuarioId = usuarioId,
                                            ubicacionId = expediente.ubicacionActualId,
                                            observacion = observacion
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = observacion.isNotBlank() && !estado.cargando
                                ) {
                                    Text("Marcar como reparado")
                                }

                                OutlinedButton(
                                    onClick = {
                                        motivoEsperaSeleccionado = null
                                        observacionEspera = ""
                                        mostrarDialogoEspera = true
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !estado.cargando
                                ) {
                                    Text("Poner en espera")
                                }
                            } else {
                                Text("La reparación corresponde al Técnico.")
                            }
                        }

                        EstadoGarantia.REPLACEMENT_PENDING -> {
                            if (rol == RolUsuario.ATENCION_CLIENTE) {
                                OutlinedTextField(
                                    value = observacion,
                                    onValueChange = { observacion = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Detalle opcional de la gestión") },
                                    minLines = 2
                                )
                                Button(
                                    onClick = {
                                        viewModel.completarSustitucion(
                                            expediente = expediente,
                                            usuarioId = usuarioId,
                                            ubicacionId = expediente.ubicacionActualId,
                                            observacion = observacion
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !estado.cargando
                                ) {
                                    Text("Completar sustitución")
                                }
                            } else {
                                Text("La sustitución está pendiente de gestión por Atención al cliente.")
                            }
                        }

                        EstadoGarantia.REFUND_PENDING -> {
                            if (rol == RolUsuario.ATENCION_CLIENTE) {
                                OutlinedTextField(
                                    value = observacion,
                                    onValueChange = { observacion = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Observación opcional de la gestión") },
                                    minLines = 2
                                )
                                Button(
                                    onClick = {
                                        viewModel.completarReembolso(
                                            expediente = expediente,
                                            usuarioId = usuarioId,
                                            rolUsuario = rol,
                                            observacion = observacion
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !estado.cargando
                                ) {
                                    Text("Registrar reembolso completado")
                                }
                                OutlinedButton(
                                    onClick = { expedienteParaIncidencia = expediente },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !estado.cargando
                                ) {
                                    Text("Plantear incidencia")
                                }
                            } else {
                                Text("La gestión del reembolso corresponde a Atención al cliente.")
                            }
                        }

                        EstadoGarantia.REFUND_INCIDENT -> {
                            if (rol == RolUsuario.RESPONSABLE) {
                                OutlinedTextField(
                                    value = observacion,
                                    onValueChange = { observacion = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Resolución de la incidencia") },
                                    minLines = 2
                                )
                                Button(
                                    onClick = {
                                        viewModel.resolverIncidenciaReembolso(
                                            expediente = expediente,
                                            usuarioId = usuarioId,
                                            rolUsuario = rol,
                                            reembolsoCompletado = true,
                                            observacion = observacion
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = observacion.isNotBlank() && !estado.cargando
                                ) {
                                    Text("Marcar reembolso como completado")
                                }
                                Button(
                                    onClick = {
                                        viewModel.resolverIncidenciaReembolso(
                                            expediente = expediente,
                                            usuarioId = usuarioId,
                                            rolUsuario = rol,
                                            reembolsoCompletado = false,
                                            observacion = observacion
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = observacion.isNotBlank() && !estado.cargando
                                ) {
                                    Text("Devolver a gestión pendiente")
                                }
                            } else {
                                Text("La resolución de incidencias corresponde al Responsable.")
                            }
                        }

                        EstadoGarantia.WAITING -> {
                            Text("El expediente está en espera.", fontWeight = FontWeight.SemiBold)
                            Text("Motivo: ${etiquetaMotivoEsperaGestion(expediente.motivoEspera)}")
                            Text(
                                "Inicio: ${expediente.fechaInicioEspera?.let {
                                    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.forLanguageTag("es-ES"))
                                        .format(Date(it))
                                } ?: "No disponible"}"
                            )
                            Text(
                                "Iniciada por: ${expediente.esperaIniciadaPorUsuarioId
                                    ?.let { estado.usuariosPorId[it]?.nombre }
                                    ?.takeIf(String::isNotBlank)
                                    ?: expediente.esperaIniciadaPorUsuarioId?.takeIf(String::isNotBlank)
                                    ?: "No disponible"}"
                            )
                            Text(
                                "Estado anterior: ${expediente.estadoAntesDeEspera
                                    ?.let(::nombreEstadoGarantia) ?: "No disponible"}"
                            )
                            expediente.observacionEspera
                                ?.takeIf(String::isNotBlank)
                                ?.let { Text("Observación: $it") }

                            if (rol == RolUsuario.TECNICO) {
                                Button(
                                    onClick = {
                                        viewModel.reanudarTrasEspera(
                                            expediente = expediente,
                                            usuarioId = usuarioId,
                                            ubicacionId = expediente.ubicacionActualId,
                                            impedimentoResuelto = true,
                                            observacion = ""
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !estado.cargando
                                ) {
                                    Text(
                                        when (expediente.estadoAntesDeEspera) {
                                            EstadoGarantia.IN_REPAIR -> "Continuar con la reparación"
                                            EstadoGarantia.DIAGNOSIS -> "Continuar con el diagnóstico"
                                            else -> "Reanudar trabajo"
                                        }
                                    )
                                }
                            }
                        }

                        EstadoGarantia.REPAIRED,
                        EstadoGarantia.REFUND_COMPLETED -> {

                            SelectorUbicacionGestion(
                                ubicaciones = estado.ubicaciones,
                                seleccionada = nuevaUbicacion,
                                alSeleccionar = {
                                    nuevaUbicacion = it
                                }
                            )

                            Button(
                                onClick = {

                                    val ubicacionDestino = nuevaUbicacion

                                    if (ubicacionDestino != null) {

                                        viewModel.registrarDevolucion(
                                            expediente = expediente,
                                            usuarioId = usuarioId,
                                            ubicacionId = ubicacionDestino.id,
                                            observacion = ""
                                        )
                                    }

                                },
                                modifier = Modifier.fillMaxWidth(),
                                enabled =
                                    rol == RolUsuario.ATENCION_CLIENTE &&
                                            nuevaUbicacion != null &&
                                            !estado.cargando
                            ) {
                                Text("Registrar devolución")
                            }
                        }

                        EstadoGarantia.REJECTED,
                        EstadoGarantia.REPLACED -> {
                            Button(
                                onClick = {
                                    viewModel.notificarCliente(
                                        expediente = expediente,
                                        usuarioId = usuarioId,
                                        observacion = ""
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = rol == RolUsuario.ATENCION_CLIENTE && !estado.cargando
                            ) {
                                Text("Registrar notificación al cliente")
                            }
                        }

                        EstadoGarantia.RETURNED_TO_STORE -> {
                            Button(
                                onClick = {

                                    viewModel.notificarCliente(
                                        expediente = expediente,
                                        usuarioId = usuarioId,
                                        observacion = ""
                                    )

                                },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = rol == RolUsuario.ATENCION_CLIENTE && !estado.cargando
                            ) {
                                Text("Registrar notificación")
                            }
                        }

                        EstadoGarantia.CUSTOMER_NOTIFIED -> {
                            Button(
                                onClick = {

                                    viewModel.cerrarGarantia(
                                        expediente = expediente,
                                        usuarioId = usuarioId,
                                        observacion = ""
                                    )

                                },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = rol == RolUsuario.ATENCION_CLIENTE && !estado.cargando
                            ) {
                                Text("Cerrar garantía")
                            }
                        }

                        EstadoGarantia.CLOSED -> {

                            Text(
                                text = "El expediente está cerrado."
                            )

                            Text(
                                text = "No hay acciones pendientes."
                            )
                        }

                        // -------------------------------------------------
                        // RESTO DE ESTADOS
                        // Gestión general de CU_03
                        // -------------------------------------------------

                        else -> {

                            SelectorNuevoEstado(
                                estadoActual = expediente.estado,
                                seleccionado = nuevoEstado,
                                alSeleccionar = {
                                    nuevoEstado = it
                                    observacion = ""
                                }
                            )

                            SelectorUbicacionGestion(
                                ubicaciones = estado.ubicaciones,
                                seleccionada = nuevaUbicacion,
                                alSeleccionar = {
                                    nuevaUbicacion = it
                                }
                            )

                            if (
                                expediente.estado == EstadoGarantia.UNDER_REVIEW &&
                                nuevoEstado == EstadoGarantia.REJECTED
                            ) {
                                OutlinedTextField(
                                    value = observacion,
                                    onValueChange = { observacion = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Motivo del rechazo") },
                                    minLines = 2
                                )
                            }

                        }
                    }

                    if (mostrarDialogoEspera && expediente.estado == EstadoGarantia.IN_REPAIR) {
                        AlertDialog(
                            onDismissRequest = {
                                mostrarDialogoEspera = false
                                desplegarMotivosEspera = false
                            },
                            title = { Text("Poner caso en espera") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("${expediente.id} · ${expediente.productoId}")
                                    Text("Motivo de la espera *")
                                    Box {
                                        androidx.compose.material3.OutlinedButton(
                                            onClick = { desplegarMotivosEspera = true },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                motivoEsperaSeleccionado?.let(::etiquetaMotivoEsperaGestion)
                                                    ?: "Seleccionar motivo"
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = desplegarMotivosEspera,
                                            onDismissRequest = { desplegarMotivosEspera = false }
                                        ) {
                                            MotivoEspera.entries.forEach { motivo ->
                                                DropdownMenuItem(
                                                    text = { Text(etiquetaMotivoEsperaGestion(motivo)) },
                                                    onClick = {
                                                        motivoEsperaSeleccionado = motivo
                                                        desplegarMotivosEspera = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                    OutlinedTextField(
                                        value = observacionEspera,
                                        onValueChange = { observacionEspera = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("Observación (opcional)") },
                                        minLines = 2
                                    )
                                }
                            },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        val motivo = motivoEsperaSeleccionado ?: return@TextButton
                                        viewModel.iniciarEspera(
                                            expediente = expediente,
                                            usuarioId = usuarioId,
                                            ubicacionId = expediente.ubicacionActualId,
                                            motivo = motivo,
                                            observacion = observacionEspera.trim()
                                        )
                                        mostrarDialogoEspera = false
                                    },
                                    enabled = motivoEsperaSeleccionado != null && !estado.cargando
                                ) {
                                    Text("Poner en espera")
                                }
                            },
                            dismissButton = {
                                TextButton(
                                    onClick = { mostrarDialogoEspera = false },
                                    enabled = !estado.cargando
                                ) {
                                    Text("Cancelar")
                                }
                            }
                        )
                    }

                    // -----------------------------------------------------
                    // MENSAJE DE ERROR
                    // -----------------------------------------------------

                    if (estado.error != null) {

                        Text(
                            text = estado.error ?: ""
                        )
                    }

                    // -----------------------------------------------------
                    // MENSAJE DE ÉXITO
                    // -----------------------------------------------------

                    if (estado.expedienteActualizado != null) {

                        Text(
                            text = "Operación realizada correctamente."
                        )
                    }
                }
            }
        }
    }

    expedienteParaIncidencia?.let { expediente ->
        val producto = estado.productos.firstOrNull { it.id == expediente.productoId }
        val productoNombre = listOfNotNull(producto?.marca, producto?.modelo)
            .filter(String::isNotBlank)
            .joinToString(" ")
        DialogoIncidenciaReembolso(
            expediente = expediente,
            productoNombre = productoNombre,
            clienteNombre = estado.clientes.firstOrNull {
                it.id == expediente.clienteId
            }?.nombre,
            cargando = estado.cargando,
            alCancelar = { expedienteParaIncidencia = null },
            alConfirmar = { motivo, detalle ->
                viewModel.registrarIncidenciaReembolso(
                    expediente = expediente,
                    usuarioId = usuarioId,
                    rolUsuario = rol,
                    motivoIncidencia = motivo,
                    observacion = detalle
                )
                expedienteParaIncidencia = null
            }
        )
    }
}

private fun normalizarBusqueda(valor: String): String = Normalizer
    .normalize(valor, Normalizer.Form.NFD)
    .replace("\\p{Mn}+".toRegex(), "")
    .lowercase(Locale.ROOT)
    .filter(Char::isLetterOrDigit)

private fun etiquetaMotivoEsperaGestion(motivo: MotivoEspera?): String = when (motivo) {
    MotivoEspera.PART_PENDING -> "Esperando pieza de recambio"
    MotivoEspera.AUTHORIZATION_PENDING -> "Esperando autorización"
    MotivoEspera.CUSTOMER_RESPONSE_PENDING -> "Esperando respuesta del cliente"
    MotivoEspera.SERVICE_PENDING -> "Esperando acción del servicio técnico"
    MotivoEspera.OTHER -> "Otro motivo"
    null -> "No especificado"
}

@Composable
private fun ExpedienteItem(
    expediente: ExpedienteGarantia,
    cliente: Cliente?,
    producto: Producto?,
    ubicacion: Ubicacion?,
    seleccionado: Boolean,
    alSeleccionar: () -> Unit
) {
    val marca = producto?.marca.orEmpty()
    val modelo = producto?.modelo.orEmpty()
    val nombreProducto = listOf(marca, modelo)
        .filter(String::isNotBlank)
        .joinToString(" ")
        .ifBlank { "Producto no disponible" }
    val iniciales = listOf(marca, modelo)
        .mapNotNull { it.firstOrNull()?.uppercaseChar()?.toString() }
        .take(2)
        .joinToString("")
        .ifBlank { "P" }

    TarjetaServi(
        alPulsar = alSeleccionar,
        resaltada = seleccionado,
        contenidoInterior = androidx.compose.foundation.layout.PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        MaterialTheme.colorScheme.primaryContainer,
                        RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = iniciales,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(nombreProducto, fontWeight = FontWeight.SemiBold)
                Text(
                    text = cliente?.nombre?.takeIf(String::isNotBlank)
                        ?: "Cliente no disponible",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                EtiquetaEstadoGarantia(expediente.estado)
                Text(
                    text = "Expediente #${expediente.id}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = ubicacion?.nombre?.takeIf(String::isNotBlank)
                        ?: "Ubicación no disponible",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (expediente.fechaApertura > 0L) {
                    Text(
                        text = "Apertura: ${SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("es-ES")).format(Date(expediente.fechaApertura))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectorNuevoEstado(
    estadoActual: EstadoGarantia,
    seleccionado: EstadoGarantia?,
    alSeleccionar: (EstadoGarantia) -> Unit
) {

    var abierto by remember {
        mutableStateOf(false)
    }

    val estadosDisponibles = when (estadoActual) {

        EstadoGarantia.RECEIVED ->
            listOf(
                EstadoGarantia.UNDER_REVIEW
            )

        EstadoGarantia.UNDER_REVIEW ->
            listOf(
                EstadoGarantia.APPROVED,
                EstadoGarantia.REJECTED
            )

        EstadoGarantia.APPROVED ->
            listOf(
                EstadoGarantia.SENT_TO_SERVICE
            )

        EstadoGarantia.SENT_TO_SERVICE ->
            listOf(
                EstadoGarantia.RECEIVED_BY_SERVICE
            )

        else ->
            emptyList()
    }

    Column {

        OutlinedTextField(
            value = seleccionado?.name ?: "",
            onValueChange = {},
            modifier = Modifier.fillMaxWidth(),
            label = {
                Text("Nuevo estado")
            },
            readOnly = true,
            trailingIcon = {

                IconButton(
                    onClick = {
                        abierto = true
                    }
                ) {
                    Text("▼")
                }
            }
        )

        DropdownMenu(
            expanded = abierto,
            onDismissRequest = {
                abierto = false
            }
        ) {

            estadosDisponibles.forEach { estado ->

                DropdownMenuItem(
                    text = {
                        Text(estado.name)
                    },
                    onClick = {
                        alSeleccionar(estado)
                        abierto = false
                    }
                )
            }
        }
    }
}

@Composable
private fun SelectorUbicacionGestion(
    ubicaciones: List<Ubicacion>,
    seleccionada: Ubicacion?,
    alSeleccionar: (Ubicacion) -> Unit
) {

    var abierto by remember {
        mutableStateOf(false)
    }

    Column {

        OutlinedTextField(
            value = seleccionada?.nombre ?: "",
            onValueChange = {},
            modifier = Modifier.fillMaxWidth(),
            label = {
                Text("Nueva ubicación")
            },
            readOnly = true,
            trailingIcon = {

                IconButton(
                    onClick = {
                        abierto = true
                    }
                ) {
                    Text("▼")
                }
            }
        )

        DropdownMenu(
            expanded = abierto,
            onDismissRequest = {
                abierto = false
            }
        ) {

            ubicaciones.forEach { ubicacion ->

                DropdownMenuItem(
                    text = {
                        Text(ubicacion.nombre)
                    },
                    onClick = {
                        alSeleccionar(ubicacion)
                        abierto = false
                    }
                )
            }
        }
    }
}
