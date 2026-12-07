package com.example.appfacturacion.core.session

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import com.example.appfacturacion.data.model.UsuarioDto
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Sesión guardada de forma cifrada en el teléfono.
 *
 * Guarda el token que devuelve `POST /auth/login` (jamás se escribe en el código)
 * junto con los datos del usuario. Si el token expira (HTTP 401) se limpia y se
 * emite [expirada] para que la navegación vuelva al login.
 */
class SessionStore(context: Context) {

    private val gson = Gson()
    private val prefs: SharedPreferences = intentoCifrado(context)

    private val _expirada = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    /** Se emite cuando el servidor responde 401 con token: hay que volver al login. */
    val expirada = _expirada.asSharedFlow()

    var token: String?
        get() = prefs.getString(CLAVE_TOKEN, null)
        set(value) {
            prefs.edit().putString(CLAVE_TOKEN, value).apply()
        }

    var usuario: UsuarioDto?
        get() = prefs.getString(CLAVE_USUARIO, null)?.let {
            try {
                gson.fromJson(it, UsuarioDto::class.java)
            } catch (_: Exception) {
                null
            }
        }
        set(value) {
            prefs.edit().putString(CLAVE_USUARIO, value?.let { gson.toJson(it) }).apply()
        }

    var debeCambiarClave: Boolean
        get() = prefs.getBoolean(CLAVE_CAMBIAR, false)
        set(value) {
            prefs.edit().putBoolean(CLAVE_CAMBIAR, value).apply()
        }

    val haySesion: Boolean get() = token != null

    /** Limpia la sesión local (el token del servidor se invalida con POST /auth/logout). */
    fun limpiar() {
        prefs.edit().remove(CLAVE_TOKEN).remove(CLAVE_USUARIO).remove(CLAVE_CAMBIAR).apply()
    }

    /** Se llama desde el interceptor cuando el servidor responde 401 con token. */
    fun marcarExpirada() {
        if (haySesion) {
            limpiar()
            _expirada.tryEmit(Unit)
        }
    }

    private companion object {
        const val ARCHIVO = "sesion_segura"
        const val CLAVE_TOKEN = "token"
        const val CLAVE_USUARIO = "usuario"
        const val CLAVE_CAMBIAR = "debe_cambiar_clave"

        /**
         * Preferencias cifradas con la clave del Keystore del dispositivo.
         * Si el dispositivo no permite cifrar (emuladores raros), se usa almacenamiento
         * normal para que la app siga funcionando.
         */
        fun intentoCifrado(context: Context): SharedPreferences = try {
            val alias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
            EncryptedSharedPreferences.create(
                ARCHIVO,
                alias,
                context,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
        } catch (_: Exception) {
            context.getSharedPreferences(ARCHIVO + "_respaldo", Context.MODE_PRIVATE)
        }
    }
}
