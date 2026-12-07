package com.example.appfacturacion.core.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Archivos temporales: fotos de cámara/galería, imágenes para subir a la API
 * y PDFs para abrir o compartir.
 */
object Archivos {

    private const val AUTORIDAD_SUFIJO = ".fileprovider"

    fun carpetaImagenes(context: Context): File =
        File(context.cacheDir, "imagenes").apply { mkdirs() }

    /** Archivo nuevo (vacío) donde la cámara escribe la foto. */
    fun nuevaImagen(context: Context): File {
        val nombre = "foto_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.jpg"
        return File(carpetaImagenes(context), nombre)
    }

    fun uriDe(context: Context, archivo: File): Uri =
        FileProvider.getUriForFile(context, context.packageName + AUTORIDAD_SUFIJO, archivo)

    /**
     * Reduce y comprime una imagen para subirla (la API admite máx. 6 MB).
     * @param maxLado lado máximo en píxeles.
     */
    fun comprimir(archivo: File, maxLado: Int = 1600, calidad: Int = 85): ByteArray =
        comprimirBytes(archivo.readBytes(), maxLado, calidad)

    fun comprimirBytes(bytes: ByteArray, maxLado: Int = 1600, calidad: Int = 85): ByteArray {
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, limites)
        var factor = 1
        while (limites.outWidth / (factor * 2) >= maxLado && limites.outHeight / (factor * 2) >= maxLado) {
            factor *= 2
        }
        val opciones = BitmapFactory.Options().apply { inSampleSize = factor }
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opciones) ?: return bytes
        val escalado = if (bitmap.width > maxLado || bitmap.height > maxLado) {
            val escala = maxLado.toFloat() / maxOf(bitmap.width, bitmap.height)
            Bitmap.createScaledBitmap(bitmap, (bitmap.width * escala).toInt(), (bitmap.height * escala).toInt(), true)
        } else {
            bitmap
        }
        val salida = ByteArrayOutputStream()
        escalado.compress(Bitmap.CompressFormat.JPEG, calidad, salida)
        if (escalado !== bitmap) escalado.recycle()
        bitmap.recycle()
        return salida.toByteArray()
    }

    /** Parte multipart de un archivo de imagen ya comprimido. */
    fun parteImagen(nombreCampo: String, nombreArchivo: String, bytes: ByteArray): MultipartBody.Part {
        val cuerpo = bytes.toRequestBody("image/*".toMediaType())
        return MultipartBody.Part.createFormData(nombreCampo, nombreArchivo, cuerpo)
    }

    /** Parte multipart de un campo de texto. */
    fun parteTexto(nombreCampo: String, valor: String): MultipartBody.Part =
        MultipartBody.Part.createFormData(nombreCampo, valor)

    fun extensionDe(nombre: String): String = nombre.substringAfterLast('.', "pdf").lowercase()

    /** Guarda bytes (p. ej. el PDF de una factura) en el caché y devuelve el archivo. */
    fun guardar(context: Context, carpeta: String, nombre: String, bytes: ByteArray): File {
        val dir = File(context.cacheDir, carpeta).apply { mkdirs() }
        val archivo = File(dir, nombre)
        archivo.writeBytes(bytes)
        return archivo
    }

    /** Abre un archivo con la app del sistema (PDF, imagen…). */
    fun abrir(context: Context, archivo: File, tipoMime: String? = null) {
        val mime = tipoMime ?: MimeTypeMap.getSingleton()
            .getMimeTypeFromExtension(archivo.extension.lowercase())
            ?: "*/*"
        val uri = uriDe(context, archivo)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Abrir con"))
    }

    /** Compartir archivo (WhatsApp, correo, etc.) con el contenido provisto. */
    fun compartir(context: Context, archivo: File, asunto: String, texto: String? = null) {
        val uri = uriDe(context, archivo)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, asunto)
            texto?.let { putExtra(Intent.EXTRA_TEXT, it) }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Compartir factura"))
    }

    /** Compartir solo texto (link público de la factura). */
    fun compartirTexto(context: Context, texto: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, texto)
        }
        context.startActivity(Intent.createChooser(intent, "Compartir"))
    }
}
