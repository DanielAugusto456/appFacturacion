package com.example.appfacturacion.ui.pantallas.facturas

import android.Manifest
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.appfacturacion.core.AppGraph
import com.example.appfacturacion.core.net.ApiError
import com.example.appfacturacion.core.net.ApiResult
import com.example.appfacturacion.core.net.apiCall
import com.example.appfacturacion.core.util.Archivos
import com.example.appfacturacion.core.util.ResultadoUbicacion
import com.example.appfacturacion.core.util.Ubicacion
import com.example.appfacturacion.core.util.estadoDgii
import com.example.appfacturacion.core.util.fechaCorta
import com.example.appfacturacion.core.util.fechaHora
import com.example.appfacturacion.core.util.moneda
import com.example.appfacturacion.core.util.nombreTipoEcf
import com.example.appfacturacion.data.api.ApiService
import com.example.appfacturacion.data.model.BorradorDto
import com.example.appfacturacion.data.model.EmitirBorradorReq
import com.example.appfacturacion.data.model.FacturaDto
import com.example.appfacturacion.data.model.ListaBorradoresResponse
import com.example.appfacturacion.data.model.ListaFacturasResponse
import com.example.appfacturacion.ui.LocalGrafo
import com.example.appfacturacion.ui.components.Aviso
import com.example.appfacturacion.ui.components.AvisoTipo
import com.example.appfacturacion.ui.components.BotonPrincipal
import com.example.appfacturacion.ui.components.BotonSecundario
import com.example.appfacturacion.ui.components.Cargando
import com.example.appfacturacion.ui.components.ChipEstado
import com.example.appfacturacion.ui.components.ErrorEnLinea
import com.example.appfacturacion.ui.components.EstadoPantalla
import com.example.appfacturacion.ui.components.FilaDato
import com.example.appfacturacion.ui.components.TarjetaContenido
import com.example.appfacturacion.ui.components.UiState
import com.example.appfacturacion.ui.components.Vacio
import com.example.appfacturacion.ui.theme.AzulInfoFondo
import com.example.appfacturacion.ui.theme.RojoFondo
import com.example.appfacturacion.ui.theme.VerdeExito
import com.example.appfacturacion.ui.theme.VerdeFondo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import kotlin.math.ceil

private const val POR_PAGINA = 20
private val TIPOS_ECF = listOf("31", "32", "33", "34", "44", "45")

/**
 * Base de las URLs de tiles de Esri (World Street Map). Gratis, sin clave de API.
 */
private const val URL_TILES_ESRI =
    "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/"

/**
 * Fuente de tiles del mapa.
 *
 * Se descartaron dos alternativas:
 * - `tile.openstreetmap.org` devuelve **403 «access blocked, app is not following
 *   the usage policy of openstreetmap»** (y a veces un tile en blanco) a las apps
 *   que no cumplen su política de uso de tiles.
 * - CARTO (`basemaps.cartocdn.com`) pasó a exigir **API key** y responde con un
 *   tile de relleno «API KEY REQUIRED».
 *
 * Esri no requiere clave ni discrimina por User-Agent, y la API usa el orden
 * `{z}/{y}/{x}` (no `{z}/{x}/{y}`), por eso se sobreescribe `getTileURLString`.
 * La atribución obligatoria se muestra en pantalla.
 */
private val FUENTE_TILES = object : XYTileSource(
    "Esri-WorldStreet",
    0,
    19,
    256,
    ".jpg",
    arrayOf(URL_TILES_ESRI),
    "© Esri, HERE, Garmin, FAO, NOAA, USGS, OpenStreetMap contributors",
) {
    override fun getTileURLString(pMapTileIndex: Long): String =
        URL_TILES_ESRI +
            MapTileIndex.getZoom(pMapTileIndex) + "/" +
            MapTileIndex.getY(pMapTileIndex) + "/" +
            MapTileIndex.getX(pMapTileIndex) + ".jpg"
}

private class FacturasViewModel(private val grafo: AppGraph) : ViewModel() {

    private val api: ApiService get() = grafo.api

    var estado by mutableStateOf<UiState<ListaFacturasResponse>>(UiState.Cargando)
        private set
    var pagina by mutableStateOf(1)
        private set
    var tipoFiltro by mutableStateOf<String?>(null)
        private set

    fun cargar() {
        estado = UiState.Cargando
        viewModelScope.launch {
            when (
                val r = apiCall {
                    api.facturas(tipoEcf = tipoFiltro, pagina = pagina, porPagina = POR_PAGINA)
                }
            ) {
                is ApiResult.Failure -> estado = UiState.Error(r.error)
                is ApiResult.Success -> estado = UiState.Listo(r.data)
            }
        }
    }

    fun filtrar(tipo: String?) {
        if (tipoFiltro == tipo) return
        tipoFiltro = tipo
        pagina = 1
        cargar()
    }

    fun irAPagina(nueva: Int) {
        if (nueva < 1 || nueva == pagina) return
        pagina = nueva
        cargar()
    }

    /* ------------------------------- Borradores ------------------------------- */

    /** null = la pestaña todavía no se ha cargado. */
    var estadoBorradores by mutableStateOf<UiState<ListaBorradoresResponse>?>(null)
        private set
    var paginaBorradores by mutableStateOf(1)
        private set

    var emitiendoId by mutableStateOf<String?>(null)
        private set
    var errorEmitir by mutableStateOf<ApiError?>(null)
        private set

    var pdfId by mutableStateOf<String?>(null)
        private set
    var errorPdf by mutableStateOf<ApiError?>(null)
        private set

    var eliminandoId by mutableStateOf<String?>(null)
        private set
    var errorEliminar by mutableStateOf<ApiError?>(null)
        private set

    fun cargarBorradores() {
        estadoBorradores = UiState.Cargando
        viewModelScope.launch {
            when (val r = apiCall {
                api.borradores(pagina = paginaBorradores, porPagina = POR_PAGINA)
            }) {
                is ApiResult.Failure -> estadoBorradores = UiState.Error(r.error)
                is ApiResult.Success -> estadoBorradores = UiState.Listo(r.data)
            }
        }
    }

    fun irAPaginaBorradores(nueva: Int) {
        if (nueva < 1 || nueva == paginaBorradores) return
        paginaBorradores = nueva
        cargarBorradores()
    }

    fun limpiarErrorEmitir() {
        errorEmitir = null
    }

    fun limpiarErrorEliminar() {
        errorEliminar = null
    }

    /**
     * Emite el borrador con la ubicación real del momento. Si DGII lo rechaza,
     * la API conserva el borrador y aquí solo se muestra el mensaje. Sin reintentos.
     */
    fun emitirBorrador(id: String, latitud: Double?, longitud: Double?, alEmitir: (FacturaDto) -> Unit) {
        emitiendoId = id
        errorEmitir = null
        viewModelScope.launch {
            when (val r = apiCall { api.emitirBorrador(id, EmitirBorradorReq(latitud, longitud)) }) {
                is ApiResult.Failure -> errorEmitir = r.error
                is ApiResult.Success -> {
                    val factura = r.data.factura
                    if (factura?.id == null) {
                        errorEmitir = ApiError(
                            mensaje = r.data.mensaje?.takeIf { it.isNotBlank() }
                                ?: "El servidor no devolvió la factura emitida.",
                        )
                    } else {
                        alEmitir(factura)
                    }
                }
            }
            emitiendoId = null
        }
    }

    /** Descarga la proforma en PDF y la abre con la app del sistema. */
    fun generarPdf(contexto: Context, borrador: BorradorDto) {
        val id = borrador.id ?: return
        pdfId = id
        errorPdf = null
        viewModelScope.launch {
            when (val r = apiCall { api.borradorPdf(id) }) {
                is ApiResult.Failure -> errorPdf = r.error
                is ApiResult.Success -> {
                    try {
                        val bytes = withContext(Dispatchers.IO) {
                            r.data.byteStream().use { it.readBytes() }
                        }
                        val base = (borrador.nombre?.trim().orEmpty().ifBlank { id })
                            .map { if (it.isLetterOrDigit() || it == '-' || it == '_') it else '_' }
                            .joinToString("")
                        val archivo = withContext(Dispatchers.IO) {
                            Archivos.guardar(contexto, "pdfs", "proforma_$base.pdf", bytes)
                        }
                        Archivos.abrir(contexto, archivo, "application/pdf")
                    } catch (e: Exception) {
                        errorPdf = ApiError(
                            mensaje = "No se pudo generar el PDF de proforma: ${e.message ?: "error desconocido"}.",
                        )
                    }
                }
            }
            pdfId = null
        }
    }

    fun eliminarBorrador(id: String, alEliminar: () -> Unit) {
        eliminandoId = id
        errorEliminar = null
        viewModelScope.launch {
            when (val r = apiCall { api.eliminarBorrador(id) }) {
                is ApiResult.Failure -> errorEliminar = r.error
                is ApiResult.Success -> {
                    alEliminar()
                    cargarBorradores()
                }
            }
            eliminandoId = null
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FacturasScreen(
    onAbrirFactura: (String) -> Unit,
    onEmitir: () -> Unit,
    onEditarBorrador: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val grafo = LocalGrafo.current
    val vm: FacturasViewModel = viewModel { FacturasViewModel(grafo) }
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()
    var pestana by remember { mutableStateOf("lista") }

    LaunchedEffect(Unit) { vm.cargar() }
    LaunchedEffect(pestana) {
        // Recarga la lista cada vez que se entra a la pestaña (salvo con una acción en curso).
        if (pestana == "borradores" && vm.emitiendoId == null && vm.pdfId == null && vm.eliminandoId == null) {
            vm.cargarBorradores()
        }
    }

    var borradorAemitir by remember { mutableStateOf<BorradorDto?>(null) }
    var borradorAEliminar by remember { mutableStateOf<BorradorDto?>(null) }
    var gpsError by remember { mutableStateOf<String?>(null) }
    var permisoPendiente by remember { mutableStateOf<BorradorDto?>(null) }

    /** Pide el GPS real y, con él, emite el borrador. */
    fun emitirConGps(borrador: BorradorDto) {
        val id = borrador.id
        if (id == null) {
            gpsError = "Este borrador no tiene un identificador válido."
            return
        }
        gpsError = null
        alcance.launch {
            when (val r = Ubicacion.puntoActual(contexto)) {
                is ResultadoUbicacion.Ok -> {
                    vm.emitirBorrador(id, r.punto.latitud, r.punto.longitud) { factura ->
                        borradorAemitir = null
                        vm.cargarBorradores()
                        factura.id?.let(onAbrirFactura)
                    }
                }
                ResultadoUbicacion.SinPermiso -> permisoPendiente = borrador
                is ResultadoUbicacion.NoDisponible -> gpsError = r.motivo
            }
        }
    }

    val lanzadorPermiso = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { concedido ->
        val pendiente = permisoPendiente
        permisoPendiente = null
        when {
            concedido && pendiente != null -> emitirConGps(pendiente)
            !concedido -> gpsError =
                "Permiso de ubicación denegado. Concede el permiso para poder emitir el borrador."
        }
    }

    // Si el permiso estaba denegado, lo pedimos y reintentamos la emisión.
    LaunchedEffect(permisoPendiente) {
        if (permisoPendiente != null) {
            lanzadorPermiso.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            listOf(
                "lista" to "Lista",
                "mapa" to "Mapa",
                "borradores" to "Borradores",
            ).forEachIndexed { i, p ->
                SegmentedButton(
                    selected = pestana == p.first,
                    onClick = { pestana = p.first },
                    shape = SegmentedButtonDefaults.itemShape(i, 3),
                ) { Text(p.second, style = MaterialTheme.typography.labelMedium) }
            }
        }

        if (pestana == "borradores") {
            val estadoBorradores = vm.estadoBorradores
            if (estadoBorradores == null) {
                Cargando(modifier = Modifier.weight(1f))
            } else {
                EstadoPantalla(
                    estado = estadoBorradores,
                    modifier = Modifier.weight(1f),
                    onReintentar = { vm.cargarBorradores() },
                ) { datos ->
                    ListaBorradores(
                        datos = datos,
                        vm = vm,
                        onEmitir = onEmitir,
                        onEditarBorrador = onEditarBorrador,
                        onEmitirBorrador = { borrador ->
                            gpsError = null
                            vm.limpiarErrorEmitir()
                            borradorAemitir = borrador
                        },
                        onEliminarBorrador = { borrador ->
                            vm.limpiarErrorEliminar()
                            borradorAEliminar = borrador
                        },
                        onPagina = { vm.irAPaginaBorradores(it) },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        } else {
            EstadoPantalla(
                estado = vm.estado,
                modifier = Modifier.weight(1f),
                onReintentar = { vm.cargar() },
            ) { datos ->
                val facturas = datos.facturas.orEmpty()
                when (pestana) {
                    "mapa" -> MapaFacturas(
                        facturas = facturas,
                        onAbrirFactura = onAbrirFactura,
                        modifier = Modifier.fillMaxSize(),
                    )
                    else -> ListaFacturas(
                        facturas = facturas,
                        total = datos.total ?: facturas.size,
                        pagina = vm.pagina,
                        tipoFiltro = vm.tipoFiltro,
                        onFiltrar = { vm.filtrar(it) },
                        onPagina = { vm.irAPagina(it) },
                        onAbrirFactura = onAbrirFactura,
                        onEmitir = onEmitir,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }

    /* ------------------------- Confirmación de emisión ------------------------- */

    val borradorEmitir = borradorAemitir
    if (borradorEmitir != null) {
        AlertDialog(
            onDismissRequest = { if (vm.emitiendoId == null) borradorAemitir = null },
            title = { Text("Emitir borrador") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilaDato("Tipo", borradorEmitir.tipoEcf.nombreTipoEcf())
                    FilaDato(
                        etiqueta = "Receptor",
                        valor = borradorEmitir.razonSocialReceptor?.takeIf { it.isNotBlank() }
                            ?: borradorEmitir.rncReceptor?.takeIf { it.isNotBlank() }
                            ?: "Consumidor final",
                    )
                    FilaDato("Líneas", "${borradorEmitir.items?.size ?: 0}")
                    FilaDato("Total", (borradorEmitir.total ?: borradorEmitir.calculo?.total).moneda())
                    if (borradorEmitir.completo == false || borradorEmitir.errorCalculo != null) {
                        Spacer(Modifier.height(6.dp))
                        Aviso(
                            texto = borradorEmitir.errorCalculo
                                ?: "El borrador está incompleto; revísalo antes de emitir.",
                            tipo = AvisoTipo.ADVERTENCIA,
                        )
                    }
                    gpsError?.let {
                        Spacer(Modifier.height(6.dp))
                        Aviso(texto = it, tipo = AvisoTipo.ERROR)
                    }
                    vm.errorEmitir?.let {
                        Spacer(Modifier.height(6.dp))
                        ErrorEnLinea(error = it)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { emitirConGps(borradorEmitir) },
                    enabled = vm.emitiendoId == null,
                ) {
                    if (vm.emitiendoId != null && vm.emitiendoId == borradorEmitir.id) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Emitir con GPS")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { borradorAemitir = null },
                    enabled = vm.emitiendoId == null,
                ) { Text("Cancelar") }
            },
        )
    }

    /* -------------------------- Confirmación de borrado -------------------------- */

    val borradorEliminar = borradorAEliminar
    if (borradorEliminar != null) {
        AlertDialog(
            onDismissRequest = { if (vm.eliminandoId == null) borradorAEliminar = null },
            title = { Text("Eliminar borrador") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "¿Seguro que quieres eliminar «" +
                            (borradorEliminar.nombre?.takeIf { it.isNotBlank() } ?: "Borrador sin nombre") +
                            "»? Esta acción no se puede deshacer.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    FilaDato("Total", (borradorEliminar.total ?: borradorEliminar.calculo?.total).moneda())
                    vm.errorEliminar?.let {
                        Spacer(Modifier.height(6.dp))
                        ErrorEnLinea(error = it)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        borradorEliminar.id?.let { id ->
                            vm.eliminarBorrador(id) { borradorAEliminar = null }
                        }
                    },
                    enabled = vm.eliminandoId == null && borradorEliminar.id != null,
                ) {
                    if (vm.eliminandoId != null && vm.eliminandoId == borradorEliminar.id) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Eliminar")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { borradorAEliminar = null },
                    enabled = vm.eliminandoId == null,
                ) { Text("Cancelar") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ListaFacturas(
    facturas: List<FacturaDto>,
    total: Int,
    pagina: Int,
    tipoFiltro: String?,
    onFiltrar: (String?) -> Unit,
    onPagina: (Int) -> Unit,
    onAbrirFactura: (String) -> Unit,
    onEmitir: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val totalPaginas = maxOf(1, ceil(total / POR_PAGINA.toDouble()).toInt())

    Column(modifier = modifier) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "todas") {
                FilterChip(
                    selected = tipoFiltro == null,
                    onClick = { onFiltrar(null) },
                    label = { Text("Todas") },
                )
            }
            items(TIPOS_ECF, key = { it }) { tipo ->
                FilterChip(
                    selected = tipoFiltro == tipo,
                    onClick = { onFiltrar(tipo) },
                    label = { Text(tipo) },
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        if (facturas.isEmpty()) {
            Vacio(
                mensaje = if (tipoFiltro == null) {
                    "Aún no has emitido facturas."
                } else {
                    "No hay facturas del tipo $tipoFiltro."
                },
                textoAccion = "Emitir factura",
                onAccion = onEmitir,
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(facturas, key = { it.id ?: it.ncf ?: it.hashCode().toString() }) { factura ->
                    TarjetaContenido(
                        onClick = { factura.id?.let(onAbrirFactura) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = factura.ncf ?: "Sin NCF",
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f),
                                )
                                ChipEstado(
                                    estado = factura.estadoDgii,
                                    anulada = factura.anulada == true,
                                )
                            }
                            Text(
                                text = factura.fechaEmision.fechaCorta(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = factura.receptor?.razonSocial ?: "Consumidor final",
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = factura.total.moneda(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = factura.tipoEcf.nombreTipoEcf(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(onClick = { onPagina(pagina - 1) }, enabled = pagina > 1) {
                    Text("Anterior")
                }
                Text(
                    text = "Página $pagina de $totalPaginas",
                    style = MaterialTheme.typography.bodyMedium,
                )
                TextButton(onClick = { onPagina(pagina + 1) }, enabled = pagina < totalPaginas) {
                    Text("Siguiente")
                }
            }
        }
    }
}

@Composable
private fun MapaFacturas(
    facturas: List<FacturaDto>,
    onAbrirFactura: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val contexto = LocalContext.current

    val conUbicacion = remember(facturas) {
        facturas.filter { it.ubicacion?.latitud != null && it.ubicacion?.longitud != null }
    }
    var mapa by remember { mutableStateOf<MapView?>(null) }
    var seleccionada by remember { mutableStateOf<FacturaDto?>(null) }

    remember(contexto) {
        val configuracion = Configuration.getInstance()
        // load() recalcula el User-Agent, así que va primero.
        configuracion.load(
            contexto,
            contexto.getSharedPreferences("osmdroid", Context.MODE_PRIVATE),
        )
        // TileDownloader envía primero el User-Agent "normalizado" (paquete/versión)
        // y después aplica las propiedades adicionales, que sobreescriben la
        // cabecera: por eso se fija en ambos lugares para que siempre viaje el
        // identificador estable de la app.
        val userAgent = "AppFacturacionDGII/1.0 (com.example.appfacturacion)"
        configuracion.userAgentValue = userAgent
        configuracion.additionalHttpRequestProperties["User-Agent"] = userAgent
        true
    }

    if (conUbicacion.isEmpty()) {
        Vacio(
            mensaje = "Ninguna factura de esta página tiene ubicación GPS registrada.",
            icono = Icons.Filled.Map,
            modifier = modifier,
        )
        return
    }

    androidx.compose.foundation.layout.Box(modifier = modifier.fillMaxSize()) {
        androidx.compose.ui.viewinterop.AndroidView(
            factory = { ctx ->
                MapView(ctx).apply {
                    setTileSource(FUENTE_TILES)
                    setMultiTouchControls(true)
                    setBuiltInZoomControls(false)
                    controller.setZoom(12.0)
                    onResume()
                }.also { mapa = it }
            },
            onRelease = { m ->
                m.onPause()
                m.onDetach()
            },
            modifier = Modifier.fillMaxSize(),
        )

        // Atribución obligatoria de la licencia de los datos del mapa.
        Text(
            text = "© Esri, HERE, Garmin, FAO, NOAA, USGS, OpenStreetMap contributors",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
                .background(
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    RoundedCornerShape(4.dp),
                )
                .padding(horizontal = 6.dp, vertical = 2.dp),
        )

        LaunchedEffect(conUbicacion, mapa) {
            val m = mapa ?: return@LaunchedEffect
            m.overlays.clear()
            conUbicacion.forEach { factura ->
                val punto = GeoPoint(
                    factura.ubicacion?.latitud ?: 0.0,
                    factura.ubicacion?.longitud ?: 0.0,
                )
                val marcador = Marker(m).apply {
                    position = punto
                    title = factura.ncf ?: "Factura"
                    snippet = "${factura.total.moneda()} · ${factura.estadoDgii.estadoDgii()}"
                    setOnMarkerClickListener { _, _ ->
                        seleccionada = factura
                        true
                    }
                }
                m.overlays.add(marcador)
            }
            m.invalidate()
            val primera = conUbicacion.first().ubicacion
            if (primera?.latitud != null && primera.longitud != null) {
                m.controller.setZoom(12.0)
                m.controller.setCenter(GeoPoint(primera.latitud, primera.longitud))
            }
        }
    }

    seleccionada?.let { factura ->
        AlertDialog(
            onDismissRequest = { seleccionada = null },
            title = { Text(factura.ncf ?: "Factura") },
            text = {
                Column {
                    FilaDato("Total", factura.total.moneda())
                    FilaDato("Estado", factura.estadoDgii.estadoDgii())
                    FilaDato("Fecha", factura.fechaEmision.fechaCorta())
                    FilaDato("Tipo", factura.tipoEcf.nombreTipoEcf())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    seleccionada = null
                    factura.id?.let(onAbrirFactura)
                }) { Text("Abrir detalle") }
            },
            dismissButton = {
                TextButton(onClick = { seleccionada = null }) { Text("Cerrar") }
            },
        )
    }
}

/* ============================== Borradores ============================== */

@Composable
private fun ListaBorradores(
    datos: ListaBorradoresResponse,
    vm: FacturasViewModel,
    onEmitir: () -> Unit,
    onEditarBorrador: (String) -> Unit,
    onEmitirBorrador: (BorradorDto) -> Unit,
    onEliminarBorrador: (BorradorDto) -> Unit,
    onPagina: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val borradores = datos.borradores.orEmpty()
    val total = datos.total ?: borradores.size
    val pagina = datos.pagina ?: vm.paginaBorradores
    val totalPaginas = maxOf(1, ceil(total / POR_PAGINA.toDouble()).toInt())
    val contexto = LocalContext.current
    val errorPdf = vm.errorPdf

    Column(modifier = modifier) {
        if (errorPdf != null) {
            Aviso(
                texto = "No se pudo generar el PDF de proforma: ${errorPdf.mensaje}",
                tipo = AvisoTipo.ERROR,
            )
            Spacer(Modifier.height(8.dp))
        }

        if (borradores.isEmpty()) {
            Vacio(
                mensaje = "No tienes borradores guardados",
                textoAccion = "Emitir factura",
                onAccion = onEmitir,
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(borradores, key = { it.id ?: it.hashCode().toString() }) { borrador ->
                    TarjetaBorrador(
                        borrador = borrador,
                        vm = vm,
                        onEditar = { borrador.id?.let(onEditarBorrador) },
                        onEmitir = { onEmitirBorrador(borrador) },
                        onPdf = { vm.generarPdf(contexto, borrador) },
                        onEliminar = { onEliminarBorrador(borrador) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(onClick = { onPagina(pagina - 1) }, enabled = pagina > 1) {
                    Text("Anterior")
                }
                Text(
                    text = "Página $pagina de $totalPaginas",
                    style = MaterialTheme.typography.bodyMedium,
                )
                TextButton(onClick = { onPagina(pagina + 1) }, enabled = pagina < totalPaginas) {
                    Text("Siguiente")
                }
            }
        }
    }
}

@Composable
private fun TarjetaBorrador(
    borrador: BorradorDto,
    vm: FacturasViewModel,
    onEditar: () -> Unit,
    onEmitir: () -> Unit,
    onPdf: () -> Unit,
    onEliminar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val id = borrador.id
    val lineas = borrador.items?.size ?: 0
    val incompleto = borrador.completo == false || borrador.errorCalculo != null
    val listo = borrador.completo == true
    val emitiendo = vm.emitiendoId != null && vm.emitiendoId == id
    val generandoPdf = vm.pdfId != null && vm.pdfId == id
    val eliminando = vm.eliminandoId != null && vm.eliminandoId == id

    TarjetaContenido(modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = borrador.nombre?.trim()?.ifBlank { null } ?: "Borrador sin nombre",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = borrador.tipoEcf ?: "—",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "${borrador.tipoEcf.nombreTipoEcf()} · ${borrador.actualizado.fechaHora()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = (borrador.total ?: borrador.calculo?.total).moneda(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                ChipSimple(
                    texto = if (lineas == 1) "1 línea" else "$lineas líneas",
                    fondo = AzulInfoFondo,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(6.dp))
            when {
                incompleto -> {
                    ChipSimple(
                        texto = "Incompleto",
                        fondo = RojoFondo,
                        color = MaterialTheme.colorScheme.error,
                    )
                    borrador.errorCalculo?.takeIf { it.isNotBlank() }?.let {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                listo -> ChipSimple(
                    texto = "Listo para emitir",
                    fondo = VerdeFondo,
                    color = VerdeExito,
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BotonSecundario(
                    texto = "Editar",
                    onClick = onEditar,
                    modifier = Modifier.weight(1f),
                    habilitado = id != null,
                )
                BotonPrincipal(
                    texto = "Emitir",
                    onClick = onEmitir,
                    modifier = Modifier.weight(1f),
                    cargando = emitiendo,
                    habilitado = id != null,
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BotonSecundario(
                    texto = if (generandoPdf) "Generando PDF…" else "Proforma PDF",
                    onClick = onPdf,
                    modifier = Modifier.weight(1f),
                    habilitado = id != null && !generandoPdf && !eliminando,
                )
                BotonSecundario(
                    texto = if (eliminando) "Eliminando…" else "Eliminar",
                    onClick = onEliminar,
                    modifier = Modifier.weight(1f),
                    habilitado = id != null && !generandoPdf && !eliminando,
                )
            }
        }
    }
}

/** Chip de estado (fondo de color + texto en negrita), igual que los de la app. */
@Composable
private fun ChipSimple(texto: String, fondo: Color, color: Color, modifier: Modifier = Modifier) {
    Text(
        text = texto,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = color,
        modifier = modifier.background(fondo).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}
