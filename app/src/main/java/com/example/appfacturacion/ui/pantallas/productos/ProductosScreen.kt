package com.example.appfacturacion.ui.pantallas.productos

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.appfacturacion.core.AppGraph
import com.example.appfacturacion.core.net.ApiError
import com.example.appfacturacion.core.net.ApiResult
import com.example.appfacturacion.core.net.apiCall
import com.example.appfacturacion.core.util.moneda
import com.example.appfacturacion.data.api.ApiService
import com.example.appfacturacion.data.model.ListaProductosResponse
import com.example.appfacturacion.data.model.ProductoDto
import com.example.appfacturacion.ui.LocalGrafo
import com.example.appfacturacion.ui.components.Aviso
import com.example.appfacturacion.ui.components.AvisoTipo
import com.example.appfacturacion.ui.components.BotonPrincipal
import com.example.appfacturacion.ui.components.BotonSecundario
import com.example.appfacturacion.ui.components.EstadoPantalla
import com.example.appfacturacion.ui.components.TarjetaContenido
import com.example.appfacturacion.ui.components.UiState
import com.example.appfacturacion.ui.components.Vacio
import com.example.appfacturacion.ui.theme.VerdeExito
import com.example.appfacturacion.ui.theme.VerdeFondo
import kotlinx.coroutines.launch

private const val POR_PAGINA = 50

/** Estado de la lista de productos: búsqueda, filtro por tipo, paginación y borrado. */
private class ProductosViewModel(private val grafo: AppGraph) : ViewModel() {

    private val api: ApiService get() = grafo.api

    var estado by mutableStateOf<UiState<ListaProductosResponse>>(UiState.Cargando)
        private set

    /** Texto de búsqueda (q: nombre, código o descripción). */
    var consulta by mutableStateOf("")

    /** Filtro por tipo: null = todos, "producto" o "servicio". */
    var tipoFiltro by mutableStateOf<String?>(null)
        private set

    var pagina by mutableStateOf(1)
        private set
    var total by mutableStateOf(0)
        private set
    var porPagina by mutableStateOf(POR_PAGINA)
        private set
    var cargandoBorrado by mutableStateOf(false)
        private set
    var errorBorrado by mutableStateOf<ApiError?>(null)
        private set

    init {
        cargar()
    }

    fun buscar() = cargar(1)

    fun limpiar() {
        consulta = ""
        tipoFiltro = null
        cargar(1)
    }

    fun cambiarTipo(tipo: String?) {
        if (tipoFiltro == tipo) return
        tipoFiltro = tipo
        cargar(1)
    }

    fun cargar(pagina: Int = 1) {
        this.pagina = pagina
        estado = UiState.Cargando
        viewModelScope.launch {
            when (val r = apiCall {
                api.productos(
                    q = consulta.ifBlank { null },
                    tipo = tipoFiltro,
                    pagina = pagina,
                    porPagina = POR_PAGINA,
                )
            }) {
                is ApiResult.Failure -> estado = UiState.Error(r.error)
                is ApiResult.Success -> {
                    total = r.data.total ?: 0
                    porPagina = r.data.porPagina ?: POR_PAGINA
                    estado = UiState.Listo(r.data)
                }
            }
        }
    }

    fun eliminar(id: String) {
        cargandoBorrado = true
        errorBorrado = null
        viewModelScope.launch {
            when (val r = apiCall { api.eliminarProducto(id) }) {
                is ApiResult.Failure -> errorBorrado = r.error
                is ApiResult.Success -> cargar(pagina)
            }
            cargandoBorrado = false
        }
    }

    val totalPaginas: Int
        get() = maxOf(1, (total + porPagina - 1) / porPagina)
}

/**
 * Lista de productos con búsqueda, filtro por tipo (producto/servicio),
 * paginación, alta rápida y eliminación siempre confirmada.
 */
@Composable
fun ProductosScreen(
    onEditar: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val grafo = LocalGrafo.current
    val vm: ProductosViewModel = viewModel { ProductosViewModel(grafo) }
    var porEliminar by remember { mutableStateOf<ProductoDto?>(null) }

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onEditar(null) },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Nuevo producto") },
            )
        },
    ) { interno ->
        Column(modifier = Modifier.padding(interno).fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CampoBusqueda(
                    valor = vm.consulta,
                    onCambio = { vm.consulta = it },
                    onBuscar = { vm.buscar() },
                    etiqueta = "Buscar producto (nombre, código)",
                    modifier = Modifier.weight(1f),
                )
                BotonPrincipal(
                    texto = "Buscar",
                    onClick = { vm.buscar() },
                    cargando = vm.estado is UiState.Cargando,
                    modifier = Modifier.width(110.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FiltroChip(
                    texto = "Todos",
                    seleccionado = vm.tipoFiltro == null,
                    onClick = { vm.cambiarTipo(null) },
                )
                FiltroChip(
                    texto = "Productos",
                    seleccionado = vm.tipoFiltro == "producto",
                    onClick = { vm.cambiarTipo("producto") },
                )
                FiltroChip(
                    texto = "Servicios",
                    seleccionado = vm.tipoFiltro == "servicio",
                    onClick = { vm.cambiarTipo("servicio") },
                )
            }

            val errorBorrado = vm.errorBorrado
            if (errorBorrado != null) {
                Aviso(
                    texto = errorBorrado.mensaje,
                    tipo = AvisoTipo.ERROR,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }

            EstadoPantalla(
                estado = vm.estado,
                modifier = Modifier.weight(1f),
                onReintentar = { vm.cargar() },
            ) { datos ->
                val productos = datos.productos ?: emptyList()
                if (productos.isEmpty()) {
                    Vacio(
                        mensaje = when {
                            vm.consulta.isNotBlank() -> "Sin resultados para «${vm.consulta}»."
                            vm.tipoFiltro != null -> "No hay ${vm.tipoFiltro}s registrados."
                            else -> "Aún no tienes productos registrados."
                        },
                        modifier = Modifier.fillMaxSize(),
                        textoAccion = if (vm.consulta.isNotBlank() || vm.tipoFiltro != null) {
                            "Limpiar filtros"
                        } else {
                            null
                        },
                        onAccion = if (vm.consulta.isNotBlank() || vm.tipoFiltro != null) {
                            { vm.limpiar() }
                        } else {
                            null
                        },
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(productos, key = { it.id ?: (it.nombre ?: it.toString()) }) { producto ->
                            TarjetaProducto(
                                producto = producto,
                                onEditar = { onEditar(producto.id) },
                                onEliminar = { porEliminar = producto },
                            )
                        }
                    }
                }
            }

            if (vm.total > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BotonSecundario(
                        texto = "Anterior",
                        onClick = { vm.cargar(vm.pagina - 1) },
                        habilitado = vm.pagina > 1 && vm.estado !is UiState.Cargando,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "Página ${vm.pagina} de ${vm.totalPaginas}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    BotonSecundario(
                        texto = "Siguiente",
                        onClick = { vm.cargar(vm.pagina + 1) },
                        habilitado = vm.pagina < vm.totalPaginas && vm.estado !is UiState.Cargando,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    if (porEliminar != null) {
        val producto = porEliminar!!
        AlertDialog(
            onDismissRequest = { if (!vm.cargandoBorrado) porEliminar = null },
            title = { Text("Eliminar producto") },
            text = {
                Text("¿Deseas eliminar «${producto.nombre ?: "este producto"}»? Esta acción no se puede deshacer.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        producto.id?.let { vm.eliminar(it) }
                        porEliminar = null
                    },
                    enabled = !vm.cargandoBorrado,
                ) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { porEliminar = null }) { Text("Cancelar") }
            },
        )
    }
}

/** Tarjeta de un producto: precio, ITBIS, tipo y estado activo. */
@Composable
private fun TarjetaProducto(
    producto: ProductoDto,
    onEditar: () -> Unit,
    onEliminar: () -> Unit,
) {
    val esServicio = producto.tipo == "servicio" || producto.bienServicio == 2
    val activo = producto.activo ?: true

    TarjetaContenido(onClick = onEditar) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = producto.nombre ?: "Sin nombre",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = producto.codigo?.takeIf { it.isNotBlank() } ?: "Sin código",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Etiqueta(
                    texto = if (activo) "Activo" else "Inactivo",
                    fondo = if (activo) VerdeFondo else MaterialTheme.colorScheme.errorContainer,
                    color = if (activo) VerdeExito else MaterialTheme.colorScheme.onErrorContainer,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Precio: ${producto.precio.moneda()}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = "Con ITBIS: ${producto.precioConItbis.moneda()}  ·  Tasa ${producto.tasaItbis ?: 18}%",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = buildString {
                    append(if (esServicio) "Servicio" else "Producto")
                    producto.unidadNombre?.takeIf { it.isNotBlank() }?.let { append("  ·  $it") }
                    producto.categoria?.takeIf { it.isNotBlank() }?.let { append("  ·  $it") }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onEliminar) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onEditar) { Text("Editar") }
            }
        }
    }
}

/** Etiqueta pequeña con fondo de color (activo/inactivo). */
@Composable
private fun Etiqueta(texto: String, fondo: androidx.compose.ui.graphics.Color, color: androidx.compose.ui.graphics.Color) {
    Text(
        text = texto,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = color,
        modifier = Modifier
            .background(fondo)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** Chip de filtro por tipo. */
@Composable
private fun FiltroChip(texto: String, seleccionado: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = seleccionado,
        onClick = onClick,
        label = { Text(texto) },
    )
}

/** Campo de búsqueda con acción "Buscar" en el teclado y botón de lupa. */
@Composable
private fun CampoBusqueda(
    valor: String,
    onCambio: (String) -> Unit,
    onBuscar: () -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        singleLine = true,
        modifier = modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onBuscar() }),
        trailingIcon = {
            IconButton(onClick = onBuscar) {
                Icon(Icons.Filled.Search, contentDescription = "Buscar")
            }
        },
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary),
        textStyle = MaterialTheme.typography.bodyLarge,
    )
}
