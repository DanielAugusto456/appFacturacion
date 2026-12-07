package com.example.appfacturacion.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.appfacturacion.core.net.ApiError
import kotlinx.coroutines.delay

/** Estado genérico de pantalla: cargando / listo / error. */
sealed interface UiState<out T> {
    data object Cargando : UiState<Nothing>
    data class Listo<T>(val datos: T) : UiState<T>
    data class Error(val error: ApiError) : UiState<Nothing>
}

/** Indicador de carga centrado (estándar en toda la app). */
@Composable
fun Cargando(modifier: Modifier = Modifier, texto: String = "Cargando…") {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CircularProgressIndicator()
            Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Error claro de la API: muestra el mensaje del servidor y, si es un límite de
 * uso (429), una cuenta regresiva con el tiempo que pidió esperar. Nunca reintenta
 * solo: el botón queda deshabilitado hasta que termine la espera.
 */
@Composable
fun ErrorApi(
    error: ApiError,
    modifier: Modifier = Modifier,
    onReintentar: (() -> Unit)? = null,
) {
    Box(modifier = modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        ContenidoError(error = error, onReintentar = onReintentar, modifier = Modifier.fillMaxWidth())
    }
}

/** Variante en línea del error (dentro de un formulario o un banner). */
@Composable
fun ErrorEnLinea(
    error: ApiError,
    modifier: Modifier = Modifier,
    onReintentar: (() -> Unit)? = null,
) {
    ContenidoError(error = error, onReintentar = onReintentar, modifier = modifier)
}

@Composable
private fun ContenidoError(
    error: ApiError,
    onReintentar: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var restante by remember(error) { mutableIntStateOf(error.reintentarEn ?: 0) }

    LaunchedEffect(error) {
        while (restante > 0) {
            delay(1000)
            restante -= 1
        }
    }

    val icono: ImageVector = when {
        error.esSinConexion -> Icons.Outlined.CloudOff
        else -> Icons.Outlined.ErrorOutline
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icono,
            contentDescription = null,
            tint = if (error.esRateLimit) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(48.dp),
        )
        Text(
            text = when {
                error.esRateLimit -> "Límite de uso alcanzado"
                error.esSinConexion -> "Sin conexión"
                else -> "No se pudo completar"
            },
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = if (error.esRateLimit && restante > 0) {
                "${error.mensaje}\nEspera $restante s antes de reintentar."
            } else {
                error.mensaje
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (onReintentar != null) {
            val puedeReintentar = !error.esRateLimit || restante <= 0
            Button(onClick = onReintentar, enabled = puedeReintentar) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(
                    text = if (error.esRateLimit && restante > 0) "Espera $restante s" else "Reintentar",
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

/** Lista vacía (sin resultados de búsqueda, sin facturas, etc.). */
@Composable
fun Vacio(
    mensaje: String,
    modifier: Modifier = Modifier,
    icono: ImageVector = Icons.Outlined.Inbox,
    textoAccion: String? = null,
    onAccion: (() -> Unit)? = null,
) {
    Box(modifier = modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(icono, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.outline)
            Text(
                text = mensaje,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (textoAccion != null && onAccion != null) {
                TextButton(onClick = onAccion) { Text(textoAccion) }
            }
        }
    }
}

/** Renderiza un [UiState] completo con sus estados de carga, error y contenido. */
@Composable
fun <T> EstadoPantalla(
    estado: UiState<T>,
    modifier: Modifier = Modifier,
    onReintentar: (() -> Unit)? = null,
    contenido: @Composable (T) -> Unit,
) {
    when (estado) {
        UiState.Cargando -> Cargando(modifier)
        is UiState.Error -> ErrorApi(estado.error, modifier, onReintentar)
        is UiState.Listo -> contenido(estado.datos)
    }
}
