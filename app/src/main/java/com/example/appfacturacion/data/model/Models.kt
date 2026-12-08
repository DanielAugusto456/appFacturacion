package com.example.appfacturacion.data.model

import com.google.gson.annotations.SerializedName

/* ================================ Usuarios y sesión ================================ */

data class UsuarioDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("correo") val correo: String? = null,
    @SerializedName("nombre") val nombre: String? = null,
    @SerializedName("apellido") val apellido: String? = null,
    @SerializedName("matricula") val matricula: String? = null,
    @SerializedName("creado") val creado: String? = null,
    @SerializedName("ultimo_login") val ultimoLogin: String? = null,
    @SerializedName("foto_url") val fotoUrl: String? = null,
) {
    val nombreCompleto: String get() = listOfNotNull(nombre, apellido).joinToString(" ").ifBlank { correo ?: "" }
}

data class LoginResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("mensaje") val mensaje: String? = null,
    @SerializedName("token") val token: String? = null,
    @SerializedName("expira") val expira: String? = null,
    @SerializedName("debe_cambiar_clave") val debeCambiarClave: Boolean? = null,
    @SerializedName("usuario") val usuario: UsuarioDto? = null,
)

data class MensajeResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("mensaje") val mensaje: String? = null,
    @SerializedName("cerrado") val cerrado: String? = null,
)

data class UsuarioCreadoResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("mensaje") val mensaje: String? = null,
    @SerializedName("usuario") val usuario: UsuarioDto? = null,
)

data class ResetResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("mensaje") val mensaje: String? = null,
    @SerializedName("clave_temporal") val claveTemporal: String? = null,
)

data class MeResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("usuario") val usuario: UsuarioDto? = null,
)

data class FotoResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("mensaje") val mensaje: String? = null,
    @SerializedName("foto_url") val fotoUrl: String? = null,
    @SerializedName("ancho") val ancho: Int? = null,
    @SerializedName("alto") val alto: Int? = null,
)

/* ================================ Mi empresa ================================ */

/**
 * Lo que se imprime en el encabezado de facturas y proformas.
 *
 * Cuando `configurada` es `false` el servidor imprime el nombre y el correo del
 * usuario, y si no hay logo propio usa el **logo por defecto** (una carita
 * triste): por eso hay que configurar la empresa y subir un logo.
 */
data class MiEmpresaDto(
    @SerializedName("configurada") val configurada: Boolean? = null,
    @SerializedName("nombre") val nombre: String? = null,
    @SerializedName("nombre_comercial") val nombreComercial: String? = null,
    @SerializedName("direccion") val direccion: String? = null,
    @SerializedName("telefono") val telefono: String? = null,
    @SerializedName("correo") val correo: String? = null,
    @SerializedName("sitio_web") val sitioWeb: String? = null,
    /** RNC que se imprime (coincide con el XML firmado y el QR). */
    @SerializedName("rnc_impreso") val rncImpreso: String? = null,
    @SerializedName("logo_url") val logoUrl: String? = null,
    @SerializedName("usa_logo_por_defecto") val usaLogoPorDefecto: Boolean? = null,
    @SerializedName("logo_por_defecto_url") val logoPorDefectoUrl: String? = null,
    @SerializedName("actualizado") val actualizado: String? = null,
    @SerializedName("nota") val nota: String? = null,
)

data class EmpresaResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("empresa") val empresa: MiEmpresaDto? = null,
)

data class EmpresaGuardadaResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("mensaje") val mensaje: String? = null,
    @SerializedName("empresa") val empresa: MiEmpresaDto? = null,
)

data class LogoResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("logo_url") val logoUrl: String? = null,
    @SerializedName("ancho") val ancho: Int? = null,
    @SerializedName("alto") val alto: Int? = null,
    @SerializedName("bytes") val bytes: Int? = null,
    @SerializedName("formato") val formato: String? = null,
)

/* ================================== Clientes ================================== */

data class ClienteDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("rnc") val rnc: String? = null,
    @SerializedName("nombre") val nombre: String? = null,
    @SerializedName("nombre_comercial") val nombreComercial: String? = null,
    @SerializedName("telefono") val telefono: String? = null,
    @SerializedName("correo") val correo: String? = null,
    @SerializedName("direccion") val direccion: String? = null,
    @SerializedName("municipio") val municipio: String? = null,
    @SerializedName("provincia") val provincia: String? = null,
    @SerializedName("latitud") val latitud: Double? = null,
    @SerializedName("longitud") val longitud: Double? = null,
    @SerializedName("notas") val notas: String? = null,
    @SerializedName("creado") val creado: String? = null,
    @SerializedName("actualizado") val actualizado: String? = null,
)

data class ContribuyenteDto(
    @SerializedName("rnc") val rnc: String? = null,
    @SerializedName("nombre") val nombre: String? = null,
    @SerializedName("nombre_comercial") val nombreComercial: String? = null,
    @SerializedName("categoria") val categoria: String? = null,
    @SerializedName("regimen_pagos") val regimenPagos: String? = null,
    @SerializedName("estado") val estado: String? = null,
    @SerializedName("actividad_economica") val actividadEconomica: String? = null,
    @SerializedName("facturador_electronico") val facturadorElectronico: String? = null,
)

data class ContribuyenteResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("contribuyente") val contribuyente: ContribuyenteDto? = null,
)

data class ClienteResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("mensaje") val mensaje: String? = null,
    @SerializedName("cliente") val cliente: ClienteDto? = null,
)

data class ListaClientesResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("total") val total: Int? = null,
    @SerializedName("pagina") val pagina: Int? = null,
    @SerializedName("por_pagina") val porPagina: Int? = null,
    @SerializedName("clientes") val clientes: List<ClienteDto>? = null,
)

/* ================================== Productos ================================== */

data class ProductoDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("codigo") val codigo: String? = null,
    @SerializedName("nombre") val nombre: String? = null,
    @SerializedName("descripcion") val descripcion: String? = null,
    @SerializedName("categoria") val categoria: String? = null,
    @SerializedName("precio") val precio: Double? = null,
    @SerializedName("tasa_itbis") val tasaItbis: Int? = null,
    @SerializedName("precio_con_itbis") val precioConItbis: Double? = null,
    @SerializedName("unidad_medida") val unidadMedida: Int? = null,
    @SerializedName("unidad_nombre") val unidadNombre: String? = null,
    @SerializedName("bien_servicio") val bienServicio: Int? = null,
    @SerializedName("tipo") val tipo: String? = null,
    @SerializedName("bien_servicio_nombre") val bienServicioNombre: String? = null,
    @SerializedName("imagen_url") val imagenUrl: String? = null,
    @SerializedName("activo") val activo: Boolean? = null,
    @SerializedName("creado") val creado: String? = null,
    @SerializedName("actualizado") val actualizado: String? = null,
)

data class ProductoResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("mensaje") val mensaje: String? = null,
    @SerializedName("producto") val producto: ProductoDto? = null,
)

data class ListaProductosResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("total") val total: Int? = null,
    @SerializedName("pagina") val pagina: Int? = null,
    @SerializedName("por_pagina") val porPagina: Int? = null,
    @SerializedName("categorias") val categorias: List<String>? = null,
    @SerializedName("productos") val productos: List<ProductoDto>? = null,
)

/* ================================== Facturas ================================== */

data class ItemFacturaDto(
    @SerializedName("linea") val linea: Int? = null,
    @SerializedName("producto_id") val productoId: String? = null,
    @SerializedName("descripcion") val descripcion: String? = null,
    @SerializedName("cantidad") val cantidad: Double? = null,
    @SerializedName("precio_unitario") val precioUnitario: Double? = null,
    @SerializedName("descuento") val descuento: Double? = null,
    @SerializedName("tasa_itbis") val tasaItbis: Int? = null,
    @SerializedName("itbis") val itbis: Double? = null,
    @SerializedName("subtotal") val subtotal: Double? = null,
)

data class ReceptorDto(
    @SerializedName("rnc") val rnc: String? = null,
    @SerializedName("razon_social") val razonSocial: String? = null,
    @SerializedName("direccion") val direccion: String? = null,
)

data class UbicacionDto(
    @SerializedName("latitud") val latitud: Double? = null,
    @SerializedName("longitud") val longitud: Double? = null,
)

data class NotaRelacionadaDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("tipo_ecf") val tipoEcf: String? = null,
    @SerializedName("ncf") val ncf: String? = null,
    @SerializedName("total") val total: Double? = null,
    @SerializedName("estado_dgii") val estadoDgii: String? = null,
)

data class AdjuntoDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("categoria") val categoria: String? = null,
    @SerializedName("descripcion") val descripcion: String? = null,
    @SerializedName("url") val url: String? = null,
    @SerializedName("mime") val mime: String? = null,
    @SerializedName("tamano") val tamano: Long? = null,
    @SerializedName("ancho") val ancho: Int? = null,
    @SerializedName("alto") val alto: Int? = null,
    @SerializedName("creado") val creado: String? = null,
)

data class FacturaDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("uid") val uid: String? = null,
    @SerializedName("tipo_ecf") val tipoEcf: String? = null,
    @SerializedName("tipo_nombre") val tipoNombre: String? = null,
    @SerializedName("ncf") val ncf: String? = null,
    @SerializedName("fecha_emision") val fechaEmision: String? = null,
    @SerializedName("receptor") val receptor: ReceptorDto? = null,
    @SerializedName("subtotal") val subtotal: Double? = null,
    @SerializedName("total_itbis") val totalItbis: Double? = null,
    @SerializedName("total") val total: Double? = null,
    @SerializedName("estado_dgii") val estadoDgii: String? = null,
    @SerializedName("track_id") val trackId: String? = null,
    @SerializedName("mensaje_dgii") val mensajeDgii: String? = null,
    @SerializedName("ubicacion") val ubicacion: UbicacionDto? = null,
    @SerializedName("qr_url") val qrUrl: String? = null,
    @SerializedName("anulada") val anulada: Boolean? = null,
    @SerializedName("saldo") val saldo: Double? = null,
    @SerializedName("notas_relacionadas") val notasRelacionadas: List<NotaRelacionadaDto>? = null,
    @SerializedName("adjuntos") val adjuntos: List<AdjuntoDto>? = null,
    @SerializedName("pdf_url") val pdfUrl: String? = null,
    @SerializedName("creado") val creado: String? = null,
    @SerializedName("items") val items: List<ItemFacturaDto>? = null,
)

data class FacturaResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("mensaje") val mensaje: String? = null,
    @SerializedName("factura") val factura: FacturaDto? = null,
)

data class ListaFacturasResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("total") val total: Int? = null,
    @SerializedName("pagina") val pagina: Int? = null,
    @SerializedName("facturas") val facturas: List<FacturaDto>? = null,
)

data class EstadoDgiiResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("ncf") val ncf: String? = null,
    @SerializedName("track_id") val trackId: String? = null,
    @SerializedName("estado_dgii") val estadoDgii: String? = null,
    @SerializedName("nombre_estado") val nombreEstado: String? = null,
    @SerializedName("cambio") val cambio: Boolean? = null,
    @SerializedName("es_final") val esFinal: Boolean? = null,
    @SerializedName("mensaje_dgii") val mensajeDgii: String? = null,
    @SerializedName("consultado_en") val consultadoEn: String? = null,
    @SerializedName("sugerencia") val sugerencia: String? = null,
)

data class CalcularDto(
    @SerializedName("tipo_ecf") val tipoEcf: String? = null,
    @SerializedName("cantidad_items") val cantidadItems: Int? = null,
    @SerializedName("descuentos") val descuentos: Double? = null,
    @SerializedName("gravado_18") val gravado18: Double? = null,
    @SerializedName("gravado_16") val gravado16: Double? = null,
    @SerializedName("exento") val exento: Double? = null,
    @SerializedName("subtotal") val subtotal: Double? = null,
    @SerializedName("itbis_18") val itbis18: Double? = null,
    @SerializedName("itbis_16") val itbis16: Double? = null,
    @SerializedName("total_itbis") val totalItbis: Double? = null,
    @SerializedName("total") val total: Double? = null,
    @SerializedName("envio_dgii") val envioDgii: String? = null,
    @SerializedName("valida_para_emitir") val validaParaEmitir: Boolean? = null,
    @SerializedName("avisos") val avisos: List<String>? = null,
)

data class CalcularResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("calculo") val calculo: CalcularDto? = null,
)

data class CompartirResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("url") val url: String? = null,
    @SerializedName("expira") val expira: String? = null,
    @SerializedName("horas") val horas: Int? = null,
    @SerializedName("whatsapp_url") val whatsappUrl: String? = null,
    @SerializedName("mailto_url") val mailtoUrl: String? = null,
)

data class AdjuntosResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("factura_id") val facturaId: String? = null,
    @SerializedName("ncf") val ncf: String? = null,
    @SerializedName("adjuntos") val adjuntos: List<AdjuntoDto>? = null,
)

data class AdjuntoResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("mensaje") val mensaje: String? = null,
    @SerializedName("adjunto") val adjunto: AdjuntoDto? = null,
)

data class NotaResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("mensaje") val mensaje: String? = null,
    @SerializedName("nota") val nota: FacturaDto? = null,
    @SerializedName("factura_original") val facturaOriginal: FacturaDto? = null,
)

/* ================================== Dashboard ================================== */

data class ResumenDto(
    @SerializedName("facturas") val facturas: Int? = null,
    @SerializedName("total") val total: Double? = null,
    @SerializedName("itbis") val itbis: Double? = null,
    @SerializedName("promedio") val promedio: Double? = null,
    @SerializedName("factura_mayor") val facturaMayor: Double? = null,
    @SerializedName("clientes") val clientes: Int? = null,
    @SerializedName("productos") val productos: Int? = null,
    @SerializedName("borradores") val borradores: Int? = null,
)

data class SerieDto(
    @SerializedName("periodo") val periodo: String? = null,
    @SerializedName("cantidad") val cantidad: Int? = null,
    @SerializedName("total") val total: Double? = null,
    @SerializedName("itbis") val itbis: Double? = null,
)

data class TotalTipoDto(
    @SerializedName("tipo_ecf") val tipoEcf: String? = null,
    @SerializedName("nombre") val nombre: String? = null,
    @SerializedName("cantidad") val cantidad: Int? = null,
    @SerializedName("total") val total: Double? = null,
    @SerializedName("itbis") val itbis: Double? = null,
)

data class TopClienteDto(
    @SerializedName("rnc") val rnc: String? = null,
    @SerializedName("nombre") val nombre: String? = null,
    @SerializedName("cantidad") val cantidad: Int? = null,
    @SerializedName("total") val total: Double? = null,
)

data class EstadisticasResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("resumen") val resumen: ResumenDto? = null,
    @SerializedName("por_estado") val porEstado: Map<String, Int>? = null,
    @SerializedName("por_tipo") val porTipo: List<TotalTipoDto>? = null,
    @SerializedName("por_dia") val porDia: List<SerieDto>? = null,
    @SerializedName("por_mes") val porMes: List<SerieDto>? = null,
    @SerializedName("top_clientes") val topClientes: List<TopClienteDto>? = null,
)

/* ================================== Catálogos ================================== */

data class CatalogoItemDto(
    @SerializedName("codigo") val codigo: String? = null,
    @SerializedName("nombre") val nombre: String? = null,
)

data class CatalogoResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("catalogo") val catalogo: String? = null,
    @SerializedName("total") val total: Int? = null,
    @SerializedName("items") val items: List<CatalogoItemDto>? = null,
)

/* ================================ Comunidad ================================= */

data class NoticiaDto(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("titulo") val titulo: String? = null,
    @SerializedName("descripcion") val descripcion: String? = null,
    @SerializedName("contenido") val contenido: String? = null,
    @SerializedName("imagen") val imagen: String? = null,
    @SerializedName("fecha") val fecha: String? = null,
    @SerializedName("url") val url: String? = null,
)

data class ListaNoticiasResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("total") val total: Int? = null,
    @SerializedName("pagina") val pagina: Int? = null,
    @SerializedName("noticias") val noticias: List<NoticiaDto>? = null,
)

data class NoticiaResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("noticia") val noticia: NoticiaDto? = null,
)

data class VideoDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("nombre") val nombre: String? = null,
    @SerializedName("codigo_youtube") val codigoYoutube: String? = null,
    @SerializedName("url") val url: String? = null,
    @SerializedName("embed") val embed: String? = null,
    @SerializedName("miniatura") val miniatura: String? = null,
)

data class VideosResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("videos") val videos: List<VideoDto>? = null,
)

data class RespuestaDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("contenido") val contenido: String? = null,
    @SerializedName("autor") val autor: String? = null,
    @SerializedName("matricula") val matricula: String? = null,
    @SerializedName("usuario_id") val usuarioId: String? = null,
    @SerializedName("autor_foto_url") val autorFotoUrl: String? = null,
    @SerializedName("creado") val creado: String? = null,
)

data class PreguntaDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("titulo") val titulo: String? = null,
    @SerializedName("contenido") val contenido: String? = null,
    @SerializedName("autor") val autor: String? = null,
    @SerializedName("autor_foto_url") val autorFotoUrl: String? = null,
    @SerializedName("matricula") val matricula: String? = null,
    @SerializedName("usuario_id") val usuarioId: String? = null,
    @SerializedName("total_respuestas") val totalRespuestas: Int? = null,
    @SerializedName("creado") val creado: String? = null,
    @SerializedName("respuestas") val respuestas: List<RespuestaDto>? = null,
)

data class ListaPreguntasResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("total") val total: Int? = null,
    @SerializedName("preguntas") val preguntas: List<PreguntaDto>? = null,
)

data class PreguntaResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("pregunta") val pregunta: PreguntaDto? = null,
)

data class PreguntaCreadaResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("mensaje") val mensaje: String? = null,
    @SerializedName("pregunta") val pregunta: PreguntaDto? = null,
)

data class RespuestaCreadaResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("mensaje") val mensaje: String? = null,
    @SerializedName("respuesta") val respuesta: RespuestaDto? = null,
)

/* ================================ Borradores ================================ */

data class BorradorDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("nombre") val nombre: String? = null,
    @SerializedName("tipo_ecf") val tipoEcf: String? = null,
    @SerializedName("cliente_id") val clienteId: String? = null,
    @SerializedName("rnc_receptor") val rncReceptor: String? = null,
    @SerializedName("razon_social_receptor") val razonSocialReceptor: String? = null,
    @SerializedName("direccion_receptor") val direccionReceptor: String? = null,
    @SerializedName("items") val items: List<ItemFacturaDto>? = null,
    @SerializedName("latitud") val latitud: Double? = null,
    @SerializedName("longitud") val longitud: Double? = null,
    @SerializedName("tipo_pago") val tipoPago: Int? = null,
    @SerializedName("forma_pago") val formaPago: Int? = null,
    @SerializedName("notas") val notas: String? = null,
    @SerializedName("total") val total: Double? = null,
    @SerializedName("calculo") val calculo: CalcularDto? = null,
    /** true si tiene tipo e-CF y items válidos (listo para emitir). */
    @SerializedName("completo") val completo: Boolean? = null,
    @SerializedName("error_calculo") val errorCalculo: String? = null,
    @SerializedName("creado") val creado: String? = null,
    @SerializedName("actualizado") val actualizado: String? = null,
)

data class ListaBorradoresResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("total") val total: Int? = null,
    @SerializedName("pagina") val pagina: Int? = null,
    @SerializedName("por_pagina") val porPagina: Int? = null,
    @SerializedName("borradores") val borradores: List<BorradorDto>? = null,
)

data class BorradorResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("mensaje") val mensaje: String? = null,
    @SerializedName("borrador") val borrador: BorradorDto? = null,
)

/* ================================== Tasas ================================== */

data class TasaDto(
    @SerializedName("moneda") val moneda: String? = null,
    @SerializedName("nombre") val nombre: String? = null,
    @SerializedName("dop_por_unidad") val dopPorUnidad: Double? = null,
    @SerializedName("unidad_por_dop") val unidadPorDop: Double? = null,
)

data class ConversionDto(
    @SerializedName("monto") val monto: Double? = null,
    @SerializedName("de") val de: String? = null,
    @SerializedName("a") val a: String? = null,
    @SerializedName("resultado") val resultado: Double? = null,
    @SerializedName("tasa") val tasa: Double? = null,
)

data class TasasResponse(
    @SerializedName("ok") val ok: Boolean? = null,
    @SerializedName("base") val base: String? = null,
    @SerializedName("actualizado") val actualizado: String? = null,
    @SerializedName("fuente") val fuente: String? = null,
    @SerializedName("tasas") val tasas: List<TasaDto>? = null,
    @SerializedName("conversion") val conversion: ConversionDto? = null,
)
