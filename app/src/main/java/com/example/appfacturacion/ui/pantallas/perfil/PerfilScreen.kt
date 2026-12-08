package com.example.appfacturacion.ui.pantallas.perfil

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.appfacturacion.R
import com.example.appfacturacion.core.AppGraph
import com.example.appfacturacion.core.net.ApiError
import com.example.appfacturacion.core.net.ApiResult
import com.example.appfacturacion.core.net.apiCall
import com.example.appfacturacion.core.util.Archivos
import com.example.appfacturacion.data.api.ApiService
import kotlinx.coroutines.launch
import java.io.File

private class PerfilViewModel(private val grafo: AppGraph) : ViewModel() {

    private val api: ApiService get() = grafo.api

    var cargando by mutableStateOf(false)
        private set
    var error by mutableStateOf<ApiError?>(null)
        private set
    var mensaje by mutableStateOf<String?>(null)
        private set

    val fotoUrl: String? get() = grafo.session.usuario?.fotoUrl
    val usuario get() = grafo.session.usuario

    fun subirFoto(archivo: File) {
        error = null
        mensaje = null
        cargando = true
        viewModelScope.launch {
            try {
                val bytes = Archivos.comprimir(archivo, maxLado = 512, calidad = 85)
                val parte = Archivos.parteImagen("foto", archivo.name, bytes)
                when (val r = apiCall { api.subirFotoPerfil(parte) }) {
                    is ApiResult.Failure -> error = r.error
                    is ApiResult.Success -> {
                        mensaje = r.data.mensaje ?: "Foto actualizada."
                        val actual = grafo.session.usuario
                        grafo.session.usuario = actual?.copy(fotoUrl = r.data.fotoUrl)
                    }
                }
            } catch (e: Exception) {
                error = ApiError(mensaje = "No se pudo procesar la imagen: ${e.message}")
            } finally {
                cargando = false
            }
        }
    }

    fun quitarFoto() {
        error = null
        mensaje = null
        cargando = true
        viewModelScope.launch {
            when (val r = apiCall { api.eliminarFotoPerfil() }) {
                is ApiResult.Failure -> if (r.error.httpCode != 404) error = r.error
                is ApiResult.Success -> {
                    grafo.session.usuario = grafo.session.usuario?.copy(fotoUrl = null)
                    mensaje = "Foto eliminada."
                }
            }
            cargando = false
        }
    }

    fun cerrarSesion(onListo: () -> Unit) {
        cargando = true
        viewModelScope.launch {
            apiCall { api.logout() }
            grafo.session.limpiar()
            cargando = false
            onListo()
        }
    }
}

@Composable
fun PerfilScreen(
    onVolver: () -> Unit,
    onCambiarClave: () -> Unit,
    onCerrarSesion: () -> Unit,
    onMiEmpresa: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val grafo = com.example.appfacturacion.ui.LocalGrafo.current
    val vm: PerfilViewModel = viewModel { PerfilViewModel(grafo) }
    val contexto = LocalContext.current

    var archivoPendiente by remember { mutableStateOf<File?>(null) }
    var confirmarSalida by remember { mutableStateOf(false) }

    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) archivoPendiente?.let { vm.subirFoto(it) }
    }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            val destino = Archivos.nuevaImagen(contexto)
            try {
                contexto.contentResolver.openInputStream(uri)?.use { entrada ->
                    destino.outputStream().use { salida -> entrada.copyTo(salida) }
                }
                vm.subirFoto(destino)
            } catch (e: Exception) {
                // El error se muestra desde el VM al fallar la subida.
                android.widget.Toast.makeText(contexto, "No se pudo leer la imagen.", android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Mi cuenta", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(20.dp))

        Box(contentAlignment = Alignment.Center) {
            val foto = vm.fotoUrl
            if (foto != null) {
                AsyncImage(
                    model = foto,
                    contentDescription = "Foto de perfil",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(112.dp)
                        .clip(CircleShape),
                )
            } else {
                // Placeholder con la foto del usuario (no confundir con el logo
                // de la app que se muestra en la pantalla de login).
                Image(
                    painter = painterResource(R.drawable.ic_foto_perfil_default),
                    contentDescription = "Sin foto de perfil",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(112.dp)
                        .clip(CircleShape),
                )
            }
            if (vm.cargando) {
                CircularProgressIndicator(
                    modifier = Modifier.size(112.dp),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        val usuario = vm.usuario
        Text(
            usuario?.nombreCompleto ?: "Usuario",
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            usuario?.correo ?: "",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            "Matrícula ${usuario?.matricula ?: ""}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            androidx.compose.material3.OutlinedButton(onClick = {
                val archivo = Archivos.nuevaImagen(contexto)
                archivoPendiente = archivo
                camara.launch(Archivos.uriDe(contexto, archivo))
            }) {
                Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Cámara", modifier = Modifier.padding(start = 6.dp))
            }
            androidx.compose.material3.OutlinedButton(onClick = { galeria.launch(
                androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            ) }) {
                Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Galería", modifier = Modifier.padding(start = 6.dp))
            }
        }

        val error = vm.error
        if (error != null) {
            Spacer(Modifier.height(12.dp))
            com.example.appfacturacion.ui.components.Aviso(
                error.mensaje,
                tipo = com.example.appfacturacion.ui.components.AvisoTipo.ERROR,
            )
        }
        val mensaje = vm.mensaje
        if (mensaje != null) {
            Spacer(Modifier.height(12.dp))
            com.example.appfacturacion.ui.components.Aviso(
                mensaje,
                tipo = com.example.appfacturacion.ui.components.AvisoTipo.EXITO,
            )
        }

        Spacer(Modifier.height(24.dp))
        HorizontalDivider()
        ListItem(
            headlineContent = { Text("Mi empresa") },
            supportingContent = { Text("Datos y logo que se imprimen en tus facturas") },
            leadingContent = { Icon(Icons.Outlined.Storefront, contentDescription = null) },
            trailingContent = {
                TextButton(onClick = onMiEmpresa) { Text("Abrir") }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        ListItem(
            headlineContent = { Text("Cambiar clave") },
            leadingContent = { Icon(Icons.Filled.Lock, contentDescription = null) },
            trailingContent = {
                TextButton(onClick = onCambiarClave) { Text("Abrir") }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        if (vm.fotoUrl != null) {
            ListItem(
                headlineContent = { Text("Quitar foto de perfil") },
                leadingContent = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                trailingContent = {
                    TextButton(onClick = { vm.quitarFoto() }, enabled = !vm.cargando) { Text("Quitar") }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        HorizontalDivider()
        ListItem(
            headlineContent = { Text("Cerrar sesión") },
            supportingContent = { Text("Cierra la sesión en este teléfono") },
            leadingContent = {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            },
            trailingContent = {
                TextButton(onClick = { confirmarSalida = true }) {
                    Text("Salir", color = MaterialTheme.colorScheme.error)
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(16.dp))
        androidx.compose.material3.OutlinedButton(onClick = onVolver, modifier = Modifier.fillMaxWidth()) {
            Text("Volver")
        }
    }

    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            title = { Text("Cerrar sesión") },
            text = { Text("¿Deseas cerrar sesión en este teléfono?") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarSalida = false
                    vm.cerrarSesion(onCerrarSesion)
                }) { Text("Cerrar sesión") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarSalida = false }) { Text("Cancelar") }
            },
        )
    }
}
