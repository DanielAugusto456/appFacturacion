package com.example.appfacturacion.ui.pantallas.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.appfacturacion.R
import com.example.appfacturacion.ui.components.Aviso
import com.example.appfacturacion.ui.components.AvisoTipo
import com.example.appfacturacion.ui.components.BotonPrincipal
import com.example.appfacturacion.ui.components.CampoTexto
import com.example.appfacturacion.ui.LocalGrafo

@Composable
fun LoginScreen(
    onEntrar: (debeCambiarClave: Boolean) -> Unit,
    onRegistro: () -> Unit,
    onRecuperar: () -> Unit,
) {
    val grafo = LocalGrafo.current
    val vm: AuthViewModel = viewModel { AuthViewModel(grafo) }

    var correo by rememberSaveable { mutableStateOf("") }
    var clave by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(vm.loginExitoso) {
        if (vm.loginExitoso) onEntrar(vm.loginPideCambiarClave)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_foto_perfil_default),
            contentDescription = null,
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape),
        )
        Spacer(Modifier.height(8.dp))
        Text("Facturación e-CF", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Comprobantes electrónicos DGII (TesteCF)",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))

        val error = vm.error
        if (error != null) {
            Aviso(error.mensaje, tipo = AvisoTipo.ERROR)
            Spacer(Modifier.height(12.dp))
        }

        CampoTexto(
            valor = correo,
            onCambio = { correo = it; vm.limpiarError() },
            etiqueta = "Correo",
            tipoTeclado = KeyboardType.Email,
        )
        Spacer(Modifier.height(12.dp))
        CampoTexto(
            valor = clave,
            onCambio = { clave = it; vm.limpiarError() },
            etiqueta = "Clave",
            esClave = true,
            esPassword = true,
            tipoTeclado = KeyboardType.Password,
        )
        Spacer(Modifier.height(20.dp))

        BotonPrincipal(
            texto = "Iniciar sesión",
            onClick = { vm.login(correo, clave) },
            cargando = vm.cargando,
        )

        TextButton(onClick = onRecuperar, modifier = Modifier.fillMaxWidth()) {
            Text("Olvidé mi clave")
        }
        TextButton(onClick = onRegistro, modifier = Modifier.fillMaxWidth()) {
            Text("Crear una cuenta nueva")
        }
    }
}
