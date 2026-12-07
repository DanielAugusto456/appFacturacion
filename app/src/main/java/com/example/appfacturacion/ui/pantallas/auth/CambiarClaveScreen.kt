package com.example.appfacturacion.ui.pantallas.auth

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.appfacturacion.ui.LocalGrafo
import com.example.appfacturacion.ui.components.Aviso
import com.example.appfacturacion.ui.components.AvisoTipo
import com.example.appfacturacion.ui.components.BotonPrincipal
import com.example.appfacturacion.ui.components.CampoTexto

/**
 * Cambio de clave. Si la sesión se abrió con una clave temporal (o el login
 * pidió cambio), la API no exige la clave actual y la pantalla lo indica.
 */
@Composable
fun CambiarClaveScreen(
    onCambiada: () -> Unit,
    onCerrarSesion: () -> Unit,
) {
    val grafo = LocalGrafo.current
    val vm: AuthViewModel = viewModel { AuthViewModel(grafo) }

    val temporal = grafo.session.debeCambiarClave
    var actual by rememberSaveable { mutableStateOf("") }
    var nueva by rememberSaveable { mutableStateOf("") }
    var confirmar by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(vm.claveCambiada) {
        if (vm.claveCambiada) onCambiada()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
    ) {
        Text("Cambiar clave", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))

        if (temporal) {
            Aviso(
                "Iniciaste con una clave temporal: debes crear una nueva clave para continuar.",
                tipo = AvisoTipo.ADVERTENCIA,
            )
        } else {
            Text(
                "Para cambiar tu clave escribe primero la actual.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(16.dp))

        val error = vm.error
        if (error != null) {
            Aviso(error.mensaje, tipo = AvisoTipo.ERROR)
            Spacer(Modifier.height(12.dp))
        }
        val exito = vm.mensajeExito
        if (exito != null && !vm.claveCambiada) {
            Aviso(exito, tipo = AvisoTipo.EXITO)
            Spacer(Modifier.height(12.dp))
        }

        if (!temporal) {
            CampoTexto(
                actual, { actual = it }, "Clave actual",
                esClave = true, esPassword = true, tipoTeclado = KeyboardType.Password,
            )
            Spacer(Modifier.height(12.dp))
        }
        CampoTexto(
            nueva, { nueva = it }, "Nueva clave",
            requerido = true, esClave = true, esPassword = true,
            tipoTeclado = KeyboardType.Password, ayuda = "Mínimo 6 caracteres.",
        )
        Spacer(Modifier.height(12.dp))
        CampoTexto(
            confirmar, { confirmar = it }, "Confirmar nueva clave",
            requerido = true, esClave = true, esPassword = true,
            tipoTeclado = KeyboardType.Password,
        )
        Spacer(Modifier.height(20.dp))

        BotonPrincipal(
            texto = "Guardar nueva clave",
            onClick = { vm.cambiarClave(actual, nueva, confirmar) },
            cargando = vm.cargando,
        )
        if (!temporal) {
            TextButton(
                onClick = {
                    vm.cerrarSesion()
                    onCerrarSesion()
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Cancelar y cerrar sesión")
            }
        }
    }
}
