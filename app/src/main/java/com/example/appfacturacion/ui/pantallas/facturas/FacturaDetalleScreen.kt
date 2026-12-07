package com.example.appfacturacion.ui.pantallas.facturas

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.appfacturacion.core.AppGraph
import com.example.appfacturacion.core.net.ApiError
import com.example.appfacturacion.core.net.ApiResult
import com.example.appfacturacion.core.net.apiCall
import com.example.appfacturacion.core.util.Archivos
import com.example.appfacturacion.core.util.fechaCorta
import com.example.appfacturacion.core.util.fechaHora
import com.example.appfacturacion.core.util.monto
import com.example.appfacturacion.core.util.moneda
import com.example.appfacturacion.core.util.nombreTipoEcf
import com.example.appfacturacion.data.api.ApiService
import com.example.appfacturacion.data.model.*
import com.example.appfacturacion.ui.LocalGrafo
import com.example.appfacturacion.ui.components.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private class FacturaDetalleViewModel(private val grafo: AppGraph) : ViewModel() {

    private val api: ApiService get() = grafo.api

    var estado by mutableStateOf<UiState<FacturaDto>>(UiState.Cargando)
        private set
    var estadoDgii by mutableStateOf<EstadoDgiiResponse?>(null)
        private set

    var adjuntos by mutableStateOf<List<AdjuntoDto>>(emptyList())
        private set
    var cargandoAdjuntos by mutableStateOf(false)
        private set

    var pdfCargando by mutableStateOf(false)
        private set
    var compartiendo by mutableStateOf(false)
        private set
    var subiendo by mutableStateOf(false)
        private set
    var eliminando by mutableStateOf(false)
        private set

    var errorAccion by mutableStateOf<ApiError?>(null)
        private set
    var mensajeAccion by mutableStateOf<String?>(null)
        private set

    fun cargar(id: String) {
        estado = UiState.Cargando
        viewModelScope.launch {
            when (val r = apiCall { api.factura(id) }) {
                is ApiResult.Failure -> estado = UiState.Error(r.error)
                is ApiResult.Success -> {
                    val factura = r.data.factura
                    if (factura == null) {
                        estado = UiState.Error(ApiError(mensaje = "No se encontró la factura solicitada."))
                    } else {
                        estado = UiState.Listo(factura)
                        adjuntos = factura.adjuntos ?: emptyList()
                        estadoDgii = null
                    }
                }
            }
        }
    }

    fun cargarAdjuntos(id: String) {
        cargandoAdjuntos = true
        viewModelScope.launch {
            when (val r = apiCall { api.adjuntos(id) }) {
                is ApiResult.Failure -> errorAccion = r.error
                is ApiResult.Success -> adjuntos = r.data.adjuntos.orEmpty()
            }
            cargandoAdjuntos = false
        }
    }

    suspend fun consultarEstado(id: String): ApiResult<EstadoDgiiResponse> {
        val r = apiCall { api.estadoFactura(id) }
        when (r) {
            is ApiResult.Failure -> Unit
            is ApiResult.Success -> {
                estadoDgii = r.data
                val actual = (estado as? UiState.Listo)?.datos
                val nuevo = r.data.estadoDgii
                if (actual != null && nuevo != null) {
                    estado = UiState.Listo(actual.copy(estadoDgii = nuevo, mensajeDgii = r.data.mensajeDgii ?: actual.mensajeDgii))
                }
            }
        }
        return r
    }

    fun abrirPdf(contexto: Context, id: String, ncf: String?) {
        pdfCargando = true
        errorAccion = null
        mensajeAccion = null
        viewModelScope.launch {
            when (val r = apiCall { api.facturaPdf(id) }) {
                is ApiResult.Failure -> errorAccion = r.error
                is ApiResult.Success -> {
                    try {
                        val bytes = withContext(Dispatchers.IO) {
                            r.data.byteStream().use { it.readBytes() }
                        }
                        val archivo = withContext(Dispatchers.IO) {
                            Archivos.guardar(contexto, "pdfs", "factura_${ncf ?: id}.pdf", bytes)
                        }
                        Archivos.abrir(contexto, archivo, "application/pdf")
                    } catch (e: Exception) {
                        errorAccion = ApiError(mensaje = "No se pudo abrir el PDF: ${e.message ?: "error desconocido"}.")
                    }
                }
            }
            pdfCargando = false
        }
    }

    fun compartir(contexto: Context, id: String, whatsapp: Boolean) {
        compartiendo = true
        errorAccion = null
        mensajeAccion = null
        viewModelScope.launch {
            when (val r = apiCall { api.compartirFactura(id) }) {
                is ApiResult.Failure -> errorAccion = r.error
                is ApiResult.Success -> {
                    val datos = r.data
                    val destino = if (whatsapp) datos.whatsappUrl else (datos.url ?: datos.whatsappUrl)
                    if (destino.isNullOrBlank()) {
                        errorAccion = ApiError(
                            mensaje = if (whatsapp) {
                                "WhatsApp no está disponible para esta factura."
                            } else {
                                "No se pudo generar el link de la factura."
                            },
                        )
                    } else {
                        try {
                            if (whatsapp) {
                                contexto.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(destino)))
                            } else {
                                Archivos.compartirTexto(contexto, destino)
                            }
                        } catch (e: Exception) {
                            errorAccion = ApiError(
                                mensaje = "No se pudo abrir la aplicación para compartir: ${e.message ?: "error"}.",
                            )
                        }
                    }
                }
            }
            compartiendo = false
        }
    }

    fun subirAdjunto(id: String, archivo: File, categoria: String, descripcion: String) {
        subiendo = true
        errorAccion = null
        mensajeAccion = null
        viewModelScope.launch {
            try {
                val bytes = withContext(Dispatchers.IO) { Archivos.comprimir(archivo) }
                val parteArchivo = Archivos.parteImagen("archivo", archivo.name, bytes)
                val parteCategoria = Archivos.parteTexto("categoria", categoria)
                val parteDescripcion = descripcion.trim().ifBlank { null }?.let {
                    Archivos.parteTexto("descripcion", it)
                }
                when (val r = apiCall {
                    api.subirAdjunto(id, parteArchivo, parteCategoria, parteDescripcion)
                }) {
                    is ApiResult.Failure -> errorAccion = r.error
                    is ApiResult.Success -> {
                        mensajeAccion = r.data.mensaje ?: "Adjunto subido correctamente."
                        cargarAdjuntos(id)
                    }
                }
            } catch (e: Exception) {
                errorAccion = ApiError(mensaje = "No se pudo procesar la imagen: ${e.message ?: "error"}.")
            }
            subiendo = false
        }
    }

    fun eliminarAdjunto(id: String, adjuntoId: String) {
        eliminando = true
        errorAccion = null
        mensajeAccion = null
        viewModelScope.launch {
            when (val r = apiCall { api.eliminarAdjunto(id, adjuntoId) }) {
                is ApiResult.Failure -> errorAccion = r.error
                is ApiResult.Success -> {
                    mensajeAccion = "Adjunto eliminado."
                    cargarAdjuntos(id)
                }
            }
            eliminando = false
        }
    }

    fun limpiarMensajes() {
        errorAccion = null
        mensajeAccion = null
    }
}

private val TIPOS_NOTA = setOf("31", "32", "44", "45")
private val CATEGORIAS_ADJUNTO = listOf("recibo", "firma", "foto", "otro")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FacturaDetalleScreen(
    facturaId: String,
    onVolver: () -> Unit,
    onAbrirNotaCredito: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val grafo = LocalGrafo.current
    val vm: FacturaDetalleViewModel = viewModel { FacturaDetalleViewModel(grafo) }
    val contexto = LocalContext.current

    var categoria by remember { mutableStateOf("foto") }
    var descripcionAdjunto by remember { mutableStateOf("") }
    var archivoPendiente by remember { mutableStateOf<File?>(null) }
    var adjuntoBorrar by remember { mutableStateOf<AdjuntoDto?>(null) }

    LaunchedEffect(facturaId) { vm.cargar(facturaId) }

    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) {
            archivoPendiente?.let { vm.subirAdjunto(facturaId, it, categoria, descripcionAdjunto) }
        }
    }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            val destino = Archivos.nuevaImagen(contexto)
            try {
                contexto.contentResolver.openInputStream(uri)?.use { entrada ->
                    destino.outputStream().use { salida -> entrada.copyTo(salida) }
                }
                vm.subirAdjunto(facturaId, destino, categoria, descripcionAdjunto)
            } catch (e: Exception) {
                vm.limpiarMensajes()
                android.widget.Toast.makeText(
                    contexto,
                    "No se pudo leer la imagen seleccionada.",
                    android.widget.Toast.LENGTH_LONG,
                ).show()
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onVolver) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
            }
            Text("Detalle de factura", style = MaterialTheme.typography.titleLarge)
        }

        EstadoPantalla(
            estado = vm.estado,
            modifier = Modifier.weight(1f),
            onReintentar = { vm.cargar(facturaId) },
        ) { factura ->
            val estadoPolling = vm.estadoDgii?.estadoDgii ?: factura.estadoDgii
            val enEspera = estadoPolling == "enviado"

            LaunchedEffect(factura.id, enEspera) {
                if (!enEspera || factura.id == null) return@LaunchedEffect
                var fallos = 0
                while (true) {
                    delay(3000)
                    when (val r = vm.consultarEstado(factura.id)) {
                        is ApiResult.Failure -> {
                            if (r.error.esRateLimit || r.error.httpCode == 429) break
                            fallos++
                            if (fallos >= 3) break
                        }
                        is ApiResult.Success -> {
                            fallos = 0
                            if (r.data.esFinal == true) break
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                /* Cabecera */
                TarjetaContenido {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = factura.ncf ?: "Sin NCF",
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ChipEstado(estado = estadoPolling, anulada = factura.anulada == true)
                            Text(
                                text = factura.tipoEcf.nombreTipoEcf(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        FilaDato("Fecha", factura.fechaEmision.fechaHora())
                        FilaDato("Subtotal", factura.subtotal.moneda())
                        FilaDato("Total ITBIS", factura.totalItbis.moneda())
                        FilaDato("Total", factura.total.moneda())
                        val nombreEstado = vm.estadoDgii?.nombreEstado
                        if (!nombreEstado.isNullOrBlank()) {
                            FilaDato("Estado DGII", nombreEstado)
                        }
                        factura.mensajeDgii?.takeIf { it.isNotBlank() }?.let {
                            Spacer(Modifier.height(6.dp))
                            Aviso(it, tipo = AvisoTipo.INFO)
                        }
                        factura.trackId?.takeIf { it.isNotBlank() }?.let {
                            FilaDato("Track ID", it)
                        }
                    }
                }

                if (enEspera) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Esperando respuesta de la DGII…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                /* Receptor */
                Spacer(Modifier.height(12.dp))
                TituloSeccion("Receptor")
                TarjetaContenido {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            factura.receptor?.razonSocial ?: "Consumidor final",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = "RNC ${factura.receptor?.rnc ?: "—"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        factura.receptor?.direccion?.takeIf { it.isNotBlank() }?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                /* Items */
                val items = factura.items.orEmpty()
                if (items.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    TituloSeccion("Items")
                    TarjetaContenido {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "Descripción",
                                    Modifier.weight(2f),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    "Cant.",
                                    Modifier.weight(0.8f),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                )
                                Text(
                                    "Precio",
                                    Modifier.weight(1f),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                )
                                Text(
                                    "ITBIS",
                                    Modifier.weight(0.7f),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                )
                                Text(
                                    "Subtotal",
                                    Modifier.weight(1f),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                )
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            items.forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                ) {
                                    Text(
                                        item.descripcion ?: item.productoId ?: "—",
                                        Modifier.weight(2f),
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 2,
                                    )
                                    Text(
                                        item.cantidad?.let { String.format("%.2f", it) } ?: "—",
                                        Modifier.weight(0.8f),
                                        style = MaterialTheme.typography.bodySmall,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                    )
                                    Text(
                                        item.precioUnitario.monto(),
                                        Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodySmall,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                    )
                                    Text(
                                        "${item.tasaItbis ?: 0}%",
                                        Modifier.weight(0.7f),
                                        style = MaterialTheme.typography.bodySmall,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                    )
                                    Text(
                                        item.subtotal.monto(),
                                        Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                    )
                                }
                            }
                        }
                    }
                }

                /* Ubicación */
                Spacer(Modifier.height(12.dp))
                TituloSeccion("Ubicación y trazabilidad")
                TarjetaContenido {
                    Column(modifier = Modifier.padding(12.dp)) {
                        val ubicacion = factura.ubicacion
                        if (ubicacion?.latitud != null && ubicacion.longitud != null) {
                            FilaDato("Latitud", "${ubicacion.latitud}")
                            FilaDato("Longitud", "${ubicacion.longitud}")
                        } else {
                            Text(
                                "Sin ubicación registrada.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                /* Notas relacionadas */
                val notas = factura.notasRelacionadas.orEmpty()
                if (notas.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    TituloSeccion("Notas relacionadas")
                    notas.forEach { nota ->
                        TarjetaContenido(modifier = Modifier.padding(bottom = 8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(nota.ncf ?: "Nota", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        nota.tipoEcf.nombreTipoEcf(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(nota.total.moneda(), style = MaterialTheme.typography.bodyMedium)
                                    ChipEstado(estado = nota.estadoDgii)
                                }
                            }
                        }
                    }
                }

                /* Acciones */
                Spacer(Modifier.height(12.dp))
                TituloSeccion("Acciones")

                val errorAccion = vm.errorAccion
                if (errorAccion != null) {
                    ErrorEnLinea(error = errorAccion)
                    Spacer(Modifier.height(8.dp))
                }
                val mensajeAccion = vm.mensajeAccion
                if (mensajeAccion != null) {
                    Aviso(mensajeAccion, tipo = AvisoTipo.EXITO)
                    Spacer(Modifier.height(8.dp))
                }

                BotonPrincipal(
                    texto = if (vm.pdfCargando) "Descargando PDF…" else "Abrir PDF",
                    onClick = {
                        vm.limpiarMensajes()
                        vm.abrirPdf(contexto, facturaId, factura.ncf)
                    },
                    cargando = vm.pdfCargando,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BotonSecundario(
                        texto = if (vm.compartiendo) "Generando…" else "WhatsApp",
                        onClick = {
                            vm.limpiarMensajes()
                            vm.compartir(contexto, facturaId, whatsapp = true)
                        },
                        modifier = Modifier.weight(1f),
                        habilitado = !vm.compartiendo,
                    )
                    BotonSecundario(
                        texto = if (vm.compartiendo) "Generando…" else "Compartir link",
                        onClick = {
                            vm.limpiarMensajes()
                            vm.compartir(contexto, facturaId, whatsapp = false)
                        },
                        modifier = Modifier.weight(1f),
                        habilitado = !vm.compartiendo,
                    )
                }

                val tipoNota = factura.tipoEcf
                val puedeNota = tipoNota != null && tipoNota in TIPOS_NOTA && factura.anulada != true
                if (puedeNota) {
                    Spacer(Modifier.height(8.dp))
                    BotonSecundario(
                        texto = "Emitir nota de crédito",
                        onClick = { onAbrirNotaCredito(facturaId) },
                    )
                }

                /* Adjuntos (módulo VI) */
                Spacer(Modifier.height(16.dp))
                TituloSeccion("Adjuntos")
                Text(
                    "Máximo 5 por factura. Formatos de imagen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))

                Text("Categoría", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CATEGORIAS_ADJUNTO.forEach { opcion ->
                        FilterChip(
                            selected = categoria == opcion,
                            onClick = { categoria = opcion },
                            label = { Text(opcion) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                CampoTexto(
                    valor = descripcionAdjunto,
                    onCambio = { descripcionAdjunto = it },
                    etiqueta = "Descripción del adjunto (opcional)",
                    unaLinea = false,
                    maxLineas = 2,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BotonSecundario(
                        texto = if (vm.subiendo) "Subiendo…" else "Cámara",
                        onClick = {
                            vm.limpiarMensajes()
                            val archivo = Archivos.nuevaImagen(contexto)
                            archivoPendiente = archivo
                            camara.launch(Archivos.uriDe(contexto, archivo))
                        },
                        modifier = Modifier.weight(1f),
                        habilitado = !vm.subiendo,
                    )
                    BotonSecundario(
                        texto = if (vm.subiendo) "Subiendo…" else "Galería",
                        onClick = {
                            vm.limpiarMensajes()
                            galeria.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        modifier = Modifier.weight(1f),
                        habilitado = !vm.subiendo,
                    )
                }

                if (vm.subiendo) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Subiendo adjunto…", style = MaterialTheme.typography.bodySmall)
                    }
                }

                Spacer(Modifier.height(8.dp))
                when {
                    vm.cargandoAdjuntos -> Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                    ) { CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp) }

                    vm.adjuntos.isEmpty() -> Text(
                        "Sin adjuntos todavía.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    else -> vm.adjuntos.forEach { adjunto ->
                        TarjetaContenido(modifier = Modifier.padding(bottom = 8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Filled.Description,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        adjunto.descripcion?.takeIf { it.isNotBlank() }
                                            ?: adjunto.categoria ?: "Adjunto",
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = listOfNotNull(
                                            adjunto.categoria,
                                            adjunto.tamano?.let { "${it / 1024} KB" },
                                            adjunto.creado?.let { it.fechaCorta() },
                                        ).joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                                IconButton(
                                    onClick = { adjuntoBorrar = adjunto },
                                    enabled = !vm.eliminando,
                                ) {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = "Eliminar adjunto",
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }

    adjuntoBorrar?.let { adjunto ->
        AlertDialog(
            onDismissRequest = { adjuntoBorrar = null },
            title = { Text("Eliminar adjunto") },
            text = { Text("¿Deseas eliminar este adjunto de la factura? Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = {
                    adjuntoBorrar = null
                    adjunto.id?.let { vm.eliminarAdjunto(facturaId, it) }
                }) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { adjuntoBorrar = null }) { Text("Cancelar") }
            },
        )
    }
}
