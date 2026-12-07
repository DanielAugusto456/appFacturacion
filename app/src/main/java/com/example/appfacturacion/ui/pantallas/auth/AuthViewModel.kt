package com.example.appfacturacion.ui.pantallas.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appfacturacion.core.AppGraph
import com.example.appfacturacion.core.net.ApiError
import com.example.appfacturacion.core.net.ApiResult
import com.example.appfacturacion.core.net.apiCall
import com.example.appfacturacion.core.util.Validadores
import com.example.appfacturacion.data.api.ApiService
import com.example.appfacturacion.data.model.CambiarClaveReq
import com.example.appfacturacion.data.model.LoginReq
import com.example.appfacturacion.data.model.RegistroReq
import com.example.appfacturacion.data.model.ResetReq
import com.example.appfacturacion.data.model.UsuarioDto
import kotlinx.coroutines.launch

/**
 * Estado y acciones del módulo I: registro, login, recuperar clave (con clave
 * temporal), cambio de clave y cierre de sesión. El token que devuelve el login
 * se guarda cifrado en el teléfono, nunca en el código.
 */
class AuthViewModel(private val grafo: AppGraph) : ViewModel() {

    private val api: ApiService get() = grafo.api

    var cargando by mutableStateOf(false)
        private set
    var error by mutableStateOf<ApiError?>(null)
        private set
    var mensajeExito by mutableStateOf<String?>(null)
        private set

    /** Clave temporal devuelta por /auth/reset (se muestra una sola vez). */
    var claveTemporal by mutableStateOf<String?>(null)
        private set

    /** true cuando el login pide cambiar la clave antes de entrar. */
    var loginPideCambiarClave by mutableStateOf(false)
        private set
    var loginExitoso by mutableStateOf(false)
        private set
    var registroExitoso by mutableStateOf(false)
        private set
    var claveCambiada by mutableStateOf(false)
        private set

    var usuario: UsuarioDto? by mutableStateOf(grafo.session.usuario)
        private set

    /* --------------------------------- Acciones --------------------------------- */

    fun login(correo: String, clave: String) {
        val errorCorreo = Validadores.correo(correo)
        val errorClave = Validadores.clave(clave)
        if (errorCorreo != null || errorClave != null) {
            error = ApiError(codigo = "VALIDACION", mensaje = errorCorreo ?: errorClave!!)
            return
        }
        cargar {
            when (val r = apiCall { api.login(LoginReq(correo.trim(), clave)) }) {
                is ApiResult.Failure -> error = r.error
                is ApiResult.Success -> {
                    val datos = r.data
                    val token = datos.token
                    if (token.isNullOrBlank()) {
                        error = ApiError(mensaje = "El servidor no devolvió un token de sesión.")
                    } else {
                        grafo.session.token = token
                        grafo.session.usuario = datos.usuario
                        grafo.session.debeCambiarClave = datos.debeCambiarClave == true
                        usuario = datos.usuario
                        loginPideCambiarClave = datos.debeCambiarClave == true
                        loginExitoso = true
                    }
                }
            }
        }
    }

    fun registrar(nombre: String, apellido: String, correo: String, clave: String, confirmar: String) {
        val validacion = listOf(
            Validadores.requerido(nombre, "nombre"),
            Validadores.requerido(apellido, "apellido"),
            Validadores.correo(correo),
            Validadores.clave(clave),
            Validadores.clavesCoinciden(clave, confirmar),
        ).firstOrNull { it != null }
        if (validacion != null) {
            error = ApiError(codigo = "VALIDACION", mensaje = validacion)
            return
        }
        cargar {
            when (val r = apiCall { api.crearUsuario(RegistroReq(correo.trim(), nombre.trim(), apellido.trim(), clave)) }) {
                is ApiResult.Failure -> error = r.error
                is ApiResult.Success -> {
                    mensajeExito = r.data.mensaje ?: "Cuenta creada. Ya puedes iniciar sesión."
                    registroExitoso = true
                }
            }
        }
    }

    fun recuperarClave(correo: String) {
        val errorCorreo = Validadores.correo(correo)
        if (errorCorreo != null) {
            error = ApiError(codigo = "VALIDACION", mensaje = errorCorreo)
            return
        }
        cargar {
            when (val r = apiCall { api.resetearClave(ResetReq(correo.trim())) }) {
                is ApiResult.Failure -> error = r.error
                is ApiResult.Success -> {
                    claveTemporal = r.data.claveTemporal
                    mensajeExito = r.data.mensaje
                        ?: "Se generó una clave temporal. Úsala para entrar y después cámbiala."
                }
            }
        }
    }

    /**
     * Cambia la clave. Si la sesión se abrió con clave temporal (o el login pidió
     * cambio), la API no exige la clave actual.
     */
    fun cambiarClave(actual: String, nueva: String, confirmar: String) {
        val sinActual = grafo.session.debeCambiarClave
        val validacion = if (sinActual) {
            listOf(Validadores.clave(nueva), Validadores.clavesCoinciden(nueva, confirmar))
        } else {
            listOf(
                Validadores.requerido(actual, "clave actual"),
                Validadores.clave(nueva),
                Validadores.clavesCoinciden(nueva, confirmar),
            )
        }.firstOrNull { it != null }
        if (validacion != null) {
            error = ApiError(codigo = "VALIDACION", mensaje = validacion)
            return
        }
        cargar {
            val req = CambiarClaveReq(actual = actual.ifBlank { null }, nueva = nueva)
            when (val r = apiCall { api.cambiarClave(req) }) {
                is ApiResult.Failure -> error = r.error
                is ApiResult.Success -> {
                    grafo.session.debeCambiarClave = false
                    mensajeExito = r.data.mensaje ?: "Clave actualizada."
                    claveCambiada = true
                }
            }
        }
    }

    fun cerrarSesion() {
        cargar {
            // El servidor invalida el token; la sesión local se limpia igualmente.
            apiCall { api.logout() }
            grafo.session.limpiar()
        }
    }

    fun limpiarError() {
        error = null
    }

    private fun cargar(bloque: suspend () -> Unit) {
        error = null
        cargando = true
        viewModelScope.launch {
            try {
                bloque()
            } catch (e: Exception) {
                error = ApiError(mensaje = "Error inesperado: ${e.message ?: "desconocido"}.")
            } finally {
                cargando = false
            }
        }
    }
}
