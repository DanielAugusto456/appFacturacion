package com.example.appfacturacion.data.model

import com.google.gson.annotations.SerializedName

/* ============================ Cuerpos de petición ============================ */

data class RegistroReq(
    @SerializedName("correo") val correo: String,
    @SerializedName("nombre") val nombre: String,
    @SerializedName("apellido") val apellido: String,
    @SerializedName("clave") val clave: String,
)

data class LoginReq(
    @SerializedName("correo") val correo: String,
    @SerializedName("clave") val clave: String,
)

data class ResetReq(
    @SerializedName("correo") val correo: String,
)

data class CambiarClaveReq(
    @SerializedName("actual") val actual: String? = null,
    @SerializedName("nueva") val nueva: String,
)

/** Mi empresa: solo los campos a cambiar (PUT/PATCH parciales). Un `""` lo borra. */
data class EmpresaReq(
    @SerializedName("nombre") val nombre: String? = null,
    @SerializedName("nombre_comercial") val nombreComercial: String? = null,
    @SerializedName("direccion") val direccion: String? = null,
    @SerializedName("telefono") val telefono: String? = null,
    @SerializedName("correo") val correo: String? = null,
    @SerializedName("sitio_web") val sitioWeb: String? = null,
)

data class ClienteReq(
    @SerializedName("nombre") val nombre: String,
    @SerializedName("rnc") val rnc: String? = null,
    @SerializedName("nombre_comercial") val nombreComercial: String? = null,
    @SerializedName("telefono") val telefono: String? = null,
    @SerializedName("correo") val correo: String? = null,
    @SerializedName("direccion") val direccion: String? = null,
    @SerializedName("provincia") val provincia: String? = null,
    @SerializedName("municipio") val municipio: String? = null,
    @SerializedName("latitud") val latitud: Double? = null,
    @SerializedName("longitud") val longitud: Double? = null,
    @SerializedName("notas") val notas: String? = null,
)

data class ProductoReq(
    @SerializedName("nombre") val nombre: String,
    @SerializedName("precio") val precio: Double,
    @SerializedName("codigo") val codigo: String? = null,
    @SerializedName("descripcion") val descripcion: String? = null,
    @SerializedName("categoria") val categoria: String? = null,
    @SerializedName("tasa_itbis") val tasaItbis: Int? = null,
    @SerializedName("unidad_medida") val unidadMedida: Int? = null,
    @SerializedName("bien_servicio") val bienServicio: Int? = null,
    @SerializedName("imagen_url") val imagenUrl: String? = null,
    @SerializedName("activo") val activo: Boolean? = null,
)

/** Línea de factura: producto del catálogo o descripción manual. */
data class ItemReq(
    @SerializedName("producto_id") val productoId: String? = null,
    @SerializedName("descripcion") val descripcion: String? = null,
    @SerializedName("cantidad") val cantidad: Double,
    @SerializedName("precio_unitario") val precioUnitario: Double? = null,
    @SerializedName("tasa_itbis") val tasaItbis: Int? = null,
    @SerializedName("descuento") val descuento: Double? = null,
    @SerializedName("bien_servicio") val bienServicio: Int? = null,
    @SerializedName("unidad_medida") val unidadMedida: Int? = null,
)

data class FacturaReq(
    @SerializedName("tipo_ecf") val tipoEcf: String,
    @SerializedName("items") val items: List<ItemReq>,
    @SerializedName("latitud") val latitud: Double,
    @SerializedName("longitud") val longitud: Double,
    @SerializedName("cliente_id") val clienteId: String? = null,
    @SerializedName("rnc_receptor") val rncReceptor: String? = null,
    @SerializedName("razon_social_receptor") val razonSocialReceptor: String? = null,
    @SerializedName("direccion_receptor") val direccionReceptor: String? = null,
    @SerializedName("tipo_pago") val tipoPago: Int? = null,
    @SerializedName("forma_pago") val formaPago: Int? = null,
    @SerializedName("notas") val notas: String? = null,
    /** Evita duplicados si se reintenta la misma emisión. */
    @SerializedName("uid") val uid: String? = null,
)

data class CalcularReq(
    @SerializedName("tipo_ecf") val tipoEcf: String = "32",
    @SerializedName("items") val items: List<ItemReq>,
    @SerializedName("rnc_receptor") val rncReceptor: String? = null,
    @SerializedName("cliente_id") val clienteId: String? = null,
)

data class NotaReq(
    @SerializedName("codigo_modificacion") val codigoModificacion: Int,
    @SerializedName("motivo") val motivo: String? = null,
    @SerializedName("items") val items: List<ItemReq>? = null,
    @SerializedName("latitud") val latitud: Double,
    @SerializedName("longitud") val longitud: Double,
    @SerializedName("uid") val uid: String? = null,
)

data class CompartirReq(
    @SerializedName("horas") val horas: Int = 24,
)

data class PreguntaReq(
    @SerializedName("titulo") val titulo: String,
    @SerializedName("contenido") val contenido: String,
)

data class RespuestaReq(
    @SerializedName("contenido") val contenido: String,
)

/** Borrador: mismos campos que una factura, todos opcionales (se guarda incompleto). */
data class BorradorNuevoReq(
    @SerializedName("nombre") val nombre: String? = null,
    @SerializedName("tipo_ecf") val tipoEcf: String? = null,
    @SerializedName("cliente_id") val clienteId: String? = null,
    @SerializedName("rnc_receptor") val rncReceptor: String? = null,
    @SerializedName("razon_social_receptor") val razonSocialReceptor: String? = null,
    @SerializedName("direccion_receptor") val direccionReceptor: String? = null,
    @SerializedName("items") val items: List<ItemReq>? = null,
    @SerializedName("latitud") val latitud: Double? = null,
    @SerializedName("longitud") val longitud: Double? = null,
    @SerializedName("tipo_pago") val tipoPago: Int? = null,
    @SerializedName("forma_pago") val formaPago: Int? = null,
    @SerializedName("notas") val notas: String? = null,
)

/** Al emitir un borrador, la ubicación del momento tiene prioridad sobre la guardada. */
data class EmitirBorradorReq(
    @SerializedName("latitud") val latitud: Double? = null,
    @SerializedName("longitud") val longitud: Double? = null,
)
