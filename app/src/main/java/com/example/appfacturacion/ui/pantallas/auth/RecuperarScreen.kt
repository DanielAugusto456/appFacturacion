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
 * Recuperar clave: la API devuelve una clave temporal (1 hora, un solo uso)
 * que se muestra en pantalla; al entrar con ella la app obliga a cambiarla.
 */
@Composable
fun RecuperarScreen(onListo: () -> Unit, onLogin: () -> Unit) {
    val grafo = LocalGrafo.current
    val vm: AuthViewModel = viewModel { AuthViewModel(grafo) }

    var correo by rememberSaveable { mutableStateOf("") }
    val claveTemporal = vm.claveTemporal

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
    ) {
        Text("Recuperar clave", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Escribe el correo de tu cuenta y generamos una clave temporal.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))

        val error = vm.error
        if (error != null) {
            Aviso(error.mensaje, tipo = AvisoTipo.ERROR)
            Spacer(Modifier.height(12.dp))
        }

        CampoTexto(
            correo, { correo = it; vm.limpiarError() }, "Correo",
            tipoTeclado = KeyboardType.Email,
        )
        Spacer(Modifier.height(20.dp))

        BotonPrincipal(
            texto = "Generar clave temporal",
            onClick = { vm.recuperarClave(correo) },
            cargando = vm.cargando,
        )

        if (claveTemporal != null) {
            Spacer(Modifier.height(20.dp))
            Text("Clave temporal", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                text = claveTemporal,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(8.dp))
            Aviso(
                "Válida por 1 hora y un solo uso. Al iniciar sesión la app te obligará a cambiarla.",
                tipo = AvisoTipo.ADVERTENCIA,
            )
            Spacer(Modifier.height(16.dp))
            BotonPrincipal(texto = "Ir a iniciar sesión", onClick = onLogin)
        } else {
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onListo, modifier = Modifier.fillMaxWidth()) {
                Text("Volver")
            }
        }
    }
}
