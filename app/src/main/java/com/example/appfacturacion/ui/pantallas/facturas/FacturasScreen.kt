package com.example.appfacturacion.ui.pantallas.facturas

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.AlertDialog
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
import com.example.appfacturacion.core.net.ApiResult
import com.example.appfacturacion.core.net.apiCall
import com.example.appfacturacion.core.util.estadoDgii
import com.example.appfacturacion.core.util.fechaCorta
import com.example.appfacturacion.core.util.moneda
import com.example.appfacturacion.core.util.nombreTipoEcf
import com.example.appfacturacion.data.api.ApiService
import com.example.appfacturacion.data.model.FacturaDto
import com.example.appfacturacion.data.model.ListaFacturasResponse
import com.example.appfacturacion.ui.LocalGrafo
import com.example.appfacturacion.ui.components.ChipEstado
import com.example.appfacturacion.ui.components.EstadoPantalla
import com.example.appfacturacion.ui.components.FilaDato
import com.example.appfacturacion.ui.components.TarjetaContenido
import com.example.appfacturacion.ui.components.UiState
import com.example.appfacturacion.ui.components.Vacio
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import kotlin.math.ceil

private const val POR_PAGINA = 20
private val TIPOS_ECF = listOf("31", "32", "33", "34", "44", "45")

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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FacturasScreen(
    onAbrirFactura: (String) -> Unit,
    onEmitir: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val grafo = LocalGrafo.current
    val vm: FacturasViewModel = viewModel { FacturasViewModel(grafo) }
    var pestana by remember { mutableStateOf("lista") }

    LaunchedEffect(Unit) { vm.cargar() }

    Column(modifier = modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            SegmentedButton(
                selected = pestana == "lista",
                onClick = { pestana = "lista" },
                shape = SegmentedButtonDefaults.itemShape(0, 2),
            ) { Text("Lista", style = MaterialTheme.typography.labelMedium) }
            SegmentedButton(
                selected = pestana == "mapa",
                onClick = { pestana = "mapa" },
                shape = SegmentedButtonDefaults.itemShape(1, 2),
            ) { Text("Mapa", style = MaterialTheme.typography.labelMedium) }
        }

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
        configuracion.userAgentValue = contexto.packageName
        configuracion.load(
            contexto,
            contexto.getSharedPreferences("osmdroid", Context.MODE_PRIVATE),
        )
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
