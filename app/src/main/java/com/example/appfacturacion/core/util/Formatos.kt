package com.example.appfacturacion.core.util

import java.text.NumberFormat
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val localeDo = Locale("es", "DO")
private val formatoMoneda: NumberFormat = NumberFormat.getCurrencyInstance(localeDo).apply {
    maximumFractionDigits = 2
    minimumFractionDigits = 2
}

/** Formatea un monto como "RD$ 1,234.56". */
fun Double?.moneda(): String = formatoMoneda.format(this ?: 0.0)

/** Monto sin el símbolo, para tablas compactas. */
fun Double?.monto(): String = String.format(localeDo, "%,.2f", this ?: 0.0)

/** Fecha ISO (2026-12-07) o fecha-hora (2026-12-07T12:00:00-04:00) → 07/12/2026. */
fun String?.fechaCorta(): String {
    if (isNullOrBlank()) return "—"
    return try {
        if (contains("T")) {
            OffsetDateTime.parse(this).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        } else {
            LocalDate.parse(this).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        }
    } catch (_: Exception) {
        substringBefore("T")
    }
}

/** Fecha-hora → 07/12/2026 12:00. */
fun String?.fechaHora(): String {
    if (isNullOrBlank()) return "—"
    return try {
        OffsetDateTime.parse(this)
            .toInstant()
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
    } catch (_: Exception) {
        fechaCorta()
    }
}

/** Nombre legible del estado DGII. */
fun String?.estadoDgii(): String = when (this) {
    null -> "Sin estado"
    "enviado" -> "Enviado a la DGII"
    "aceptado" -> "Aceptado"
    "aceptado_obs" -> "Aceptado con observaciones"
    "rechazado" -> "Rechazado"
    else -> replaceFirstChar { it.uppercase() }
}

/** Nombre legible del tipo de e-CF. */
fun String?.nombreTipoEcf(): String = when (this) {
    "31" -> "Crédito Fiscal (31)"
    "32" -> "Consumo (32)"
    "33" -> "Nota de débito (33)"
    "34" -> "Nota de crédito (34)"
    "44" -> "Regímenes especiales (44)"
    "45" -> "Gubernamental (45)"
    else -> this ?: "—"
}
