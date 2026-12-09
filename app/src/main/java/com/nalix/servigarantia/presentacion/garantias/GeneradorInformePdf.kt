package com.nalix.servigarantia.presentacion.garantias

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.Typeface
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.nalix.servigarantia.dominio.modelo.EstadoGarantia
import com.nalix.servigarantia.dominio.modelo.MotivoEspera
import com.nalix.servigarantia.dominio.modelo.ResultadoTecnico
import com.nalix.servigarantia.ui.componentes.nombreEstadoGarantia

internal object GeneradorInformePdf {

    private const val ANCHO = 595
    private const val ALTO = 842
    private const val MARGEN = 42f
    private const val LIMITE_INFERIOR = 785f

    private val teal = android.graphics.Color.rgb(10, 113, 119)
    private val tinta = android.graphics.Color.rgb(30, 43, 47)
    private val secundaria = android.graphics.Color.rgb(88, 103, 108)
    private val linea = android.graphics.Color.rgb(218, 228, 228)

    fun generar(datos: DatosInformeExpediente): ByteArray {
        val documento = PdfDocument()
        val escritor = Escritor(documento, datos.expediente.id)

        try {
            escribirContenido(escritor, datos)
            escritor.terminar()

            val salida = ByteArrayOutputStream()
            documento.writeTo(salida)
            return salida.toByteArray()
        } finally {
            documento.close()
        }
    }

    private fun escribirContenido(
        pdf: Escritor,
        datos: DatosInformeExpediente
    ) {
        val expediente = datos.expediente
        val eventos = datos.eventos.sortedBy { it.evento.fechaHora }

        pdf.seccion("Informe de expediente de garantía")
        pdf.campo("Identificador", expediente.id)
        pdf.campo("Fecha de generación", fecha(System.currentTimeMillis()))
        pdf.campo("Estado final", nombreEstadoGarantia(expediente.estado))

        val eventoCierre = eventos.lastOrNull {
            it.evento.estado == EstadoGarantia.CLOSED
        }
        if (eventoCierre != null) {
            pdf.campo("Fecha de cierre", fecha(eventoCierre.evento.fechaHora))
        } else if (expediente.estado == EstadoGarantia.CLOSED) {
            pdf.campo(
                "Última actualización (cierre no registrado en el historial)",
                fecha(expediente.fechaActualizacion)
            )
        }

        pdf.seccion("Información del expediente")
        pdf.campo("Fecha de creación", fecha(expediente.fechaApertura))
        pdf.campo("Prioridad", expediente.prioridad)
        pdf.campo(
            "Ubicación actual",
            datos.ubicacionActual?.nombre ?: "No disponible"
        )

        pdf.seccion("Cliente")
        pdf.campo("Nombre", datos.cliente?.nombre ?: "No disponible")
        datos.cliente?.correo
            ?.takeIf(String::isNotBlank)
            ?.let { pdf.campo("Correo", it) }

        pdf.seccion("Producto")
        val nombreProducto = listOfNotNull(
            datos.producto?.marca?.takeIf(String::isNotBlank),
            datos.producto?.modelo?.takeIf(String::isNotBlank)
        ).joinToString(" ").ifBlank { "No disponible" }

        pdf.campo("Producto", nombreProducto)
        datos.producto?.numeroSerie
            ?.takeIf(String::isNotBlank)
            ?.let { pdf.campo("Número de serie", it) }
        datos.producto?.fechaCompra
            ?.takeIf { it > 0L }
            ?.let { pdf.campo("Fecha de compra", fecha(it)) }

        pdf.seccion("Descripción de la incidencia")
        pdf.parrafo(
            expediente.descripcion.ifBlank {
                "No consta una descripción de la incidencia."
            }
        )

        eventos.firstOrNull { it.evento.observacion.isNotBlank() }
            ?.let { primero ->
                pdf.campo(
                    "Observación inicial registrada",
                    primero.evento.observacion
                )
            }

        val actuacionesTecnicas = eventos.filter {
            it.evento.estado in setOf(
                EstadoGarantia.DIAGNOSIS,
                EstadoGarantia.IN_REPAIR,
                EstadoGarantia.REPAIRED,
                EstadoGarantia.REPLACEMENT_PENDING,
                EstadoGarantia.REPLACED,
                EstadoGarantia.REFUND_PENDING
            )
        }

        if (actuacionesTecnicas.isNotEmpty() || expediente.resultadoTecnico != null) {
            pdf.seccion("Diagnóstico y actuación técnica")

            expediente.resultadoTecnico?.let {
                pdf.campo("Resultado técnico", resultadoTecnico(it))
            }

            actuacionesTecnicas.forEach { registro ->
                pdf.campo(
                    fecha(registro.evento.fechaHora),
                    "${nombreActuacion(registro.evento.tipoActuacion)} — " +
                            nombreEstadoGarantia(registro.evento.estado)
                )
                pdf.campo("Responsable", registro.nombreUsuario)
                registro.evento.observacion
                    .takeIf(String::isNotBlank)
                    ?.let { pdf.campo("Observación", it) }
                pdf.espacio(5f)
            }
        }

        val rechazos = eventos.filter {
            it.evento.estado == EstadoGarantia.REJECTED &&
                    it.evento.observacion.isNotBlank()
        }
        val recepciones = eventos.filter {
            it.evento.estado == EstadoGarantia.RECEIVED_BY_SERVICE
        }
        val comunicaciones = eventos.filter {
            it.evento.canalComunicacion != null ||
                    it.evento.tipoActuacion == "CLIENTE_NOTIFICADO"
        }
        val incidenciasReembolso = eventos.withIndex().filter { (indice, registro) ->
            registro.evento.estado == EstadoGarantia.REFUND_INCIDENT ||
                    registro.evento.tipoActuacion == "REFUND_INCIDENT_REPORTED"
        }

        if (
            rechazos.isNotEmpty() ||
            recepciones.isNotEmpty() ||
            comunicaciones.isNotEmpty() ||
            incidenciasReembolso.isNotEmpty()
        ) {
            pdf.seccion("Resolución administrativa")

            rechazos.forEach {
                pdf.campo("Motivo de rechazo", it.evento.observacion)
            }

            recepciones.forEach {
                pdf.campo(
                    "Recepción física en SAT",
                    "${fecha(it.evento.fechaHora)} — " +
                            (it.nombreUbicacion ?: "Ubicación no disponible")
                )
            }

            comunicaciones.forEach {
                val canal = it.evento.canalComunicacion
                    ?.takeIf(String::isNotBlank)
                    ?: "Canal no registrado"
                val resultado = it.evento.resultado
                    ?.takeIf(String::isNotBlank)
                    ?: nombreEstadoGarantia(it.evento.estado)
                pdf.campo(
                    "Comunicación con el cliente",
                    "${fecha(it.evento.fechaHora)} — $canal — $resultado"
                )
                it.evento.observacion
                    .takeIf(String::isNotBlank)
                    ?.let { texto -> pdf.campo("Observación", texto) }
            }

            incidenciasReembolso.forEach { (indice, registro) ->
                val evento = registro.evento
                val resuelta = eventos.drop(indice + 1).any {
                    it.evento.tipoActuacion == "REFUND_INCIDENT_RESOLVED" ||
                            it.evento.tipoActuacion
                                ?.startsWith("INCIDENCIA_RESUELTA_REEMBOLSO") == true
                }

                pdf.campo(
                    "Incidencia de reembolso",
                    "${motivoIncidencia(evento.motivoIncidenciaReembolso)} — " +
                            if (resuelta) "Resuelta" else "Pendiente de revisión"
                )
                evento.observacion
                    .takeIf(String::isNotBlank)
                    ?.let { pdf.campo("Observación", it) }
            }
        }

        pdf.seccion("Historial cronológico")
        if (eventos.isEmpty()) {
            pdf.parrafo("No hay eventos registrados para este expediente.")
        } else {
            eventos.forEach { registro ->
                val evento = registro.evento
                val estado = evento.estadoAnterior
                    ?.let { "${nombreEstadoGarantia(it)} → " }
                    .orEmpty() + nombreEstadoGarantia(evento.estado)

                pdf.campo("Fecha y hora", fecha(evento.fechaHora))
                pdf.campo(
                    "Actuación",
                    "${nombreActuacion(evento.tipoActuacion)} — $estado"
                )
                pdf.campo("Responsable", registro.nombreUsuario)
                registro.nombreUbicacion
                    ?.let { pdf.campo("Ubicación", it) }
                evento.resultado
                    ?.takeIf(String::isNotBlank)
                    ?.let { pdf.campo("Resultado", resultadoEvento(it)) }
                evento.motivoEspera
                    ?.let { pdf.campo("Motivo de espera", motivoEspera(it)) }
                evento.motivoIncidenciaReembolso
                    ?.let { pdf.campo("Motivo de incidencia", motivoIncidencia(it)) }
                evento.canalComunicacion
                    ?.takeIf(String::isNotBlank)
                    ?.let { pdf.campo("Canal de comunicación", it) }
                evento.observacion
                    .takeIf(String::isNotBlank)
                    ?.let { pdf.campo("Observación", it) }
                pdf.espacio(8f)
            }
        }
    }

    private fun fecha(valor: Long): String =
        if (valor <= 0L) {
            "No disponible"
        } else {
            SimpleDateFormat(
                "dd/MM/yyyy HH:mm",
                Locale.forLanguageTag("es-ES")
            ).format(Date(valor))
        }

    private fun resultadoTecnico(valor: ResultadoTecnico): String = when (valor) {
        ResultadoTecnico.REPAIR -> "Reparación"
        ResultadoTecnico.REPLACEMENT -> "Sustitución"
        ResultadoTecnico.REFUND -> "Recomendación de reembolso"
    }

    private fun resultadoEvento(valor: String): String = when (valor) {
        "REPAIR" -> "Reparación"
        "REPLACEMENT" -> "Sustitución"
        "REFUND" -> "Reembolso"
        "ESPERA_RESUELTA" -> "Espera resuelta"
        else -> nombreActuacion(valor)
    }

    private fun motivoEspera(valor: MotivoEspera): String = when (valor) {
        MotivoEspera.PART_PENDING -> "Esperando pieza de recambio"
        MotivoEspera.AUTHORIZATION_PENDING -> "Esperando autorización"
        MotivoEspera.CUSTOMER_RESPONSE_PENDING -> "Esperando respuesta del cliente"
        MotivoEspera.SERVICE_PENDING -> "Esperando acción del servicio técnico"
        MotivoEspera.OTHER -> "Otro motivo"
    }

    private fun motivoIncidencia(valor: Any?): String = when (valor?.toString()) {
        "DOCUMENTATION_INCOMPLETE" -> "Documentación o datos incompletos"
        "REFUND_ELIGIBILITY_DOUBT" -> "Duda sobre la elegibilidad del reembolso"
        "AMOUNT_OR_PAYMENT_METHOD_MISMATCH" ->
            "El importe o medio de pago no coincide"
        "CUSTOMER_CONFIRMATION_MISSING" -> "Falta confirmación del cliente"
        "REFUND_UNCONFIRMED" ->
            "El reembolso figura realizado, pero no está confirmado"
        "OTHER" -> "Otro motivo"
        else -> "No disponible"
    }

    private fun nombreActuacion(valor: String?): String = when (valor) {
        "DIAGNOSTICO" -> "Diagnóstico"
        "INICIO_REPARACION" -> "Inicio de reparación"
        "REPARACION_COMPLETADA" -> "Reparación completada"
        "SUSTITUCION_PENDIENTE" -> "Sustitución pendiente"
        "SUSTITUCION_COMPLETADA" -> "Sustitución completada"
        "DERIVACION_REEMBOLSO" -> "Derivación a reembolso"
        "INICIO_ESPERA" -> "Inicio de espera"
        "FIN_ESPERA" -> "Fin de espera"
        "REFUND_INCIDENT_REPORTED" -> "Incidencia de reembolso reportada"
        "REFUND_INCIDENT_RESOLVED" -> "Incidencia de reembolso resuelta"
        "REEMBOLSO_COMPLETADO" -> "Reembolso completado"
        "SUSTITUCION_GESTIONADA" -> "Sustitución gestionada"
        "DEVOLUCION_A_TIENDA" -> "Devolución a tienda"
        "CLIENTE_NOTIFICADO" -> "Cliente notificado"
        "EXPEDIENTE_CERRADO" -> "Expediente cerrado"
        "CAMBIO_ESTADO" -> "Cambio de estado"
        "ACTUACION_TECNICA" -> "Actuación técnica"
        else -> valor
            ?.replace('_', ' ')
            ?.lowercase(Locale.forLanguageTag("es-ES"))
            ?.replaceFirstChar {
                if (it.isLowerCase()) {
                    it.titlecase(Locale.forLanguageTag("es-ES"))
                } else {
                    it.toString()
                }
            }
            ?: "Actuación registrada"
    }

    private class Escritor(
        private val documento: PdfDocument,
        private val expedienteId: String
    ) {
        private val texto = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tinta
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        private val negrita = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tinta
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        private val titulo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = teal
            textSize = 17f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        private val encabezado = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = teal
            textSize = 21f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        private val pie = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secundaria
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        private val paintLinea = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = linea
            strokeWidth = 1f
        }

        private var pagina: PdfDocument.Page? = null
        private var canvas: Canvas? = null
        private var numeroPagina = 0
        private var cursorY = 0f

        init {
            nuevaPagina()
        }

        fun seccion(textoSeccion: String) {
            asegurarEspacio(30f)
            canvas!!.drawText(textoSeccion, MARGEN, cursorY + 15f, titulo)
            cursorY += 23f
        }

        fun campo(etiqueta: String, valor: String) {
            texto("$etiqueta: $valor", negrita)
        }

        fun parrafo(valor: String) {
            texto(valor, texto)
        }

        fun espacio(alto: Float) {
            cursorY += alto
            asegurarEspacio(1f)
        }

        fun terminar() {
            cerrarPagina()
        }

        private fun texto(valor: String, pintura: Paint) {
            val lineas = envolver(valor, pintura, ANCHO - 2f * MARGEN)
            val altoLinea = 15f

            lineas.forEach { lineaTexto ->
                asegurarEspacio(altoLinea)
                if (lineaTexto.isNotEmpty()) {
                    canvas!!.drawText(lineaTexto, MARGEN, cursorY + 11f, pintura)
                }
                cursorY += altoLinea
            }
        }

        private fun envolver(
            valor: String,
            pintura: Paint,
            anchoMaximo: Float
        ): List<String> {
            val resultado = mutableListOf<String>()

            valor.split('\n').forEach { parrafo ->
                val palabras = parrafo.trim().split(Regex("\\s+"))
                    .filter(String::isNotEmpty)

                if (palabras.isEmpty()) {
                    resultado += ""
                } else {
                    var lineaActual = ""

                    palabras.forEach { palabra ->
                        if (pintura.measureText(palabra) > anchoMaximo) {
                            if (lineaActual.isNotEmpty()) {
                                resultado += lineaActual
                                lineaActual = ""
                            }

                            var fragmento = ""
                            palabra.forEach { caracter ->
                                val candidato = fragmento + caracter
                                if (
                                    fragmento.isNotEmpty() &&
                                    pintura.measureText(candidato) > anchoMaximo
                                ) {
                                    resultado += fragmento
                                    fragmento = caracter.toString()
                                } else {
                                    fragmento = candidato
                                }
                            }
                            if (fragmento.isNotEmpty()) resultado += fragmento
                        } else {
                            val candidata = if (lineaActual.isEmpty()) {
                                palabra
                            } else {
                                "$lineaActual $palabra"
                            }

                            if (
                                lineaActual.isNotEmpty() &&
                                pintura.measureText(candidata) > anchoMaximo
                            ) {
                                resultado += lineaActual
                                lineaActual = palabra
                            } else {
                                lineaActual = candidata
                            }
                        }
                    }

                    if (lineaActual.isNotEmpty()) resultado += lineaActual
                }
            }

            return resultado.ifEmpty { listOf("") }
        }

        private fun asegurarEspacio(altoNecesario: Float) {
            if (cursorY + altoNecesario > LIMITE_INFERIOR) {
                cerrarPagina()
                nuevaPagina()
            }
        }

        private fun nuevaPagina() {
            numeroPagina++
            val informacion = PdfDocument.PageInfo.Builder(
                ANCHO,
                ALTO,
                numeroPagina
            ).create()

            pagina = documento.startPage(informacion)
            canvas = pagina!!.canvas
            canvas!!.drawColor(android.graphics.Color.WHITE)
            canvas!!.drawRect(
                0f,
                0f,
                ANCHO.toFloat(),
                9f,
                Paint().apply { color = teal }
            )
            canvas!!.drawText("ServiGarantía", MARGEN, 39f, encabezado)
            canvas!!.drawText(
                "Informe de expediente · $expedienteId",
                MARGEN,
                59f,
                pie
            )
            canvas!!.drawLine(
                MARGEN,
                71f,
                ANCHO - MARGEN,
                71f,
                paintLinea
            )
            cursorY = 88f
        }

        private fun cerrarPagina() {
            val paginaActual = pagina ?: return
            val lienzo = canvas ?: return

            lienzo.drawLine(
                MARGEN,
                ALTO - 42f,
                ANCHO - MARGEN,
                ALTO - 42f,
                paintLinea
            )
            lienzo.drawText(
                "ServiGarantía · Página $numeroPagina",
                MARGEN,
                ALTO - 23f,
                pie
            )
            documento.finishPage(paginaActual)
            pagina = null
            canvas = null
        }
    }
}
