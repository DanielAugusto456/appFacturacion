package com.example.appfacturacion.data.api

import com.example.appfacturacion.data.model.*
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*

/**
 * Todos los endpoints de la API de facturación (https://factura.ia3x.com/apix).
 * El header `Authorization` lo agrega [com.example.appfacturacion.core.net.AuthInterceptor]:
 * la matrícula antes del login, el token después (sin "Bearer").
 *
 * Cada llamada queda registrada en la bitácora del portal del estudiante
 * ("Llamadas al API").
 */
interface ApiService {

    /* ========================= Usuarios y sesión ========================= */

    @POST("usuarios")
    suspend fun crearUsuario(@Body req: RegistroReq): Response<UsuarioCreadoResponse>

    @POST("auth/login")
    suspend fun login(@Body req: LoginReq): Response<LoginResponse>

    @POST("auth/reset")
    suspend fun resetearClave(@Body req: ResetReq): Response<ResetResponse>

    @GET("auth/me")
    suspend fun yo(): Response<MeResponse>

    @POST("auth/cambiar-clave")
    suspend fun cambiarClave(@Body req: CambiarClaveReq): Response<MensajeResponse>

    @POST("auth/logout")
    suspend fun logout(): Response<MensajeResponse>

    @Multipart
    @POST("auth/me/foto")
    suspend fun subirFotoPerfil(@Part foto: MultipartBody.Part): Response<FotoResponse>

    @DELETE("auth/me/foto")
    suspend fun eliminarFotoPerfil(): Response<MensajeResponse>

    /* ============================ Clientes ============================ */

    @GET("clientes")
    suspend fun clientes(
        @Query("q") q: String? = null,
        @Query("pagina") pagina: Int = 1,
        @Query("por_pagina") porPagina: Int = 50,
        @Query("orden") orden: String? = null,
    ): Response<ListaClientesResponse>

    @POST("clientes")
    suspend fun crearCliente(@Body req: ClienteReq): Response<ClienteResponse>

    @GET("clientes/{id}")
    suspend fun cliente(@Path("id") id: String): Response<ClienteResponse>

    @PUT("clientes/{id}")
    suspend fun actualizarCliente(@Path("id") id: String, @Body req: ClienteReq): Response<ClienteResponse>

    @DELETE("clientes/{id}")
    suspend fun eliminarCliente(@Path("id") id: String): Response<MensajeResponse>

    /* =========================== Productos =========================== */

    @GET("productos")
    suspend fun productos(
        @Query("q") q: String? = null,
        @Query("categoria") categoria: String? = null,
        @Query("tipo") tipo: String? = null,
        @Query("pagina") pagina: Int = 1,
        @Query("por_pagina") porPagina: Int = 50,
        @Query("orden") orden: String? = null,
    ): Response<ListaProductosResponse>

    @POST("productos")
    suspend fun crearProducto(@Body req: ProductoReq): Response<ProductoResponse>

    @GET("productos/{id}")
    suspend fun producto(@Path("id") id: String): Response<ProductoResponse>

    @PUT("productos/{id}")
    suspend fun actualizarProducto(@Path("id") id: String, @Body req: ProductoReq): Response<ProductoResponse>

    @DELETE("productos/{id}")
    suspend fun eliminarProducto(@Path("id") id: String): Response<MensajeResponse>

    /* ============================ Facturas ============================ */

    @POST("facturas")
    suspend fun emitirFactura(@Body req: FacturaReq): Response<FacturaResponse>

    @GET("facturas")
    suspend fun facturas(
        @Query("tipo_ecf") tipoEcf: String? = null,
        @Query("pagina") pagina: Int = 1,
        @Query("por_pagina") porPagina: Int = 20,
    ): Response<ListaFacturasResponse>

    @GET("facturas/{id}")
    suspend fun factura(@Path("id") id: String): Response<FacturaResponse>

    @GET("facturas/{id}/pdf")
    suspend fun facturaPdf(@Path("id") id: String): Response<ResponseBody>

    @POST("facturas/calcular")
    suspend fun calcular(@Body req: CalcularReq): Response<CalcularResponse>

    @GET("facturas/{id}/estado")
    suspend fun estadoFactura(@Path("id") id: String): Response<EstadoDgiiResponse>

    @POST("facturas/{id}/nota-credito")
    suspend fun notaCredito(@Path("id") id: String, @Body req: NotaReq): Response<NotaResponse>

    @GET("facturas/{id}/adjuntos")
    suspend fun adjuntos(@Path("id") id: String): Response<AdjuntosResponse>

    // Los nombres de los campos van en Archivos.parteImagen/parteTexto (createFormData).
    // Retrofit prohíbe poner nombre en @Part cuando el tipo ya es MultipartBody.Part:
    // lo haría fallar antes de enviar la petición.
    @Multipart
    @POST("facturas/{id}/adjuntos")
    suspend fun subirAdjunto(
        @Path("id") id: String,
        @Part archivo: MultipartBody.Part,
        @Part categoria: MultipartBody.Part,
        @Part descripcion: MultipartBody.Part?,
    ): Response<AdjuntoResponse>

    @DELETE("facturas/{id}/adjuntos/{adjuntoId}")
    suspend fun eliminarAdjunto(
        @Path("id") id: String,
        @Path("adjuntoId") adjuntoId: String,
    ): Response<MensajeResponse>

    @POST("facturas/{id}/compartir")
    suspend fun compartirFactura(@Path("id") id: String, @Body req: CompartirReq = CompartirReq()): Response<CompartirResponse>

    /* ============================ Borradores ============================ */

    @GET("borradores")
    suspend fun borradores(
        @Query("pagina") pagina: Int = 1,
        @Query("por_pagina") porPagina: Int = 20,
    ): Response<ListaBorradoresResponse>

    @POST("borradores")
    suspend fun crearBorrador(@Body req: BorradorNuevoReq): Response<BorradorResponse>

    @GET("borradores/{id}")
    suspend fun borrador(@Path("id") id: String): Response<BorradorResponse>

    @PUT("borradores/{id}")
    suspend fun actualizarBorrador(@Path("id") id: String, @Body req: BorradorNuevoReq): Response<BorradorResponse>

    @DELETE("borradores/{id}")
    suspend fun eliminarBorrador(@Path("id") id: String): Response<MensajeResponse>

    /** Emite el borrador como factura; si DGII lo rechaza, el borrador se conserva. */
    @POST("borradores/{id}/emitir")
    suspend fun emitirBorrador(
        @Path("id") id: String,
        @Body req: EmitirBorradorReq = EmitirBorradorReq(),
    ): Response<FacturaResponse>

    /** PDF de proforma (sin valor fiscal) del borrador. */
    @GET("borradores/{id}/pdf")
    suspend fun borradorPdf(@Path("id") id: String): Response<ResponseBody>

    /* =========================== Dashboard =========================== */

    @GET("estadisticas")
    suspend fun estadisticas(
        @Query("desde") desde: String? = null,
        @Query("hasta") hasta: String? = null,
    ): Response<EstadisticasResponse>

    /* =========================== Mi empresa =========================== */

    /** Lo que se imprime en las facturas y proformas (logo incluido). */
    @GET("empresa")
    suspend fun miEmpresa(): Response<EmpresaResponse>

    /** Guarda los datos de la empresa (parcial: solo cambia lo que se envía). */
    @PUT("empresa")
    suspend fun guardarEmpresa(@Body req: EmpresaReq): Response<EmpresaGuardadaResponse>

    /**
     * Sube el logo que se imprime en el encabezado. Sin logo propio el servidor
     * usa el por defecto (una carita triste), así que esta llamada es la que
     * elimina esa carita de los PDF.
     */
    @Multipart
    @POST("empresa/logo")
    suspend fun subirLogoEmpresa(@Part logo: MultipartBody.Part): Response<LogoResponse>

    /** Quita el logo propio y vuelve al logo por defecto. */
    @DELETE("empresa/logo")
    suspend fun eliminarLogoEmpresa(): Response<MensajeResponse>

    /** Restablece los datos de la empresa (el logo se conserva). */
    @DELETE("empresa")
    suspend fun restablecerEmpresa(): Response<MensajeResponse>

    /* ====================== Catálogos y consultas ====================== */

    @GET("catalogos/{nombre}")
    suspend fun catalogo(
        @Path("nombre") nombre: String,
        @Query("provincia") provincia: String? = null,
    ): Response<CatalogoResponse>

    /** Tasas de cambio referenciales contra el peso dominicano (con conversión opcional). */
    @GET("tasas")
    suspend fun tasas(
        @Query("monto") monto: Double? = null,
        @Query("de") de: String? = null,
        @Query("a") a: String? = null,
    ): Response<TasasResponse>

    @GET("rnc/{rnc}")
    suspend fun consultarRnc(@Path("rnc") rnc: String): Response<ContribuyenteResponse>

    /* ===================== Noticias, videos y foro ===================== */

    @GET("noticias")
    suspend fun noticias(
        @Query("pagina") pagina: Int = 1,
        @Query("por_pagina") porPagina: Int = 10,
    ): Response<ListaNoticiasResponse>

    @GET("noticias/{id}")
    suspend fun noticia(@Path("id") id: Int): Response<NoticiaResponse>

    @GET("videos")
    suspend fun videos(): Response<VideosResponse>

    @GET("foro/preguntas")
    suspend fun preguntas(
        @Query("buscar") buscar: String? = null,
        @Query("alcance") alcance: String? = null,
        @Query("pagina") pagina: Int = 1,
    ): Response<ListaPreguntasResponse>

    @GET("foro/preguntas/{id}")
    suspend fun pregunta(@Path("id") id: String): Response<PreguntaResponse>

    @POST("foro/preguntas")
    suspend fun crearPregunta(@Body req: PreguntaReq): Response<PreguntaCreadaResponse>

    @POST("foro/preguntas/{id}/respuestas")
    suspend fun responderPregunta(@Path("id") id: String, @Body req: RespuestaReq): Response<RespuestaCreadaResponse>
}
