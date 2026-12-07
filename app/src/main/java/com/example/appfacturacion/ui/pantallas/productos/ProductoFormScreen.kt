package com.example.appfacturacion.ui.pantallas.productos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.appfacturacion.core.AppGraph
import com.example.appfacturacion.core.net.ApiError
import com.example.appfacturacion.core.net.ApiResult
import com.example.appfacturacion.core.net.apiCall
import com.example.appfacturacion.core.util.Validadores
import com.example.appfacturacion.core.util.moneda
import com.example.appfacturacion.data.api.ApiService
import com.example.appfacturacion.data.model.CatalogoItemDto
import com.example.appfacturacion.data.model.ProductoDto
import com.example.appfacturacion.data.model.ProductoReq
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

/** Formulario de producto: crear (productoId == null) o editar. */
private class ProductoFormViewModel(
    private val grafo: AppGraph,
    private val productoId: String?,
) : ViewModel() {

    private val api: ApiService get() = grafo.api

    var estado by mutableStateOf<UiState<ProductoDto?>>(UiState.Cargando)
        private set

    var nombre by mutableStateOf("")
    var precio by mutableStateOf("")
    var codigo by mutableStateOf("")
    var descripcion by mutableStateOf("")
    var categoria by mutableStateOf("")
    var tasaItbis by mutableStateOf("18")
    var bienServicio by mutableStateOf("1")
    var unidadMedida by mutableStateOf("47")
    var activo by mutableStateOf(true)

    var errores by mutableStateOf<Map<String, String>>(emptyMap())
        private set
    var guardando by mutableStateOf(false)
        private set
    var errorGuardado by mutableStateOf<ApiError?>(null)
        private set

    /** Catálogos: se cargan una sola vez. */
    var tasasItbis by mutableStateOf<List<CatalogoItemDto>>(emptyList())
        private set
    var bienesServicios by mutableStateOf<List<CatalogoItemDto>>(emptyList())
        private set
    var unidadesMedida by mutableStateOf<List<CatalogoItemDto>>(emptyList())
        private set
    private var catalogosListos = false

    init {
        if (productoId == null) {
            estado = UiState.Listo(null)
        } else {
            cargarProducto(productoId)
        }
    }

    fun reintentar() {
        if (productoId == null) {
            estado = UiState.Listo(null)
        } else {
            cargarProducto(productoId)
        }
    }

    private fun cargarProducto(id: String) {
        estado = UiState.Cargando
        viewModelScope.launch {
            when (val r = apiCall { api.producto(id) }) {
                is ApiResult.Failure -> estado = UiState.Error(r.error)
                is ApiResult.Success -> {
                    val p = r.data.producto
                    if (p == null) {
                        estado = UiState.Error(ApiError(mensaje = "No se encontró el producto solicitado."))
                    } else {
                        nombre = p.nombre ?: ""
                        precio = p.precio?.toString() ?: ""
                        codigo = p.codigo ?: ""
                        descripcion = p.descripcion ?: ""
                        categoria = p.categoria ?: ""
                        tasaItbis = p.tasaItbis?.toString() ?: "18"
                        bienServicio = p.bienServicio?.toString() ?: "1"
                        unidadMedida = p.unidadMedida?.toString() ?: "47"
                        activo = p.activo ?: true
                        estado = UiState.Listo(p)
                    }
                }
            }
        }
    }

    fun cargarCatalogos() {
        if (catalogosListos) return
        catalogosListos = true
        viewModelScope.launch {
            when (val r = apiCall { api.catalogo("tasas_itbis") }) {
                is ApiResult.Success -> tasasItbis = r.data.items ?: emptyList()
                is ApiResult.Failure -> catalogosListos = false
            }
            when (val r = apiCall { api.catalogo("bien_servicio") }) {
                is ApiResult.Success -> bienesServicios = r.data.items ?: emptyList()
                is ApiResult.Failure -> catalogosListos = false
            }
            when (val r = apiCall { api.catalogo("unidades_medida") }) {
                is ApiResult.Success -> unidadesMedida = r.data.items ?: emptyList()
                is ApiResult.Failure -> catalogosListos = false
            }
        }
    }

    fun cambiarTasa(codigo: String) { tasaItbis = codigo }
    fun cambiarBienServicio(codigo: String) { bienServicio = codigo }
    fun cambiarUnidad(codigo: String) { unidadMedida = codigo }

    private fun validar(): Map<String, String> {
        val errs = mutableMapOf<String, String>()
        Validadores.requerido(nombre, "nombre")?.let { errs["nombre"] = it }
        Validadores.numero(precio, "el precio")?.let { errs["precio"] = it }
        return errs
    }

    fun guardar(onListo: () -> Unit) {
        val errs = validar()
        errores = errs
        if (errs.isNotEmpty()) {
            errorGuardado = null
            return
        }
        guardando = true
        errorGuardado = null
        viewModelScope.launch {
            val req = ProductoReq(
                nombre = nombre.trim(),
                precio = precio.trim().replace(",", ".").toDoubleOrNull() ?: 0.0,
                codigo = codigo.trim().ifBlank { null },
                descripcion = descripcion.trim().ifBlank { null },
                categoria = categoria.trim().ifBlank { null },
                tasaItbis = tasaItbis.toIntOrNull(),
                unidadMedida = unidadMedida.toIntOrNull(),
                bienServicio = bienServicio.toIntOrNull(),
                activo = activo,
            )
            val r = if (productoId == null) {
                apiCall { api.crearProducto(req) }
            } else {
                apiCall { api.actualizarProducto(productoId, req) }
            }
            when (r) {
                is ApiResult.Failure -> {
                    errorGuardado = r.error
                    guardando = false
                }

                is ApiResult.Success -> onListo()
            }
        }
    }
}

@Composable
fun ProductoFormScreen(
    productoId: String?,
    onListo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val grafo = LocalGrafo.current
    val vm: ProductoFormViewModel = viewModel { ProductoFormViewModel(grafo, productoId) }

    LaunchedEffect(Unit) { vm.cargarCatalogos() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Text(
            text = if (productoId == null) "Nuevo producto" else "Editar producto",
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = "Los campos marcados con * son obligatorios.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))

        if (vm.guardando) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
        }
        val errorGuardado = vm.errorGuardado
        if (errorGuardado != null) {
            Aviso(texto = errorGuardado.mensaje, tipo = AvisoTipo.ERROR)
            Spacer(Modifier.height(12.dp))
        }

        EstadoPantalla(
            estado = vm.estado,
            modifier = Modifier.fillMaxWidth(),
            onReintentar = { vm.reintentar() },
        ) {
            TituloSeccion("Datos generales")

            CampoTexto(
                valor = vm.nombre,
                onCambio = { vm.nombre = it },
                etiqueta = "Nombre",
                requerido = true,
                error = vm.errores["nombre"],
                ayuda = "Texto que aparecerá en la factura (máx. 80).",
            )
            Spacer(Modifier.height(12.dp))

            CampoTexto(
                valor = vm.precio,
                onCambio = { vm.precio = it },
                etiqueta = "Precio sin ITBIS",
                requerido = true,
                error = vm.errores["precio"],
                tipoTeclado = KeyboardType.Decimal,
            )
            val precioNum = vm.precio.trim().replace(",", ".").toDoubleOrNull()
            if (precioNum != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Precio con ITBIS (${vm.tasaItbis}%): ${(precioNum * (100 + (vm.tasaItbis.toIntOrNull() ?: 18)) / 100).moneda()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    CampoTexto(
                        valor = vm.codigo,
                        onCambio = { vm.codigo = it },
                        etiqueta = "Código",
                        ayuda = "Único por usuario (opcional).",
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            CampoTexto(
                valor = vm.categoria,
                onCambio = { vm.categoria = it },
                etiqueta = "Categoría",
            )
            Spacer(Modifier.height(12.dp))

            CampoTexto(
                valor = vm.descripcion,
                onCambio = { vm.descripcion = it },
                etiqueta = "Descripción",
                unaLinea = false,
                maxLineas = 3,
            )
            Spacer(Modifier.height(12.dp))

            TituloSeccion("Impuestos y tipo")

            Desplegable(
                valor = vm.tasaItbis,
                onValor = { vm.cambiarTasa(it) },
                etiqueta = "Tasa ITBIS",
                opciones = vm.tasasItbis.ifEmpty {
                    listOf(
                        CatalogoItemDto(codigo = "18", nombre = "18 %"),
                        CatalogoItemDto(codigo = "16", nombre = "16 %"),
                        CatalogoItemDto(codigo = "0", nombre = "0 % (exento)"),
                    )
                },
            )
            Spacer(Modifier.height(12.dp))

            Desplegable(
                valor = vm.bienServicio,
                onValor = { vm.cambiarBienServicio(it) },
                etiqueta = "Tipo (bien o servicio)",
                opciones = vm.bienesServicios.ifEmpty {
                    listOf(
                        CatalogoItemDto(codigo = "1", nombre = "Producto (bien)"),
                        CatalogoItemDto(codigo = "2", nombre = "Servicio"),
                    )
                },
            )
            Spacer(Modifier.height(12.dp))

            Desplegable(
                valor = vm.unidadMedida,
                onValor = { vm.cambiarUnidad(it) },
                etiqueta = "Unidad de medida",
                opciones = vm.unidadesMedida.ifEmpty {
                    listOf(CatalogoItemDto(codigo = "47", nombre = "47 – Unidad"))
                },
                ayuda = "Código DGII de la unidad de medida.",
            )
            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Producto activo", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = "Los productos inactivos no se pueden facturar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = vm.activo, onCheckedChange = { vm.activo = it })
            }
            Spacer(Modifier.height(20.dp))

            BotonPrincipal(
                texto = if (productoId == null) "Crear producto" else "Guardar cambios",
                onClick = { vm.guardar(onListo) },
                cargando = vm.guardando,
            )
            Spacer(Modifier.height(8.dp))
            BotonSecundario(
                texto = "Cancelar",
                onClick = onListo,
                habilitado = !vm.guardando,
            )
        }
    }
}

/** Dropdown con catálogo `[{codigo, nombre}]`, error y ayuda. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Desplegable(
    valor: String,
    onValor: (String) -> Unit,
    etiqueta: String,
    opciones: List<CatalogoItemDto>,
    modifier: Modifier = Modifier,
    error: String? = null,
    ayuda: String? = null,
    habilitado: Boolean = true,
) {
    var abierto by remember { mutableStateOf(false) }
    val soporte: @Composable (() -> Unit)? = when {
        error != null -> {{ Text(error, color = MaterialTheme.colorScheme.error) }}
        ayuda != null -> {{ Text(ayuda) }}
        else -> null
    }
    val texto = opciones.firstOrNull { it.codigo == valor }?.nombre
        ?: if (valor.isBlank()) "" else valor

    ExposedDropdownMenuBox(
        expanded = abierto,
        onExpandedChange = { nuevo -> if (habilitado) abierto = nuevo },
        modifier = modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = texto,
            onValueChange = {},
            readOnly = true,
            enabled = habilitado,
            label = { Text(etiqueta) },
            isError = error != null,
            singleLine = true,
            supportingText = soporte,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = abierto) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.primary),
            textStyle = MaterialTheme.typography.bodyLarge,
        )
        ExposedDropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            opciones.forEach { op ->
                DropdownMenuItem(
                    text = { Text(op.nombre ?: op.codigo ?: "") },
                    onClick = {
                        onValor(op.codigo ?: "")
                        abierto = false
                    },
                )
            }
        }
    }
}
