package com.example.appfacturacion.ui.pantallas.facturas

import android.Manifest
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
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

private class NotaCreditoViewModel(private val grafo: AppGraph) : ViewModel() {

    private val api: ApiService get() = grafo.api

    var factura by mutableStateOf<UiState<FacturaDto>>(UiState.Cargando)
        private set

    var productos by mutableStateOf<List<ProductoDto>>(emptyList())
        private set
    var cargandoProductos by mutableStateOf(false)
        private set
    var errorProductos by mutableStateOf<ApiError?>(null)
        private set

    var enviando by mutableStateOf(false)
        private set
    var error by mutableStateOf<ApiError?>(null)
        private set
    var notaCreada by mutableStateOf<FacturaDto?>(null)
        private set

    var ubicando by mutableStateOf(false)
        private set
    var ubicacion by mutableStateOf<Punto?>(null)
        private set
    var ubicacionError by mutableStateOf<String?>(null)
        private set
    var confirmando by mutableStateOf(false)
        private set

    private var busquedaProductos: Job? = null

    init {
        buscarProductos(null)
    }

    fun cargar(id: String) {
        factura = UiState.Cargando
        viewModelScope.launch {
            when (val r = apiCall { api.factura(id) }) {
                is ApiResult.Failure -> factura = UiState.Error(r.error)
                is ApiResult.Success -> {
                    val datos = r.data.factura
                    if (datos == null) {
                        factura = UiState.Error(ApiError(mensaje = "No se encontró la factura original."))
                    } else {
                        factura = UiState.Listo(datos)
                    }
                }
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
                    ubicacionError = "Sin permiso de ubicación. Concede el permiso para poder continuar."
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

    fun enviar(facturaId: String, req: NotaReq) {
        enviando = true
        error = null
        viewModelScope.launch {
            when (val r = apiCall { api.notaCredito(facturaId, req) }) {
                is ApiResult.Failure -> error = r.error
                is ApiResult.Success -> {
                    val nota = r.data.nota
                    if (nota == null) {
                        error = ApiError(
                            mensaje = r.data.mensaje ?: "El servidor no devolvió la nota de crédito.",
                        )
                    } else {
                        notaCreada = nota
                    }
                }
            }
            enviando = false
        }
    }
}

private val TIPOS_CON_NOTA = setOf("31", "32", "44", "45")

private val OPCIONES_NOTA = listOf(
    1 to ("Anulación total" to "Solo motivo; se anula la factura completa, sin items."),
    2 to ("Corrección de texto" to "Se corrigen descripciones; los items van con precio 0."),
    3 to ("Corrección de montos" to "Se emiten items corrigiendo cantidades o precios."),
)

@Composable
fun NotaCreditoScreen(
    facturaId: String,
    onVolver: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val grafo = LocalGrafo.current
    val vm: NotaCreditoViewModel = viewModel { NotaCreditoViewModel(grafo) }
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()

    var codigo by rememberSaveable { mutableStateOf(1) }
    var motivo by rememberSaveable { mutableStateOf("") }
    val lineas = remember { mutableStateListOf(LineaForm()) }
    var errorForm by remember { mutableStateOf<String?>(null) }
    var solicitudPermiso by remember { mutableStateOf(false) }

    LaunchedEffect(facturaId) { vm.cargar(facturaId) }

    val permisoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { concedido ->
        if (concedido) {
            vm.obtenerUbicacion(contexto)
        } else {
            vm.marcarErrorUbicacion(
                "Permiso de ubicación denegado. Actívalo en los ajustes del teléfono para continuar.",
            )
        }
    }

    LaunchedEffect(solicitudPermiso) {
        if (solicitudPermiso) {
            solicitudPermiso = false
            permisoLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    fun construirItems(): List<ItemReq> = when (codigo) {
        1 -> emptyList()
        2 -> lineas.map { it.aItemReq(precioForzado = 0.0) }
        else -> lineas.map { it.aItemReq() }
    }

    fun validarFormulario(): String? {
        Validadores.requerido(motivo, "motivo")?.let { return it }
        if (codigo != 1) {
            validarLineas(lineas, permitirPrecioCero = codigo == 2)?.let { return it }
        }
        return null
    }

    fun iniciarEnvio() {
        errorForm = null
        validarFormulario()?.let { errorForm = it; return }
        alcance.launch {
            if (!Ubicacion.permisoConcedido(contexto)) {
                solicitudPermiso = true
                return@launch
            }
            vm.obtenerUbicacion(contexto)
        }
    }

    val notaCreada = vm.notaCreada
    if (notaCreada != null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
        ) {
            TituloSeccion("Nota de crédito emitida")
            TarjetaContenido {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = notaCreada.ncf ?: "Sin NCF",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Spacer(Modifier.height(4.dp))
                    ChipEstado(estado = notaCreada.estadoDgii, anulada = notaCreada.anulada == true)
                    Spacer(Modifier.height(8.dp))
                    FilaDato("Tipo", notaCreada.tipoEcf.nombreTipoEcf())
                    FilaDato("Fecha", notaCreada.fechaEmision.fechaHora())
                    FilaDato("Total", notaCreada.total.moneda())
                    notaCreada.mensajeDgii?.takeIf { it.isNotBlank() }?.let {
                        Spacer(Modifier.height(8.dp))
                        Aviso(it, tipo = AvisoTipo.INFO)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            BotonPrincipal(texto = "Volver", onClick = onVolver)
            Spacer(Modifier.height(24.dp))
        }
        return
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
            Text("Nota de crédito", style = MaterialTheme.typography.titleLarge)
        }

        EstadoPantalla(
            estado = vm.factura,
            modifier = Modifier.weight(1f),
            onReintentar = { vm.cargar(facturaId) },
        ) { original ->
            val tipo = original.tipoEcf
            val permitida = tipo != null && tipo in TIPOS_CON_NOTA && original.anulada != true

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                TarjetaContenido {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Factura original", style = MaterialTheme.typography.labelMedium)
                        Text(
                            original.ncf ?: "Sin NCF",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                original.tipoEcf.nombreTipoEcf(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                original.total.moneda(),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                            )
                        }
                    }
                }

                if (!permitida) {
                    Spacer(Modifier.height(12.dp))
                    Aviso(
                        "Esta factura no admite notas de crédito (solo tipos 31, 32, 44 y 45 sin anular).",
                        tipo = AvisoTipo.ERROR,
                    )
                }

                errorForm?.let {
                    Spacer(Modifier.height(12.dp))
                    Aviso(it, tipo = AvisoTipo.ERROR)
                }

                val error = vm.error
                if (error != null) {
                    Spacer(Modifier.height(12.dp))
                    ErrorEnLinea(error = error)
                }

                Spacer(Modifier.height(16.dp))
                TituloSeccion("Tipo de modificación")
                OPCIONES_NOTA.forEach { (cod, datos) ->
                    val (titulo, descripcion) = datos
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = permitida && !vm.enviando) {
                                codigo = cod
                                if (cod == 2) lineas.forEach { if (it.precio.isBlank()) it.precio = "0" }
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        RadioButton(
                            selected = codigo == cod,
                            onClick = {
                                codigo = cod
                                if (cod == 2) lineas.forEach { if (it.precio.isBlank()) it.precio = "0" }
                            },
                            enabled = permitida && !vm.enviando,
                        )
                        Column(modifier = Modifier.padding(top = 6.dp)) {
                            Text("$cod · $titulo", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                descripcion,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                CampoTexto(
                    valor = motivo,
                    onCambio = { motivo = it },
                    etiqueta = "Motivo",
                    requerido = true,
                    unaLinea = false,
                    maxLineas = 3,
                    habilitado = permitida && !vm.enviando,
                    ayuda = if (codigo == 1) {
                        "Describe el motivo de la anulación total."
                    } else {
                        "Describe la corrección que se aplica a la factura."
                    },
                )

                if (codigo != 1) {
                    Spacer(Modifier.height(16.dp))
                    EditorLineas(
                        lineas = lineas,
                        productos = vm.productos,
                        cargandoProductos = vm.cargandoProductos,
                        errorProductos = vm.errorProductos,
                        onBuscarProductos = { vm.buscarProductos(it) },
                        precioCero = codigo == 2,
                    )
                }

                val ubicacionError = vm.ubicacionError
                if (ubicacionError != null) {
                    Spacer(Modifier.height(12.dp))
                    Aviso(ubicacionError, tipo = AvisoTipo.ERROR)
                }

                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BotonSecundario(
                        texto = "Cancelar",
                        onClick = onVolver,
                        modifier = Modifier.weight(1f),
                        habilitado = !vm.enviando,
                    )
                    BotonPrincipal(
                        texto = "Emitir nota de crédito",
                        onClick = { iniciarEnvio() },
                        modifier = Modifier.weight(1.4f),
                        cargando = vm.enviando || vm.ubicando,
                        habilitado = permitida,
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    val confirmando = vm.confirmando
    val ubicacionConfirmar = vm.ubicacion
    if (confirmando && ubicacionConfirmar != null) {
        val descripcionCodigo = OPCIONES_NOTA.firstOrNull { it.first == codigo }?.second?.first ?: ""
        AlertDialog(
            onDismissRequest = { vm.confirmarEnvio() },
            title = { Text("Confirmar nota de crédito") },
            text = {
                Column {
                    FilaDato("Modificación", "$codigo · $descripcionCodigo")
                    FilaDato("Motivo", motivo)
                    if (codigo != 1) FilaDato("Líneas", "${lineas.size}")
                    FilaDato("Latitud", "${ubicacionConfirmar.latitud}")
                    FilaDato("Longitud", "${ubicacionConfirmar.longitud}")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.confirmarEnvio()
                    val punto = vm.ubicacion
                    if (punto != null) {
                        vm.enviar(
                            facturaId,
                            NotaReq(
                                codigoModificacion = codigo,
                                motivo = motivo.trim(),
                                items = construirItems().takeIf { it.isNotEmpty() },
                                latitud = punto.latitud,
                                longitud = punto.longitud,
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
