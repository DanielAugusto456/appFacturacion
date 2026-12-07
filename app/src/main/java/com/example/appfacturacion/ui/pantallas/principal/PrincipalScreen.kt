package com.example.appfacturacion.ui.pantallas.principal

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.SpaceDashboard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.appfacturacion.ui.navegacion.Pestanas
import com.example.appfacturacion.ui.pantallas.clientes.ClientesScreen
import com.example.appfacturacion.ui.pantallas.comunidad.ComunidadScreen
import com.example.appfacturacion.ui.pantallas.dashboard.DashboardScreen
import com.example.appfacturacion.ui.pantallas.facturas.FacturasScreen
import com.example.appfacturacion.ui.pantallas.productos.ProductosScreen

private data class Pestana(
    val ruta: String,
    val titulo: String,
    val icono: ImageVector,
)

private val pestanas = listOf(
    Pestana(Pestanas.DASHBOARD, "Inicio", Icons.Filled.SpaceDashboard),
    Pestana(Pestanas.FACTURAS, "Facturas", Icons.Filled.ReceiptLong),
    Pestana(Pestanas.CLIENTES, "Clientes", Icons.Filled.Group),
    Pestana(Pestanas.PRODUCTOS, "Productos", Icons.Filled.Inventory2),
    Pestana(Pestanas.COMUNIDAD, "Comunidad", Icons.Filled.MenuBook),
)

/**
 * Pantalla principal con barra de navegación inferior y las cinco secciones.
 * La foto de perfil (arriba) abre la pantalla de cuenta.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrincipalScreen(
    onAbrirFactura: (String) -> Unit,
    onEmitir: () -> Unit,
    onEditarCliente: (String?) -> Unit,
    onEditarProducto: (String?) -> Unit,
    onAbrirNoticia: (Int) -> Unit,
    onAbrirPregunta: (String?) -> Unit,
    onPerfil: () -> Unit,
    modifier: Modifier = Modifier,
    onEditarBorrador: (String) -> Unit = {},
) {
    val navInterno = rememberNavController()
    val entrada by navInterno.currentBackStackEntryAsState()
    val rutaActual = entrada?.destination
    val pestanaActual = pestanas.firstOrNull { pestana ->
        rutaActual?.hierarchy?.any { it.route == pestana.ruta } == true
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(pestanaActual?.titulo ?: "Facturación e-CF") },
                actions = {
                    IconButton(onClick = onPerfil) {
                        Icon(Icons.Filled.Person, contentDescription = "Mi cuenta")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                    titleContentColor = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary,
                ),
            )
        },
        bottomBar = {
            NavigationBar {
                pestanas.forEach { pestana ->
                    NavigationBarItem(
                        selected = rutaActual?.hierarchy?.any { it.route == pestana.ruta } == true,
                        onClick = {
                            navInterno.navigate(pestana.ruta) {
                                popUpTo(navInterno.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(pestana.icono, contentDescription = pestana.titulo) },
                        label = { Text(pestana.titulo) },
                    )
                }
            }
        },
        floatingActionButton = {
            if (pestanaActual?.ruta == Pestanas.FACTURAS) {
                ExtendedFloatingActionButton(
                    onClick = onEmitir,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Emitir") },
                )
            }
        },
    ) { interno ->
        NavHost(
            navController = navInterno,
            startDestination = Pestanas.DASHBOARD,
            modifier = Modifier.padding(interno).fillMaxSize(),
        ) {
            composable(Pestanas.DASHBOARD) {
                DashboardScreen(
                    onAbrirFactura = onAbrirFactura,
                    onEmitir = onEmitir,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            composable(Pestanas.FACTURAS) {
                FacturasScreen(
                    onAbrirFactura = onAbrirFactura,
                    onEmitir = onEmitir,
                    onEditarBorrador = onEditarBorrador,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            composable(Pestanas.CLIENTES) {
                ClientesScreen(onEditar = onEditarCliente, modifier = Modifier.fillMaxSize())
            }
            composable(Pestanas.PRODUCTOS) {
                ProductosScreen(onEditar = onEditarProducto, modifier = Modifier.fillMaxSize())
            }
            composable(Pestanas.COMUNIDAD) {
                ComunidadScreen(
                    onAbrirNoticia = onAbrirNoticia,
                    onAbrirPregunta = onAbrirPregunta,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}
