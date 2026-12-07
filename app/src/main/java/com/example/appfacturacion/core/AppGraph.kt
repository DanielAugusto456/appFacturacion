package com.example.appfacturacion.core

import android.content.Context
import com.example.appfacturacion.BuildConfig
import com.example.appfacturacion.core.net.AuthInterceptor
import com.example.appfacturacion.core.session.SessionStore
import com.example.appfacturacion.data.api.ApiService
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Contenedor simple de dependencias (sin framework de DI): crea la sesión,
 * el cliente HTTP con el interceptor de autenticación y el servicio de la API.
 */
class AppGraph(context: Context) {

    val session: SessionStore = SessionStore(context.applicationContext)

    val gson: Gson = GsonBuilder().create()

    private val logging = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BODY else HttpLoggingInterceptor.Level.NONE
        // El token no debe aparecer ni siquiera en el log de depuración.
        redactHeader(AuthInterceptor.HEADER)
    }

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(AppConfig.TIMEOUT_SEGUNDOS, TimeUnit.SECONDS)
        .readTimeout(AppConfig.TIMEOUT_SEGUNDOS, TimeUnit.SECONDS)
        .writeTimeout(AppConfig.TIMEOUT_SEGUNDOS, TimeUnit.SECONDS)
        .addInterceptor(AuthInterceptor(session))
        .addInterceptor(logging)
        .build()

    val api: ApiService = Retrofit.Builder()
        .baseUrl(AppConfig.BASE_URL)
        .client(httpClient)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
        .create(ApiService::class.java)
}
