package com.example.appfacturacion.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.appfacturacion.core.util.estadoDgii
import com.example.appfacturacion.ui.theme.AmarilloAlerta
import com.example.appfacturacion.ui.theme.AmarilloFondo
import com.example.appfacturacion.ui.theme.AzulInfoFondo
import com.example.appfacturacion.ui.theme.RojoFondo
import com.example.appfacturacion.ui.theme.VerdeExito
import com.example.appfacturacion.ui.theme.VerdeFondo

/** Campo de texto con etiqueta, error y soporte de validación unificados. */
@Composable
fun CampoTexto(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    ayuda: String? = null,
    esClave: Boolean = false,
    esPassword: Boolean = false,
    requerido: Boolean = false,
    habilitado: Boolean = true,
    unaLinea: Boolean = true,
    maxLineas: Int = 1,
    tipoTeclado: KeyboardType = KeyboardType.Text,
) {
    val soporte: @Composable (() -> Unit)? = when {
        error != null -> {{ Text(error, color = MaterialTheme.colorScheme.error) }}
        ayuda != null -> {{ Text(ayuda) }}
        else -> null
    }

    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(if (requerido) "$etiqueta *" else etiqueta) },
        modifier = modifier.fillMaxWidth(),
        isError = error != null,
        enabled = habilitado,
        singleLine = unaLinea,
        maxLines = maxLineas,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = tipoTeclado),
        visualTransformation = if (esPassword) PasswordVisualTransformation() else VisualTransformation.None,
        supportingText = soporte,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
        ),
        textStyle = MaterialTheme.typography.bodyLarge,
    )
}

/** Botón principal con estado de carga incorporado (evita toques dobles). */
@Composable
fun BotonPrincipal(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cargando: Boolean = false,
    habilitado: Boolean = true,
    icono: (@Composable () -> Unit)? = null,
) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        enabled = habilitado && !cargando,
    ) {
        if (cargando) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        } else {
            icono?.invoke()
        }
        Text(
            text = if (cargando) "Procesando…" else texto,
            modifier = Modifier.padding(start = if (cargando || icono == null) 0.dp else 8.dp),
        )
    }
}

/** Botón secundario (bordeado) con el mismo comportamiento de carga. */
@Composable
fun BotonSecundario(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
) {
    OutlinedButton(onClick = onClick, modifier = modifier.fillMaxWidth(), enabled = habilitado) {
        Text(texto)
    }
}

/** Etiqueta con el estado de la factura ante la DGII (con color correspondiente). */
@Composable
fun ChipEstado(estado: String?, anulada: Boolean = false, modifier: Modifier = Modifier) {
    val (texto, fondo, color) = when {
        anulada -> Triple("Anulada", RojoFondo, MaterialTheme.colorScheme.error)
        estado == "aceptado" -> Triple("Aceptado", VerdeFondo, VerdeExito)
        estado == "aceptado_obs" -> Triple("Aceptado con obs.", AmarilloFondo, AmarilloAlerta)
        estado == "rechazado" -> Triple("Rechazado", RojoFondo, MaterialTheme.colorScheme.error)
        estado == "enviado" -> Triple("Enviado", AzulInfoFondo, MaterialTheme.colorScheme.primary)
        else -> Triple(estado.estadoDgii(), AzulInfoFondo, MaterialTheme.colorScheme.primary)
    }
    Text(
        text = texto,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = color,
        modifier = modifier
            .background(fondo)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** Fila etiqueta/valor para fichas de detalle. */
@Composable
fun FilaDato(etiqueta: String, valor: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp),
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
        )
    }
}

/** Tarjeta estándar de contenido. */
@Composable
fun TarjetaContenido(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contenido: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick ?: {},
        enabled = onClick != null,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        content = contenido,
    )
}

/** Sección con título dentro de una pantalla. */
@Composable
fun TituloSeccion(texto: String, modifier: Modifier = Modifier) {
    Text(
        text = texto,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(vertical = 8.dp),
    )
}

/** Aviso en banner (avisos de validación de la API, sugerencias de la DGII…). */
@Composable
fun Aviso(texto: String, modifier: Modifier = Modifier, tipo: AvisoTipo = AvisoTipo.INFO) {
    val (fondo, color) = when (tipo) {
        AvisoTipo.INFO -> AzulInfoFondo to MaterialTheme.colorScheme.primary
        AvisoTipo.EXITO -> VerdeFondo to VerdeExito
        AvisoTipo.ADVERTENCIA -> AmarilloFondo to AmarilloAlerta
        AvisoTipo.ERROR -> RojoFondo to MaterialTheme.colorScheme.error
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = fondo),
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.bodyMedium,
            color = color,
            modifier = Modifier.padding(12.dp),
        )
    }
}

enum class AvisoTipo { INFO, EXITO, ADVERTENCIA, ERROR }
