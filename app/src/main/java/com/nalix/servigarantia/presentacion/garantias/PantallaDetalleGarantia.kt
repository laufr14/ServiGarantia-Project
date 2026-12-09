package com.nalix.servigarantia.presentacion.garantias

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Delete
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
import androidx.compose.material3.Tab
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nalix.servigarantia.dominio.modelo.EstadoGarantia
import com.nalix.servigarantia.dominio.modelo.EventoGarantia
import com.nalix.servigarantia.dominio.modelo.ExpedienteGarantia
import com.nalix.servigarantia.dominio.modelo.MotivoEspera
import com.nalix.servigarantia.dominio.modelo.RolUsuario
import com.nalix.servigarantia.ui.componentes.EtiquetaEstadoGarantia
import com.nalix.servigarantia.ui.componentes.TarjetaServi
import com.nalix.servigarantia.ui.componentes.nombreEstadoGarantia
import com.nalix.servigarantia.ui.theme.AmbarContenedor
import com.nalix.servigarantia.ui.theme.AmbarContenedorOscuro
import com.nalix.servigarantia.ui.theme.AmbarSobreContenedor
import com.nalix.servigarantia.ui.theme.AmbarSobreContenedorOscuro
import com.nalix.servigarantia.ui.theme.BordeAmbar
import com.nalix.servigarantia.ui.theme.BordeAmbarOscuro
import com.nalix.servigarantia.ui.theme.BordeSutil
import com.nalix.servigarantia.ui.theme.MentaClara
import com.nalix.servigarantia.ui.theme.SuperficieAlternativa
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaDetalleGarantia(
    viewModel: GarantiaViewModel,
    usuarioId: String,
    rol: RolUsuario,
    expedienteId: String,
    alVolver: () -> Unit,
    alVerProducto: (String) -> Unit
) {
    val estado by viewModel.estado.collectAsState()
    var pestana by remember { mutableIntStateOf(0) }
    var mostrarGestionInline by remember(expedienteId) { mutableStateOf(false) }
    var mostrarDialogoEliminar by remember(expedienteId) { mutableStateOf(false) }
    var cargaInicialCompletada by remember(expedienteId) { mutableStateOf(false) }
    val contexto = LocalContext.current
    val scope = rememberCoroutineScope()

    var procesandoInformePdf by remember(expedienteId) {
        mutableStateOf(false)
    }
    var informePdfPendiente by remember(expedienteId) {
        mutableStateOf<ByteArray?>(null)
    }
    var mensajeInformePdf by remember(expedienteId) {
        mutableStateOf<String?>(null)
    }

    val selectorGuardarPdf = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val contenido = informePdfPendiente
        informePdfPendiente = null

        if (uri == null) {
            mensajeInformePdf = "Se canceló el guardado del informe."
            procesandoInformePdf = false
        } else if (contenido == null) {
            mensajeInformePdf = "No se ha podido recuperar el PDF generado."
            procesandoInformePdf = false
        } else {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val salida = contexto.contentResolver
                            .openOutputStream(uri, "w")
                            ?: throw IOException(
                                "El destino seleccionado no permite escribir el archivo."
                            )

                        salida.use { it.write(contenido) }
                    }
                    mensajeInformePdf = "Informe PDF guardado correctamente."
                } catch (excepcion: Exception) {
                    mensajeInformePdf =
                        "No se ha podido guardar el PDF: " +
                            (excepcion.message ?: "error de escritura.")
                } finally {
                    procesandoInformePdf = false
                }
            }
        }
    }

    LaunchedEffect(expedienteId) {
        viewModel.cargarDatosGestion()
        val estadoCargado = viewModel.estado.first { !it.cargando }
        cargaInicialCompletada = true
        if (estadoCargado.expedientes.any { it.id == expedienteId }) {
            viewModel.cargarHistorial(expedienteId)
        }
    }
    LaunchedEffect(expedienteId, pestana) {
        if (
            pestana == 1 &&
            !estado.cargando &&
            estado.eventosHistorial.isEmpty()
        ) {
            viewModel.cargarHistorial(expedienteId)
        }
    }
    LaunchedEffect(
        estado.expedienteActualizado?.id,
        estado.expedienteActualizado?.fechaActualizacion
    ) {
        if (estado.expedienteActualizado?.id == expedienteId) {
            viewModel.cargarHistorial(expedienteId)
        }
    }

    val expediente = estado.expedientes.firstOrNull { it.id == expedienteId }
    val eliminandoEsteExpediente = estado.eliminandoExpedienteId == expedienteId
    LaunchedEffect(estado.expedienteEliminadoId) {
        if (estado.expedienteEliminadoId == expedienteId) {
            mostrarDialogoEliminar = false
            alVolver()
        }
    }
    val puedeGenerarInforme = expediente?.let {
        puedeGenerarInformePdf(it, usuarioId, rol)
    } == true
    LaunchedEffect(expediente?.estado, expediente?.esperaIniciadaPorUsuarioId) {
        if (expediente?.estado == EstadoGarantia.WAITING) {
            expediente.esperaIniciadaPorUsuarioId
                ?.takeIf(String::isNotBlank)
                ?.let(viewModel::cargarUsuarioEspera)
        }
    }
    val cliente = expediente?.let { caso ->
        estado.clientes.firstOrNull { it.id == caso.clienteId }
    }
    val producto = expediente?.let { caso ->
        estado.productos.firstOrNull { it.id == caso.productoId }
    }
    val ubicacion = expediente?.let { caso ->
        estado.ubicaciones.firstOrNull { it.id == caso.ubicacionActualId }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("#${expediente?.id ?: expedienteId}")
                        Text(
                            text = listOfNotNull(producto?.marca, producto?.modelo)
                                .joinToString(" ").ifBlank { "Detalle del expediente" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = alVolver,
                        enabled = !eliminandoEsteExpediente
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver")
                    }
                },
                actions = {
                    if (rol == RolUsuario.RESPONSABLE && expediente != null) {
                        IconButton(
                            onClick = {
                                viewModel.limpiarErrorEliminacionExpediente()
                                mostrarDialogoEliminar = true
                            },
                            enabled = !eliminandoEsteExpediente
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "Eliminar expediente"
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (
                expediente != null &&
                rol in setOf(
                    RolUsuario.ATENCION_CLIENTE,
                    RolUsuario.TECNICO,
                    RolUsuario.RESPONSABLE
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (puedeGenerarInforme && expediente != null) {
                        Button(
                            onClick = {
                                if (procesandoInformePdf) return@Button

                                scope.launch {
                                    procesandoInformePdf = true
                                    mensajeInformePdf = null

                                    try {
                                        val datos = viewModel.prepararDatosInformePdf(
                                            expedienteId = expediente.id,
                                            usuarioId = usuarioId,
                                            rol = rol
                                        )

                                        val pdf = withContext(Dispatchers.Default) {
                                            GeneradorInformePdf.generar(datos)
                                        }

                                        informePdfPendiente = pdf
                                        selectorGuardarPdf.launch(
                                            nombreArchivoInformePdf(expediente.id)
                                        )
                                    } catch (excepcion: Exception) {
                                        procesandoInformePdf = false
                                        mensajeInformePdf =
                                            "No se ha podido generar el informe: " +
                                                (excepcion.message ?: "error inesperado.")
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !estado.cargando && !procesandoInformePdf
                        ) {
                            if (procesandoInformePdf) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Generar informe PDF")
                            }
                        }
                    }

                    Button(
                        onClick = {
                            pestana = 0
                            mostrarGestionInline = !mostrarGestionInline
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !estado.cargando
                    ) {
                        Text(if (mostrarGestionInline) "Ocultar gestión" else "Gestionar expediente")
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                expediente == null && (!cargaInicialCompletada || estado.cargando) -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Cargando expediente…",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                expediente == null -> {
                    Text(
                        text = estado.error ?: "No se ha encontrado el expediente.",
                        modifier = Modifier.padding(24.dp),
                        color = MaterialTheme.colorScheme.error
                    )
                }
                else -> {
                    PrimaryTabRow(selectedTabIndex = pestana) {
                        listOf("Información", "Historial").forEachIndexed { index, titulo ->
                            val icono = when (index) {
                                0 -> Icons.Outlined.Info
                                else -> Icons.Outlined.History
                            }
                            Tab(
                                selected = pestana == index,
                                onClick = { pestana = index },
                                text = { Text(titulo, maxLines = 1) },
                                icon = { Icon(icono, contentDescription = null) }
                            )
                        }
                    }
                    if (estado.error != null) {
                        Text(
                            text = estado.error.orEmpty(),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            color = MaterialTheme.colorScheme.error
                        )
                    } else if (estado.expedienteActualizado?.id == expediente.id) {
                        Text(
                            text = "Expediente actualizado correctamente.",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    mensajeInformePdf?.let { mensaje ->
                        Text(
                            text = mensaje,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            color = if (mensaje.startsWith("No se ha")) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                    }
                    when (pestana) {
                        0 -> InformacionExpediente(
                            expediente = expediente,
                            clienteNombre = cliente?.nombre,
                            clienteTelefono = cliente?.telefono,
                            clienteCorreo = cliente?.correo,
                            marca = producto?.marca,
                            modelo = producto?.modelo,
                            numeroSerie = producto?.numeroSerie,
                            ubicacion = ubicacion?.nombre,
                            ubicaciones = estado.ubicaciones,
                            usuarioId = usuarioId,
                            viewModel = viewModel,
                            cargando = estado.cargando,
                            eventos = estado.eventosHistorial,
                            mostrarGestion = mostrarGestionInline,
                            rol = rol,
                            productoNombre = listOfNotNull(producto?.marca, producto?.modelo)
                                .filter(String::isNotBlank)
                                .joinToString(" "),
                            usuarioEsperaNombre = expediente.esperaIniciadaPorUsuarioId
                                ?.let { estado.usuariosPorId[it]?.nombre },
                            alVerProducto = {
                                producto?.id?.takeIf(String::isNotBlank)?.let(alVerProducto)
                            }
                        )
                        else -> HistorialExpediente(
                            eventos = estado.eventosHistorial,
                            cargando = estado.cargando,
                            error = estado.error
                        )
                    }
                }
            }
        }
    }

    if (mostrarDialogoEliminar && expediente != null) {
        AlertDialog(
            onDismissRequest = {
                if (!eliminandoEsteExpediente) mostrarDialogoEliminar = false
            },
            title = { Text("Eliminar expediente") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Se eliminarán permanentemente este expediente y todo su historial de eventos. " +
                            "Esta acción no se puede deshacer."
                    )
                    if (eliminandoEsteExpediente) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            Text("Eliminando expediente e historial…")
                        }
                    }
                    estado.errorEliminacionExpediente?.let { error ->
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.eliminarExpediente(
                            expedienteId = expediente.id,
                            usuarioId = usuarioId,
                            rolUsuario = rol
                        )
                    },
                    enabled = !eliminandoEsteExpediente
                ) {
                    Text(if (eliminandoEsteExpediente) "Eliminando…" else "Eliminar definitivamente")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { mostrarDialogoEliminar = false },
                    enabled = !eliminandoEsteExpediente
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

}

@Composable
private fun InformacionExpediente(
    expediente: ExpedienteGarantia,
    clienteNombre: String?,
    clienteTelefono: String?,
    clienteCorreo: String?,
    marca: String?,
    modelo: String?,
    numeroSerie: String?,
    ubicacion: String?,
    ubicaciones: List<com.nalix.servigarantia.dominio.modelo.Ubicacion>,
    usuarioId: String,
    viewModel: GarantiaViewModel,
    cargando: Boolean,
    eventos: List<EventoGarantia>,
    mostrarGestion: Boolean,
    rol: RolUsuario,
    productoNombre: String,
    usuarioEsperaNombre: String?,
    alVerProducto: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TarjetaServi(contenidoInterior = PaddingValues(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(MentaClara),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Inventory2, null, tint = MaterialTheme.colorScheme.primary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        listOfNotNull(marca, modelo).joinToString(" ")
                            .ifBlank { "Producto no disponible" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Serie · ${numeroSerie?.takeIf(String::isNotBlank) ?: "No registrada"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                EtiquetaEstadoGarantia(expediente.estado)
            }
            androidx.compose.material3.HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = BordeSutil
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Person, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                Text(clienteNombre?.takeIf(String::isNotBlank) ?: "Cliente no disponible")
            }
        }

        if (expediente.estado == EstadoGarantia.WAITING) {
            val modoOscuro = isSystemInDarkTheme()
            val fondoEspera = if (modoOscuro) AmbarContenedorOscuro else AmbarContenedor
            val textoEspera = if (modoOscuro) AmbarSobreContenedorOscuro else AmbarSobreContenedor
            val bordeEspera = if (modoOscuro) BordeAmbarOscuro else BordeAmbar

            TarjetaServi(
                contenidoInterior = PaddingValues(16.dp),
                resaltada = true,
                colorContenedor = fondoEspera,
                colorBorde = bordeEspera
            ) {
                Text(
                    "EN ESPERA",
                    style = MaterialTheme.typography.labelMedium,
                    color = textoEspera
                )
                Spacer(Modifier.height(8.dp))
                FilaDatoExpediente(
                    "Motivo",
                    etiquetaMotivoEspera(expediente.motivoEspera),
                    colorEtiqueta = textoEspera,
                    colorValor = textoEspera
                )
                FilaDatoExpediente(
                    "Inicio",
                    expediente.fechaInicioEspera?.let(::fechaExpediente) ?: "No disponible",
                    colorEtiqueta = textoEspera,
                    colorValor = textoEspera
                )
                FilaDatoExpediente(
                    "Iniciada por",
                    usuarioEsperaNombre?.takeIf(String::isNotBlank)
                        ?: expediente.esperaIniciadaPorUsuarioId?.takeIf(String::isNotBlank)
                        ?: "No disponible",
                    colorEtiqueta = textoEspera,
                    colorValor = textoEspera
                )
                FilaDatoExpediente(
                    "Estado anterior",
                    expediente.estadoAntesDeEspera?.let(::nombreEstadoGarantia)
                        ?: "No disponible",
                    colorEtiqueta = textoEspera,
                    colorValor = textoEspera
                )
                expediente.observacionEspera
                    ?.takeIf(String::isNotBlank)
                    ?.let {
                        FilaDatoExpediente(
                            "Observación",
                            it,
                            colorEtiqueta = textoEspera,
                            colorValor = textoEspera
                        )
                    }
            }
        }

        TarjetaServi(contenidoInterior = PaddingValues(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("ESTADO ACTUAL", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Surface(color = AmbarContenedor, shape = CircleShape) {
                    Text("Prioridad ${expediente.prioridad}", modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), color = AmbarSobreContenedor, style = MaterialTheme.typography.labelSmall)
                }
            }
            Text(nombreEstadoGarantia(expediente.estado), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp, bottom = 14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                ColumnaDato("UBICACIÓN", ubicacion ?: "No disponible", Icons.Outlined.LocationOn, Modifier.weight(1f))
                ColumnaDato("ÚLTIMA ACTUALIZACIÓN", fechaExpediente(expediente.fechaActualizacion), Icons.Outlined.AccessTime, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) {
                ColumnaDato("RESPONSABLE", expediente.tecnicoAsignadoId?.takeIf(String::isNotBlank) ?: "Sin asignar", Icons.Outlined.Person, Modifier.weight(1f))
                ColumnaDato("APERTURA", fechaExpediente(expediente.fechaApertura), Icons.Outlined.Build, Modifier.weight(1f))
            }
        }

        TarjetaServi(contenidoInterior = PaddingValues(16.dp)) {
            Text("CICLO DE VIDA", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            CicloVidaExpediente(expediente.estado, eventos)
        }

        if (mostrarGestion) {
            PanelGestionInline(
                expediente = expediente,
                usuarioId = usuarioId,
                rol = rol,
                productoNombre = productoNombre,
                clienteNombre = clienteNombre,
                ubicaciones = ubicaciones,
                cargando = cargando,
                viewModel = viewModel
            )
        }

        TarjetaServi(contenidoInterior = PaddingValues(16.dp)) {
            Text("UBICACIÓN ACTUAL", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.LocationOn, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(ubicacion ?: "Ubicación no disponible", fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(8.dp))
            Surface(color = SuperficieAlternativa, shape = CircleShape) {
                Text(ubicacion ?: "Ubicación no disponible", modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }

        TarjetaServi(contenidoInterior = PaddingValues(16.dp)) {
            Text("CLIENTE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            FilaDatoExpediente("Nombre", clienteNombre ?: "No disponible")
            FilaDatoExpediente("Teléfono", clienteTelefono ?: "No disponible")
            FilaDatoExpediente("Email", clienteCorreo ?: "No disponible")
        }

        TarjetaServi(
            alPulsar = alVerProducto,
            contenidoInterior = PaddingValues(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.Inventory2, null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Detalle del producto", fontWeight = FontWeight.SemiBold)
                    Text(listOfNotNull(marca, modelo).joinToString(" ").ifBlank { "Abrir producto" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun FilaDatoExpediente(
    etiqueta: String,
    valor: String,
    colorEtiqueta: Color? = null,
    colorValor: Color? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(etiqueta, color = colorEtiqueta ?: MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            valor,
            color = colorValor ?: MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
            textAlign = androidx.compose.ui.text.style.TextAlign.End
        )
    }
}

@Composable
private fun ColumnaDato(etiqueta: String, valor: String, icono: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icono, null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(etiqueta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        Text(valor, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun CicloVidaExpediente(estado: EstadoGarantia, eventos: List<EventoGarantia>) {
    val etapas = (eventos.sortedBy { it.fechaHora }.map { it.estado } + estado).distinct()
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.Top
    ) {
        etapas.forEachIndexed { index, etapa ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(76.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    if (index > 0) androidx.compose.material3.HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.primary, thickness = 2.dp)
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .border(1.dp, MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("✓", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelSmall)
                    }
                    if (index < etapas.lastIndex) androidx.compose.material3.HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.primary, thickness = 2.dp)
                }
                Text(nombreEstadoGarantia(etapa), modifier = Modifier.padding(top = 5.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
}

@Composable
private fun PanelGestionInline(
    expediente: ExpedienteGarantia,
    usuarioId: String,
    rol: RolUsuario,
    productoNombre: String,
    clienteNombre: String?,
    ubicaciones: List<com.nalix.servigarantia.dominio.modelo.Ubicacion>,
    cargando: Boolean,
    viewModel: GarantiaViewModel
) {
    var observacion by remember(expediente.id, expediente.estado) { mutableStateOf("") }
    var observacionEspera by remember(expediente.id) { mutableStateOf("") }
    var motivoEsperaSeleccionado by remember(expediente.id) {
        mutableStateOf<MotivoEspera?>(null)
    }
    var mostrarDialogoEspera by remember(expediente.id) { mutableStateOf(false) }
    var desplegarMotivosEspera by remember(expediente.id) { mutableStateOf(false) }
    var mostrarDialogoIncidencia by remember(expediente.id) { mutableStateOf(false) }
    var ubicacionId by remember(expediente.id, expediente.estado) {
        mutableStateOf(expediente.ubicacionActualId)
    }
    val ejecutarCambio: (EstadoGarantia) -> Unit = { nuevoEstado ->
        viewModel.cambiarEstado(
            expediente = expediente,
            nuevoEstado = nuevoEstado,
            usuarioId = usuarioId,
            ubicacionId = ubicacionId,
            observacion = observacion
        )
    }

    val titulo = when (expediente.estado) {
        EstadoGarantia.RECEIVED -> "Iniciar revisión"
        EstadoGarantia.UNDER_REVIEW -> "Resolver revisión"
        EstadoGarantia.APPROVED -> "Enviar al servicio técnico"
        EstadoGarantia.SENT_TO_SERVICE -> "Confirmar recepción en SAT"
        EstadoGarantia.RECEIVED_BY_SERVICE -> "Registrar diagnóstico"
        EstadoGarantia.DIAGNOSIS -> "Elegir resolución"
        EstadoGarantia.IN_REPAIR -> "Marcar como reparado"
        EstadoGarantia.REPAIRED,
        EstadoGarantia.REFUND_COMPLETED -> "Enviar a tienda"
        EstadoGarantia.RETURNED_TO_STORE,
        EstadoGarantia.REJECTED,
        EstadoGarantia.REPLACED -> "Registrar notificación al cliente"
        EstadoGarantia.CUSTOMER_NOTIFIED -> "Cerrar expediente"
        EstadoGarantia.WAITING -> "Expediente en espera"
        EstadoGarantia.REJECTED -> "Expediente rechazado"
        EstadoGarantia.CLOSED -> "Expediente cerrado"
        EstadoGarantia.REPLACEMENT_PENDING -> "Sustitución pendiente"
        EstadoGarantia.REFUND_PENDING -> "Reembolso pendiente"
        EstadoGarantia.REFUND_INCIDENT -> "Incidencia de reembolso"
    }

    TarjetaServi(contenidoInterior = PaddingValues(16.dp)) {
        Text("GESTIÓN DEL EXPEDIENTE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))

        when (expediente.estado) {
            EstadoGarantia.RECEIVED,
            EstadoGarantia.UNDER_REVIEW,
            EstadoGarantia.APPROVED,
            EstadoGarantia.SENT_TO_SERVICE,
            EstadoGarantia.RECEIVED_BY_SERVICE,
            EstadoGarantia.DIAGNOSIS,
            EstadoGarantia.IN_REPAIR,
            EstadoGarantia.REPAIRED,
            EstadoGarantia.REFUND_COMPLETED,
            EstadoGarantia.RETURNED_TO_STORE,
            EstadoGarantia.REJECTED,
            EstadoGarantia.REPLACED,
            EstadoGarantia.CUSTOMER_NOTIFIED -> {
                if (expediente.estado in setOf(
                        EstadoGarantia.RECEIVED,
                        EstadoGarantia.UNDER_REVIEW,
                        EstadoGarantia.APPROVED,
                        EstadoGarantia.SENT_TO_SERVICE,
                        EstadoGarantia.RECEIVED_BY_SERVICE,
                        EstadoGarantia.REPAIRED,
                        EstadoGarantia.REFUND_COMPLETED
                    )
                ) {
                    Spacer(Modifier.height(8.dp))
                    SelectorUbicacionInline(ubicaciones, ubicacionId) { ubicacionId = it }
                }

                Spacer(Modifier.height(8.dp))
                if (expediente.estado == EstadoGarantia.RETURNED_TO_STORE) {
                    Text(
                        "Se registrará en el expediente y aparecerá como aviso para Atención al cliente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (expediente.estado in setOf(
                        EstadoGarantia.UNDER_REVIEW,
                        EstadoGarantia.RECEIVED_BY_SERVICE,
                        EstadoGarantia.DIAGNOSIS,
                        EstadoGarantia.IN_REPAIR
                    )
                ) {
                    OutlinedTextField(
                        value = observacion,
                        onValueChange = { observacion = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = {
                            Text(
                                when (expediente.estado) {
                                    EstadoGarantia.UNDER_REVIEW -> "Motivo de revisión"
                                    EstadoGarantia.RECEIVED_BY_SERVICE -> "Diagnóstico"
                                    else -> "Detalle técnico"
                                }
                            )
                        },
                        minLines = 2,
                        enabled = !cargando
                    )
                }

                Spacer(Modifier.height(10.dp))
                when (expediente.estado) {
                    EstadoGarantia.UNDER_REVIEW -> if (rol == RolUsuario.ATENCION_CLIENTE) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { ejecutarCambio(EstadoGarantia.REJECTED) },
                                enabled = !cargando && observacion.isNotBlank() && ubicacionId.isNotBlank(),
                                modifier = Modifier.weight(1f)
                            ) { Text("Rechazar") }
                            Button(
                                onClick = { ejecutarCambio(EstadoGarantia.APPROVED) },
                                enabled = !cargando && ubicacionId.isNotBlank(),
                                modifier = Modifier.weight(1f)
                            ) { Text("Aprobar") }
                        }
                    } else {
                        Text("La revisión y decisión de la garantía corresponde a Atención al cliente.")
                    }
                    EstadoGarantia.DIAGNOSIS -> if (rol == RolUsuario.TECNICO) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.registrarSustitucion(expediente, usuarioId, ubicacionId, observacion)
                                },
                                enabled = !cargando && observacion.isNotBlank() && ubicacionId.isNotBlank(),
                                modifier = Modifier.weight(1f)
                            ) { Text("Sustituir") }
                            Button(
                                onClick = {
                                    viewModel.iniciarReparacion(expediente, usuarioId, ubicacionId, observacion)
                                },
                                enabled = !cargando && observacion.isNotBlank() && ubicacionId.isNotBlank(),
                                modifier = Modifier.weight(1f)
                            ) { Text("Iniciar reparación") }
                        }

                        if (rol == RolUsuario.TECNICO) {
                            Button(
                                onClick = {
                                    viewModel.derivarAReembolso(
                                        expediente = expediente,
                                        usuarioId = usuarioId,
                                        ubicacionId = ubicacionId,
                                        observacion = observacion
                                    )
                                },
                                enabled = !cargando &&
                                    observacion.isNotBlank() &&
                                    ubicacionId.isNotBlank(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Derivar a reembolso")
                            }

                            OutlinedButton(
                                onClick = { mostrarDialogoIncidencia = true },
                                enabled = !cargando,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Plantear incidencia")
                            }
                        }
                    } else {
                        Text("La decisión técnica corresponde al Técnico.")
                    }
                    else -> {
                        val rolEsperado = when (expediente.estado) {
                            EstadoGarantia.RECEIVED,
                            EstadoGarantia.APPROVED,
                            EstadoGarantia.REPAIRED,
                            EstadoGarantia.REFUND_COMPLETED,
                            EstadoGarantia.RETURNED_TO_STORE,
                            EstadoGarantia.REJECTED,
                            EstadoGarantia.REPLACED,
                            EstadoGarantia.CUSTOMER_NOTIFIED -> RolUsuario.ATENCION_CLIENTE

                            EstadoGarantia.SENT_TO_SERVICE,
                            EstadoGarantia.RECEIVED_BY_SERVICE,
                            EstadoGarantia.IN_REPAIR -> RolUsuario.TECNICO

                            else -> null
                        }

                        if (rol != rolEsperado) {
                            Text("Esta actuación corresponde a ${rolEsperado?.name ?: "otro estado"}.")
                        } else {
                            Button(
                                onClick = {
                                    when (expediente.estado) {
                                        EstadoGarantia.RECEIVED -> ejecutarCambio(EstadoGarantia.UNDER_REVIEW)
                                        EstadoGarantia.APPROVED -> ejecutarCambio(EstadoGarantia.SENT_TO_SERVICE)
                                        EstadoGarantia.SENT_TO_SERVICE -> ejecutarCambio(EstadoGarantia.RECEIVED_BY_SERVICE)
                                        EstadoGarantia.RECEIVED_BY_SERVICE -> viewModel.registrarDiagnostico(expediente, usuarioId, ubicacionId, observacion)
                                        EstadoGarantia.IN_REPAIR -> viewModel.marcarComoReparado(expediente, usuarioId, ubicacionId, observacion)
                                        EstadoGarantia.REPAIRED,
                                        EstadoGarantia.REFUND_COMPLETED -> viewModel.registrarDevolucion(expediente, usuarioId, ubicacionId, "")
                                        EstadoGarantia.RETURNED_TO_STORE,
                                        EstadoGarantia.REJECTED,
                                        EstadoGarantia.REPLACED -> viewModel.notificarCliente(expediente, usuarioId, "")
                                        EstadoGarantia.CUSTOMER_NOTIFIED -> viewModel.cerrarGarantia(expediente, usuarioId, "")
                                    }
                                },
                                enabled = !cargando &&
                                    (if (expediente.estado in setOf(
                                            EstadoGarantia.RECEIVED_BY_SERVICE,
                                            EstadoGarantia.IN_REPAIR
                                        )
                                    ) observacion.isNotBlank() else true) &&
                                    (ubicacionId.isNotBlank() || expediente.estado in setOf(
                                        EstadoGarantia.RETURNED_TO_STORE,
                                        EstadoGarantia.REJECTED,
                                        EstadoGarantia.REPLACED,
                                        EstadoGarantia.CUSTOMER_NOTIFIED
                                    )),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (cargando) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                else Text(titulo)
                            }

                            if (
                                expediente.estado == EstadoGarantia.IN_REPAIR &&
                                rol == RolUsuario.TECNICO
                            ) {
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        motivoEsperaSeleccionado = null
                                        observacionEspera = ""
                                        mostrarDialogoEspera = true
                                    },
                                    enabled = !cargando,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Poner en espera")
                                }
                            }
                        }
                    }
                }
            }
            EstadoGarantia.WAITING -> {
                Text(
                    "El expediente está en espera por: ${etiquetaMotivoEspera(expediente.motivoEspera)}.",
                    modifier = Modifier.padding(top = 8.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (rol == RolUsuario.TECNICO) {
                    Spacer(Modifier.height(10.dp))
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
                        enabled = !cargando,
                        modifier = Modifier.fillMaxWidth()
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
            EstadoGarantia.CLOSED -> Text("El ciclo de vida de este expediente ha finalizado.", modifier = Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            EstadoGarantia.REPLACEMENT_PENDING -> {
                if (rol == RolUsuario.ATENCION_CLIENTE) {
                    OutlinedTextField(
                        value = observacion,
                        onValueChange = { observacion = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Detalle opcional de la gestión") },
                        minLines = 2,
                        enabled = !cargando
                    )

                    Button(
                        onClick = {
                            viewModel.completarSustitucion(
                                expediente = expediente,
                                usuarioId = usuarioId,
                                ubicacionId = ubicacionId,
                                observacion = observacion
                            )
                        },
                        enabled = !cargando && ubicacionId.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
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
                        minLines = 2,
                        enabled = !cargando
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
                        enabled = !cargando,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Registrar reembolso completado")
                    }

                    OutlinedButton(
                        onClick = { mostrarDialogoIncidencia = true },
                        enabled = !cargando,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Plantear incidencia")
                    }
                } else {
                    Text("El reembolso está pendiente de gestión por Atención al cliente.")
                }
            }

            EstadoGarantia.REFUND_COMPLETED -> Text("El reembolso está registrado como completado.")

            EstadoGarantia.REFUND_INCIDENT -> {
                if (rol == RolUsuario.RESPONSABLE) {
                    OutlinedTextField(
                        value = observacion,
                        onValueChange = { observacion = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Resolución de la incidencia") },
                        minLines = 2,
                        enabled = !cargando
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
                        enabled = !cargando && observacion.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Marcar reembolso como completado")
                    }

                    OutlinedButton(
                        onClick = {
                            viewModel.resolverIncidenciaReembolso(
                                expediente = expediente,
                                usuarioId = usuarioId,
                                rolUsuario = rol,
                                reembolsoCompletado = false,
                                observacion = observacion
                            )
                        },
                        enabled = !cargando && observacion.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Devolver a gestión pendiente")
                    }
                } else {
                    Text("El reembolso tiene una incidencia pendiente de revisión.")
                }
            }
        }

        if (mostrarDialogoEspera) {
            AlertDialog(
                onDismissRequest = {
                    mostrarDialogoEspera = false
                    desplegarMotivosEspera = false
                },
                title = { Text("Poner caso en espera") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            "${expediente.id} · ${expediente.productoId}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text("Motivo de la espera *")
                        Box {
                            OutlinedButton(
                                onClick = { desplegarMotivosEspera = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    motivoEsperaSeleccionado?.let(::etiquetaMotivoEspera)
                                        ?: "Seleccionar motivo"
                                )
                            }
                            DropdownMenu(
                                expanded = desplegarMotivosEspera,
                                onDismissRequest = { desplegarMotivosEspera = false }
                            ) {
                                MotivoEspera.entries.forEach { motivo ->
                                    DropdownMenuItem(
                                        text = { Text(etiquetaMotivoEspera(motivo)) },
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
                            minLines = 2,
                            enabled = !cargando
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
                        enabled = motivoEsperaSeleccionado != null && !cargando
                    ) {
                        Text("Poner en espera")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { mostrarDialogoEspera = false },
                        enabled = !cargando
                    ) {
                        Text("Cancelar")
                    }
                }
            )
        }

        if (mostrarDialogoIncidencia) {
            DialogoIncidenciaReembolso(
                expediente = expediente,
                productoNombre = productoNombre,
                clienteNombre = clienteNombre,
                cargando = cargando,
                alCancelar = { mostrarDialogoIncidencia = false },
                alConfirmar = { motivo, detalle ->
                    viewModel.registrarIncidenciaReembolso(
                        expediente = expediente,
                        usuarioId = usuarioId,
                        rolUsuario = rol,
                        motivoIncidencia = motivo,
                        observacion = detalle
                    )
                    mostrarDialogoIncidencia = false
                }
            )
        }
    }
}

@Composable
private fun SelectorUbicacionInline(
    ubicaciones: List<com.nalix.servigarantia.dominio.modelo.Ubicacion>,
    ubicacionId: String,
    alSeleccionar: (String) -> Unit
) {
    var expandido by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expandido = true }, modifier = Modifier.fillMaxWidth()) {
            Text(ubicaciones.firstOrNull { it.id == ubicacionId }?.nombre ?: "Seleccionar ubicación")
        }
        DropdownMenu(expanded = expandido, onDismissRequest = { expandido = false }) {
            ubicaciones.forEach { ubicacion ->
                DropdownMenuItem(
                    text = { Text(ubicacion.nombre) },
                    onClick = {
                        alSeleccionar(ubicacion.id)
                        expandido = false
                    }
                )
            }
        }
    }
}

@Composable
private fun HistorialExpediente(
    eventos: List<EventoGarantia>,
    cargando: Boolean,
    error: String?
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when {
            cargando && eventos.isEmpty() -> CircularProgressIndicator()
            error != null && eventos.isEmpty() -> Text(error, color = MaterialTheme.colorScheme.error)
            eventos.isEmpty() -> Text("No hay eventos registrados.")
            else -> {
                val eventosCronologicos = eventos.sortedBy { it.fechaHora }
                eventosCronologicos.forEachIndexed { indice, evento ->
                    val esIncidenciaReembolso =
                        evento.estado == EstadoGarantia.REFUND_INCIDENT ||
                            evento.tipoActuacion == "REFUND_INCIDENT_REPORTED"
                    val incidenciaResuelta = esIncidenciaReembolso &&
                        eventosCronologicos.drop(indice + 1).firstOrNull {
                            it.estado == EstadoGarantia.REFUND_INCIDENT ||
                                it.tipoActuacion == "REFUND_INCIDENT_RESOLVED" ||
                                it.tipoActuacion?.startsWith("INCIDENCIA_RESUELTA_REEMBOLSO") == true
                        }?.let {
                            it.tipoActuacion == "REFUND_INCIDENT_RESOLVED" ||
                                it.tipoActuacion?.startsWith("INCIDENCIA_RESUELTA_REEMBOLSO") == true
                        } ?: false

                TarjetaServi(contenidoInterior = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(nombreEstadoGarantia(evento.estado), fontWeight = FontWeight.SemiBold)
                        if (esIncidenciaReembolso) {
                            EtiquetaEstadoIncidenciaHistorial(resuelta = incidenciaResuelta)
                        }
                    }
                    Text(fechaExpediente(evento.fechaHora), style = MaterialTheme.typography.bodySmall)
                    if (esIncidenciaReembolso) {
                        Text(
                            "Motivo: ${etiquetaMotivoIncidenciaHistorial(evento.motivoIncidenciaReembolso)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "Origen: ${when (evento.estadoAnterior) {
                                EstadoGarantia.DIAGNOSIS -> "Técnico"
                                EstadoGarantia.REFUND_PENDING -> "Atención al cliente"
                                else -> "No disponible"
                            }}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        evento.estadoAnterior?.let {
                            Text("Estado anterior: ${nombreEstadoGarantia(it)}")
                        }
                    } else if (
                        evento.tipoActuacion == "REFUND_INCIDENT_RESOLVED" ||
                        evento.tipoActuacion?.startsWith("INCIDENCIA_RESUELTA_REEMBOLSO") == true
                    ) {
                        EtiquetaEstadoIncidenciaHistorial(resuelta = true)
                        Text("Decisión: ${nombreEstadoGarantia(evento.estado)}")
                    }
                    if (evento.observacion.isNotBlank()) Text(evento.observacion)
                    Text("Ubicación · ${evento.ubicacionId}", style = MaterialTheme.typography.bodySmall)
                }
                }
            }
        }
    }
}

@Composable
private fun EtiquetaEstadoIncidenciaHistorial(resuelta: Boolean) {
    val colores = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (resuelta) colores.tertiaryContainer else colores.errorContainer
    ) {
        Text(
            text = if (resuelta) "Resuelta" else "Pendiente de revisión",
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = if (resuelta) colores.onTertiaryContainer else colores.onErrorContainer,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private fun etiquetaMotivoIncidenciaHistorial(
    motivo: com.nalix.servigarantia.dominio.modelo.MotivoIncidenciaReembolso?
): String = when (motivo) {
    com.nalix.servigarantia.dominio.modelo.MotivoIncidenciaReembolso.DOCUMENTATION_INCOMPLETE ->
        "Documentación o datos incompletos"
    com.nalix.servigarantia.dominio.modelo.MotivoIncidenciaReembolso.REFUND_ELIGIBILITY_DOUBT ->
        "Duda sobre la elegibilidad del reembolso"
    com.nalix.servigarantia.dominio.modelo.MotivoIncidenciaReembolso.AMOUNT_OR_PAYMENT_METHOD_MISMATCH ->
        "El importe o medio de pago no coincide"
    com.nalix.servigarantia.dominio.modelo.MotivoIncidenciaReembolso.CUSTOMER_CONFIRMATION_MISSING ->
        "Falta confirmación del cliente"
    com.nalix.servigarantia.dominio.modelo.MotivoIncidenciaReembolso.REFUND_UNCONFIRMED ->
        "El reembolso figura realizado, pero no está confirmado"
    com.nalix.servigarantia.dominio.modelo.MotivoIncidenciaReembolso.OTHER -> "Otro motivo"
    null -> "No disponible"
}

private fun fechaExpediente(fecha: Long): String =
    if (fecha <= 0L) "No disponible"
    else SimpleDateFormat("dd MMM, HH:mm", Locale.forLanguageTag("es-ES"))
        .format(Date(fecha))

private fun etiquetaMotivoEspera(motivo: MotivoEspera?): String = when (motivo) {
    MotivoEspera.PART_PENDING -> "Esperando pieza de recambio"
    MotivoEspera.AUTHORIZATION_PENDING -> "Esperando autorización"
    MotivoEspera.CUSTOMER_RESPONSE_PENDING -> "Esperando respuesta del cliente"
    MotivoEspera.SERVICE_PENDING -> "Esperando acción del servicio técnico"
    MotivoEspera.OTHER -> "Otro motivo"
    null -> "No especificado"
}
