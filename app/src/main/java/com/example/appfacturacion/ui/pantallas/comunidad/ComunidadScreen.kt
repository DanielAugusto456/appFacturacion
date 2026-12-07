package com.example.appfacturacion.ui.pantallas.comunidad

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.appfacturacion.core.AppGraph
import com.example.appfacturacion.core.net.ApiResult
import com.example.appfacturacion.core.net.apiCall
import com.example.appfacturacion.core.util.fechaCorta
import com.example.appfacturacion.core.util.fechaHora
import com.example.appfacturacion.data.api.ApiService
import com.example.appfacturacion.data.model.*
import com.example.appfacturacion.ui.LocalGrafo
import com.example.appfacturacion.ui.components.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Tamaño de página de noticias (por_pagina lo controla el cliente). */
private const val POR_PAGINA = 10

private data class NoticiasPagina(
    val noticias: List<NoticiaDto>,
    val pagina: Int,
    val total: Int,
)

private data class PreguntasPagina(
    val preguntas: List<PreguntaDto>,
    val pagina: Int,
    val total: Int,
)

/** MÓDULO VII: noticias, videos y foro de la comunidad. */
private class ComunidadViewModel(private val grafo: AppGraph) : ViewModel() {

    private val api: ApiService get() = grafo.api

    var noticias by mutableStateOf<UiState<NoticiasPagina>>(UiState.Cargando)
        private set
    var videos by mutableStateOf<UiState<List<VideoDto>>>(UiState.Cargando)
        private set
    var preguntas by mutableStateOf<UiState<PreguntasPagina>>(UiState.Cargando)
        private set

    var paginaNoticias by mutableStateOf(1)
        private set
    var paginaPreguntas by mutableStateOf(1)
        private set
    var consultaPreguntas by mutableStateOf("")
        private set

    /** true cuando una página posterior a la primera volvió vacía: no hay más. */
    var sinMasPaginas by mutableStateOf(false)
        private set

    private var consultaCargada: String? = null

    /** Carga solo lo que aún no está listo (evita recargar al volver a la pestaña). */
    fun cargarInicial() {
        if (noticias !is UiState.Listo) cargarNoticias(1)
        if (videos !is UiState.Listo) cargarVideos()
    }

    fun cargarNoticias(pagina: Int = 1) {
        paginaNoticias = pagina
        noticias = UiState.Cargando
        viewModelScope.launch {
            when (val r = apiCall { api.noticias(pagina = pagina, porPagina = POR_PAGINA) }) {
                is ApiResult.Failure -> noticias = UiState.Error(r.error)
                is ApiResult.Success -> noticias = UiState.Listo(
                    NoticiasPagina(
                        noticias = r.data.noticias ?: emptyList(),
                        pagina = r.data.pagina ?: pagina,
                        total = r.data.total ?: 0,
                    ),
                )
            }
        }
    }

    fun cargarVideos() {
        videos = UiState.Cargando
        viewModelScope.launch {
            when (val r = apiCall { api.videos() }) {
                is ApiResult.Failure -> videos = UiState.Error(r.error)
                is ApiResult.Success -> videos = UiState.Listo(r.data.videos ?: emptyList())
            }
        }
    }

    /**
     * Busca y pagina las preguntas del foro (alcance "todos").
     * Si la API no expone el tamaño de página, se detecta el fin preguntando la
     * página siguiente: si viene vacía se vuelve a la anterior y se deshabilita
     * "Siguiente", sin quedar en bucle.
     */
    fun cargarPreguntas(consulta: String, pagina: Int = 1) {
        val limpia = consulta.trim()
        if (pagina == 1 && limpia == consultaCargada && preguntas is UiState.Listo) return
        solicitarPreguntas(limpia, pagina)
    }

    private fun solicitarPreguntas(consulta: String, pagina: Int) {
        if (pagina == 1) sinMasPaginas = false
        consultaCargada = consulta
        paginaPreguntas = pagina
        preguntas = UiState.Cargando
        viewModelScope.launch {
            when (
                val r = apiCall {
                    api.preguntas(
                        buscar = consulta.ifBlank { null },
                        alcance = "todos",
                        pagina = pagina,
                    )
                }
            ) {
                is ApiResult.Failure -> preguntas = UiState.Error(r.error)
                is ApiResult.Success -> {
                    val lista = r.data.preguntas ?: emptyList()
                    if (pagina > 1 && lista.isEmpty()) {
                        // No hay más páginas: regresa a la anterior y bloquea "Siguiente".
                        solicitarPreguntas(consulta, pagina - 1)
                        sinMasPaginas = true
                    } else {
                        preguntas = UiState.Listo(
                            PreguntasPagina(
                                preguntas = lista,
                                pagina = pagina,
                                total = r.data.total ?: 0,
                            ),
                        )
                    }
                }
            }
        }
    }
}

/* --------------------------------- Pantalla --------------------------------- */

@Composable
fun ComunidadScreen(
    onAbrirNoticia: (Int) -> Unit,
    onAbrirPregunta: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val grafo = LocalGrafo.current
    val vm: ComunidadViewModel = viewModel { ComunidadViewModel(grafo) }
    var pestana by rememberSaveable { mutableStateOf(0) }

    LaunchedEffect(Unit) { vm.cargarInicial() }

    Column(modifier = modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = pestana) {
            Tab(selected = pestana == 0, onClick = { pestana = 0 }, text = { Text("Noticias") })
            Tab(selected = pestana == 1, onClick = { pestana = 1 }, text = { Text("Videos") })
            Tab(selected = pestana == 2, onClick = { pestana = 2 }, text = { Text("Foro") })
        }
        Box(Modifier.fillMaxWidth().weight(1f)) {
            when (pestana) {
                0 -> PestanaNoticias(vm = vm, onAbrirNoticia = onAbrirNoticia)
                1 -> PestanaVideos(vm = vm)
                else -> PestanaForo(vm = vm, onAbrirPregunta = onAbrirPregunta)
            }
        }
    }
}

/* --------------------------------- Noticias --------------------------------- */

@Composable
private fun PestanaNoticias(vm: ComunidadViewModel, onAbrirNoticia: (Int) -> Unit) {
    when (val r = vm.noticias) {
        UiState.Cargando -> Cargando()
        is UiState.Error -> ErrorApi(r.error, onReintentar = { vm.cargarNoticias(vm.paginaNoticias) })
        is UiState.Listo -> {
            val datos = r.datos
            if (datos.noticias.isEmpty()) {
                Vacio("No hay noticias disponibles.")
            } else {
                Column(Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(datos.noticias) { noticia ->
                            TarjetaNoticia(noticia = noticia) { noticia.id?.let(onAbrirNoticia) }
                        }
                    }
                    val totalPaginas = ((datos.total + POR_PAGINA - 1) / POR_PAGINA).coerceAtLeast(1)
                    Paginacion(
                        pagina = datos.pagina,
                        totalPaginas = if (totalPaginas > 1) totalPaginas else null,
                        haySiguiente = datos.pagina < totalPaginas,
                        onAnterior = { vm.cargarNoticias(datos.pagina - 1) },
                        onSiguiente = { vm.cargarNoticias(datos.pagina + 1) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaNoticia(noticia: NoticiaDto, onClick: () -> Unit) {
    TarjetaContenido(onClick = onClick) {
        Column {
            val imagen = noticia.imagen
            if (!imagen.isNullOrBlank()) {
                AsyncImage(
                    model = imagen,
                    contentDescription = noticia.titulo,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(150.dp),
                )
            }
            Column(Modifier.padding(12.dp)) {
                Text(
                    text = noticia.titulo ?: "Sin título",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val descripcion = noticia.descripcion
                if (!descripcion.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = descripcion,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = noticia.fecha.fechaCorta(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/* ---------------------------------- Videos ---------------------------------- */

@Composable
private fun PestanaVideos(vm: ComunidadViewModel) {
    val contexto = LocalContext.current

    when (val r = vm.videos) {
        UiState.Cargando -> Cargando()
        is UiState.Error -> ErrorApi(r.error, onReintentar = { vm.cargarVideos() })
        is UiState.Listo -> {
            if (r.datos.isEmpty()) {
                Vacio("No hay videos disponibles.")
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(r.datos) { video ->
                        TarjetaVideo(video = video) {
                            val url = video.url
                            if (!url.isNullOrBlank()) {
                                try {
                                    contexto.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                } catch (e: Exception) {
                                    Toast.makeText(contexto, "No se pudo abrir el video.", Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaVideo(video: VideoDto, onReproducir: () -> Unit) {
    TarjetaContenido(onClick = onReproducir) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            val miniatura = video.miniatura
            if (!miniatura.isNullOrBlank()) {
                AsyncImage(
                    model = miniatura,
                    contentDescription = video.nombre,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.width(120.dp).height(72.dp).clip(RoundedCornerShape(8.dp)),
                )
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = video.nombre ?: "Video",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Reproducir en YouTube",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
            }
        }
    }
}

/* ----------------------------------- Foro ----------------------------------- */

@Composable
private fun PestanaForo(vm: ComunidadViewModel, onAbrirPregunta: (String?) -> Unit) {
    var consulta by rememberSaveable { mutableStateOf("") }

    // Buscador con espera (debounce) para no martillar la API en cada tecla.
    LaunchedEffect(consulta) {
        delay(450)
        vm.cargarPreguntas(consulta)
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CampoTexto(
                valor = consulta,
                onCambio = { consulta = it },
                etiqueta = "Buscar en el foro",
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(onClick = { onAbrirPregunta(null) }) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Preguntar", modifier = Modifier.padding(start = 4.dp))
            }
        }

        Box(Modifier.fillMaxSize()) {
            when (val r = vm.preguntas) {
                UiState.Cargando -> Cargando()
                is UiState.Error -> ErrorApi(r.error, onReintentar = { vm.cargarPreguntas(vm.consultaPreguntas) })
                is UiState.Listo -> {
                    val datos = r.datos
                    if (datos.preguntas.isEmpty()) {
                        Vacio(
                            mensaje = if (vm.consultaPreguntas.isBlank()) {
                                "Aún no hay preguntas en el foro."
                            } else {
                                "No se encontraron preguntas."
                            },
                        )
                    } else {
                        Column(Modifier.fillMaxSize()) {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().weight(1f),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(datos.preguntas) { pregunta ->
                                    TarjetaPregunta(pregunta = pregunta) {
                                        pregunta.id?.let(onAbrirPregunta)
                                    }
                                }
                            }
                            Paginacion(
                                pagina = datos.pagina,
                                totalPaginas = null,
                                haySiguiente = !vm.sinMasPaginas && datos.preguntas.isNotEmpty(),
                                onAnterior = { vm.cargarPreguntas(vm.consultaPreguntas, datos.pagina - 1) },
                                onSiguiente = { vm.cargarPreguntas(vm.consultaPreguntas, datos.pagina + 1) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaPregunta(pregunta: PreguntaDto, onClick: () -> Unit) {
    TarjetaContenido(onClick = onClick) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!pregunta.autorFotoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = pregunta.autorFotoUrl,
                        contentDescription = "Foto de ${pregunta.autor ?: "autor"}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(28.dp).clip(CircleShape),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = pregunta.autor ?: "Usuario",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = pregunta.creado.fechaHora(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = pregunta.titulo ?: "Sin título",
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Respuestas: ${pregunta.totalRespuestas ?: 0}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/* -------------------------------- Paginación -------------------------------- */

@Composable
private fun Paginacion(
    pagina: Int,
    totalPaginas: Int?,
    haySiguiente: Boolean,
    onAnterior: () -> Unit,
    onSiguiente: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedButton(onClick = onAnterior, enabled = pagina > 1) {
            Text("Anterior")
        }
        Text(
            text = if (totalPaginas != null) "Página $pagina de $totalPaginas" else "Página $pagina",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(onClick = onSiguiente, enabled = haySiguiente) {
            Text("Siguiente")
        }
    }
}
