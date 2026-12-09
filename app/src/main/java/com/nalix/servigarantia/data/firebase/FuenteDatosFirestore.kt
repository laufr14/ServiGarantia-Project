package com.nalix.servigarantia.data.firebase

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.nalix.servigarantia.data.dto.ClienteDto
import com.nalix.servigarantia.data.dto.EventoGarantiaDto
import com.nalix.servigarantia.data.dto.ExpedienteGarantiaDto
import com.nalix.servigarantia.data.dto.ProductoDto
import com.nalix.servigarantia.data.dto.UbicacionDto
import com.nalix.servigarantia.data.dto.UsuarioDto
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

class FuenteDatosFirestore {

    private val firestore = FirebaseFirestore.getInstance()

    suspend fun obtenerUsuario(
        id: String
    ): Result<Map<String, Any?>> {

        return try {

            val documento = firestore
                .collection("users")
                .document(id)
                .get()
                .await()

            if (!documento.exists()) {
                Result.failure(
                    IllegalStateException(
                        "No existe un perfil para el usuario."
                    )
                )
            } else {
                Result.success(
                    documento.data ?: emptyMap()
                )
            }

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Obtener todos los clientes.
    suspend fun obtenerClientes(): Result<List<ClienteDto>> {

        return try {

            val documentos = firestore
                .collection("customers")
                .get()
                .await()

            val clientes = documentos.documents.map { documento ->

                ClienteDto(
                    id = documento.id,
                    nombre = documento.getString("nombre") ?: "",
                    correo = documento.getString("correo") ?: "",
                    telefono = documento.getString("telefono") ?: ""
                )
            }

            Result.success(clientes)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Crear un cliente.
    suspend fun crearCliente(
        cliente: ClienteDto
    ): Result<ClienteDto> {

        return try {

            val referencia = firestore
                .collection("customers")
                .document()

            val clienteConId = cliente.copy(
                id = referencia.id
            )

            referencia
                .set(clienteConId)
                .await()

            Result.success(clienteConId)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Obtener todos los productos.
    suspend fun obtenerProductos(): Result<List<ProductoDto>> {
        return try {
            val documentos = firestore
                .collection("products")
                .get()
                .await()

            val productos = documentos.documents.map { documento ->
                ProductoDto(
                    id = documento.id,
                    marca = documento.getString("marca") ?: "",
                    modelo = documento.getString("modelo") ?: "",
                    numeroSerie = documento.getString("numeroSerie") ?: "",
                    fechaCompra = documento.getLong("fechaCompra") ?: 0L
                )
            }

            Result.success(productos)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Obtener un producto concreto por su ID de Firestore.
    suspend fun obtenerProducto(
        productoId: String
    ): Result<ProductoDto> {
        if (productoId.isBlank()) {
            return Result.failure(
                IllegalArgumentException("El identificador del producto es obligatorio.")
            )
        }

        return try {
            val documento = firestore
                .collection("products")
                .document(productoId)
                .get()
                .await()

            if (!documento.exists()) {
                Result.failure(
                    NoSuchElementException("No existe el producto solicitado.")
                )
            } else {
                Result.success(
                    ProductoDto(
                        id = documento.id,
                        marca = documento.getString("marca") ?: "",
                        modelo = documento.getString("modelo") ?: "",
                        numeroSerie = documento.getString("numeroSerie") ?: "",
                        fechaCompra = documento.getLong("fechaCompra") ?: 0L
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Crear un producto.
    suspend fun crearProducto(
        producto: ProductoDto
    ): Result<ProductoDto> {

        return try {

            val referencia = firestore
                .collection("products")
                .document()

            val productoConId = producto.copy(
                id = referencia.id
            )

            referencia
                .set(productoConId)
                .await()

            Result.success(productoConId)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Crear un expediente y su evento inicial de trazabilidad.
    suspend fun crearExpedienteConEvento(
        expediente: ExpedienteGarantiaDto,
        evento: EventoGarantiaDto
    ): Result<ExpedienteGarantiaDto> {

        return try {

            val expedienteReferencia = firestore
                .collection("warrantyCases")
                .document()

            val eventoReferencia = expedienteReferencia
                .collection("events")
                .document()

            val expedienteConId = expediente.copy(
                id = expedienteReferencia.id
            )

            val eventoConId = evento.copy(
                id = eventoReferencia.id
            )

            firestore.runBatch { batch ->

                batch.set(
                    expedienteReferencia,
                    expedienteConId
                )

                batch.set(
                    eventoReferencia,
                    eventoConId
                )
            }.await()

            Result.success(expedienteConId)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Obtener todos los expedientes de garantía.
    suspend fun obtenerExpedientes(): Result<List<ExpedienteGarantiaDto>> {

        return try {

            val documentos = firestore
                .collection("warrantyCases")
                .get()
                .await()

            val expedientes = documentos.documents.map { documento ->
                documento.toExpedienteGarantiaDto()
            }

            Result.success(expedientes)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    //Obtener expedientes por producto

    suspend fun obtenerExpedientesPorProducto(
        productoId: String
    ): Result<List<ExpedienteGarantiaDto>> {
        if (productoId.isBlank()) {
            return Result.failure(
                IllegalArgumentException("El identificador del producto es obligatorio.")
            )
        }

        return try {
            val documentos = firestore
                .collection("warrantyCases")
                .whereEqualTo("productoId", productoId)
                .get()
                .await()

            val expedientes = documentos.documents.map { documento ->
                documento.toExpedienteGarantiaDto()
            }

            Result.success(expedientes)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun obtenerExpedientesAsignadosATecnico(
        tecnicoId: String
    ): Result<List<ExpedienteGarantiaDto>> {
        if (tecnicoId.isBlank()) {
            return Result.failure(
                IllegalArgumentException("El identificador del técnico es obligatorio.")
            )
        }

        return try {
            val documentosAsignados = firestore
                .collection("warrantyCases")
                .whereEqualTo("tecnicoAsignadoId", tecnicoId)
                .get()
                .await()

            // Compatibilidad con expedientes históricos que llegaron al SAT
            // sin tecnicoAsignadoId. El proyecto admite un único técnico configurado.
            val estadosDeTrabajoTecnico = listOf(
                "RECEIVED_BY_SERVICE",
                "DIAGNOSIS",
                "IN_REPAIR",
                "WAITING"
            )
            val documentosSinAsignar = mutableListOf<DocumentSnapshot>()

            for (estado in estadosDeTrabajoTecnico) {
                val consulta = firestore
                    .collection("warrantyCases")
                    .whereEqualTo("estado", estado)
                    .get()
                    .await()

                documentosSinAsignar.addAll(
                    consulta.documents.filter {
                        it.getString("tecnicoAsignadoId").isNullOrBlank()
                    }
                )
            }

            val expedientes = (documentosAsignados.documents + documentosSinAsignar)
                .distinctBy { it.id }

            Result.success(
                expedientes.map { it.toExpedienteGarantiaDto() }
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun obtenerExpedientesPorEstados(
        estados: List<String>
    ): Result<List<ExpedienteGarantiaDto>> {
        val estadosValidos = estados.filter { it.isNotBlank() }.distinct()

        if (estadosValidos.isEmpty()) {
            return Result.success(emptyList())
        }

        return try {
            val documentos = mutableListOf<DocumentSnapshot>()

            for (estado in estadosValidos) {
                val consulta = firestore
                    .collection("warrantyCases")
                    .whereEqualTo("estado", estado)
                    .get()
                    .await()

                documentos.addAll(consulta.documents)
            }

            Result.success(
                documentos
                    .distinctBy { it.id }
                    .map { it.toExpedienteGarantiaDto() }
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Obtener el historial de eventos de un expediente.
    suspend fun obtenerEventos(
        expedienteId: String
    ): Result<List<EventoGarantiaDto>> {

        return try {

            if (expedienteId.isBlank()) {
                return Result.failure(
                    IllegalArgumentException(
                        "El identificador del expediente es obligatorio."
                    )
                )
            }

            val documentos = firestore
                .collection("warrantyCases")
                .document(expedienteId)
                .collection("events")
                .orderBy(
                    "fechaHora",
                    Query.Direction.ASCENDING
                )
                .get()
                .await()

            val eventos = documentos.documents.map { it.toEventoGarantiaDto() }

            Result.success(eventos)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Firestore no elimina automáticamente las subcolecciones del documento padre.
    // Se borran los eventos en páginas de hasta 500 y solo después se borra el expediente.
    suspend fun eliminarExpediente(expedienteId: String): Result<Unit> {
        if (expedienteId.isBlank()) {
            return Result.failure(
                IllegalArgumentException("El identificador del expediente es obligatorio.")
            )
        }

        return try {
            val expedienteReferencia = firestore
                .collection("warrantyCases")
                .document(expedienteId)
            if (!expedienteReferencia.get().await().exists()) {
                throw NoSuchElementException("No existe el expediente que se quiere eliminar.")
            }
            val eventosReferencia = expedienteReferencia.collection("events")

            while (true) {
                val pagina = eventosReferencia
                    .limit(500)
                    .get()
                    .await()

                if (pagina.isEmpty) break

                val lote = firestore.batch()
                pagina.documents.forEach { documento ->
                    lote.delete(documento.reference)
                }
                lote.commit().await()
            }

            expedienteReferencia.delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Actividad global para el panel de Atención al cliente.
    suspend fun obtenerEventosRecientes(
        limite: Int = 8
    ): Result<List<Pair<String, EventoGarantiaDto>>> {
        return try {
            val documentos = firestore
                .collectionGroup("events")
                .orderBy("fechaHora", Query.Direction.DESCENDING)
                .limit(limite.coerceIn(1, 50).toLong())
                .get()
                .await()

            Result.success(
                documentos.documents.mapNotNull { documento ->
                    val expedienteId = documento.reference.parent.parent?.id
                        ?: return@mapNotNull null
                    expedienteId to documento.toEventoGarantiaDto()
                }
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun obtenerEventosPorEstado(
        estado: String
    ): Result<List<Pair<String, EventoGarantiaDto>>> {
        if (estado.isBlank()) {
            return Result.success(emptyList())
        }

        return try {
            val documentos = firestore
                .collectionGroup("events")
                .whereEqualTo("estado", estado)
                .get()
                .await()

            Result.success(
                documentos.documents.mapNotNull { documento ->
                    val expedienteId = documento.reference.parent.parent?.id
                        ?: return@mapNotNull null
                    expedienteId to documento.toEventoGarantiaDto()
                }
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun actualizarExpedienteConEvento(
        expediente: ExpedienteGarantiaDto,
        evento: EventoGarantiaDto
    ): Result<ExpedienteGarantiaDto> {
        if (expediente.id.isBlank()) {
            return Result.failure(
                IllegalArgumentException("El identificador del expediente es obligatorio.")
            )
        }

        val estadoEsperado = evento.estadoAnterior
            ?.takeIf { it.isNotBlank() }
            ?: return Result.failure(
                IllegalArgumentException("El evento debe incluir el estado anterior.")
            )

        if (evento.estado != expediente.estado) {
            return Result.failure(
                IllegalArgumentException("El estado del evento y del expediente no coincide.")
            )
        }

        return try {
            val expedienteReferencia = firestore
                .collection("warrantyCases")
                .document(expediente.id)

            val eventoReferencia = expedienteReferencia
                .collection("events")
                .document()

            val eventoConId = evento.copy(id = eventoReferencia.id)

            val expedienteGuardado = firestore.runTransaction { transaction ->
                val documentoActual = transaction.get(expedienteReferencia)

                if (!documentoActual.exists()) {
                    throw IllegalStateException("El expediente no existe en Firestore.")
                }

                val estadoActual = documentoActual.getString("estado")
                if (estadoActual != estadoEsperado) {
                    throw IllegalStateException(
                        "El expediente cambió desde que se cargó. Actualiza los datos antes de continuar."
                    )
                }

                transaction.set(expedienteReferencia,
                    expediente,
                    SetOptions.merge())
                transaction.set(eventoReferencia, eventoConId)
                expediente
            }.await()

            Result.success(expedienteGuardado)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun obtenerUbicaciones(): Result<List<UbicacionDto>> {

        return try {

            val documentos = firestore
                .collection("locations")
                .get()
                .await()

            val ubicaciones = documentos.documents.map { documento ->

                UbicacionDto(
                    id = documento.id,
                    nombre = documento.getString("nombre") ?: "",
                    descripcion = documento.getString("descripcion") ?: ""
                )
            }

            Result.success(ubicaciones)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    suspend fun obtenerUsuariosPorRol(rol: String): Result<List<UsuarioDto>> {
        return try {
            val documentos = firestore
                .collection("users")
                .whereEqualTo("rol", rol)
                .get()
                .await()

            Result.success(
                documentos.documents.map { documento ->
                    UsuarioDto(
                        id = documento.id,
                        nombre = documento.getString("nombre") ?: "",
                        correo = documento.getString("correo") ?: "",
                        rol = documento.getString("rol") ?: ""
                    )
                }
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun DocumentSnapshot.toExpedienteGarantiaDto() =
        ExpedienteGarantiaDto(
            id = id,
            clienteId = getString("clienteId") ?: "",
            productoId = getString("productoId") ?: "",
            estado = getString("estado") ?: "RECEIVED",
            ubicacionActualId = getString("ubicacionActualId") ?: "",
            servicioTecnicoId = getString("servicioTecnicoId"),
            tecnicoAsignadoId = getString("tecnicoAsignadoId"),
            resultadoTecnico = getString("resultadoTecnico"),
            motivoEspera = getString("motivoEspera"),
            estadoAntesDeEspera = getString("estadoAntesDeEspera"),
            esperaIniciadaPorUsuarioId = getString("esperaIniciadaPorUsuarioId"),
            fechaInicioEspera = getLong("fechaInicioEspera"),
            observacionEspera = getString("observacionEspera"),
            descripcion = getString("descripcion") ?: "",
            prioridad = getString("prioridad") ?: "Media",
            fechaApertura = getLong("fechaApertura") ?: 0L,
            fechaActualizacion = getLong("fechaActualizacion") ?: 0L
        )

    private fun DocumentSnapshot.toEventoGarantiaDto() =
        EventoGarantiaDto(
            id = id,
            estado = getString("estado") ?: "",
            usuarioId = getString("usuarioId") ?: "",
            ubicacionId = getString("ubicacionId") ?: "",
            observacion = getString("observacion") ?: "",
            fechaHora = getLong("fechaHora") ?: 0L,
            tipoActuacion = getString("tipoActuacion"),
            motivoEspera = getString("motivoEspera"),
            estadoAnterior = getString("estadoAnterior"),
            canalComunicacion = getString("canalComunicacion"),
            resultado = getString("resultado"),
            motivoIncidenciaReembolso = getString("motivoIncidenciaReembolso")
        )
}
