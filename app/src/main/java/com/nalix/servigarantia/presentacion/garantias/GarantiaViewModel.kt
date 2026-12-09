package com.nalix.servigarantia.presentacion.garantias

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nalix.servigarantia.dominio.casouso.CrearExpedienteCasoUso
import com.nalix.servigarantia.dominio.casouso.GestionarExpedienteCasoUso
import com.nalix.servigarantia.dominio.casouso.RegistrarDiagnosticoYResolucionCasoUso
import com.nalix.servigarantia.dominio.casouso.RegistrarDevolucionYCierreCasoUso
import com.nalix.servigarantia.dominio.casouso.ConsultarHistorialCasoUso
import com.nalix.servigarantia.dominio.casouso.EliminarExpedienteCasoUso
import com.nalix.servigarantia.dominio.modelo.EstadoGarantia
import com.nalix.servigarantia.dominio.modelo.ExpedienteGarantia
import com.nalix.servigarantia.dominio.modelo.Cliente
import com.nalix.servigarantia.dominio.modelo.Producto
import com.nalix.servigarantia.dominio.modelo.Ubicacion
import com.nalix.servigarantia.dominio.repositorio.RepositorioCliente
import com.nalix.servigarantia.dominio.repositorio.RepositorioProducto
import com.nalix.servigarantia.dominio.repositorio.RepositorioUbicacion
import com.nalix.servigarantia.dominio.repositorio.RepositorioGarantia
import com.nalix.servigarantia.dominio.repositorio.RepositorioUsuario
import com.nalix.servigarantia.dominio.modelo.MotivoIncidenciaReembolso
import com.nalix.servigarantia.dominio.modelo.MotivoEspera
import com.nalix.servigarantia.dominio.modelo.RolUsuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

class GarantiaViewModel(
    private val crearExpedienteCasoUso: CrearExpedienteCasoUso,
    private val gestionarExpedienteCasoUso: GestionarExpedienteCasoUso,
    private val registrarDiagnosticoYResolucionCasoUso: RegistrarDiagnosticoYResolucionCasoUso,
    private val registrarDevolucionYCierreCasoUso: RegistrarDevolucionYCierreCasoUso,
    private val consultarHistorialCasoUso: ConsultarHistorialCasoUso,
    private val eliminarExpedienteCasoUso: EliminarExpedienteCasoUso,
    private val repositorioCliente: RepositorioCliente,
    private val repositorioProducto: RepositorioProducto,
    private val repositorioUbicacion: RepositorioUbicacion,
    private val repositorioGarantia: RepositorioGarantia,
    private val repositorioUsuario: RepositorioUsuario
) : ViewModel() {

    private val _estado = MutableStateFlow(
        EstadoCrearGarantia()
    )

    val estado: StateFlow<EstadoCrearGarantia> =
        _estado.asStateFlow()

    fun cargarDatosIniciales() {

        viewModelScope.launch {

            _estado.value = _estado.value.copy(
                cargando = true,
                error = null
            )

            val resultadoClientes =
                repositorioCliente.obtenerClientes()

            val resultadoProductos =
                repositorioProducto.obtenerProductos()

            val resultadoUbicaciones =
                repositorioUbicacion.obtenerUbicaciones()

            if (resultadoUbicaciones.isFailure) {
                _estado.value = _estado.value.copy(
                    cargando = false,
                    error = resultadoUbicaciones.exceptionOrNull()?.message
                        ?: "No se han podido cargar las ubicaciones."
                )

                return@launch
            }

            _estado.value = _estado.value.copy(
                cargando = false,
                clientes = resultadoClientes.getOrDefault(emptyList()),
                productos = resultadoProductos.getOrDefault(emptyList()),
                ubicaciones = resultadoUbicaciones.getOrDefault(emptyList()),
                error = null
            )
        }
    }

    fun seleccionarCliente(cliente: Cliente) {
        _estado.value = _estado.value.copy(
            clienteSeleccionado = cliente,
            error = null
        )
    }

    fun seleccionarProducto(producto: Producto) {
        _estado.value = _estado.value.copy(
            productoSeleccionado = producto,
            error = null
        )
    }

    fun seleccionarUbicacion(ubicacion: Ubicacion) {
        _estado.value = _estado.value.copy(
            ubicacionSeleccionada = ubicacion,
            error = null
        )
    }

    fun actualizarDescripcion(descripcion: String) {
        _estado.value = _estado.value.copy(
            descripcion = descripcion,
            error = null
        )
    }

    fun crearGarantiaCompleta(
        nombreCliente: String,
        clienteExistenteId: String?,
        telefono: String,
        correo: String,
        marca: String,
        modelo: String,
        productoExistenteId: String?,
        numeroSerie: String,
        fechaCompra: Long,
        descripcion: String,
        prioridad: String,
        fechaApertura: Long,
        ubicacionInicialId: String,
        usuarioId: String
    ) {
        val actual = _estado.value
        if (actual.cargando) return

        val datosObligatorios = listOf(
            nombreCliente,
            marca,
            modelo,
            descripcion,
            ubicacionInicialId,
            usuarioId
        )
        if (datosObligatorios.any(String::isBlank)) {
            _estado.value = actual.copy(
                error = "Completa los campos obligatorios antes de crear la garantía."
            )
            return
        }

        val clienteExistente = clienteExistenteId?.let { id ->
            actual.clientes.firstOrNull { it.id == id }
        }
        if (!clienteExistenteId.isNullOrBlank() && clienteExistente == null) {
            _estado.value = actual.copy(
                error = "No se ha encontrado el cliente seleccionado. Vuelve a elegirlo."
            )
            return
        }
        val productoExistente = productoExistenteId?.let { id ->
            actual.productos.firstOrNull { it.id == id }
        }
        if (!productoExistenteId.isNullOrBlank() && productoExistente == null) {
            _estado.value = actual.copy(
                error = "No se ha encontrado el producto seleccionado. Vuelve a elegirlo."
            )
            return
        }

        _estado.value = actual.copy(
            cargando = true,
            error = null,
            expedienteCreado = false,
            expedienteCreadoId = null
        )

        viewModelScope.launch {
            val resultadoCliente = if (clienteExistente != null) {
                Result.success(clienteExistente)
            } else {
                repositorioCliente.crearCliente(
                    Cliente(
                        nombre = nombreCliente.trim(),
                        telefono = telefono.trim(),
                        correo = correo.trim()
                    )
                )
            }
            if (resultadoCliente.isFailure) {
                _estado.value = _estado.value.copy(
                    cargando = false,
                    error = resultadoCliente.exceptionOrNull()?.message
                        ?: "No se ha podido guardar el cliente."
                )
                return@launch
            }
            val cliente = resultadoCliente.getOrThrow()

            val resultadoProducto = if (productoExistente != null) {
                Result.success(productoExistente)
            } else {
                repositorioProducto.crearProducto(
                    Producto(
                        marca = marca.trim(),
                        modelo = modelo.trim(),
                        numeroSerie = numeroSerie.trim(),
                        fechaCompra = fechaCompra
                    )
                )
            }
            if (resultadoProducto.isFailure) {
                _estado.value = _estado.value.copy(
                    cargando = false,
                    error = resultadoProducto.exceptionOrNull()?.message
                        ?: "No se ha podido guardar el producto."
                )
                return@launch
            }
            val producto = resultadoProducto.getOrThrow()

            val resultadoExpediente = crearExpedienteCasoUso(
                clienteId = cliente.id,
                productoId = producto.id,
                descripcion = descripcion.trim(),
                usuarioId = usuarioId,
                ubicacionInicialId = ubicacionInicialId,
                prioridad = prioridad,
                fechaApertura = fechaApertura
            )
            resultadoExpediente
                .onSuccess { expediente ->
                    _estado.value = _estado.value.copy(
                        cargando = false,
                        clientes = if (_estado.value.clientes.any { it.id == cliente.id }) {
                            _estado.value.clientes
                        } else {
                            _estado.value.clientes + cliente
                        },
                        productos = if (_estado.value.productos.any { it.id == producto.id }) {
                            _estado.value.productos
                        } else {
                            _estado.value.productos + producto
                        },
                        expedientes = _estado.value.expedientes + expediente,
                        clienteSeleccionado = cliente,
                        productoSeleccionado = producto,
                        ubicacionSeleccionada = _estado.value.ubicaciones
                            .firstOrNull { it.id == ubicacionInicialId },
                        expedienteCreado = true,
                        expedienteCreadoId = expediente.id,
                        error = null
                    )
                }
                .onFailure { excepcion ->
                    _estado.value = _estado.value.copy(
                        cargando = false,
                        expedienteCreado = false,
                        error = excepcion.message
                            ?: "No se ha podido crear la garantía."
                    )
                }
        }
    }

    fun crearExpediente(
        usuarioId: String
    ) {

        val estadoActual = _estado.value

        val cliente = estadoActual.clienteSeleccionado
        val producto = estadoActual.productoSeleccionado
        val ubicacion = estadoActual.ubicacionSeleccionada

        if (cliente == null) {
            _estado.value = estadoActual.copy(
                error = "Selecciona un cliente."
            )
            return
        }

        if (producto == null) {
            _estado.value = estadoActual.copy(
                error = "Selecciona un producto."
            )
            return
        }

        if (ubicacion == null) {
            _estado.value = estadoActual.copy(
                error = "Selecciona la ubicación inicial."
            )
            return
        }

        if (estadoActual.descripcion.isBlank()) {
            _estado.value = estadoActual.copy(
                error = "Introduce una descripción de la incidencia."
            )
            return
        }

        if (usuarioId.isBlank()) {
            _estado.value = estadoActual.copy(
                error = "No se ha podido identificar al usuario."
            )
            return
        }

        _estado.value = estadoActual.copy(
            cargando = true,
            error = null,
            expedienteCreado = false
        )

        viewModelScope.launch {

            val resultado = crearExpedienteCasoUso(
                clienteId = cliente.id,
                productoId = producto.id,
                descripcion = estadoActual.descripcion,
                usuarioId = usuarioId,
                ubicacionInicialId = ubicacion.id
            )

            resultado
                .onSuccess {
                    _estado.value = _estado.value.copy(
                        cargando = false,
                        expedienteCreado = true,
                        error = null
                    )
                }
                .onFailure { excepcion ->
                    _estado.value = _estado.value.copy(
                        cargando = false,
                        expedienteCreado = false,
                        error = excepcion.message
                            ?: "No se ha podido crear el expediente."
                    )
                }
        }
    }

    //CAMBIAR ESTADO ACTUAL DEL EXPEDIENTE
    fun cambiarEstado(
        expediente: ExpedienteGarantia,
        nuevoEstado: EstadoGarantia,
        usuarioId: String,
        ubicacionId: String,
        observacion: String
    ) {

        _estado.value = _estado.value.copy(
            cargando = true,
            error = null,
            expedienteActualizado = null
        )

        viewModelScope.launch {

            val resultado = gestionarExpedienteCasoUso(
                expediente = expediente,
                nuevoEstado = nuevoEstado,
                usuarioId = usuarioId,
                ubicacionId = ubicacionId,
                observacion = observacion
            )

            resultado
                .onSuccess { expedienteActualizado ->

                    val listaActualizada =
                        _estado.value.expedientes.map { elemento ->

                            if (elemento.id == expedienteActualizado.id) {
                                expedienteActualizado
                            } else {
                                elemento
                            }
                        }

                    _estado.value = _estado.value.copy(
                        cargando = false,
                        expedientes = listaActualizada,
                        expedienteSeleccionado = expedienteActualizado,
                        expedienteActualizado = expedienteActualizado,
                        error = null
                    )
                }
                .onFailure { excepcion ->

                    _estado.value = _estado.value.copy(
                        cargando = false,
                        expedienteActualizado = null,
                        error = excepcion.message
                            ?: "No se ha podido actualizar el expediente."
                    )
                }
        }
    }

    //INICIAR ESPERA
    fun iniciarEspera(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        ubicacionId: String,
        motivo: MotivoEspera,
        observacion: String = ""
    ) {
        _estado.value = _estado.value.copy(
            cargando = true,
            error = null,
            expedienteActualizado = null
        )

        viewModelScope.launch {
            gestionarExpedienteCasoUso.iniciarEspera(
                expediente = expediente,
                usuarioId = usuarioId,
                ubicacionId = ubicacionId,
                motivo = motivo,
                observacion = observacion
            ).onSuccess { actualizado ->
                val listaActualizada = _estado.value.expedientes.map { elemento ->
                    if (elemento.id == actualizado.id) actualizado else elemento
                }

                _estado.value = _estado.value.copy(
                    cargando = false,
                    expedientes = listaActualizada,
                    expedienteSeleccionado = actualizado,
                    expedienteActualizado = actualizado,
                    error = null
                )
            }.onFailure { excepcion ->
                _estado.value = _estado.value.copy(
                    cargando = false,
                    expedienteActualizado = null,
                    error = excepcion.message ?: "No se ha podido iniciar la espera."
                )
            }
        }
    }

    fun reanudarTrasEspera(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        ubicacionId: String,
        impedimentoResuelto: Boolean,
        observacion: String
    ) {
        if (!impedimentoResuelto) {
            _estado.value = _estado.value.copy(
                error = "Confirma que el impedimento de la espera se ha resuelto."
            )
            return
        }

        _estado.value = _estado.value.copy(
            cargando = true,
            error = null,
            expedienteActualizado = null
        )

        viewModelScope.launch {
            gestionarExpedienteCasoUso.reanudarTrasEspera(
                expediente = expediente,
                usuarioId = usuarioId,
                ubicacionId = ubicacionId,
                impedimentoResuelto = impedimentoResuelto,
                observacion = observacion
            ).onSuccess { actualizado ->
                val listaActualizada = _estado.value.expedientes.map { elemento ->
                    if (elemento.id == actualizado.id) actualizado else elemento
                }

                _estado.value = _estado.value.copy(
                    cargando = false,
                    expedientes = listaActualizada,
                    expedienteSeleccionado = actualizado,
                    expedienteActualizado = actualizado,
                    error = null
                )
            }.onFailure { excepcion ->
                _estado.value = _estado.value.copy(
                    cargando = false,
                    expedienteActualizado = null,
                    error = excepcion.message
                        ?: "No se ha podido reanudar el expediente."
                )
            }
        }
    }

    //REGISTRAR DIAGNOSTICO

    fun registrarDiagnostico(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        ubicacionId: String,
        diagnostico: String
    ) {

        if (diagnostico.isBlank()) {
            _estado.value = _estado.value.copy(
                error = "Introduce el diagnóstico."
            )
            return
        }

        _estado.value = _estado.value.copy(
            cargando = true,
            error = null,
            expedienteActualizado = null
        )

        viewModelScope.launch {

            val resultado =
                registrarDiagnosticoYResolucionCasoUso.registrarDiagnostico(
                    expediente = expediente,
                    usuarioId = usuarioId,
                    ubicacionId = ubicacionId,
                    diagnostico = diagnostico
                )

            resultado
                .onSuccess { expedienteActualizado ->

                    val listaActualizada =
                        _estado.value.expedientes.map { elemento ->

                            if (elemento.id == expedienteActualizado.id) {
                                expedienteActualizado
                            } else {
                                elemento
                            }
                        }

                    _estado.value = _estado.value.copy(
                        cargando = false,
                        expedientes = listaActualizada,
                        expedienteSeleccionado = expedienteActualizado,
                        expedienteActualizado = expedienteActualizado,
                        error = null
                    )
                }
                .onFailure { excepcion ->

                    _estado.value = _estado.value.copy(
                        cargando = false,
                        expedienteActualizado = null,
                        error = excepcion.message
                            ?: "No se ha podido registrar el diagnóstico."
                    )
                }
        }
    }

    //INICIAR REPARACIÓN

    fun iniciarReparacion(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        ubicacionId: String,
        observacion: String
    ) {

        if (observacion.isBlank()) {
            _estado.value = _estado.value.copy(
                error = "Introduce una observación."
            )
            return
        }

        _estado.value = _estado.value.copy(
            cargando = true,
            error = null,
            expedienteActualizado = null
        )

        viewModelScope.launch {

            val resultado =
                registrarDiagnosticoYResolucionCasoUso.iniciarReparacion(
                    expediente = expediente,
                    usuarioId = usuarioId,
                    ubicacionId = ubicacionId,
                    observacion = observacion
                )

            resultado
                .onSuccess { expedienteActualizado ->

                    val listaActualizada =
                        _estado.value.expedientes.map { elemento ->

                            if (elemento.id == expedienteActualizado.id) {
                                expedienteActualizado
                            } else {
                                elemento
                            }
                        }

                    _estado.value = _estado.value.copy(
                        cargando = false,
                        expedientes = listaActualizada,
                        expedienteSeleccionado = expedienteActualizado,
                        expedienteActualizado = expedienteActualizado,
                        error = null
                    )
                }
                .onFailure { excepcion ->

                    _estado.value = _estado.value.copy(
                        cargando = false,
                        expedienteActualizado = null,
                        error = excepcion.message
                            ?: "No se ha podido iniciar la reparación."
                    )
                }
        }
    }

    //REGISTRAR SUSTITUCIÓN

    fun registrarSustitucion(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        ubicacionId: String,
        observacion: String
    ) {

        if (observacion.isBlank()) {
            _estado.value = _estado.value.copy(
                error = "Introduce una observación."
            )
            return
        }

        _estado.value = _estado.value.copy(
            cargando = true,
            error = null,
            expedienteActualizado = null
        )

        viewModelScope.launch {

            val resultado =
                registrarDiagnosticoYResolucionCasoUso.registrarSustitucion(
                    expediente = expediente,
                    usuarioId = usuarioId,
                    ubicacionId = ubicacionId,
                    observacion = observacion
                )

            resultado
                .onSuccess { expedienteActualizado ->

                    val listaActualizada =
                        _estado.value.expedientes.map { elemento ->

                            if (elemento.id == expedienteActualizado.id) {
                                expedienteActualizado
                            } else {
                                elemento
                            }
                        }

                    _estado.value = _estado.value.copy(
                        cargando = false,
                        expedientes = listaActualizada,
                        expedienteSeleccionado = expedienteActualizado,
                        expedienteActualizado = expedienteActualizado,
                        error = null
                    )
                }
                .onFailure { excepcion ->

                    _estado.value = _estado.value.copy(
                        cargando = false,
                        expedienteActualizado = null,
                        error = excepcion.message
                            ?: "No se ha podido registrar la sustitución."
                    )
                }
        }
    }

    fun marcarComoReparado(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        ubicacionId: String,
        observacion: String
    ) {

        if (observacion.isBlank()) {
            _estado.value = _estado.value.copy(
                error = "Introduce una observación."
            )
            return
        }

        _estado.value = _estado.value.copy(
            cargando = true,
            error = null,
            expedienteActualizado = null
        )

        viewModelScope.launch {

            val resultado =
                registrarDiagnosticoYResolucionCasoUso.marcarComoReparado(
                    expediente = expediente,
                    usuarioId = usuarioId,
                    ubicacionId = ubicacionId,
                    observacion = observacion
                )

            resultado
                .onSuccess { expedienteActualizado ->

                    val listaActualizada =
                        _estado.value.expedientes.map { elemento ->

                            if (elemento.id == expedienteActualizado.id) {
                                expedienteActualizado
                            } else {
                                elemento
                            }
                        }

                    _estado.value = _estado.value.copy(
                        cargando = false,
                        expedientes = listaActualizada,
                        expedienteSeleccionado = expedienteActualizado,
                        expedienteActualizado = expedienteActualizado,
                        error = null
                    )
                }
                .onFailure { excepcion ->

                    _estado.value = _estado.value.copy(
                        cargando = false,
                        expedienteActualizado = null,
                        error = excepcion.message
                            ?: "No se ha podido marcar el expediente como reparado."
                    )
                }
        }
    }

    fun completarSustitucion(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        ubicacionId: String,
        observacion: String
    ) {
        ejecutarActualizacionExpediente("No se ha podido completar la sustitución.") {
            registrarDevolucionYCierreCasoUso.completarSustitucion(
                expediente = expediente,
                usuarioId = usuarioId,
                ubicacionId = ubicacionId,
                observacion = observacion
            )
        }
    }

    fun derivarAReembolso(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        ubicacionId: String,
        observacion: String
    ) {
        ejecutarActualizacionExpediente("No se ha podido derivar el expediente a reembolso.") {
            registrarDiagnosticoYResolucionCasoUso.derivarAReembolso(
                expediente = expediente,
                usuarioId = usuarioId,
                ubicacionId = ubicacionId,
                observacion = observacion
            )
        }
    }

    fun completarReembolso(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        rolUsuario: RolUsuario,
        observacion: String
    ) {
        ejecutarActualizacionExpediente("No se ha podido completar el reembolso.") {
            registrarDevolucionYCierreCasoUso.completarReembolso(
                expediente = expediente,
                usuarioId = usuarioId,
                rolUsuario = rolUsuario,
                observacion = observacion
            )
        }
    }

    fun registrarIncidenciaReembolso(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        rolUsuario: RolUsuario,
        motivoIncidencia: MotivoIncidenciaReembolso,
        observacion: String = ""
    ) {
        ejecutarActualizacionExpediente("No se ha podido registrar la incidencia del reembolso.") {
            registrarDevolucionYCierreCasoUso.registrarIncidenciaReembolso(
                expediente = expediente,
                usuarioId = usuarioId,
                rolUsuario = rolUsuario,
                motivoIncidencia = motivoIncidencia,
                observacion = observacion
            )
        }
    }

    fun resolverIncidenciaReembolso(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        rolUsuario: RolUsuario,
        reembolsoCompletado: Boolean,
        observacion: String
    ) {
        ejecutarActualizacionExpediente("No se ha podido resolver la incidencia del reembolso.") {
            registrarDevolucionYCierreCasoUso.resolverIncidenciaReembolso(
                expediente = expediente,
                usuarioId = usuarioId,
                rolUsuario = rolUsuario,
                reembolsoCompletado = reembolsoCompletado,
                observacion = observacion
            )
        }
    }

    fun cargarExpedientes() {

        _estado.value = _estado.value.copy(
            cargando = true,
            error = null
        )

        viewModelScope.launch {

            val resultado = repositorioGarantia.obtenerExpedientes()

            resultado
                .onSuccess { expedientes ->

                    _estado.value = _estado.value.copy(
                        cargando = false,
                        expedientes = expedientes,
                        error = null
                    )
                }
                .onFailure { excepcion ->

                    _estado.value = _estado.value.copy(
                        cargando = false,
                        error = excepcion.message
                            ?: "No se han podido cargar los expedientes."
                    )
                }
        }
    }

    //SELECCIONAR EXPEDIENTE
    fun seleccionarExpediente(
        expediente: ExpedienteGarantia
    ) {

        _estado.value = _estado.value.copy(
            expedienteSeleccionado = expediente,
            expedienteActualizado = null,
            error = null
        )
    }

    fun limpiarError() {
        _estado.value = _estado.value.copy(
            error = null
        )
    }

    fun eliminarExpediente(
        expedienteId: String,
        usuarioId: String,
        rolUsuario: RolUsuario
    ) {
        if (_estado.value.eliminandoExpedienteId != null) return

        if (rolUsuario != RolUsuario.RESPONSABLE) {
            _estado.value = _estado.value.copy(
                errorEliminacionExpediente =
                    "Solo la Responsable puede eliminar expedientes.",
                expedienteEliminadoId = null
            )
            return
        }

        _estado.value = _estado.value.copy(
            eliminandoExpedienteId = expedienteId,
            errorEliminacionExpediente = null,
            expedienteEliminadoId = null
        )

        viewModelScope.launch {
            eliminarExpedienteCasoUso(
                expedienteId = expedienteId,
                usuarioId = usuarioId
            ).onSuccess {
                val estadoActualizado = _estado.value
                _estado.value = estadoActualizado.copy(
                    expedientes = estadoActualizado.expedientes.filterNot {
                        it.id == expedienteId
                    },
                    expedienteSeleccionado = estadoActualizado.expedienteSeleccionado
                        ?.takeUnless { it.id == expedienteId },
                    expedienteActualizado = estadoActualizado.expedienteActualizado
                        ?.takeUnless { it.id == expedienteId },
                    eventosHistorial = emptyList(),
                    historialesPorExpediente =
                        estadoActualizado.historialesPorExpediente - expedienteId,
                    historialesCargando =
                        estadoActualizado.historialesCargando - expedienteId,
                    erroresHistorialPorExpediente =
                        estadoActualizado.erroresHistorialPorExpediente - expedienteId,
                    eliminandoExpedienteId = null,
                    errorEliminacionExpediente = null,
                    expedienteEliminadoId = expedienteId
                )
            }.onFailure { excepcion ->
                _estado.value = _estado.value.copy(
                    eliminandoExpedienteId = null,
                    errorEliminacionExpediente = when (excepcion) {
                        is SecurityException ->
                            excepcion.message
                                ?: "Solo la Responsable puede eliminar expedientes."
                        else -> "No se ha podido eliminar el expediente. " +
                            "Comprueba la conexión y los permisos e inténtalo de nuevo." +
                            (excepcion.message?.let { " Detalle: $it" } ?: "")
                    },
                    expedienteEliminadoId = null
                )
            }
        }
    }

    fun limpiarErrorEliminacionExpediente() {
        _estado.value = _estado.value.copy(errorEliminacionExpediente = null)
    }

    //CARGAR DATOS DE GESTIÓN DE EXPEDIENTES

    fun cargarDatosGestion() {

        _estado.value = _estado.value.copy(cargando = true, error = null)

        viewModelScope.launch {
            val resultadoExpedientes = repositorioGarantia.obtenerExpedientes()
            val resultadoUbicaciones = repositorioUbicacion.obtenerUbicaciones()
            val resultadoClientes = repositorioCliente.obtenerClientes()
            val resultadoProductos = repositorioProducto.obtenerProductos()

            if (resultadoExpedientes.isFailure || resultadoUbicaciones.isFailure) {
                _estado.value = _estado.value.copy(
                    cargando = false,
                    error = "No se han podido cargar los expedientes y ubicaciones."
                )
                return@launch
            }

            _estado.value = _estado.value.copy(
                cargando = false,
                expedientes = resultadoExpedientes.getOrDefault(emptyList()),
                ubicaciones = resultadoUbicaciones.getOrDefault(emptyList()),
                clientes = resultadoClientes.getOrDefault(emptyList()),
                productos = resultadoProductos.getOrDefault(emptyList()),
                error = null
            )
        }
    }

    fun limpiarResultado() {
        _estado.value = _estado.value.copy(
            expedienteCreado = false,
            expedienteCreadoId = null,
            error = null
        )
    }

    //CARGAR HISTORIAL DE EVENTOS

    fun cargarHistorial(
        expedienteId: String
    ) {

        _estado.value = _estado.value.copy(
            cargando = true,
            error = null,
            eventosHistorial = emptyList()
        )

        viewModelScope.launch {

            val resultado = consultarHistorialCasoUso(
                expedienteId = expedienteId
            )

            resultado
                .onSuccess { eventos ->

                    _estado.value = _estado.value.copy(
                        cargando = false,
                        eventosHistorial = eventos,
                        error = null
                    )
                }
                .onFailure { excepcion ->

                    _estado.value = _estado.value.copy(
                        cargando = false,
                        eventosHistorial = emptyList(),
                        error = excepcion.message
                            ?: "No se ha podido cargar el historial."
                    )
                }
        }
    }

    suspend fun prepararDatosInformePdf(
        expedienteId: String,
        usuarioId: String,
        rol: RolUsuario
    ): DatosInformeExpediente {
        val estadoActual = _estado.value

        val expediente = estadoActual.expedientes.firstOrNull {
            it.id == expedienteId
        } ?: throw IllegalStateException(
            "No se ha encontrado el expediente cargado."
        )

        if (!puedeGenerarInformePdf(expediente, usuarioId, rol)) {
            throw SecurityException(
                "No tienes permiso para generar el informe de este expediente."
            )
        }

        val eventos = consultarHistorialCasoUso(expedienteId)
            .getOrElse { throw it }
            .sortedBy { it.fechaHora }

        val idsUsuarios = eventos
            .map { it.usuarioId }
            .filter(String::isNotBlank)
            .distinct()

        // Se reutiliza RepositorioUsuario.obtenerUsuario y sus permisos existentes.
        // Si un usuario histórico no está disponible, el informe mostrará
        // «Usuario no identificado», nunca su UID de Firebase.
        val nombresUsuarios = coroutineScope {
            idsUsuarios.map { id ->
                async {
                    val nombreEnCache = estadoActual.usuariosPorId[id]
                        ?.nombre
                        ?.takeIf(String::isNotBlank)

                    val nombre = nombreEnCache
                        ?: repositorioUsuario.obtenerUsuario(id)
                            .getOrNull()
                            ?.nombre
                            ?.takeIf(String::isNotBlank)

                    id to nombre
                }
            }.awaitAll().toMap()
        }

        val ubicacionesPorId = estadoActual.ubicaciones.associateBy { it.id }

        return DatosInformeExpediente(
            expediente = expediente,
            cliente = estadoActual.clientes.firstOrNull {
                it.id == expediente.clienteId
            },
            producto = estadoActual.productos.firstOrNull {
                it.id == expediente.productoId
            },
            ubicacionActual = ubicacionesPorId[expediente.ubicacionActualId],
            eventos = eventos.map { evento ->
                EventoInformePdf(
                    evento = evento,
                    nombreUsuario = nombresUsuarios[evento.usuarioId]
                        ?: "Usuario no identificado",
                    nombreUbicacion = ubicacionesPorId[evento.ubicacionId]?.nombre
                        ?.takeIf(String::isNotBlank)
                )
            }
        )
    }


    fun cargarHistorialExpandido(expedienteId: String) {
        if (expedienteId.isBlank()) return

        val estadoActual = _estado.value

        // La presencia de la clave también representa un historial vacío ya consultado.
        if (
            expedienteId in estadoActual.historialesPorExpediente ||
            expedienteId in estadoActual.historialesCargando
        ) {
            return
        }

        _estado.value = estadoActual.copy(
            historialesCargando = estadoActual.historialesCargando + expedienteId,
            erroresHistorialPorExpediente =
                estadoActual.erroresHistorialPorExpediente - expedienteId
        )

        viewModelScope.launch {
            consultarHistorialCasoUso(expedienteId)
                .onSuccess { eventos ->
                    val estadoActualizado = _estado.value
                    _estado.value = estadoActualizado.copy(
                        historialesPorExpediente =
                            estadoActualizado.historialesPorExpediente +
                                    (expedienteId to eventos.sortedBy { it.fechaHora }),
                        historialesCargando =
                            estadoActualizado.historialesCargando - expedienteId,
                        erroresHistorialPorExpediente =
                            estadoActualizado.erroresHistorialPorExpediente - expedienteId
                    )
                }
                .onFailure { excepcion ->
                    val estadoActualizado = _estado.value
                    _estado.value = estadoActualizado.copy(
                        historialesCargando =
                            estadoActualizado.historialesCargando - expedienteId,
                        erroresHistorialPorExpediente =
                            estadoActualizado.erroresHistorialPorExpediente +
                                    (
                                            expedienteId to (
                                                    excepcion.message
                                                        ?: "No se ha podido cargar el historial."
                                                    )
                                            )
                    )
                }
        }
    }

    fun recargarHistorialExpandido(expedienteId: String) {
        if (expedienteId.isBlank()) return
        _estado.value = _estado.value.copy(
            historialesPorExpediente =
                _estado.value.historialesPorExpediente - expedienteId,
            erroresHistorialPorExpediente =
                _estado.value.erroresHistorialPorExpediente - expedienteId,
            historialesCargando = _estado.value.historialesCargando - expedienteId
        )
        cargarHistorialExpandido(expedienteId)
    }

    fun cargarUsuarioEspera(usuarioId: String) {
        if (usuarioId.isBlank() || usuarioId in _estado.value.usuariosPorId) return

        viewModelScope.launch {
            repositorioUsuario.obtenerUsuario(usuarioId)
                .onSuccess { usuario ->
                    _estado.value = _estado.value.copy(
                        usuariosPorId = _estado.value.usuariosPorId + (usuarioId to usuario)
                    )
                }
        }
    }

    //REGISTRAR DEVOLUCIÓN

    fun registrarDevolucion(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        ubicacionId: String,
        observacion: String
    ) {

        _estado.value = _estado.value.copy(
            cargando = true,
            error = null,
            expedienteActualizado = null
        )

        viewModelScope.launch {

            val resultado =
                registrarDevolucionYCierreCasoUso.registrarDevolucion(
                    expediente = expediente,
                    usuarioId = usuarioId,
                    ubicacionId = ubicacionId,
                    observacion = observacion
                )

            resultado
                .onSuccess { expedienteActualizado ->

                    val listaActualizada =
                        _estado.value.expedientes.map { elemento ->

                            if (elemento.id == expedienteActualizado.id) {
                                expedienteActualizado
                            } else {
                                elemento
                            }
                        }

                    _estado.value = _estado.value.copy(
                        cargando = false,
                        expedientes = listaActualizada,
                        expedienteSeleccionado = expedienteActualizado,
                        expedienteActualizado = expedienteActualizado,
                        error = null
                    )
                }
                .onFailure { excepcion ->

                    _estado.value = _estado.value.copy(
                        cargando = false,
                        expedienteActualizado = null,
                        error = excepcion.message
                            ?: "No se ha podido registrar la devolución."
                    )
                }
        }
    }

    //CERRAR GARANTÍA

    fun cerrarGarantia(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        observacion: String
    ) {

        _estado.value = _estado.value.copy(
            cargando = true,
            error = null,
            expedienteActualizado = null
        )

        viewModelScope.launch {

            val resultado =
                registrarDevolucionYCierreCasoUso.cerrarGarantia(
                    expediente = expediente,
                    usuarioId = usuarioId,
                    observacion = observacion
                )

            resultado
                .onSuccess { expedienteActualizado ->

                    val listaActualizada =
                        _estado.value.expedientes.map { elemento ->

                            if (elemento.id == expedienteActualizado.id) {
                                expedienteActualizado
                            } else {
                                elemento
                            }
                        }

                    _estado.value = _estado.value.copy(
                        cargando = false,
                        expedientes = listaActualizada,
                        expedienteSeleccionado = expedienteActualizado,
                        expedienteActualizado = expedienteActualizado,
                        error = null
                    )
                }
                .onFailure { excepcion ->

                    _estado.value = _estado.value.copy(
                        cargando = false,
                        expedienteActualizado = null,
                        error = excepcion.message
                            ?: "No se ha podido cerrar el expediente."
                    )
                }
        }
    }

    fun notificarCliente(
        expediente: ExpedienteGarantia,
        usuarioId: String,
        observacion: String
    ) {

        _estado.value = _estado.value.copy(
            cargando = true,
            error = null,
            expedienteActualizado = null
        )

        viewModelScope.launch {

            val resultado =
                registrarDevolucionYCierreCasoUso.notificarCliente(
                    expediente = expediente,
                    usuarioId = usuarioId,
                    observacion = observacion
                )

            resultado
                .onSuccess { expedienteActualizado ->

                    val listaActualizada =
                        _estado.value.expedientes.map { elemento ->

                            if (elemento.id == expedienteActualizado.id) {
                                expedienteActualizado
                            } else {
                                elemento
                            }
                        }

                    _estado.value = _estado.value.copy(
                        cargando = false,
                        expedientes = listaActualizada,
                        expedienteSeleccionado = expedienteActualizado,
                        expedienteActualizado = expedienteActualizado,
                        error = null
                    )
                }
                .onFailure { excepcion ->

                    _estado.value = _estado.value.copy(
                        cargando = false,
                        expedienteActualizado = null,
                        error = excepcion.message
                            ?: "No se ha podido registrar la notificación."
                    )
                }
        }
    }

    private fun ejecutarActualizacionExpediente(
        mensajeError: String,
        accion: suspend () -> Result<ExpedienteGarantia>
    ) {
        if (_estado.value.cargando) return

        _estado.value = _estado.value.copy(
            cargando = true,
            error = null,
            expedienteActualizado = null
        )

        viewModelScope.launch {
            accion()
                .onSuccess { expedienteActualizado ->
                    val listaActualizada = _estado.value.expedientes.map { elemento ->
                        if (elemento.id == expedienteActualizado.id) {
                            expedienteActualizado
                        } else {
                            elemento
                        }
                    }

                    _estado.value = _estado.value.copy(
                        cargando = false,
                        expedientes = listaActualizada,
                        expedienteSeleccionado = expedienteActualizado,
                        expedienteActualizado = expedienteActualizado,
                        error = null
                    )
                }
                .onFailure { excepcion ->
                    _estado.value = _estado.value.copy(
                        cargando = false,
                        expedienteActualizado = null,
                        error = excepcion.message ?: mensajeError
                    )
                }
        }
    }

}
