package com.example.appfacturacion.ui.pantallas.dashboard

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.appfacturacion.core.AppGraph
import com.example.appfacturacion.core.net.ApiResult
import com.example.appfacturacion.core.net.apiCall
import com.example.appfacturacion.core.util.estadoDgii
import com.example.appfacturacion.core.util.fechaCorta
import com.example.appfacturacion.core.util.fechaHora
import com.example.appfacturacion.core.util.moneda
import com.example.appfacturacion.core.util.monto
import com.example.appfacturacion.data.api.ApiService
import com.example.appfacturacion.data.model.EstadisticasResponse
import com.example.appfacturacion.data.model.FacturaDto
import com.example.appfacturacion.data.model.ResumenDto
import com.example.appfacturacion.data.model.SerieDto
import com.example.appfacturacion.data.model.TasasResponse
import com.example.appfacturacion.ui.LocalGrafo
import com.example.appfacturacion.ui.components.Aviso
import com.example.appfacturacion.ui.components.AvisoTipo
import com.example.appfacturacion.ui.components.BotonSecundario
import com.example.appfacturacion.ui.components.ChipEstado
import com.example.appfacturacion.ui.components.ErrorEnLinea
import com.example.appfacturacion.ui.components.EstadoPantalla
import com.example.appfacturacion.ui.components.TarjetaContenido
import com.example.appfacturacion.ui.components.TituloSeccion
import com.example.appfacturacion.ui.components.UiState
import com.example.appfacturacion.ui.components.Vacio
import kotlinx.coroutines.launch
import java.util.Locale

/** MÓDULO V: resumen de facturación con tarjetas, gráficos en Canvas y facturas recientes. */
private class DashboardViewModel(private val grafo: AppGraph) : ViewModel() {

    private val api: ApiService get() = grafo.api

    var estado by mutableStateOf<UiState<EstadisticasResponse>>(UiState.Cargando)
        private set

    var recientes by mutableStateOf<UiState<List<FacturaDto>>>(UiState.Cargando)
        private set

    /** Tasas de cambio: estado propio para no bloquear el resto del dashboard. */
    var tasas by mutableStateOf<UiState<TasasResponse>?>(null)
        private set

    fun cargar() {
        estado = UiState.Cargando
        cargarRecientes()
        cargarTasas()
        viewModelScope.launch {
            when (val r = apiCall { api.estadisticas() }) {
                is ApiResult.Failure -> estado = UiState.Error(r.error)
                is ApiResult.Success -> estado = UiState.Listo(r.data)
            }
        }
    }

    fun cargarTasas() {
        tasas = UiState.Cargando
        viewModelScope.launch {
            when (val r = apiCall { api.tasas() }) {
                is ApiResult.Failure -> tasas = UiState.Error(r.error)
                is ApiResult.Success -> tasas = UiState.Listo(r.data)
            }
        }
    }

    fun cargarRecientes() {
        recientes = UiState.Cargando
        viewModelScope.launch {
            when (val r = apiCall { api.facturas(pagina = 1, porPagina = 5) }) {
                is ApiResult.Failure -> recientes = UiState.Error(r.error)
                is ApiResult.Success -> recientes = UiState.Listo(r.data.facturas ?: emptyList())
            }
        }
    }
}

@Composable
fun DashboardScreen(
    onAbrirFactura: (String) -> Unit,
    modifier: Modifier = Modifier,
    onEmitir: () -> Unit = {},
) {
    val grafo = LocalGrafo.current
    val vm: DashboardViewModel = viewModel { DashboardViewModel(grafo) }

    LaunchedEffect(Unit) { vm.cargar() }

    Column(modifier = modifier.fillMaxSize()) {
        TituloSeccion(
            texto = "Resumen",
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        EstadoPantalla(
            estado = vm.estado,
            modifier = Modifier.fillMaxWidth().weight(1f),
            onReintentar = { vm.cargar() },
        ) { datos ->
            ContenidoDashboard(datos = datos, vm = vm, onAbrirFactura = onAbrirFactura, onEmitir = onEmitir)
        }
    }
}

/* ------------------------------- Contenido ------------------------------- */

@Composable
private fun ContenidoDashboard(
    datos: EstadisticasResponse,
    vm: DashboardViewModel,
    onAbrirFactura: (String) -> Unit,
    onEmitir: () -> Unit,
) {
    val resumen = datos.resumen
    val sinFacturas = resumen == null || (resumen.facturas ?: 0) <= 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        if (sinFacturas) {
            Box(modifier = Modifier.fillMaxWidth().height(260.dp)) {
                Vacio(
                    mensaje = "Aún no has emitido facturas",
                    textoAccion = "Emitir factura",
                    onAccion = onEmitir,
                )
            }
            Spacer(Modifier.height(16.dp))
            TarjetaTasas(vm = vm)
        } else {
            TarjetasResumen(resumen!!)
            Spacer(Modifier.height(16.dp))
            GraficoBarrasDiarias(serie = datos.porDia ?: emptyList())
            val estados = datos.porEstado
            if (!estados.isNullOrEmpty()) {
                Spacer(Modifier.height(12.dp))
                GraficoPorEstado(porEstado = estados)
            }
            Spacer(Modifier.height(16.dp))
            TarjetaTasas(vm = vm)
            Spacer(Modifier.height(16.dp))
            TituloSeccion("Facturas recientes")
            SeccionRecientes(vm = vm, onAbrirFactura = onAbrirFactura)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun TarjetasResumen(resumen: ResumenDto) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        TarjetaResumen(etiqueta = "Total facturado", valor = resumen.total.moneda(), modifier = Modifier.weight(1f))
        TarjetaResumen(etiqueta = "ITBIS total", valor = resumen.itbis.moneda(), modifier = Modifier.weight(1f))
    }
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        TarjetaResumen(etiqueta = "Facturas emitidas", valor = "${resumen.facturas ?: 0}", modifier = Modifier.weight(1f))
        TarjetaResumen(etiqueta = "Promedio por factura", valor = resumen.promedio.moneda(), modifier = Modifier.weight(1f))
    }
}

@Composable
private fun TarjetaResumen(etiqueta: String, valor: String, modifier: Modifier = Modifier) {
    TarjetaContenido(modifier = modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(
                text = etiqueta,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = valor,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/* ------------------------------ Tasas de cambio ------------------------------ */

/** Tarjeta con las tasas referenciales del día; tiene su propio estado de carga. */
@Composable
private fun TarjetaTasas(vm: DashboardViewModel) {
    when (val t = vm.tasas) {
        null -> Unit

        UiState.Cargando -> TarjetaContenido {
            Column(Modifier.padding(12.dp)) {
                Text(
                    text = "Tasas de cambio",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Cargando tasas…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        is UiState.Error -> TarjetaContenido {
            Column(Modifier.padding(12.dp)) {
                Text(
                    text = "Tasas de cambio",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "No se pudieron cargar las tasas",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                Spacer(Modifier.height(8.dp))
                BotonSecundario(
                    texto = "Reintentar",
                    onClick = { vm.cargarTasas() },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        is UiState.Listo -> TarjetaTasasContenido(datos = t.datos)
    }
}

@Composable
private fun TarjetaTasasContenido(datos: TasasResponse) {
    val monedaBase = datos.base?.takeIf { it.isNotBlank() } ?: "DOP"
    val lista = datos.tasas.orEmpty()

    TarjetaContenido {
        Column(Modifier.padding(12.dp)) {
            Text(
                text = "Tasas de cambio",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(8.dp))

            if (lista.isEmpty()) {
                Text(
                    text = "No hay tasas disponibles por ahora.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                lista.forEach { tasa ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tasa.moneda ?: "—",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            tasa.nombre?.takeIf { it.isNotBlank() }?.let {
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "1 ${tasa.moneda ?: "—"} = ${tasa.dopPorUnidad.monto()} $monedaBase",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            datos.conversion?.let { conversion ->
                Spacer(Modifier.height(6.dp))
                Aviso(
                    texto = "Conversión: ${conversion.monto.monto()} ${conversion.de ?: "—"}" +
                        " = ${conversion.resultado.monto()} ${conversion.a ?: monedaBase}",
                    tipo = AvisoTipo.INFO,
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = "Actualizado: ${datos.actualizado.fechaHora()}" +
                    (datos.fuente?.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/* -------------------------------- Gráficos -------------------------------- */

/** Gráfico de barras de la serie diaria dibujado con Canvas de Compose (sin librerías externas). */
@Composable
private fun GraficoBarrasDiarias(serie: List<SerieDto>, modifier: Modifier = Modifier) {
    val colorBarra = MaterialTheme.colorScheme.primary
    val colorEje = MaterialTheme.colorScheme.outline
    val colorTexto = MaterialTheme.colorScheme.onSurfaceVariant
    val maximo = (serie.maxOfOrNull { it.total ?: 0.0 } ?: 0.0).coerceAtLeast(1.0)
    val alturaGrafico = 168.dp

    TarjetaContenido(modifier = modifier) {
        Column(Modifier.padding(12.dp)) {
            Text("Facturación diaria", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text(
                text = "Monto facturado por día",
                style = MaterialTheme.typography.labelMedium,
                color = colorTexto,
            )
            Spacer(Modifier.height(10.dp))

            if (serie.isEmpty()) {
                Text(
                    text = "Sin movimientos en el período.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorTexto,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            } else {
                Row(verticalAlignment = Alignment.Top) {
                    // Eje Y: montos compactos (máximo, mitad y cero).
                    Column(
                        modifier = Modifier.width(52.dp).height(alturaGrafico),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End,
                    ) {
                        Text(compacto(maximo), style = MaterialTheme.typography.labelSmall, color = colorTexto)
                        Text(compacto(maximo / 2), style = MaterialTheme.typography.labelSmall, color = colorTexto)
                        Text("0", style = MaterialTheme.typography.labelSmall, color = colorTexto)
                    }
                    Spacer(Modifier.width(6.dp))
                    Canvas(modifier = Modifier.weight(1f).height(alturaGrafico)) {
                        val n = serie.size
                        val hueco = size.width / n
                        val anchoBarra = (hueco * 0.68f).coerceAtLeast(1f)
                        val baseY = size.height - 1f
                        drawLine(
                            color = colorEje,
                            start = Offset(0f, baseY),
                            end = Offset(size.width, baseY),
                            strokeWidth = 2f,
                        )
                        serie.forEachIndexed { i, s ->
                            val fraccion = ((s.total ?: 0.0) / maximo).toFloat().coerceIn(0f, 1f)
                            val altura = (size.height - 4f) * fraccion
                            if (altura > 0f) {
                                val x = i * hueco + (hueco - anchoBarra) / 2f
                                drawRect(
                                    color = colorBarra,
                                    topLeft = Offset(x, baseY - altura),
                                    size = Size(anchoBarra, altura),
                                )
                            }
                        }
                    }
                }
                // Eje X: fechas resumidas (dd/MM) cada pocos días.
                val paso = maxOf(1, serie.size / 6)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp, start = 58.dp),
                ) {
                    serie.forEachIndexed { i, s ->
                        if (i % paso == 0 || i == serie.lastIndex) {
                            Text(
                                text = etiquetaPeriodo(s.periodo),
                                style = MaterialTheme.typography.labelSmall,
                                color = colorTexto,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Barras horizontales de facturas por estado DGII (aceptado/rechazado/enviado…). */
@Composable
private fun GraficoPorEstado(porEstado: Map<String, Int>, modifier: Modifier = Modifier) {
    val colorTexto = MaterialTheme.colorScheme.onSurfaceVariant
    val colorRiel = MaterialTheme.colorScheme.surfaceVariant
    val maximo = (porEstado.values.maxOrNull() ?: 1).coerceAtLeast(1)

    TarjetaContenido(modifier = modifier) {
        Column(Modifier.padding(12.dp)) {
            Text("Facturas por estado", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(10.dp))
            porEstado.entries.sortedByDescending { it.value }.forEach { (clave, cantidad) ->
                val color = when (clave) {
                    "aceptado", "aceptado_obs" -> MaterialTheme.colorScheme.tertiary
                    "rechazado" -> MaterialTheme.colorScheme.error
                    "enviado" -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.secondary
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = clave.estadoDgii(),
                        style = MaterialTheme.typography.labelMedium,
                        color = colorTexto,
                        modifier = Modifier.width(150.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(8.dp))
                    Canvas(modifier = Modifier.weight(1f).height(12.dp)) {
                        drawRect(color = colorRiel, size = size)
                        drawRect(color = color, size = Size(size.width * cantidad / maximo, size.height))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "$cantidad",
                        style = MaterialTheme.typography.labelMedium,
                        color = colorTexto,
                        modifier = Modifier.width(36.dp),
                        textAlign = TextAlign.End,
                    )
                }
            }
        }
    }
}

/* --------------------------- Facturas recientes --------------------------- */

@Composable
private fun SeccionRecientes(vm: DashboardViewModel, onAbrirFactura: (String) -> Unit) {
    when (val r = vm.recientes) {
        UiState.Cargando -> Box(
            modifier = Modifier.fillMaxWidth().height(120.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }

        is UiState.Error -> ErrorEnLinea(
            error = r.error,
            modifier = Modifier.fillMaxWidth(),
            onReintentar = { vm.cargarRecientes() },
        )

        is UiState.Listo -> {
            if (r.datos.isEmpty()) {
                Text(
                    text = "No hay facturas recientes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                r.datos.forEach { factura ->
                    TarjetaFactura(factura = factura) { factura.id?.let(onAbrirFactura) }
                }
            }
        }
    }
}

@Composable
private fun TarjetaFactura(factura: FacturaDto, onClick: () -> Unit) {
    TarjetaContenido(onClick = onClick, modifier = Modifier.padding(bottom = 8.dp)) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = factura.ncf ?: factura.tipoNombre ?: "e-CF",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${factura.receptor?.razonSocial ?: "Sin receptor"} · ${factura.fechaEmision.fechaCorta()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(factura.total.moneda(), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                ChipEstado(estado = factura.estadoDgii, anulada = factura.anulada == true)
            }
        }
    }
}

/* --------------------------------- Utilidades --------------------------------- */

/** Monto compacto para el eje Y: 1.2M, 34.5K, 950… */
private fun compacto(valor: Double): String = when {
    valor >= 1_000_000 -> String.format(Locale.US, "%.1fM", valor / 1_000_000)
    valor >= 1_000 -> String.format(Locale.US, "%.1fK", valor / 1_000)
    else -> valor.toInt().toString()
}

/** Periodo ISO (2026-12-07) → 12/07 para las etiquetas del eje X. */
private fun etiquetaPeriodo(periodo: String?): String {
    val p = periodo?.substringBefore('T').orEmpty()
    return when {
        p.length >= 10 -> p.substring(5, 10).replace('-', '/')
        else -> p
    }
}
