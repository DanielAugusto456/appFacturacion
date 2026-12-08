package com.example.appfacturacion.ui.navegacion

/** Rutas de navegación de la app. */
object Rutas {
    // Flujo de sesión
    const val LOGIN = "login"
    const val REGISTRO = "registro"
    const val RECUPERAR = "recuperar"
    const val CAMBIAR_CLAVE = "cambiar_clave"

    // App autenticada
    const val PRINCIPAL = "principal"
    const val PERFIL = "perfil"
    const val EMPRESA = "empresa"
    const val EMITIR = "emitir"
    const val EMITIR_BORRADOR = "emitir_borrador/{borradorId}"
    const val FACTURA = "factura/{id}"
    const val NOTA_CREDITO = "nota_credito/{id}"
    const val CLIENTE = "cliente/{id}"
    const val PRODUCTO = "producto/{id}"
    const val NOTICIA = "noticia/{id}"
    const val PREGUNTA = "pregunta/{id}"

    fun factura(id: String) = "factura/$id"
    fun emitirBorrador(borradorId: String) = "emitir_borrador/$borradorId"
    fun notaCredito(id: String) = "nota_credito/$id"
    fun cliente(id: String?) = "cliente/${id ?: NUEVO}"
    fun producto(id: String?) = "producto/${id ?: NUEVO}"
    fun noticia(id: Int) = "noticia/$id"
    fun pregunta(id: String?) = "pregunta/${id ?: NUEVA}"

    const val NUEVO = "nuevo"
    const val NUEVA = "nueva"
}

/** Pestañas de la pantalla principal (barra inferior). */
object Pestanas {
    const val DASHBOARD = "pestana_dashboard"
    const val FACTURAS = "pestana_facturas"
    const val CLIENTES = "pestana_clientes"
    const val PRODUCTOS = "pestana_productos"
    const val COMUNIDAD = "pestana_comunidad"
}
