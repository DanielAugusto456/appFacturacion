package com.example.appfacturacion.ui.pantallas.comunidad

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.appfacturacion.core.AppGraph
import com.example.appfacturacion.core.net.ApiError
import com.example.appfacturacion.core.net.ApiResult
import com.example.appfacturacion.core.net.apiCall
import com.example.appfacturacion.core.util.fechaHora
import com.example.appfacturacion.data.api.ApiService
import com.example.appfacturacion.data.model.NoticiaDto
import com.example.appfacturacion.ui.LocalGrafo
import com.example.appfacturacion.ui.components.BotonPrincipal
import com.example.appfacturacion.ui.components.EstadoPantalla
import com.example.appfacturacion.ui.components.UiState
import kotlinx.coroutines.launch

/** MÓDULO VII: detalle de una noticia de la comunidad. */
private class NoticiaDetalleViewModel(private val grafo: AppGraph) : ViewModel() {

    private val api: ApiService get() = grafo.api

    var estado by mutableStateOf<UiState<NoticiaDto>>(UiState.Cargando)
        private set

    fun cargar(id: Int) {
        estado = UiState.Cargando
        viewModelScope.launch {
            when (val r = apiCall { api.noticia(id) }) {
                is ApiResult.Failure -> estado = UiState.Error(r.error)
                is ApiResult.Success -> {
                    val noticia = r.data.noticia
                    estado = if (noticia == null) {
                        UiState.Error(ApiError(mensaje = "No se encontró la noticia solicitada."))
                    } else {
                        UiState.Listo(noticia)
                    }
                }
            }
        }
    }
}

@Composable
fun NoticiaDetalleScreen(
    noticiaId: Int,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val grafo = LocalGrafo.current
    val vm: NoticiaDetalleViewModel = viewModel { NoticiaDetalleViewModel(grafo) }
    val contexto = LocalContext.current

    LaunchedEffect(noticiaId) { vm.cargar(noticiaId) }

    Column(modifier = modifier.fillMaxSize()) {
        BarraVolver(titulo = "Noticia", onVolver = onVolver)

        EstadoPantalla(
            estado = vm.estado,
            modifier = Modifier.fillMaxWidth().weight(1f),
            onReintentar = { vm.cargar(noticiaId) },
        ) { noticia ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                val imagen = noticia.imagen
                if (!imagen.isNullOrBlank()) {
                    AsyncImage(
                        model = imagen,
                        contentDescription = noticia.titulo,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                    Spacer(Modifier.height(16.dp))
                }

                Text(
                    text = noticia.titulo ?: "Sin título",
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = noticia.fecha.fechaHora(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = noticia.contenido ?: "Esta noticia no tiene contenido.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(20.dp))

                val url = noticia.url
                if (!url.isNullOrBlank()) {
                    BotonPrincipal(
                        texto = "Ver noticia original",
                        onClick = { abrirEnNavegador(contexto, url) },
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

/** Barra superior con la flecha de retorno (las pantallas de detalle no usan la barra principal). */
@Composable
private fun BarraVolver(titulo: String, onVolver: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onVolver) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
        }
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}

private fun abrirEnNavegador(contexto: Context, url: String) {
    try {
        contexto.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (e: Exception) {
        Toast.makeText(contexto, "No se pudo abrir el enlace.", Toast.LENGTH_LONG).show()
    }
}
