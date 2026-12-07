package com.example.appfacturacion.core.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

data class Punto(val latitud: Double, val longitud: Double)

sealed interface ResultadoUbicacion {
    data class Ok(val punto: Punto) : ResultadoUbicacion
    data object SinPermiso : ResultadoUbicacion
    data class NoDisponible(val motivo: String) : ResultadoUbicacion
}

/**
 * Ubicación GPS real del teléfono (obligatoria para emitir facturas).
 * Usa el LocationManager del sistema: sin dependencias de Google Play Services.
 */
object Ubicacion {

    private const val TIMEOUT_MS = 20_000L

    fun permisoConcedido(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    suspend fun puntoActual(context: Context): ResultadoUbicacion {
        if (!permisoConcedido(context)) return ResultadoUbicacion.SinPermiso

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return ResultadoUbicacion.NoDisponible("El dispositivo no tiene servicio de ubicación.")

        val proveedor = when {
            lm.allProviders.contains(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            lm.allProviders.contains(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> lm.allProviders.firstOrNull()
        } ?: return ResultadoUbicacion.NoDisponible("No hay proveedores de ubicación disponibles.")

        val actual = withTimeoutOrNull(TIMEOUT_MS) { solicitar(lm, proveedor) }
            ?: ultimoConocido(lm)
            ?: return ResultadoUbicacion.NoDisponible(
                "No se pudo obtener la ubicación. Revisa que el GPS esté encendido e inténtalo de nuevo.",
            )

        return ResultadoUbicacion.Ok(Punto(actual.latitude, actual.longitude))
    }

    private suspend fun solicitar(lm: LocationManager, proveedor: String): Location? =
        suspendCancellableCoroutine { continuacion ->
            val callback = object : android.location.LocationListener {
                override fun onLocationChanged(location: Location) {
                    lm.removeUpdates(this)
                    if (continuacion.isActive) continuacion.resume(location)
                }

                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) = Unit
                override fun onProviderEnabled(provider: String) = Unit
                override fun onProviderDisabled(provider: String) = Unit
            }

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    lm.getCurrentLocation(proveedor, null, ejecutorEnLinea()) { location ->
                        if (continuacion.isActive) continuacion.resume(location)
                    }
                } else {
                    @Suppress("DEPRECATION")
                    lm.requestSingleUpdate(proveedor, callback, android.os.Looper.getMainLooper())
                }
            } catch (_: SecurityException) {
                if (continuacion.isActive) continuacion.resume(null)
            }

            continuacion.invokeOnCancellation {
                try {
                    lm.removeUpdates(callback)
                } catch (_: Exception) {
                    // Ignorado: el proveedor ya se detuvo.
                }
            }
        }

    /** Entrega el resultado en el mismo hilo; la continuación es segura entre hilos. */
    private fun ejecutorEnLinea(): java.util.concurrent.Executor =
        java.util.concurrent.Executor { runnable -> runnable.run() }

    private fun ultimoConocido(lm: LocationManager): Location? = try {
        lm.allProviders.firstNotNullOfOrNull { proveedor ->
            @Suppress("DEPRECATION")
            lm.getLastKnownLocation(proveedor)
        }
    } catch (_: Exception) {
        null
    }
}
