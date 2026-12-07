package com.example.appfacturacion

import android.app.Application
import com.example.appfacturacion.core.AppGraph

class FacturacionApp : Application() {

    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        graph = AppGraph(this)
    }

    companion object {
        fun graph(app: Application): AppGraph = (app as FacturacionApp).graph
    }
}
