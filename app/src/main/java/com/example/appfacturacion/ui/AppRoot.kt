package com.example.appfacturacion.ui

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.appfacturacion.ui.navegacion.Rutas
import com.example.appfacturacion.ui.pantallas.auth.CambiarClaveScreen
import com.example.appfacturacion.ui.pantallas.auth.LoginScreen
import com.example.appfacturacion.ui.pantallas.auth.RecuperarScreen
import com.example.appfacturacion.ui.pantallas.auth.RegistroScreen
import com.example.appfacturacion.ui.pantallas.clientes.ClienteFormScreen
import com.example.appfacturacion.ui.pantallas.clientes.ClientesScreen
import com.example.appfacturacion.ui.pantallas.comunidad.ComunidadScreen
import com.example.appfacturacion.ui.pantallas.comunidad.ForoPreguntaScreen
import com.example.appfacturacion.ui.pantallas.comunidad.NoticiaDetalleScreen
import com.example.appfacturacion.ui.pantallas.dashboard.DashboardScreen
import com.example.appfacturacion.ui.pantallas.facturas.EmisionScreen
import com.example.appfacturacion.ui.pantallas.facturas.FacturaDetalleScreen
import com.example.appfacturacion.ui.pantallas.facturas.FacturasScreen
import com.example.appfacturacion.ui.pantallas.facturas.NotaCreditoScreen
import com.example.appfacturacion.ui.pantallas.perfil.EmpresaScreen
import com.example.appfacturacion.ui.pantallas.perfil.PerfilScreen
import com.example.appfacturacion.ui.pantallas.principal.PrincipalScreen
import com.example.appfacturacion.ui.pantallas.productos.ProductoFormScreen
import com.example.appfacturacion.ui.pantallas.productos.ProductosScreen

/**
 * Raíz de la navegación: decide por dónde empieza (sesión guardada en el teléfono)
 * y escucha la expiración del token (401) para volver al login.
 */
@Composable
fun AppRoot() {
    val grafo = LocalGrafo.current
    val nav = rememberNavController()
    val contexto = LocalContext.current

    LaunchedEffect(Unit) {
        grafo.session.expirada.collect {
            Toast.makeText(contexto, "Tu sesión expiró. Inicia sesión de nuevo.", Toast.LENGTH_LONG).show()
            nav.ir(Rutas.LOGIN)
        }
    }

    val inicio = when {
        grafo.session.haySesion && grafo.session.debeCambiarClave -> Rutas.CAMBIAR_CLAVE
        grafo.session.haySesion -> Rutas.PRINCIPAL
        else -> Rutas.LOGIN
    }

    NavHost(navController = nav, startDestination = inicio) {

        composable(Rutas.LOGIN) {
            LoginScreen(
                onEntrar = { debeCambiar ->
                    nav.ir(if (debeCambiar) Rutas.CAMBIAR_CLAVE else Rutas.PRINCIPAL)
                },
                onRegistro = { nav.navigate(Rutas.REGISTRO) },
                onRecuperar = { nav.navigate(Rutas.RECUPERAR) },
            )
        }

        composable(Rutas.REGISTRO) {
            RegistroScreen(onListo = { nav.popBackStack() })
        }

        composable(Rutas.RECUPERAR) {
            RecuperarScreen(
                onListo = { nav.popBackStack() },
                onLogin = { nav.ir(Rutas.LOGIN) },
            )
        }

        composable(Rutas.CAMBIAR_CLAVE) {
            CambiarClaveScreen(
                onCambiada = { nav.ir(Rutas.PRINCIPAL) },
                onCerrarSesion = { nav.ir(Rutas.LOGIN) },
            )
        }

        composable(Rutas.PRINCIPAL) {
            PrincipalScreen(
                onAbrirFactura = { nav.navigate(Rutas.factura(it)) },
                onEmitir = { nav.navigate(Rutas.EMITIR) },
                onEditarCliente = { nav.navigate(Rutas.cliente(it)) },
                onEditarProducto = { nav.navigate(Rutas.producto(it)) },
                onAbrirNoticia = { nav.navigate(Rutas.noticia(it)) },
                onAbrirPregunta = { nav.navigate(Rutas.pregunta(it)) },
                onPerfil = { nav.navigate(Rutas.PERFIL) },
                onEditarBorrador = { nav.navigate(Rutas.emitirBorrador(it)) },
            )
        }

        composable(Rutas.PERFIL) {
            PerfilScreen(
                onVolver = { nav.popBackStack() },
                onCambiarClave = { nav.navigate(Rutas.CAMBIAR_CLAVE) },
                onCerrarSesion = { nav.ir(Rutas.LOGIN) },
                onMiEmpresa = { nav.navigate(Rutas.EMPRESA) },
            )
        }

        composable(Rutas.EMPRESA) {
            EmpresaScreen(onVolver = { nav.popBackStack() })
        }

        composable(Rutas.EMITIR) {
            EmisionScreen(
                onEmitida = { id -> nav.ir(Rutas.factura(id)) },
                onCancelar = { nav.popBackStack() },
            )
        }

        composable(
            route = Rutas.EMITIR_BORRADOR,
            arguments = listOf(navArgument("borradorId") { type = NavType.StringType }),
        ) { entrada ->
            EmisionScreen(
                borradorId = entrada.arguments?.getString("borradorId"),
                onEmitida = { id -> nav.ir(Rutas.factura(id)) },
                onCancelar = { nav.popBackStack() },
            )
        }

        composable(
            route = Rutas.FACTURA,
            arguments = listOf(navArgument("id") { type = NavType.StringType }),
        ) { entrada ->
            FacturaDetalleScreen(
                facturaId = entrada.arguments?.getString("id").orEmpty(),
                onVolver = { nav.popBackStack() },
                onAbrirNotaCredito = { nav.navigate(Rutas.notaCredito(it)) },
            )
        }

        composable(
            route = Rutas.NOTA_CREDITO,
            arguments = listOf(navArgument("id") { type = NavType.StringType }),
        ) { entrada ->
            NotaCreditoScreen(
                facturaId = entrada.arguments?.getString("id").orEmpty(),
                onVolver = { nav.popBackStack() },
            )
        }

        composable(
            route = Rutas.CLIENTE,
            arguments = listOf(navArgument("id") { type = NavType.StringType }),
        ) { entrada ->
            ClienteFormScreen(
                clienteId = entrada.arguments?.getString("id")?.takeIf { it != Rutas.NUEVO },
                onListo = { nav.popBackStack() },
            )
        }

        composable(
            route = Rutas.PRODUCTO,
            arguments = listOf(navArgument("id") { type = NavType.StringType }),
        ) { entrada ->
            ProductoFormScreen(
                productoId = entrada.arguments?.getString("id")?.takeIf { it != Rutas.NUEVO },
                onListo = { nav.popBackStack() },
            )
        }

        composable(
            route = Rutas.NOTICIA,
            arguments = listOf(navArgument("id") { type = NavType.IntType }),
        ) { entrada ->
            NoticiaDetalleScreen(
                noticiaId = entrada.arguments?.getInt("id") ?: 0,
                onVolver = { nav.popBackStack() },
            )
        }

        composable(
            route = Rutas.PREGUNTA,
            arguments = listOf(navArgument("id") { type = NavType.StringType }),
        ) { entrada ->
            ForoPreguntaScreen(
                preguntaId = entrada.arguments?.getString("id")?.takeIf { it != Rutas.NUEVA },
                onVolver = { nav.popBackStack() },
            )
        }
    }
}

/** Navega descartando el historial (evita volver al login con "atrás"). */
private fun NavHostController.ir(ruta: String) {
    navigate(ruta) {
        popUpTo(0) { inclusive = true }
        launchSingleTop = true
    }
}
