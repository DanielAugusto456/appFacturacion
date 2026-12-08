package com.example.appfacturacion.ui.pantallas.perfil

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.appfacturacion.core.AppGraph
import com.example.appfacturacion.core.net.ApiError
import com.example.appfacturacion.core.net.ApiResult
import com.example.appfacturacion.core.net.apiCall
import com.example.appfacturacion.core.util.Archivos
import com.example.appfacturacion.core.util.Validadores
import com.example.appfacturacion.data.api.ApiService
import com.example.appfacturacion.data.model.EmpresaReq
import com.example.appfacturacion.data.model.MiEmpresaDto
import com.example.appfacturacion.ui.LocalGrafo
import com.example.appfacturacion.ui.components.Aviso
import com.example.appfacturacion.ui.components.AvisoTipo
import com.example.appfacturacion.ui.components.BotonPrincipal
import com.example.appfacturacion.ui.components.BotonSecundario
import com.example.appfacturacion.ui.components.CampoTexto
import com.example.appfacturacion.ui.components.EstadoPantalla
import com.example.appfacturacion.ui.components.TituloSeccion
import com.example.appfacturacion.ui.components.UiState
import kotlinx.coroutines.launch
import java.io.File

/**
 * "Mi empresa": los datos y el logo que el servidor imprime en el encabezado
 * de las facturas y proformas (`GET/PUT /empresa`, `POST/DELETE /empresa/logo`).
 *
 * Mientras no haya logo propio, el servidor dibuja el logo por defecto: una
 * carita triste. Subir un logo desde aquí es lo que la elimina del PDF.
 */
private class EmpresaViewModel(private val grafo: AppGraph) : ViewModel() {

    private val api: ApiService get() = grafo.api

    var estado by mutableStateOf<UiState<MiEmpresaDto>>(UiState.Cargando)
        private set

    var nombre by mutableStateOf("")
    var nombreComercial by mutableStateOf("")
    var direccion by mutableStateOf("")
    var telefono by mutableStateOf("")
    var correo by mutableStateOf("")
    var sitioWeb by mutableStateOf("")

    var errores by mutableStateOf<Map<String, String>>(emptyMap())
        private set
    var guardando by mutableStateOf(false)
        private set
    var errorGuardado by mutableStateOf<ApiError?>(null)
        private set
    var mensaje by mutableStateOf<String?>(null)
        private set

    /** Subida del logo (cámara/galería). */
    var subiendoLogo by mutableStateOf(false)
        private set

    init {
        cargar()
    }

    fun reintentar() = cargar()

    private fun cargar() {
        estado = UiState.Cargando
        viewModelScope.launch {
            when (val r = apiCall { api.miEmpresa() }) {
                is ApiResult.Failure -> estado = UiState.Error(r.error)
                is ApiResult.Success -> {
                    val e = r.data.empresa
                    if (e == null) {
                        estado = UiState.Error(ApiError(mensaje = "No se pudieron leer los datos de la empresa."))
                    } else {
                        rellenar(e)
                        estado = UiState.Listo(e)
                    }
                }
            }
        }
    }

    private fun rellenar(e: MiEmpresaDto) {
        nombre = e.nombre ?: ""
        nombreComercial = e.nombreComercial ?: ""
        direccion = e.direccion ?: ""
        telefono = e.telefono ?: ""
        correo = e.correo ?: ""
        sitioWeb = e.sitioWeb ?: ""
    }

    private fun validar(): Map<String, String> {
        val errs = mutableMapOf<String, String>()
        // Razón social: si la empresa aún no está configurada el servidor imprime
        // el nombre del usuario, así que hace falta escribirla al menos una vez.
        Validadores.requerido(nombre, "nombre")?.let { errs["nombre"] = it }
        if (correo.isNotBlank()) Validadores.correo(correo)?.let { errs["correo"] = it }
        return errs
    }

    fun guardar() {
        val errs = validar()
        errores = errs
        if (errs.isNotEmpty()) {
            errorGuardado = null
            return
        }
        guardando = true
        errorGuardado = null
        mensaje = null
        viewModelScope.launch {
            // Un campo vacío ("") lo borra en el servidor, así que se envía todo:
            // es la única forma de poder limpiar un dato ya guardado.
            val req = EmpresaReq(
                nombre = nombre.trim(),
                nombreComercial = nombreComercial.trim(),
                direccion = direccion.trim(),
                telefono = telefono.trim(),
                correo = correo.trim(),
                sitioWeb = sitioWeb.trim(),
            )
            when (val r = apiCall { api.guardarEmpresa(req) }) {
                is ApiResult.Failure -> {
                    errorGuardado = r.error
                    guardando = false
                }

                is ApiResult.Success -> {
                    val e = r.data.empresa
                    if (e != null) rellenar(e)
                    mensaje = r.data.mensaje ?: "Empresa guardada. Ya se imprimirá en tus facturas."
                    guardando = false
                }
            }
        }
    }

    fun subirLogo(archivo: File) {
        if (subiendoLogo) return
        errorGuardado = null
        mensaje = null
        subiendoLogo = true
        viewModelScope.launch {
            try {
                // El servidor además reduce la imagen a 400 px; enviarla ya
                // compacta evita gastar datos y tiempo de subida.
                val bytes = Archivos.comprimir(archivo, maxLado = 800, calidad = 88)
                val parte = Archivos.parteImagen("logo", archivo.name, bytes)
                when (val r = apiCall { api.subirLogoEmpresa(parte) }) {
                    is ApiResult.Failure -> errorGuardado = r.error
                    is ApiResult.Success -> {
                        mensaje = "Logo actualizado. Ya aparecerá en tus facturas."
                        recargarEnSilencio()
                    }
                }
            } catch (e: Exception) {
                errorGuardado = ApiError(mensaje = "No se pudo procesar la imagen: ${e.message}")
            } finally {
                subiendoLogo = false
            }
        }
    }

    fun quitarLogo() {
        errorGuardado = null
        mensaje = null
        subiendoLogo = true
        viewModelScope.launch {
            // 404 = no tenía logo propio: no es un error que valga la pena mostrar.
            when (val r = apiCall { api.eliminarLogoEmpresa() }) {
                is ApiResult.Failure -> if (r.error.httpCode != 404) errorGuardado = r.error
                is ApiResult.Success -> {
                    mensaje = "Se volvió al logo por defecto."
                    recargarEnSilencio()
                }
            }
            subiendoLogo = false
        }
    }

    fun restablecer() {
        errorGuardado = null
        mensaje = null
        guardando = true
        viewModelScope.launch {
            when (val r = apiCall { api.restablecerEmpresa() }) {
                is ApiResult.Failure -> {
                    errorGuardado = r.error
                    guardando = false
                }

                is ApiResult.Success -> {
                    mensaje = "Datos restablecidos (el logo se conserva)."
                    guardando = false
                    cargar()
                }
            }
        }
    }

    /** Recarga sin tocar el estado de carga para no ocultar la pantalla. */
    private fun recargarEnSilencio() {
        viewModelScope.launch {
            when (val r = apiCall { api.miEmpresa() }) {
                is ApiResult.Success -> r.data.empresa?.let {
                    rellenar(it)
                    estado = UiState.Listo(it)
                }

                is ApiResult.Failure -> Unit
            }
        }
    }
}

@Composable
fun EmpresaScreen(
    onVolver: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val grafo = LocalGrafo.current
    val vm: EmpresaViewModel = viewModel { EmpresaViewModel(grafo) }
    val contexto = LocalContext.current

    var archivoPendiente by remember { mutableStateOf<File?>(null) }
    var confirmarRestablecer by remember { mutableStateOf(false) }

    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) archivoPendiente?.let { vm.subirLogo(it) }
    }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            val destino = Archivos.nuevaImagen(contexto)
            try {
                contexto.contentResolver.openInputStream(uri)?.use { entrada ->
                    destino.outputStream().use { salida -> entrada.copyTo(salida) }
                }
                vm.subirLogo(destino)
            } catch (e: Exception) {
                android.widget.Toast.makeText(contexto, "No se pudo leer la imagen.", android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Text("Mi empresa", style = MaterialTheme.typography.headlineSmall)
        Text(
            text = "Estos datos y el logo se imprimen en el encabezado de tus facturas y proformas.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))

        if (vm.guardando || vm.subiendoLogo) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
        }
        val errorGuardado = vm.errorGuardado
        if (errorGuardado != null) {
            Aviso(texto = errorGuardado.mensaje, tipo = AvisoTipo.ERROR)
            Spacer(Modifier.height(12.dp))
        }
        val mensaje = vm.mensaje
        if (mensaje != null) {
            Aviso(texto = mensaje, tipo = AvisoTipo.EXITO)
            Spacer(Modifier.height(12.dp))
        }

        EstadoPantalla(
            estado = vm.estado,
            modifier = Modifier.fillMaxWidth(),
            onReintentar = { vm.reintentar() },
        ) { empresa ->
            // ---------- Logo ----------
            TituloSeccion("Logo de la empresa")

            val logoPropio = empresa.logoUrl
            val sinLogo = logoPropio == null
            if (sinLogo) {
                Aviso(
                    texto = "Todavía no tienes logo propio: el servidor imprime el logo " +
                        "por defecto (una carita triste). Sube uno para que desaparezca.",
                    tipo = AvisoTipo.ADVERTENCIA,
                )
                Spacer(Modifier.height(12.dp))
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (logoPropio != null) {
                    AsyncImage(
                        model = logoPropio,
                        contentDescription = "Logo de la empresa",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(8.dp)),
                    )
                } else {
                    val porDefecto = empresa.logoPorDefectoUrl
                    if (porDefecto != null) {
                        AsyncImage(
                            model = porDefecto,
                            contentDescription = "Logo por defecto (carita triste)",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(96.dp)
                                .clip(RoundedCornerShape(8.dp)),
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val archivo = Archivos.nuevaImagen(contexto)
                            archivoPendiente = archivo
                            camara.launch(Archivos.uriDe(contexto, archivo))
                        },
                        enabled = !vm.subiendoLogo,
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Cámara", modifier = Modifier.padding(start = 6.dp))
                    }
                    OutlinedButton(
                        onClick = {
                            galeria.launch(
                                androidx.activity.result.PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly,
                                ),
                            )
                        },
                        enabled = !vm.subiendoLogo,
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Galería", modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }

            if (logoPropio != null) {
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = { vm.quitarLogo() },
                    enabled = !vm.subiendoLogo,
                ) {
                    Icon(
                        Icons.Outlined.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.error,
                    )
                    Text("Quitar logo", color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(start = 6.dp))
                }
            }

            Spacer(Modifier.height(8.dp))
            HorizontalDivider()

            // ---------- Datos ----------
            TituloSeccion("Datos que se imprimen")

            CampoTexto(
                valor = vm.nombre,
                onCambio = { vm.nombre = it },
                etiqueta = "Razón social",
                requerido = true,
                error = vm.errores["nombre"],
                ayuda = "Aparece como titular en la factura.",
            )
            Spacer(Modifier.height(12.dp))

            CampoTexto(
                valor = vm.nombreComercial,
                onCambio = { vm.nombreComercial = it },
                etiqueta = "Nombre comercial",
            )
            Spacer(Modifier.height(12.dp))

            val rnc = empresa.rncImpreso
            if (!rnc.isNullOrBlank()) {
                CampoTexto(
                    valor = rnc,
                    onCambio = {},
                    etiqueta = "RNC impreso",
                    habilitado = false,
                    ayuda = "Fijo: debe coincidir con el XML firmado y el QR de la DGII.",
                )
                Spacer(Modifier.height(12.dp))
            }

            CampoTexto(
                valor = vm.telefono,
                onCambio = { vm.telefono = it },
                etiqueta = "Teléfono",
                tipoTeclado = KeyboardType.Phone,
            )
            Spacer(Modifier.height(12.dp))

            CampoTexto(
                valor = vm.correo,
                onCambio = { vm.correo = it },
                etiqueta = "Correo",
                error = vm.errores["correo"],
                tipoTeclado = KeyboardType.Email,
            )
            Spacer(Modifier.height(12.dp))

            CampoTexto(
                valor = vm.direccion,
                onCambio = { vm.direccion = it },
                etiqueta = "Dirección",
                unaLinea = false,
                maxLineas = 2,
            )
            Spacer(Modifier.height(12.dp))

            CampoTexto(
                valor = vm.sitioWeb,
                onCambio = { vm.sitioWeb = it },
                etiqueta = "Sitio web",
                tipoTeclado = KeyboardType.Uri,
            )
            Spacer(Modifier.height(20.dp))

            BotonPrincipal(
                texto = "Guardar cambios",
                onClick = { vm.guardar() },
                cargando = vm.guardando,
            )
            Spacer(Modifier.height(8.dp))
            BotonSecundario(
                texto = "Restablecer datos",
                onClick = { confirmarRestablecer = true },
                habilitado = !vm.guardando && !vm.subiendoLogo,
            )
            Spacer(Modifier.height(8.dp))
            BotonSecundario(
                texto = "Volver",
                onClick = onVolver,
                habilitado = !vm.guardando && !vm.subiendoLogo,
            )
        }
    }

    if (confirmarRestablecer) {
        AlertDialog(
            onDismissRequest = { confirmarRestablecer = false },
            title = { Text("Restablecer datos") },
            text = { Text("Se borrarán los datos de la empresa y se imprimirá tu nombre y correo. El logo se conserva.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarRestablecer = false
                    vm.restablecer()
                }) { Text("Restablecer") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarRestablecer = false }) { Text("Cancelar") }
            },
        )
    }
}
