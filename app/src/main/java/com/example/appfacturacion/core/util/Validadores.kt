package com.example.appfacturacion.core.util

/** Validaciones de formularios: devuelven el mensaje de error o `null` si es válido. */
object Validadores {

    fun requerido(valor: String, campo: String): String? =
        if (valor.isBlank()) "El campo $campo es obligatorio." else null

    fun correo(valor: String): String? = when {
        valor.isBlank() -> "El correo es obligatorio."
        !Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(valor.trim()) -> "Escribe un correo válido."
        else -> null
    }

    /** La API exige mínimo 6 caracteres. */
    fun clave(valor: String): String? = when {
        valor.isBlank() -> "La clave es obligatoria."
        valor.length < 6 -> "La clave debe tener al menos 6 caracteres."
        else -> null
    }

    fun clavesCoinciden(a: String, b: String): String? =
        if (a != b) "Las claves no coinciden." else null

    /** RNC del receptor: 9 o 11 dígitos (obligatorio para la factura tipo 31). */
    fun rnc(valor: String, obligatorio: Boolean = true): String? {
        val v = valor.trim()
        if (v.isEmpty()) return if (obligatorio) "El RNC es obligatorio para la factura tipo 31." else null
        return if (!Regex("^\\d{9}$|^(\\d{11})$").matches(v)) "El RNC debe tener 9 u 11 dígitos." else null
    }

    fun numero(valor: String, campo: String, requerido: Boolean = true): String? {
        val v = valor.trim()
        if (v.isEmpty()) return if (requerido) "Indica $campo." else null
        val n = v.replace(",", ".").toDoubleOrNull()
        return when {
            n == null -> "$campo no es un número válido."
            n <= 0 -> "$campo debe ser mayor que 0."
            else -> null
        }
    }

    fun enteroPositivo(valor: String, campo: String): String? {
        val n = valor.toIntOrNull()
        return when {
            valor.isBlank() -> "Indica $campo."
            n == null || n <= 0 -> "$campo debe ser un número mayor que 0."
            else -> null
        }
    }
}
