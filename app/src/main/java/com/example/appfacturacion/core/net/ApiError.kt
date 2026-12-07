package com.example.appfacturacion.core.net

import com.google.gson.annotations.SerializedName
import java.io.IOException
import java.util.concurrent.CancellationException

/**
 * Error normalizado de cualquier llamada a la API.
 * Todas las respuestas de la API traen `ok`, `error`, `codigo` y, en los límites
 * de uso, `reintentar_en` (segundos) más el header `Retry-After`.
 */
data class ApiError(
    val httpCode: Int? = null,
    val codigo: String? = null,
    val mensaje: String,
    val reintentarEn: Int? = null,
    val grupo: String? = null,
) {
    val esRateLimit: Boolean get() = codigo == RATE_LIMIT || httpCode == 429
    val esSinConexion: Boolean get() = codigo == SIN_CONEXION

    companion object {
        const val RATE_LIMIT = "RATE_LIMIT"
        const val SIN_CONEXION = "SIN_CONEXION"
    }
}

/** Resultado de una llamada: éxito con datos o falla con [ApiError] ya interpretado. */
sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Failure(val error: ApiError) : ApiResult<Nothing>
}

/** Forma del cuerpo de error de la API: `{ok:false, error, codigo, reintentar_en, ...}`. */
data class ErrorBody(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("error") val error: String? = null,
    @SerializedName("mensaje") val mensaje: String? = null,
    @SerializedName("codigo") val codigo: String? = null,
    @SerializedName("reintentar_en") val reintentarEn: Int? = null,
    @SerializedName("grupo") val grupo: String? = null,
)

/**
 * Ejecuta una llamada de Retrofit y la traduce a [ApiResult].
 * Nunca lanza excepciones: los errores llegan como [ApiError] listo para mostrar.
 */
suspend fun <T> apiCall(call: suspend () -> retrofit2.Response<T>): ApiResult<T> = try {
    val respuesta = call()
    when {
        respuesta.isSuccessful -> {
            val cuerpo = respuesta.body()
            if (cuerpo != null) {
                ApiResult.Success(cuerpo)
            } else {
                ApiResult.Failure(
                    ApiError(
                        httpCode = respuesta.code(),
                        mensaje = "El servidor no devolvió datos.",
                    ),
                )
            }
        }

        else -> ApiResult.Failure(errorDesdeRespuesta(respuesta.code(), respuesta.errorBody()?.string()))
    }
} catch (e: CancellationException) {
    throw e
} catch (e: IOException) {
    ApiResult.Failure(
        ApiError(
            codigo = ApiError.SIN_CONEXION,
            mensaje = "Sin conexión a internet. Revisa tu red e inténtalo de nuevo.",
        ),
    )
} catch (e: Exception) {
    ApiResult.Failure(
        ApiError(
            codigo = "ERROR_INESPERADO",
            mensaje = "Ocurrió un error inesperado: ${e.message ?: "desconocido"}.",
        ),
    )
}

private val gson = com.google.gson.Gson()

fun errorDesdeRespuesta(codigoHttp: Int, cuerpo: String?): ApiError {
    val body = try {
        cuerpo?.takeIf { it.isNotBlank() }?.let { gson.fromJson(it, ErrorBody::class.java) }
    } catch (_: Exception) {
        null
    }

    val mensaje = when {
        !body?.error.isNullOrBlank() -> body!!.error!!
        !body?.mensaje.isNullOrBlank() -> body!!.mensaje!!
        codigoHttp == 401 -> "Sesión inválida o expirada. Inicia sesión de nuevo."
        codigoHttp == 403 -> "No tienes permiso para esta operación."
        codigoHttp == 404 -> "No se encontró el recurso solicitado."
        codigoHttp == 409 -> "El registro ya existe o hay un conflicto con los datos."
        codigoHttp == 413 -> "La imagen supera el tamaño máximo permitido (6 MB)."
        codigoHttp == 422 -> "Los datos enviados no son válidos. Revisa el formulario."
        codigoHttp == 429 -> "Demasiadas solicitudes. Espera un momento antes de reintentar."
        codigoHttp == 502 -> "Error comunicando con la DGII. Intenta de nuevo en unos segundos."
        codigoHttp == 503 -> "El servicio aún no está configurado. Contacta al profesor."
        else -> "Error del servidor (HTTP $codigoHttp)."
    }

    return ApiError(
        httpCode = codigoHttp,
        codigo = body?.codigo,
        mensaje = mensaje,
        reintentarEn = body?.reintentarEn,
        grupo = body?.grupo,
    )
}
