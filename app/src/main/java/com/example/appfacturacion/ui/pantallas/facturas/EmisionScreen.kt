package com.example.appfacturacion.ui.pantallas.facturas

import android.Manifest
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.appfacturacion.core.AppGraph
import com.example.appfacturacion.core.net.ApiError
import com.example.appfacturacion.core.net.ApiResult
import com.example.appfacturacion.core.net.apiCall
import com.example.appfacturacion.core.util.Punto
import com.example.appfacturacion.core.util.ResultadoUbicacion
import com.example.appfacturacion.core.util.Ubicacion
import com.example.appfacturacion.core.util.Validadores
import com.example.appfacturacion.core.util.fechaHora
import com.example.appfacturacion.core.util.moneda
import com.example.appfacturacion.core.util.nombreTipoEcf
import com.example.appfacturacion.data.api.ApiService
import com.example.appfacturacion.data.model.*
import com.example.appfacturacion.ui.LocalGrafo
import com.example.appfacturacion.ui.components.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

/* ============================== Estado y lógica ============================== */

private class EmisionViewModel(private val grafo: AppGraph) : ViewModel() {

    private val api: ApiService get() = grafo.api

    var clientes by mutableStateOf<List<ClienteDto>>(emptyList())
        private set
    var cargandoClientes by mutableStateOf(false)
        private set
    var errorClientes by mutableStateOf<ApiError?>(null)
        private set

    var productos by mutableStateOf<List<ProductoDto>>(emptyList())
        private set
    var cargandoProductos by mutableStateOf(false)
        private set
    var errorProductos by mutableStateOf<ApiError?>(null)
        private set

    var calculo by mutableStateOf<CalcularDto?>(null)
        private set
    var calculando by mutableStateOf(false)
        private set
    var errorCalculo by mutableStateOf<ApiError?>(null)
        private set
    var ultimoCalculoReq by mutableStateOf<CalcularReq?>(null)
        private set

    var emitiendo by mutableStateOf(false)
        private set
    var errorEmision by mutableStateOf<ApiError?>(null)
        private set
    var emitida by mutableStateOf<FacturaDto?>(null)
        private set

    var ubicando by mutableStateOf(false)
        private set
    var ubicacion by mutableStateOf<Punto?>(null)
        private set
    var ubicacionError by mutableStateOf<String?>(null)
        private set
    var confirmando by mutableStateOf(false)
        private set

    var estadoDgii by mutableStateOf<EstadoDgiiResponse?>(null)
        private set
    var errorEstado by mutableStateOf<ApiError?>(null)
        private set

    private var busquedaClientes: Job? = null
    private var busquedaProductos: Job? = null

    init {
        buscarClientes(null)
        buscarProductos(null)
    }

    fun buscarClientes(consulta: String?) {
        busquedaClientes?.cancel()
        busquedaClientes = viewModelScope.launch {
            cargandoClientes = true
            errorClientes = null
            try {
                when (val r = apiCall {
                    api.clientes(q = consulta?.trim()?.takeIf { it.isNotEmpty() }, porPagina = 50)
                }) {
                    is ApiResult.Failure -> {
                        clientes = emptyList()
                        errorClientes = r.error
                    }
                    is ApiResult.Success -> clientes = r.data.clientes.orEmpty()
                }
            } finally {
                cargandoClientes = false
            }
        }
    }

    fun buscarProductos(consulta: String?) {
        busquedaProductos?.cancel()
        busquedaProductos = viewModelScope.launch {
            cargandoProductos = true
            errorProductos = null
            try {
                when (val r = apiCall {
                    api.productos(q = consulta?.trim()?.takeIf { it.isNotEmpty() }, porPagina = 50)
                }) {
                    is ApiResult.Failure -> {
                        productos = emptyList()
                        errorProductos = r.error
                    }
                    is ApiResult.Success -> productos = r.data.productos.orEmpty()
                }
            } finally {
                cargandoProductos = false
            }
        }
    }

    /** Calcula los totales antes de emitir. Nunca reintenta solo. */
    suspend fun calcular(req: CalcularReq) {
        calculando = true
        errorCalculo = null
        when (val r = apiCall { api.calcular(req) }) {
            is ApiResult.Failure -> {
                calculo = null
                errorCalculo = r.error
            }
            is ApiResult.Success -> {
                calculo = r.data.calculo
                ultimoCalculoReq = req
            }
        }
        calculando = false
    }

    fun emitir(req: FacturaReq) {
        emitiendo = true
        errorEmision = null
        viewModelScope.launch {
            when (val r = apiCall { api.emitirFactura(req) }) {
                is ApiResult.Failure -> errorEmision = r.error
                is ApiResult.Success -> {
                    val factura = r.data.factura
                    if (factura == null || factura.id == null) {
                        errorEmision = ApiError(mensaje = "El servidor no devolvió la factura emitida.")
                    } else {
                        emitida = factura
                    }
                }
            }
            emitiendo = false
        }
    }

    fun obtenerUbicacion(contexto: Context) {
        ubicando = true
        ubicacionError = null
        viewModelScope.launch {
            when (val r = Ubicacion.puntoActual(contexto)) {
                is ResultadoUbicacion.Ok -> {
                    ubicacion = r.punto
                    confirmando = true
                }
                ResultadoUbicacion.SinPermiso -> {
                    ubicacionError = "Sin permiso de ubicación. Concede el permiso para poder emitir."
                }
                is ResultadoUbicacion.NoDisponible -> ubicacionError = r.motivo
            }
            ubicando = false
        }
    }

    fun confirmarEnvio() {
        confirmando = false
    }

    fun marcarErrorUbicacion(motivo: String) {
        ubicacionError = motivo
    }

    /** Valor inicial de la ubicación cuando el borrador ya la trae guardada. */
    fun ubicacionInicial(punto: Punto) {
        if (ubicacion == null) ubicacion = punto
    }

    /* --------------------------- Borradores (edición) --------------------------- */

    var borrador by mutableStateOf<BorradorDto?>(null)
        private set
    var cargandoBorrador by mutableStateOf(false)
        private set
    var errorBorrador by mutableStateOf<ApiError?>(null)
        private set

    var guardando by mutableStateOf(false)
        private set
    var errorGuardado by mutableStateOf<ApiError?>(null)
        private set
    var guardadoMensaje by mutableStateOf<String?>(null)
        private set

    /** Carga el borrador existente para rellenar el formulario. Nunca reintenta solo. */
    fun cargarBorrador(id: String) {
        cargandoBorrador = true
        errorBorrador = null
        viewModelScope.launch {
            when (val r = apiCall { api.borrador(id) }) {
                is ApiResult.Failure -> errorBorrador = r.error
                is ApiResult.Success -> borrador = r.data.borrador ?: borrador
            }
            cargandoBorrador = false
        }
    }

    /** Crea (id == null) o actualiza el borrador con los datos del formulario. */
    fun guardarBorrador(id: String?, req: BorradorNuevoReq, mensajeExito: String) {
        guardando = true
        errorGuardado = null
        guardadoMensaje = null
        viewModelScope.launch {
            when (val r = apiCall {
                if (id == null) api.crearBorrador(req) else api.actualizarBorrador(id, req)
            }) {
                is ApiResult.Failure -> errorGuardado = r.error
                is ApiResult.Success -> {
                    r.data.borrador?.let { borrador = it }
                    guardadoMensaje = mensajeExito
                }
            }
            guardando = false
        }
    }

    fun limpiarMensajesGuardado() {
        guardadoMensaje = null
        errorGuardado = null
    }

    suspend fun consultarEstado(id: String): ApiResult<EstadoDgiiResponse> {
        val r = apiCall { api.estadoFactura(id) }
        when (r) {
            is ApiResult.Failure -> errorEstado = r.error
            is ApiResult.Success -> {
                estadoDgii = r.data
                errorEstado = null
            }
        }
        return r
    }

    fun reiniciar() {
        emitida = null
        estadoDgii = null
        errorEstado = null
        errorEmision = null
        calculo = null
        ultimoCalculoReq = null
        errorCalculo = null
        ubicacion = null
        ubicacionError = null
        confirmando = false
    }
}

/* ============================ Líneas de items (compartido) ============================ */

/** Línea editable del formulario de items (emisión y nota de crédito). */
internal class LineaForm(
    productoId: String? = null,
    nombreProducto: String? = null,
    descripcion: String = "",
    cantidad: String = "1",
    precio: String = "",
    tasa: Int = 18,
    descuento: String = "",
) {
    var productoId by mutableStateOf(productoId)
    var nombreProducto by mutableStateOf(nombreProducto)
    var descripcion by mutableStateOf(descripcion)
    var cantidad by mutableStateOf(cantidad)
    var precio by mutableStateOf(precio)
    var tasa by mutableStateOf(tasa)
    var descuento by mutableStateOf(descuento)
}

private fun String.aDecimal(): Double? = trim().replace(",", ".").toDoubleOrNull()

internal fun LineaForm.aItemReq(precioForzado: Double? = null): ItemReq = ItemReq(
    productoId = productoId,
    descripcion = if (productoId == null) descripcion.trim().ifBlank { null } else null,
    cantidad = cantidad.aDecimal() ?: 0.0,
    precioUnitario = precioForzado ?: (precio.aDecimal() ?: 0.0),
    tasaItbis = tasa,
    descuento = descuento.aDecimal()?.takeIf { it > 0.0 },
)

/** Valida todas las líneas; devuelve el mensaje de error o null si están válidas. */
internal fun validarLineas(lineas: List<LineaForm>, permitirPrecioCero: Boolean = false): String? {
    if (lineas.isEmpty()) return "Agrega al menos una línea de items."
    lineas.forEachIndexed { i, l ->
        val n = i + 1
        val cant = l.cantidad.aDecimal()
        if (cant == null || cant <= 0.0) {
            return "Línea $n: la cantidad es obligatoria y debe ser mayor que 0."
        }
        if (l.productoId == null && l.descripcion.isBlank()) {
            return "Línea $n: escribe una descripción o elige un producto del catálogo."
        }
        val precio = l.precio.aDecimal()
        if (precio == null || precio < 0.0 || (!permitirPrecioCero && precio <= 0.0)) {
            return if (permitirPrecioCero) {
                "Línea $n: el precio unitario no es válido."
            } else {
                "Línea $n: el precio unitario debe ser mayor que 0."
            }
        }
        if (l.descuento.isNotBlank()) {
            val desc = l.descuento.aDecimal()
            if (desc == null || desc < 0.0) return "Línea $n: el descuento no es un número válido."
            if (desc > cant * precio) return "Línea $n: el descuento supera el importe de la línea."
        }
    }
    return null
}

/** Editor de líneas con selector de producto del catálogo y campos manuales. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditorLineas(
    lineas: SnapshotStateList<LineaForm>,
    productos: List<ProductoDto>,
    cargandoProductos: Boolean,
    errorProductos: ApiError?,
    onBuscarProductos: (String) -> Unit,
    precioCero: Boolean = false,
) {
    var eligiendo by remember { mutableStateOf<LineaForm?>(null) }
    var busqueda by remember { mutableStateOf("") }

    LaunchedEffect(busqueda, eligiendo != null) {
        if (eligiendo != null) {
            delay(350)
            onBuscarProductos(busqueda)
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TituloSeccion("Líneas de items", Modifier.weight(1f))
        androidx.compose.material3.OutlinedButton(onClick = {
            lineas.add(LineaForm(precio = if (precioCero) "0" else ""))
        }) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
            Text("Agregar línea")
        }
    }

    lineas.forEachIndexed { indice, linea ->
        TarjetaContenido(modifier = Modifier.padding(bottom = 12.dp)) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Línea ${indice + 1}", style = MaterialTheme.typography.titleSmall)
                    if (linea.productoId != null) {
                        Spacer(Modifier.padding(4.dp))
                        Text(
                            text = linea.nombreProducto ?: "",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        onClick = { if (lineas.size > 1) lineas.removeAt(indice) },
                        enabled = lineas.size > 1,
                    ) { Text("Quitar") }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    androidx.compose.material3.OutlinedButton(onClick = { eligiendo = linea }) {
                        Text(if (linea.productoId == null) "Elegir producto" else "Cambiar")
                    }
                    if (linea.productoId != null) {
                        TextButton(onClick = {
                            linea.productoId = null
                            linea.nombreProducto = null
                        }) { Text("Manual") }
                    }
                }

                if (linea.productoId == null) {
                    CampoTexto(
                        valor = linea.descripcion,
                        onCambio = { linea.descripcion = it },
                        etiqueta = "Descripción",
                        requerido = true,
                        unaLinea = false,
                        maxLineas = 2,
                    )
                    Spacer(Modifier.height(8.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CampoTexto(
                        valor = linea.cantidad,
                        onCambio = { linea.cantidad = it },
                        etiqueta = "Cantidad",
                        modifier = Modifier.weight(1f),
                        requerido = true,
                        tipoTeclado = KeyboardType.Decimal,
                    )
                    CampoTexto(
                        valor = linea.precio,
                        onCambio = { linea.precio = it },
                        etiqueta = if (precioCero) "Precio (0)" else "Precio unitario",
                        modifier = Modifier.weight(1f),
                        requerido = !precioCero,
                        habilitado = !precioCero,
                        tipoTeclado = KeyboardType.Decimal,
                    )
                }

                Spacer(Modifier.height(8.dp))
                Text("Tasa ITBIS", style = MaterialTheme.typography.labelMedium)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf(18, 16, 0).forEachIndexed { i, tasa ->
                        SegmentedButton(
                            selected = linea.tasa == tasa,
                            onClick = { linea.tasa = tasa },
                            shape = SegmentedButtonDefaults.itemShape(i, 3),
                        ) { Text("$tasa%") }
                    }
                }

                Spacer(Modifier.height(8.dp))
                CampoTexto(
                    valor = linea.descuento,
                    onCambio = { linea.descuento = it },
                    etiqueta = "Descuento (opcional)",
                    tipoTeclado = KeyboardType.Decimal,
                )
            }
        }
    }

    if (eligiendo != null) {
        AlertDialog(
            onDismissRequest = { eligiendo = null },
            title = { Text("Elegir producto") },
            text = {
                Column {
                    CampoTexto(
                        valor = busqueda,
                        onCambio = { busqueda = it },
                        etiqueta = "Buscar producto",
                    )
                    Spacer(Modifier.height(8.dp))
                    when {
                        cargandoProductos -> Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) { CircularProgressIndicator() }

                        errorProductos != null -> Column {
                            Aviso(errorProductos.mensaje, tipo = AvisoTipo.ERROR)
                            TextButton(onClick = { onBuscarProductos(busqueda) }) { Text("Reintentar búsqueda") }
                        }

                        productos.isEmpty() -> Text(
                            "No hay productos que coincidan con la búsqueda.",
                            style = MaterialTheme.typography.bodyMedium,
                        )

                        else -> LazyColumn(modifier = Modifier.height(280.dp)) {
                            itemsIndexed(productos, key = { _, p -> p.id ?: p.hashCode().toString() }) { _, p ->
                                TextButton(
                                    onClick = {
                                        eligiendo?.let { linea ->
                                            linea.productoId = p.id
                                            linea.nombreProducto = p.nombre ?: p.codigo ?: "Producto"
                                            linea.descripcion = p.descripcion ?: p.nombre ?: linea.descripcion
                                            p.precio?.let { linea.precio = it.toString() }
                                            p.tasaItbis?.let { linea.tasa = it }
                                        }
                                        eligiendo = null
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
                                        Text(p.nombre ?: "(sin nombre)", style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            text = "${p.codigo ?: ""} · ${p.precio.moneda()}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { eligiendo = null }) { Text("Cerrar") }
            },
        )
    }
}

/* ================================= Pantalla ================================= */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmisionScreen(
    onEmitida: (String) -> Unit,
    onCancelar: () -> Unit,
    modifier: Modifier = Modifier,
    borradorId: String? = null,
) {
    val grafo = LocalGrafo.current
    val vm: EmisionViewModel = viewModel { EmisionViewModel(grafo) }
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()

    var tipo by rememberSaveable { mutableStateOf("31") }
    var cliente by remember { mutableStateOf<ClienteDto?>(null) }
    var rnc by rememberSaveable { mutableStateOf("") }
    var razonSocial by rememberSaveable { mutableStateOf("") }
    var direccionGuardada by remember { mutableStateOf<String?>(null) }
    var notas by rememberSaveable { mutableStateOf("") }
    var nombreBorrador by rememberSaveable { mutableStateOf("") }
    var borradorAplicado by remember { mutableStateOf(false) }
    var guardadoReciente by remember { mutableStateOf(false) }
    val lineas = remember { mutableStateListOf(LineaForm()) }
    var mostrarClientes by remember { mutableStateOf(false) }
    var buscadorClientes by remember { mutableStateOf("") }
    var errorForm by remember { mutableStateOf<String?>(null) }
    var solicitudPermiso by remember { mutableStateOf(false) }

    // Modo edición: carga el borrador guardado al entrar.
    LaunchedEffect(borradorId) {
        borradorId?.let { vm.cargarBorrador(it) }
    }

    // Rellena el formulario con los datos del borrador (solo una vez, y cuando
    // el catálogo de productos ya cargó para poder emparejar los identificadores).
    val borradorCargado = vm.borrador
    LaunchedEffect(borradorCargado, vm.cargandoProductos, vm.cargandoClientes) {
        val b = borradorCargado ?: return@LaunchedEffect
        if (borradorAplicado || vm.cargandoProductos || vm.cargandoClientes) return@LaunchedEffect
        borradorAplicado = true
        b.tipoEcf?.let { tipo = it }
        rnc = b.rncReceptor.orEmpty()
        razonSocial = b.razonSocialReceptor.orEmpty()
        direccionGuardada = b.direccionReceptor
        notas = b.notas.orEmpty()
        cliente = b.clienteId?.let { id -> vm.clientes.firstOrNull { it.id == id } }
        b.latitud?.let { lat ->
            b.longitud?.let { lon -> vm.ubicacionInicial(Punto(lat, lon)) }
        }
        lineas.clear()
        val itemsBorrador = b.items
        if (itemsBorrador.isNullOrEmpty()) {
            lineas.add(LineaForm())
        } else {
            itemsBorrador.forEach { item ->
                val pid = item.productoId
                val enCatalogo = pid != null && vm.productos.any { it.id == pid }
                lineas.add(
                    LineaForm(
                        productoId = if (enCatalogo) pid else null,
                        nombreProducto = if (enCatalogo) {
                            vm.productos.firstOrNull { it.id == pid }?.nombre
                        } else {
                            null
                        },
                        descripcion = item.descripcion.orEmpty(),
                        cantidad = item.cantidad?.toString() ?: "1",
                        precio = item.precioUnitario?.toString().orEmpty(),
                        tasa = item.tasaItbis ?: 18,
                        descuento = item.descuento?.takeIf { it > 0.0 }?.toString().orEmpty(),
                    ),
                )
            }
        }
    }

    LaunchedEffect(buscadorClientes, mostrarClientes) {
        if (mostrarClientes) {
            delay(350)
            vm.buscarClientes(buscadorClientes)
        }
    }

    val permisoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { concedido ->
        if (concedido) {
            vm.obtenerUbicacion(contexto)
        } else {
            vm.marcarErrorUbicacion(
                "Permiso de ubicación denegado. Actívalo en los ajustes del teléfono para poder emitir.",
            )
        }
    }

    LaunchedEffect(solicitudPermiso) {
        if (solicitudPermiso) {
            solicitudPermiso = false
            permisoLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    fun construirItems(): List<ItemReq> = lineas.map { it.aItemReq() }

    /** Líneas con contenido real (para el borrador se guardan aunque falten datos). */
    fun construirItemsBorrador(): List<ItemReq> = lineas
        .filter { it.productoId != null || it.descripcion.isNotBlank() || it.precio.isNotBlank() }
        .map { it.aItemReq() }

    fun construirCalcularReq(): CalcularReq = CalcularReq(
        tipoEcf = tipo,
        items = construirItems(),
        rncReceptor = rnc.trim().ifBlank { null },
        clienteId = cliente?.id,
    )

    fun validarFormulario(): String? {
        if (tipo == "31" && cliente == null) {
            Validadores.rnc(rnc)?.let { return it }
            Validadores.requerido(razonSocial, "razón social")?.let { return it }
        }
        validarLineas(lineas)?.let { return it }
        return null
    }

    /** Guarda el formulario como borrador (nuevo o actualización del actual). */
    fun guardarBorrador() {
        val nombreActual = nombreBorrador.trim().ifBlank { null }
        val nombre = nombreActual
            ?: borradorId?.let { vm.borrador?.nombre?.trim()?.ifBlank { null } }
            ?: "Borrador ${
                java.text.SimpleDateFormat("dd/MM HH:mm", java.util.Locale.getDefault())
                    .format(java.util.Date())
            }"
        val req = BorradorNuevoReq(
            nombre = nombre,
            tipoEcf = tipo,
            clienteId = cliente?.id,
            rncReceptor = rnc.trim().ifBlank { null },
            razonSocialReceptor = razonSocial.trim().ifBlank { null },
            direccionReceptor = direccionGuardada,
            items = construirItemsBorrador(),
            // Solo se envía la ubicación si el GPS ya se obtuvo antes (no se pide aquí).
            latitud = vm.ubicacion?.latitud,
            longitud = vm.ubicacion?.longitud,
            notas = notas.trim().ifBlank { null },
        )
        vm.guardarBorrador(
            id = borradorId,
            req = req,
            mensajeExito = if (borradorId == null) {
                "Borrador guardado. Lo encuentras en Facturas → Borradores."
            } else {
                "Cambios guardados en el borrador."
            },
        )
    }

    // Un momento sin tocar «Guardar» tras el éxito, para evitar dobles toques.
    val mensajeGuardado = vm.guardadoMensaje
    LaunchedEffect(mensajeGuardado) {
        if (mensajeGuardado != null) {
            guardadoReciente = true
            delay(2500)
            guardadoReciente = false
        }
    }

    fun iniciarEmision() {
        errorForm = null
        validarFormulario()?.let { errorForm = it; return }
        alcance.launch {
            val reqCalc = construirCalcularReq()
            if (vm.calculo == null || vm.ultimoCalculoReq != reqCalc) {
                vm.calcular(reqCalc)
                if (vm.errorCalculo != null) return@launch
            }
            if (vm.calculo?.validaParaEmitir == false) {
                errorForm = "La factura no es válida para emitir. Revisa los avisos del cálculo."
                return@launch
            }
            if (!Ubicacion.permisoConcedido(contexto)) {
                solicitudPermiso = true
                return@launch
            }
            vm.obtenerUbicacion(contexto)
        }
    }

    val emitida = vm.emitida
    if (emitida != null) {
        ResultadoEmision(
            factura = emitida,
            vm = vm,
            onEmitida = onEmitida,
            onEmitirOtra = {
                vm.reiniciar()
                vm.limpiarMensajesGuardado()
                tipo = "31"
                cliente = null
                rnc = ""
                razonSocial = ""
                direccionGuardada = null
                notas = ""
                nombreBorrador = ""
                lineas.clear()
                lineas.add(LineaForm())
                errorForm = null
            },
            onCancelar = onCancelar,
            modifier = modifier,
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
    ) {
        Text(
            text = if (borradorId != null) "Editar borrador" else "Emitir factura",
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = if (borradorId != null) {
                vm.borrador?.nombre?.takeIf { it.isNotBlank() } ?: "Borrador sin nombre"
            } else {
                "Los datos se validan antes de enviar a la DGII."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))

        // Estado de la carga/edición del borrador.
        if (borradorId != null) {
            when {
                vm.cargandoBorrador && vm.borrador == null -> Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Cargando borrador…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                vm.borrador == null && vm.errorBorrador != null -> ErrorEnLinea(
                    error = vm.errorBorrador!!,
                    onReintentar = { borradorId.let { vm.cargarBorrador(it) } },
                )

                vm.borrador != null -> Aviso(
                    texto = "Editando borrador guardado" +
                        (vm.borrador?.nombre?.takeIf { it.isNotBlank() }?.let { ": $it" } ?: ""),
                    tipo = AvisoTipo.INFO,
                )
            }
            Spacer(Modifier.height(12.dp))
        }

        errorForm?.let {
            Aviso(it, tipo = AvisoTipo.ERROR)
            Spacer(Modifier.height(12.dp))
        }

        Text("Tipo de e-CF", style = MaterialTheme.typography.titleSmall)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf("31" to "31 Crédito Fiscal", "32" to "32 Consumo").forEachIndexed { i, opcion ->
                SegmentedButton(
                    selected = tipo == opcion.first,
                    onClick = { tipo = opcion.first },
                    shape = SegmentedButtonDefaults.itemShape(i, 2),
                ) { Text(opcion.second, style = MaterialTheme.typography.labelMedium) }
            }
        }
        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Receptor", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            TextButton(onClick = {
                cliente = null
                rnc = ""
                razonSocial = ""
            }, enabled = cliente != null) { Text("Quitar") }
            TextButton(onClick = { mostrarClientes = true }) { Text("Elegir cliente") }
        }

        val receptor = cliente
        if (receptor != null) {
            TarjetaContenido {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(receptor.nombre ?: "(sin nombre)", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = "RNC ${receptor.rnc ?: "—"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (receptor.telefono.isNullOrBlank().not()) {
                        Text(
                            receptor.telefono ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Aviso(
                "Se usará el cliente del catálogo como receptor de la factura.",
                tipo = AvisoTipo.INFO,
            )
        } else if (tipo == "31") {
            CampoTexto(
                valor = rnc,
                onCambio = { rnc = it },
                etiqueta = "RNC del receptor",
                requerido = true,
                tipoTeclado = KeyboardType.Number,
                ayuda = "9 u 11 dígitos.",
            )
            Spacer(Modifier.height(12.dp))
            CampoTexto(
                valor = razonSocial,
                onCambio = { razonSocial = it },
                etiqueta = "Razón social",
                requerido = true,
            )
        } else {
            Aviso(
                "Consumidor final: puedes elegir un cliente del catálogo o dejar el receptor vacío.",
                tipo = AvisoTipo.INFO,
            )
        }

        Spacer(Modifier.height(16.dp))

        EditorLineas(
            lineas = lineas,
            productos = vm.productos,
            cargandoProductos = vm.cargandoProductos,
            errorProductos = vm.errorProductos,
            onBuscarProductos = { vm.buscarProductos(it) },
        )

        Spacer(Modifier.height(8.dp))

        if (borradorId == null) {
            CampoTexto(
                valor = nombreBorrador,
                onCambio = { nombreBorrador = it },
                etiqueta = "Nombre del borrador (opcional)",
                ayuda = "Si lo dejas vacío se genera «Borrador dd/MM HH:mm».",
            )
            Spacer(Modifier.height(12.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BotonSecundario(
                texto = if (vm.calculando) "Calculando…" else "Calcular totales",
                onClick = {
                    errorForm = null
                    validarFormulario()?.let { errorForm = it; return@BotonSecundario }
                    alcance.launch { vm.calcular(construirCalcularReq()) }
                },
                modifier = Modifier.weight(1f),
                habilitado = !vm.calculando,
            )
            BotonPrincipal(
                texto = if (borradorId == null) "Guardar como borrador" else "Guardar cambios",
                onClick = { guardarBorrador() },
                modifier = Modifier.weight(1f),
                cargando = vm.guardando,
                habilitado = !guardadoReciente &&
                    !(borradorId != null && vm.cargandoBorrador),
            )
        }

        val mensajeGuardadoLocal = vm.guardadoMensaje
        if (mensajeGuardadoLocal != null) {
            Spacer(Modifier.height(8.dp))
            Aviso(texto = mensajeGuardadoLocal, tipo = AvisoTipo.EXITO)
        }
        vm.errorGuardado?.let {
            Spacer(Modifier.height(8.dp))
            ErrorEnLinea(error = it, onReintentar = { guardarBorrador() })
        }

        val errorCalculo = vm.errorCalculo
        if (errorCalculo != null) {
            Spacer(Modifier.height(8.dp))
            ErrorEnLinea(
                error = errorCalculo,
                onReintentar = {
                    alcance.launch { vm.calcular(construirCalcularReq()) }
                },
            )
        }

        val calculo = vm.calculo
        if (calculo != null) {
            Spacer(Modifier.height(8.dp))
            TarjetaContenido {
                Column(modifier = Modifier.padding(12.dp)) {
                    TituloSeccion("Resumen de totales")
                    FilaDato("Subtotal", calculo.subtotal.moneda())
                    FilaDato("ITBIS 18%", calculo.itbis18.moneda())
                    FilaDato("ITBIS 16%", calculo.itbis16.moneda())
                    FilaDato("Total ITBIS", calculo.totalItbis.moneda())
                    FilaDato("Total", calculo.total.moneda())
                    FilaDato("Envío DGII", calculo.envioDgii ?: "—")
                    calculo.avisos.orEmpty().forEach { aviso ->
                        Spacer(Modifier.height(6.dp))
                        Aviso(aviso, tipo = AvisoTipo.ADVERTENCIA)
                    }
                    Spacer(Modifier.height(6.dp))
                    if (calculo.validaParaEmitir == true) {
                        Aviso("Cálculo válido para emitir.", tipo = AvisoTipo.EXITO)
                    } else {
                        Aviso(
                            "El cálculo no es válido para emitir todavía.",
                            tipo = AvisoTipo.ADVERTENCIA,
                        )
                    }
                }
            }
        }

        val errorEmision = vm.errorEmision
        if (errorEmision != null) {
            Spacer(Modifier.height(12.dp))
            ErrorEnLinea(error = errorEmision)
        }

        val ubicacion = vm.ubicacion
        if (ubicacion != null) {
            Spacer(Modifier.height(12.dp))
            Aviso(
                "Ubicación obtenida: ${ubicacion.latitud}, ${ubicacion.longitud}",
                tipo = AvisoTipo.INFO,
            )
        }
        val ubicacionError = vm.ubicacionError
        if (ubicacionError != null) {
            Spacer(Modifier.height(12.dp))
            Aviso(ubicacionError, tipo = AvisoTipo.ERROR)
        }

        Spacer(Modifier.height(16.dp))
        CampoTexto(
            valor = notas,
            onCambio = { notas = it },
            etiqueta = "Notas (opcional)",
            unaLinea = false,
            maxLineas = 3,
        )

        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BotonSecundario(
                texto = "Cancelar",
                onClick = onCancelar,
                modifier = Modifier.weight(1f),
                habilitado = !vm.emitiendo,
            )
            BotonPrincipal(
                texto = "Emitir factura",
                onClick = { iniciarEmision() },
                modifier = Modifier.weight(1.4f),
                cargando = vm.emitiendo || vm.ubicando ||
                    (borradorId != null && vm.cargandoBorrador),
            )
        }
        Spacer(Modifier.height(24.dp))
    }

    if (mostrarClientes) {
        AlertDialog(
            onDismissRequest = { mostrarClientes = false },
            title = { Text("Elegir cliente") },
            text = {
                Column {
                    CampoTexto(
                        valor = buscadorClientes,
                        onCambio = { buscadorClientes = it },
                        etiqueta = "Buscar por nombre o RNC",
                    )
                    Spacer(Modifier.height(8.dp))
                    when {
                        vm.cargandoClientes -> Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) { CircularProgressIndicator() }

                        vm.errorClientes != null -> Column {
                            Aviso(vm.errorClientes!!.mensaje, tipo = AvisoTipo.ERROR)
                            TextButton(onClick = { vm.buscarClientes(buscadorClientes) }) {
                                Text("Reintentar búsqueda")
                            }
                        }

                        vm.clientes.isEmpty() -> Text(
                            "No hay clientes que coincidan con la búsqueda.",
                            style = MaterialTheme.typography.bodyMedium,
                        )

                        else -> LazyColumn(modifier = Modifier.height(280.dp)) {
                            itemsIndexed(vm.clientes, key = { _, c -> c.id ?: c.hashCode().toString() }) { _, c ->
                                TextButton(
                                    onClick = {
                                        cliente = c
                                        if (tipo == "31") {
                                            rnc = c.rnc ?: ""
                                            razonSocial = c.nombre ?: ""
                                        }
                                        direccionGuardada = c.direccion ?: direccionGuardada
                                        mostrarClientes = false
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.Start,
                                    ) {
                                        Text(c.nombre ?: "(sin nombre)", style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            text = "RNC ${c.rnc ?: "—"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { mostrarClientes = false }) { Text("Cerrar") }
            },
        )
    }

    val confirmando = vm.confirmando
    val ubicacionConfirmar = vm.ubicacion
    if (confirmando && ubicacionConfirmar != null) {
        val receptorNombre = cliente?.nombre
            ?: razonSocial.trim().ifBlank { "Consumidor final" }
        val total = vm.calculo?.total
        AlertDialog(
            onDismissRequest = { vm.confirmarEnvio() },
            title = { Text("Confirmar emisión") },
            text = {
                Column {
                    FilaDato("Tipo", tipo.nombreTipoEcf())
                    FilaDato("Receptor", receptorNombre)
                    FilaDato("Líneas", "${lineas.size}")
                    FilaDato("Total", total.moneda())
                    FilaDato("Latitud", "${ubicacionConfirmar.latitud}")
                    FilaDato("Longitud", "${ubicacionConfirmar.longitud}")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.confirmarEnvio()
                    val punto = vm.ubicacion
                    if (punto != null) {
                        vm.emitir(
                            FacturaReq(
                                tipoEcf = tipo,
                                items = construirItems(),
                                latitud = punto.latitud,
                                longitud = punto.longitud,
                                clienteId = cliente?.id,
                                rncReceptor = if (cliente == null) rnc.trim().ifBlank { null } else null,
                                razonSocialReceptor = if (cliente == null) {
                                    razonSocial.trim().ifBlank { null }
                                } else {
                                    null
                                },
                                uid = UUID.randomUUID().toString(),
                            ),
                        )
                    }
                }) { Text("Emitir") }
            },
            dismissButton = {
                TextButton(onClick = { vm.confirmarEnvio() }) { Text("Cancelar") }
            },
        )
    }
}

/* ============================ Resultado de la emisión ============================ */

@Composable
private fun ResultadoEmision(
    factura: FacturaDto,
    vm: EmisionViewModel,
    onEmitida: (String) -> Unit,
    onEmitirOtra: () -> Unit,
    onCancelar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val id = factura.id

    LaunchedEffect(id) {
        if (id == null) return@LaunchedEffect
        var fallos = 0
        while (true) {
            delay(3000)
            when (val r = vm.consultarEstado(id)) {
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
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
    ) {
        TituloSeccion("Factura emitida")
        TarjetaContenido {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = factura.ncf ?: "Sin NCF",
                    style = MaterialTheme.typography.headlineSmall,
                )
                Spacer(Modifier.height(4.dp))
                val estadoActual = vm.estadoDgii?.estadoDgii ?: factura.estadoDgii
                ChipEstado(estado = estadoActual, anulada = factura.anulada == true)
                Spacer(Modifier.height(8.dp))
                FilaDato("Tipo", factura.tipoEcf.nombreTipoEcf())
                FilaDato("Fecha", factura.fechaEmision.fechaHora())
                FilaDato("Total", factura.total.moneda())
                factura.trackId?.let { FilaDato("Track ID", it) }
                val nombreEstado = vm.estadoDgii?.nombreEstado
                if (!nombreEstado.isNullOrBlank()) {
                    FilaDato("Estado DGII", nombreEstado)
                }
                factura.mensajeDgii?.takeIf { it.isNotBlank() }?.let {
                    Spacer(Modifier.height(8.dp))
                    Aviso(it, tipo = AvisoTipo.INFO)
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        if (vm.estadoDgii == null && vm.errorEstado == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    "Consultando el estado en la DGII…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        val errorEstado = vm.errorEstado
        if (errorEstado != null) {
            ErrorEnLinea(error = errorEstado)
        }

        Spacer(Modifier.height(20.dp))
        BotonPrincipal(
            texto = "Ver factura",
            onClick = { id?.let(onEmitida) },
            habilitado = id != null,
        )
        Spacer(Modifier.height(8.dp))
        BotonSecundario(texto = "Emitir otra", onClick = onEmitirOtra)
        Spacer(Modifier.height(8.dp))
        BotonSecundario(texto = "Cancelar", onClick = onCancelar)
        Spacer(Modifier.height(24.dp))
    }
}
