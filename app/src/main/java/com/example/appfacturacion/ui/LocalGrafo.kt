package com.example.appfacturacion.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.example.appfacturacion.FacturacionApp
import com.example.appfacturacion.core.AppGraph

/** Acceso al grafo de dependencias (API + sesión) desde cualquier composable. */
val LocalGrafo = staticCompositionLocalOf<AppGraph> {
    error("LocalGrafo no está provisto")
}

@Composable
fun proveedorGrafo(content: @Composable () -> Unit) {
    val app = LocalContext.current.applicationContext as FacturacionApp
    CompositionLocalProvider(LocalGrafo provides app.graph, content = content)
}
