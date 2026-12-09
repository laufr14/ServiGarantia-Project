package com.nalix.servigarantia.presentacion.garantias

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nalix.servigarantia.dominio.modelo.ExpedienteGarantia
import com.nalix.servigarantia.dominio.modelo.MotivoIncidenciaReembolso

@Composable
fun DialogoIncidenciaReembolso(
    expediente: ExpedienteGarantia,
    productoNombre: String,
    clienteNombre: String?,
    cargando: Boolean,
    alCancelar: () -> Unit,
    alConfirmar: (MotivoIncidenciaReembolso, String) -> Unit
) {
    var motivo by remember(expediente.id) {
        mutableStateOf<MotivoIncidenciaReembolso?>(null)
    }
    var observacion by remember(expediente.id) { mutableStateOf("") }
    var desplegarMotivos by remember(expediente.id) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text("Plantear incidencia de reembolso") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            productoNombre.ifBlank { "Producto no disponible" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            clienteNombre?.takeIf(String::isNotBlank)
                                ?: "Cliente no disponible",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Expediente · ${referenciaCorta(expediente.id)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Motivo de la incidencia",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text("Obligatorio", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error)
                    }
                    Text(
                        "Selecciona el motivo que mejor describe el bloqueo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box {
                        OutlinedButton(
                            onClick = { desplegarMotivos = true },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !cargando
                        ) {
                            Text(
                                motivo?.let(::etiquetaMotivoIncidencia)
                                    ?: "Seleccionar motivo"
                            )
                        }

                        DropdownMenu(
                            expanded = desplegarMotivos,
                            onDismissRequest = { desplegarMotivos = false }
                        ) {
                            MotivoIncidenciaReembolso.entries.forEach { opcion ->
                                DropdownMenuItem(
                                    text = { Text(etiquetaMotivoIncidencia(opcion)) },
                                    onClick = {
                                        motivo = opcion
                                        desplegarMotivos = false
                                    }
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                OutlinedTextField(
                    value = observacion,
                    onValueChange = { observacion = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Observación (opcional)") },
                    placeholder = { Text("Añade contexto útil para el Responsable") },
                    supportingText = { Text("No es necesario repetir el motivo seleccionado.") },
                    minLines = 2,
                    enabled = !cargando
                )
            }
        },
        confirmButton = {
            Button(
                enabled = motivo != null && !cargando,
                onClick = { motivo?.let { alConfirmar(it, observacion.trim()) } }
            ) {
                Text("Confirmar incidencia")
            }
        },
        dismissButton = {
            TextButton(onClick = alCancelar, enabled = !cargando) {
                Text("Cancelar")
            }
        }
    )
}

private fun referenciaCorta(id: String): String =
    id.takeLast(8).uppercase().let { "…$it" }

private fun etiquetaMotivoIncidencia(
    motivo: MotivoIncidenciaReembolso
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
    MotivoIncidenciaReembolso.OTHER ->
        "Otro motivo"
}
