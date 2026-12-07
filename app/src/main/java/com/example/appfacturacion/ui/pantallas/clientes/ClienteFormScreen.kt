package com.example.appfacturacion.ui.pantallas.clientes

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.appfacturacion.data.api.ApiService
import com.example.appfacturacion.data.model.CatalogoItemDto
import com.example.appfacturacion.data.model.ClienteDto
import com.example.appfacturacion.data.model.ClienteReq
import com.example.appfacturacion.data.model.ContribuyenteDto
import com.example.appfacturacion.ui.LocalGrafo
import com.example.appfacturacion.ui.components.Aviso
import com.example.appfacturacion.ui.components.AvisoTipo
import com.example.appfacturacion.ui.components.BotonPrincipal
import com.example.appfacturacion.ui.components.BotonSecundario
import com.example.appfacturacion.ui.components.CampoTexto
import com.example.appfacturacion.ui.components.EstadoPantalla
import com.example.appfacturacion.ui.components.TituloSeccion
import com.example.appfacturacion.ui.components.UiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Formulario de cliente: crear (clienteId == null) o editar. */
private class ClienteFormViewModel(
    private val grafo: AppGraph,
    private val clienteId: String?,
) : ViewModel() {

    private val api: ApiService get() = grafo.api

    /** Estado de la carga inicial: en creación no hay nada que cargar. */
    var estado by mutableStateOf<UiState<ClienteDto?>>(UiState.Cargando)
        private set

    var nombre by mutableStateOf("")
    var rnc by mutableStateOf("")
    var nombreComercial by mutableStateOf("")
    var telefono by mutableStateOf("")
    var correo by mutableStateOf("")
    var direccion by mutableStateOf("")
    var provincia by mutableStateOf("")
    var municipio by mutableStateOf("")
    var notas by mutableStateOf("")

    var errores by mutableStateOf<Map<String, String>>(emptyMap())
        private set
    var guardando by mutableStateOf(false)
        private set
    var errorGuardado by mutableStateOf<ApiError?>(null)
        private set

    /** Catálogos (cargados una sola vez). */
    var provincias by mutableStateOf<List<CatalogoItemDto>>(emptyList())
        private set
    var municipios by mutableStateOf<List<CatalogoItemDto>>(emptyList())
        private set
    private var provinciasListas = false

    /** Consulta RNC en la DGII. */
    var consultandoRnc by mutableStateOf(false)
        private set
    var avisoRnc by mutableStateOf<String?>(null)
        private set
    var tipoAvisoRnc by mutableStateOf(AvisoTipo.ERROR)
        private set
    var restanteRnc by mutableIntStateOf(0)
        private set
    var contribuyente by mutableStateOf<ContribuyenteDto?>(null)
        private set

    init {
        if (clienteId == null) {
            estado = UiState.Listo(null)
        } else {
            cargarCliente(clienteId)
        }
    }

    fun reintentar() {
        if (clienteId == null) {
            estado = UiState.Listo(null)
        } else {
            cargarCliente(clienteId)
        }
    }

    private fun cargarCliente(id: String) {
        estado = UiState.Cargando
        viewModelScope.launch {
            when (val r = apiCall { api.cliente(id) }) {
                is ApiResult.Failure -> estado = UiState.Error(r.error)
                is ApiResult.Success -> {
                    val c = r.data.cliente
                    if (c == null) {
                        estado = UiState.Error(ApiError(mensaje = "No se encontró el cliente solicitado."))
                    } else {
                        nombre = c.nombre ?: ""
                        rnc = c.rnc ?: ""
                        nombreComercial = c.nombreComercial ?: ""
                        telefono = c.telefono ?: ""
                        correo = c.correo ?: ""
                        direccion = c.direccion ?: ""
                        provincia = c.provincia ?: ""
                        municipio = c.municipio ?: ""
                        notas = c.notas ?: ""
                        if (provincia.isNotBlank()) cargarMunicipios(provincia)
                        estado = UiState.Listo(c)
                    }
                }
            }
        }
    }

    fun cargarProvincias() {
        if (provinciasListas) return
        provinciasListas = true
        viewModelScope.launch {
            when (val r = apiCall { api.catalogo("provincias") }) {
                is ApiResult.Success -> provincias = r.data.items ?: emptyList()
                is ApiResult.Failure -> provinciasListas = false
            }
        }
    }

    private fun cargarMunicipios(codigoProvincia: String) {
        municipios = emptyList()
        if (codigoProvincia.isBlank()) return
        viewModelScope.launch {
            when (val r = apiCall { api.catalogo("municipios", provincia = codigoProvincia) }) {
                is ApiResult.Success -> municipios = r.data.items ?: emptyList()
                is ApiResult.Failure -> municipios = emptyList()
            }
        }
    }

    fun cambiarProvincia(codigo: String) {
        provincia = codigo
        municipio = ""
        cargarMunicipios(codigo)
    }

    fun cambiarRnc(valor: String) {
        rnc = valor
        avisoRnc = null
        contribuyente = null
    }

    /** Consulta el RNC en la DGII y autocompleta razón social y nombre comercial. */
    fun consultarRnc() {
        val limpio = rnc.trim()
        if (!Regex("^\\d{9}$|^\\d{11}$").matches(limpio)) {
            tipoAvisoRnc = AvisoTipo.ERROR
            avisoRnc = "El RNC debe tener 9 u 11 dígitos antes de consultarlo."
            contribuyente = null
            return
        }
        consultandoRnc = true
        avisoRnc = null
        contribuyente = null
        viewModelScope.launch {
            when (val r = apiCall { api.consultarRnc(limpio) }) {
                is ApiResult.Failure -> {
                    tipoAvisoRnc = AvisoTipo.ERROR
                    avisoRnc = when {
                        r.error.httpCode == 404 -> "RNC no encontrado en la DGII. Verifica el número."
                        else -> r.error.mensaje
                    }
                    // 429: se muestra el mensaje del servidor y se espera; sin reintentos automáticos.
                    if (r.error.esRateLimit) esperarRnc(r.error.reintentarEn ?: 60)
                }

                is ApiResult.Success -> {
                    val c = r.data.contribuyente
                    if (c == null) {
                        tipoAvisoRnc = AvisoTipo.ERROR
                        avisoRnc = "RNC no encontrado en la DGII. Verifica el número."
                    } else {
                        contribuyente = c
                        if (!c.nombre.isNullOrBlank()) nombre = c.nombre
                        if (!c.nombreComercial.isNullOrBlank()) nombreComercial = c.nombreComercial
                        tipoAvisoRnc = AvisoTipo.EXITO
                        avisoRnc = "Contribuyente encontrado: datos autocompletados desde la DGII."
                    }
                }
            }
            consultandoRnc = false
        }
    }

    /** Cuenta regresiva para volver a habilitar la consulta (no reintenta solo). */
    private fun esperarRnc(segundos: Int) {
        if (restanteRnc > 0) {
            restanteRnc = maxOf(restanteRnc, segundos)
            return
        }
        restanteRnc = segundos
        viewModelScope.launch {
            while (restanteRnc > 0) {
                delay(1000)
                restanteRnc--
            }
        }
    }

    private fun validar(): Map<String, String> {
        val errs = mutableMapOf<String, String>()
        Validadores.requerido(nombre, "nombre")?.let { errs["nombre"] = it }
        if (rnc.isNotBlank()) Validadores.rnc(rnc, obligatorio = false)?.let { errs["rnc"] = it }
        if (correo.isNotBlank()) Validadores.correo(correo)?.let { errs["correo"] = it }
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
            val req = ClienteReq(
                nombre = nombre.trim(),
                rnc = rnc.trim().ifBlank { null },
                nombreComercial = nombreComercial.trim().ifBlank { null },
                telefono = telefono.trim().ifBlank { null },
                correo = correo.trim().ifBlank { null },
                direccion = direccion.trim().ifBlank { null },
                provincia = provincia.ifBlank { null },
                municipio = municipio.ifBlank { null },
                notas = notas.trim().ifBlank { null },
            )
            val r = if (clienteId == null) {
                apiCall { api.crearCliente(req) }
            } else {
                apiCall { api.actualizarCliente(clienteId, req) }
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
fun ClienteFormScreen(
    clienteId: String?,
    onListo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val grafo = LocalGrafo.current
    val vm: ClienteFormViewModel = viewModel { ClienteFormViewModel(grafo, clienteId) }

    LaunchedEffect(Unit) { vm.cargarProvincias() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Text(
            text = if (clienteId == null) "Nuevo cliente" else "Editar cliente",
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
                etiqueta = "Nombre o razón social",
                requerido = true,
                error = vm.errores["nombre"],
            )
            Spacer(Modifier.height(12.dp))

            CampoTexto(
                valor = vm.rnc,
                onCambio = { vm.cambiarRnc(it) },
                etiqueta = "RNC",
                error = vm.errores["rnc"],
                ayuda = "9 u 11 dígitos (opcional).",
                tipoTeclado = KeyboardType.Number,
            )
            Spacer(Modifier.height(8.dp))

            BotonSecundario(
                texto = if (vm.restanteRnc > 0) {
                    "Espera ${vm.restanteRnc}s para volver a consultar"
                } else {
                    "Consultar en la DGII"
                },
                onClick = { vm.consultarRnc() },
                habilitado = !vm.consultandoRnc && vm.restanteRnc == 0,
            )
            if (vm.consultandoRnc) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            val avisoRnc = vm.avisoRnc
            if (avisoRnc != null) {
                Spacer(Modifier.height(8.dp))
                Aviso(texto = avisoRnc, tipo = vm.tipoAvisoRnc)
            }
            val contribuyente = vm.contribuyente
            if (contribuyente != null) {
                Spacer(Modifier.height(8.dp))
                Aviso(
                    texto = buildString {
                        append("Estado: ${contribuyente.estado ?: "—"}")
                        contribuyente.categoria?.takeIf { it.isNotBlank() }?.let { append(" · Categoría: $it") }
                        contribuyente.regimenPagos?.takeIf { it.isNotBlank() }?.let { append(" · Régimen: $it") }
                        contribuyente.actividadEconomica?.takeIf { it.isNotBlank() }
                            ?.let { append(" · Actividad: $it") }
                    },
                    tipo = AvisoTipo.INFO,
                )
            }
            Spacer(Modifier.height(12.dp))

            CampoTexto(
                valor = vm.nombreComercial,
                onCambio = { vm.nombreComercial = it },
                etiqueta = "Nombre comercial",
            )
            Spacer(Modifier.height(12.dp))

            TituloSeccion("Contacto")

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

            TituloSeccion("Ubicación")

            Desplegable(
                valor = vm.provincia,
                onValor = { vm.cambiarProvincia(it) },
                etiqueta = "Provincia",
                opciones = vm.provincias,
                ayuda = "Desde el catálogo de la DGII.",
            )
            Spacer(Modifier.height(12.dp))

            Desplegable(
                valor = vm.municipio,
                onValor = { vm.municipio = it },
                etiqueta = "Municipio",
                opciones = vm.municipios,
                ayuda = if (vm.provincia.isBlank()) "Selecciona primero una provincia." else null,
                habilitado = vm.provincia.isNotBlank(),
            )
            Spacer(Modifier.height(12.dp))

            CampoTexto(
                valor = vm.notas,
                onCambio = { vm.notas = it },
                etiqueta = "Notas",
                unaLinea = false,
                maxLineas = 4,
            )
            Spacer(Modifier.height(20.dp))

            BotonPrincipal(
                texto = if (clienteId == null) "Crear cliente" else "Guardar cambios",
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
