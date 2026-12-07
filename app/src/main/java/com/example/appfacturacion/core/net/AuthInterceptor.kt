package com.example.appfacturacion.core.net

import com.example.appfacturacion.core.AppConfig
import com.example.appfacturacion.core.session.SessionStore
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Header único de autenticación de la API (sin "Bearer"):
 *  - antes del login → la matrícula del estudiante,
 *  - después del login → el token devuelto por POST /auth/login.
 *
 * Si el servidor responde 401 con token, la sesión expiró: se limpia y se avisa
 * a la app para que regrese al login.
 */
class AuthInterceptor(private val session: SessionStore) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()

        // Petición que ya trae su propio header (archivos públicos, etc.).
        if (original.header(HEADER) != null) {
            return chain.proceed(original)
        }

        val token = session.token
        val valor = token ?: AppConfig.MATRICULA

        val respuesta = chain.proceed(
            original.newBuilder()
                .header(HEADER, valor)
                .build(),
        )

        if (respuesta.code == 401 && token != null) {
            session.marcarExpirada()
        }
        return respuesta
    }

    companion object {
        const val HEADER = "Authorization"
    }
}
