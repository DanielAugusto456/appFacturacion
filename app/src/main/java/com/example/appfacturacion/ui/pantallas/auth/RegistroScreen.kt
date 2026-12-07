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

@Composable
fun RegistroScreen(onListo: () -> Unit) {
    val grafo = LocalGrafo.current
    val vm: AuthViewModel = viewModel { AuthViewModel(grafo) }

    var nombre by rememberSaveable { mutableStateOf("") }
    var apellido by rememberSaveable { mutableStateOf("") }
    var correo by rememberSaveable { mutableStateOf("") }
    var clave by rememberSaveable { mutableStateOf("") }
    var confirmar by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(vm.registroExitoso) {
        if (vm.registroExitoso) onListo()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
    ) {
        Text("Crear cuenta", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Los usuarios quedan asociados a tu matrícula.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))

        val error = vm.error
        if (error != null) {
            Aviso(error.mensaje, tipo = AvisoTipo.ERROR)
            Spacer(Modifier.height(12.dp))
        }
        val exito = vm.mensajeExito
        if (exito != null) {
            Aviso(exito, tipo = AvisoTipo.EXITO)
            Spacer(Modifier.height(12.dp))
        }

        CampoTexto(nombre, { nombre = it }, "Nombre", requerido = true)
        Spacer(Modifier.height(12.dp))
        CampoTexto(apellido, { apellido = it }, "Apellido", requerido = true)
        Spacer(Modifier.height(12.dp))
        CampoTexto(
            correo, { correo = it }, "Correo",
            requerido = true, tipoTeclado = KeyboardType.Email,
        )
        Spacer(Modifier.height(12.dp))
        CampoTexto(
            clave, { clave = it }, "Clave",
            requerido = true, esClave = true, esPassword = true,
            tipoTeclado = KeyboardType.Password, ayuda = "Mínimo 6 caracteres.",
        )
        Spacer(Modifier.height(12.dp))
        CampoTexto(
            confirmar, { confirmar = it }, "Confirmar clave",
            requerido = true, esClave = true, esPassword = true,
            tipoTeclado = KeyboardType.Password,
        )
        Spacer(Modifier.height(20.dp))

        BotonPrincipal(
            texto = "Crear cuenta",
            onClick = { vm.registrar(nombre, apellido, correo, clave, confirmar) },
            cargando = vm.cargando,
        )
        TextButton(onClick = onListo, modifier = Modifier.fillMaxWidth()) {
            Text("Ya tengo cuenta, volver")
        }
    }
}
