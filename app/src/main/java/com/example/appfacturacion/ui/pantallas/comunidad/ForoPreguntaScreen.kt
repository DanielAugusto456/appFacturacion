package com.example.appfacturacion.ui.pantallas.comunidad

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.appfacturacion.core.AppGraph
import com.example.appfacturacion.core.net.ApiError
import com.example.appfacturacion.core.net.ApiResult
import com.example.appfacturacion.core.net.apiCall
import com.example.appfacturacion.core.util.Validadores
import com.example.appfacturacion.core.util.fechaHora
import com.example.appfacturacion.data.api.ApiService
import com.example.appfacturacion.data.model.PreguntaDto
import com.example.appfacturacion.data.model.PreguntaReq
import com.example.appfacturacion.data.model.RespuestaDto
import com.example.appfacturacion.data.model.RespuestaReq
import com.example.appfacturacion.ui.LocalGrafo
import com.example.appfacturacion.ui.components.Aviso
import com.example.appfacturacion.ui.components.AvisoTipo
import com.example.appfacturacion.ui.components.BotonPrincipal
import com.example.appfacturacion.ui.components.BotonSecundario
import com.example.appfacturacion.ui.components.CampoTexto
import com.example.appfacturacion.ui.components.EstadoPantalla
import com.example.appfacturacion.ui.components.TarjetaContenido
import com.example.appfacturacion.ui.components.TituloSeccion
import com.example.appfacturacion.ui.components.UiState
import com.example.appfacturacion.ui.components.Vacio
import com.example.appfacturacion.ui.navegacion.Rutas
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** MÓDULO VII: detalle del foro — crear una pregunta o leer/contestar una existente. */
private class ForoViewModel(private val grafo: AppGraph) : ViewModel() {

    private val api: ApiService get() = grafo.api

    var estado by mutableStateOf<UiState<PreguntaDto>>(UiState.Cargando)
        private set

    var cargando by mutableStateOf(false)
        private set

    var error by mutableStateOf<ApiError?>(null)
        private set

    var mensajeExito by mutableStateOf<String?>(null)
        private set

    /** Se incrementa al publicar una respuesta (sirve para limpiar el campo). */
    var revisionRespuestas by mutableStateOf(0)
        private set

    fun cargar(id: String) {
        estado = UiState.Cargando
        viewModelScope.launch {
            when (val r = apiCall { api.pregunta(id) }) {
                is ApiResult.Failure -> estado = UiState.Error(r.error)
                is ApiResult.Success -> {
                    val pregunta = r.data.pregunta
                    estado = if (pregunta == null) {
                        UiState.Error(ApiError(mensaje = "No se encontró la pregunta solicitada."))
                    } else {
                        UiState.Listo(pregunta)
                    }
                }
            }
        }
    }

    fun publicar(titulo: String, contenido: String) {
        error = null
        mensajeExito = null
        cargando = true
        viewModelScope.launch {
            when (val r = apiCall { api.crearPregunta(PreguntaReq(titulo = titulo.trim(), contenido = contenido.trim())) }) {
                is ApiResult.Failure -> {
                    error = r.error
                    cargando = false
                }
                is ApiResult.Success -> {
                    mensajeExito = r.data.mensaje ?: "Pregunta publicada."
                    cargando = false
                }
            }
        }
    }

    fun responder(preguntaId: String, contenido: String) {
        error = null
        cargando = true
        viewModelScope.launch {
            when (val r = apiCall { api.responderPregunta(preguntaId, RespuestaReq(contenido = contenido.trim())) }) {
                is ApiResult.Failure -> {
                    error = r.error
                    cargando = false
                }
                is ApiResult.Success -> {
                    cargando = false
                    revisionRespuestas++
                    // Recarga la pregunta con su nueva respuesta.
                    cargar(preguntaId)
                }
            }
        }
    }
}

@Composable
fun ForoPreguntaScreen(
    preguntaId: String?,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val grafo = LocalGrafo.current
    val vm: ForoViewModel = viewModel { ForoViewModel(grafo) }

    // "nueva" (o null) = crear pregunta; cualquier otro valor = ver detalle.
    val esNueva = preguntaId == null || preguntaId == Rutas.NUEVA
    val idPregunta = if (esNueva) null else preguntaId

    LaunchedEffect(idPregunta) {
        if (idPregunta != null) vm.cargar(idPregunta)
    }

    Column(modifier = modifier.fillMaxSize()) {
        BarraVolver(titulo = if (esNueva) "Nueva pregunta" else "Pregunta del foro", onVolver = onVolver)

        if (idPregunta == null) {
            FormularioNuevaPregunta(vm = vm, onVolver = onVolver)
        } else {
            EstadoPantalla(
                estado = vm.estado,
                modifier = Modifier.fillMaxWidth().weight(1f),
                onReintentar = { vm.cargar(idPregunta) },
            ) { pregunta ->
                DetallePregunta(pregunta = pregunta, preguntaId = idPregunta, vm = vm)
            }
        }
    }
}

/* --------------------------- Crear pregunta nueva --------------------------- */

@Composable
private fun FormularioNuevaPregunta(vm: ForoViewModel, onVolver: () -> Unit) {
    var titulo by rememberSaveable { mutableStateOf("") }
    var contenido by rememberSaveable { mutableStateOf("") }
    var errTitulo by remember { mutableStateOf<String?>(null) }
    var errContenido by remember { mutableStateOf<String?>(null) }

    val exito = vm.mensajeExito
    LaunchedEffect(exito) {
        if (exito != null) {
            delay(900)
            onVolver()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Text(
            text = "Cuenta tu duda o comparte lo que sabes del tema con la comunidad.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))

        val error = vm.error
        if (error != null) {
            Aviso(error.mensaje, tipo = AvisoTipo.ERROR)
            Spacer(Modifier.height(12.dp))
        }
        if (exito != null) {
            Aviso(exito, tipo = AvisoTipo.EXITO)
            Spacer(Modifier.height(12.dp))
        }

        CampoTexto(
            valor = titulo,
            onCambio = { titulo = it; errTitulo = null },
            etiqueta = "Título",
            requerido = true,
            error = errTitulo,
            habilitado = !vm.cargando,
            unaLinea = false,
            maxLineas = 2,
        )
        Spacer(Modifier.height(12.dp))
        CampoTexto(
            valor = contenido,
            onCambio = { contenido = it; errContenido = null },
            etiqueta = "Contenido",
            requerido = true,
            error = errContenido,
            ayuda = "Describe tu pregunta con detalle.",
            habilitado = !vm.cargando,
            unaLinea = false,
            maxLineas = 8,
        )
        Spacer(Modifier.height(20.dp))

        BotonPrincipal(
            texto = "Publicar",
            onClick = {
                errTitulo = Validadores.requerido(titulo, "título")
                errContenido = Validadores.requerido(contenido, "contenido")
                if (errTitulo == null && errContenido == null) {
                    vm.publicar(titulo = titulo, contenido = contenido)
                }
            },
            cargando = vm.cargando,
        )
        Spacer(Modifier.height(8.dp))
        BotonSecundario(texto = "Cancelar", onClick = onVolver, habilitado = !vm.cargando)
    }
}

/* ----------------------------- Detalle de pregunta ----------------------------- */

@Composable
private fun DetallePregunta(pregunta: PreguntaDto, preguntaId: String, vm: ForoViewModel) {
    var respuesta by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(vm.revisionRespuestas) {
        if (vm.revisionRespuestas > 0) respuesta = ""
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        TarjetaContenido {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AvatarAutor(foto = pregunta.autorFotoUrl)
                    Spacer(Modifier.size(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = pregunta.autor ?: "Usuario",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                        )
                        if (!pregunta.matricula.isNullOrBlank()) {
                            Text(
                                text = "Matrícula ${pregunta.matricula}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Text(
                        text = pregunta.creado.fechaHora(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = pregunta.titulo ?: "Sin título",
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = pregunta.contenido ?: "",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }

        val respuestas = pregunta.respuestas ?: emptyList()
        TituloSeccion("Respuestas (${respuestas.size})")

        if (respuestas.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                Vacio(mensaje = "Sé el primero en responder")
            }
        } else {
            respuestas.forEach { item -> TarjetaRespuesta(respuesta = item) }
            Spacer(Modifier.height(8.dp))
        }

        val error = vm.error
        if (error != null) {
            Aviso(error.mensaje, tipo = AvisoTipo.ERROR)
            Spacer(Modifier.height(12.dp))
        }

        CampoTexto(
            valor = respuesta,
            onCambio = { respuesta = it },
            etiqueta = "Escribe una respuesta",
            habilitado = !vm.cargando,
            unaLinea = false,
            maxLineas = 5,
        )
        Spacer(Modifier.height(12.dp))
        BotonPrincipal(
            texto = "Responder",
            onClick = { vm.responder(preguntaId = preguntaId, contenido = respuesta) },
            cargando = vm.cargando,
            habilitado = respuesta.isNotBlank(),
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun TarjetaRespuesta(respuesta: RespuestaDto) {
    TarjetaContenido(modifier = Modifier.padding(bottom = 8.dp)) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarAutor(foto = respuesta.autorFotoUrl, tamano = 30.dp)
                Spacer(Modifier.size(8.dp))
                Text(
                    text = respuesta.autor ?: "Usuario",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                )
                Text(
                    text = respuesta.creado.fechaHora(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = respuesta.contenido ?: "",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** Foto redonda del autor; si no hay foto, un ícono Person sobre un fondo neutro. */
@Composable
private fun AvatarAutor(foto: String?, tamano: Dp = 36.dp) {
    if (!foto.isNullOrBlank()) {
        AsyncImage(
            model = foto,
            contentDescription = "Foto de autor",
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(tamano).clip(CircleShape),
        )
    } else {
        Box(
            modifier = Modifier
                .size(tamano)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(tamano * 0.62f),
            )
        }
    }
}

/** Barra superior con la flecha de retorno. */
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
