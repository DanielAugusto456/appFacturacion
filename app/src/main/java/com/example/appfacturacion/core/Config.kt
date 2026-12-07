package com.example.appfacturacion.core

/**
 * Configuración de la app.
 *
 * La matrícula es la del estudiante (cuenta del capitán) y se envía en el header
 * `Authorization` antes de iniciar sesión. Después del login el token de sesión
 * la reemplaza en ese mismo header (sin prefijo "Bearer").
 *
 * Nota: la matrícula se escribe solo con dígitos (`20242508`); con guion la API
 * responde 401 NO_AUTORIZADO.
 *
 * El token NUNCA se escribe aquí: se obtiene de POST /auth/login y se guarda
 * cifrado en el teléfono (ver [com.example.appfacturacion.core.session.SessionStore]).
 */
object AppConfig {
    const val BASE_URL = "https://factura.ia3x.com/apix/"
    const val MATRICULA = "20242508"

    /** Tiempo máximo de espera de la API. */
    const val TIMEOUT_SEGUNDOS = 30L
}
