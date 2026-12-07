package com.example.appfacturacion.ui.pantallas.clientes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.example.appfacturacion.core.util.fechaCorta
import com.example.appfacturacion.data.api.ApiService
import com.example.appfacturacion.data.model.ClienteDto
import com.example.appfacturacion.data.model.ListaClientesResponse
import com.example.appfacturacion.ui.LocalGrafo
import com.example.appfacturacion.ui.components.Aviso
import com.example.appfacturacion.ui.components.AvisoTipo
import com.example.appfacturacion.ui.components.BotonPrincipal
import com.example.appfacturacion.ui.components.BotonSecundario
import com.example.appfacturacion.ui.components.EstadoPantalla
import com.example.appfacturacion.ui.components.TarjetaContenido
import com.example.appfacturacion.ui.components.UiState
import com.example.appfacturacion.ui.components.Vacio
import kotlinx.coroutines.launch

private const val POR_PAGINA = 50

/** Estado de la lista de clientes: búsqueda, paginación y borrado. */
private class ClientesViewModel(private val grafo: AppGraph) : ViewModel() {

    private val api: ApiService get() = grafo.api

    var estado by mutableStateOf<UiState<ListaClientesResponse>>(UiState.Cargando)
        private set

    /** Texto de búsqueda (q: nombre, nombre comercial, RNC o correo). */
    var consulta by mutableStateOf("")

    var pagina by mutableStateOf(1)
        private set
    var total by mutableStateOf(0)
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
        cargar(1)
    }

    fun cargar(pagina: Int = 1) {
        this.pagina = pagina
        estado = UiState.Cargando
        viewModelScope.launch {
            when (val r = apiCall {
                api.clientes(q = consulta.ifBlank { null }, pagina = pagina, porPagina = POR_PAGINA)
            }) {
                is ApiResult.Failure -> estado = UiState.Error(r.error)
                is ApiResult.Success -> {
                    total = r.data.total ?: 0
                    estado = UiState.Listo(r.data)
                }
            }
        }
    }

    fun eliminar(id: String) {
        cargandoBorrado = true
        errorBorrado = null
        viewModelScope.launch {
            when (val r = apiCall { api.eliminarCliente(id) }) {
                is ApiResult.Failure -> errorBorrado = r.error
                is ApiResult.Success -> cargar(pagina)
            }
            cargandoBorrado = false
        }
    }

    val totalPaginas: Int
        get() = maxOf(1, (total + POR_PAGINA - 1) / POR_PAGINA)
}

/**
 * Lista de clientes con búsqueda, paginación (Anterior/Siguiente),
 * alta rápida y eliminación siempre confirmada.
 */
@Composable
fun ClientesScreen(
    onEditar: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val grafo = LocalGrafo.current
    val vm: ClientesViewModel = viewModel { ClientesViewModel(grafo) }
    var porEliminar by remember { mutableStateOf<ClienteDto?>(null) }

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onEditar(null) },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Nuevo cliente") },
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
                    etiqueta = "Buscar cliente (nombre, RNC, correo)",
                    modifier = Modifier.weight(1f),
                )
                BotonPrincipal(
                    texto = "Buscar",
                    onClick = { vm.buscar() },
                    cargando = vm.estado is UiState.Cargando,
                    modifier = Modifier.width(110.dp),
                )
            }

            val errorBorrado = vm.errorBorrado
            if (errorBorrado != null) {
                Aviso(
                    texto = errorBorrado.mensaje,
                    tipo = AvisoTipo.ERROR,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }

            EstadoPantalla(
                estado = vm.estado,
                modifier = Modifier.weight(1f),
                onReintentar = { vm.cargar() },
            ) { datos ->
                val clientes = datos.clientes ?: emptyList()
                if (clientes.isEmpty()) {
                    Vacio(
                        mensaje = if (vm.consulta.isBlank()) {
                            "Aún no tienes clientes registrados."
                        } else {
                            "Sin resultados para «${vm.consulta}»."
                        },
                        modifier = Modifier.fillMaxSize(),
                        textoAccion = if (vm.consulta.isNotBlank()) "Limpiar búsqueda" else null,
                        onAccion = if (vm.consulta.isNotBlank()) ({ vm.limpiar() }) else null,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(clientes, key = { it.id ?: (it.nombre ?: it.toString()) }) { cliente ->
                            TarjetaCliente(
                                cliente = cliente,
                                onEditar = { onEditar(cliente.id) },
                                onEliminar = { porEliminar = cliente },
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
        val cliente = porEliminar!!
        AlertDialog(
            onDismissRequest = { if (!vm.cargandoBorrado) porEliminar = null },
            title = { Text("Eliminar cliente") },
            text = {
                Text("¿Deseas eliminar a «${cliente.nombre ?: "este cliente"}»? Esta acción no se puede deshacer.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        cliente.id?.let { vm.eliminar(it) }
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

/** Tarjeta de un cliente: toca para editar, con opción de eliminar. */
@Composable
private fun TarjetaCliente(
    cliente: ClienteDto,
    onEditar: () -> Unit,
    onEliminar: () -> Unit,
) {
    TarjetaContenido(onClick = onEditar) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = cliente.nombre ?: "Sin nombre",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = if (cliente.rnc.isNullOrBlank()) "Sin RNC" else "RNC ${cliente.rnc}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val contacto = listOfNotNull(
                cliente.telefono?.takeIf { it.isNotBlank() },
                cliente.correo?.takeIf { it.isNotBlank() },
            ).joinToString("  ·  ")
            Text(
                text = contacto.ifBlank { "Sin datos de contacto" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val ubicacion = listOfNotNull(
                cliente.municipio?.takeIf { it.isNotBlank() },
                cliente.provincia?.takeIf { it.isNotBlank() },
            ).joinToString(", ")
            if (ubicacion.isNotBlank()) {
                Text(
                    text = ubicacion,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "Registrado el ${cliente.creado.fechaCorta()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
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
