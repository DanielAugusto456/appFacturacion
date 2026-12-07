package com.example.appfacturacion.ui.pantallas.productos

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Placeholder: se reemplaza en la fase del módulo II (crear/editar producto). */
@Composable
fun ProductoFormScreen(
    productoId: String?,
    onListo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("Formulario de producto en construcción", modifier = Modifier.padding(16.dp))
    }
}
