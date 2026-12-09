package com.nalix.servigarantia.ui.componentes

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

enum class SeccionNavegacionServi {
    Inicio,
    Garantias,
    Productos,
    Metricas
}

@Composable
fun BarraNavegacionServi(
    seccionActual: SeccionNavegacionServi,
    mostrarMetricas: Boolean,
    mostrarNuevaGarantia: Boolean,
    alIrInicio: () -> Unit,
    alIrGarantias: () -> Unit,
    alCrearGarantia: () -> Unit,
    alIrProductos: () -> Unit,
    alIrMetricas: () -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        NavigationBarItem(
            selected = seccionActual == SeccionNavegacionServi.Inicio,
            onClick = alIrInicio,
            icon = {
                Icon(
                    imageVector = Icons.Default.Home,
                    contentDescription = null
                )
            },
            label = { Text("Inicio") }
        )

        NavigationBarItem(
            selected = seccionActual == SeccionNavegacionServi.Garantias,
            onClick = alIrGarantias,
            icon = {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null
                )
            },
            label = { Text("Garantías") }
        )

        if (mostrarNuevaGarantia) {
            NavigationBarItem(
                selected = false,
                onClick = alCrearGarantia,
                icon = {
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Crear nueva garantía"
                            )
                        }
                    }
                },
                label = null
            )
        }

        NavigationBarItem(
            selected = seccionActual == SeccionNavegacionServi.Productos,
            onClick = alIrProductos,
            icon = {
                Icon(
                    imageVector = Icons.Default.Inventory2,
                    contentDescription = null
                )
            },
            label = { Text("Productos") }
        )

        if (mostrarMetricas) {
            NavigationBarItem(
                selected = seccionActual == SeccionNavegacionServi.Metricas,
                onClick = alIrMetricas,
                icon = {
                    Icon(
                        imageVector = Icons.Default.BarChart,
                        contentDescription = null
                    )
                },
                label = { Text("Métricas") }
            )
        }
    }
}
