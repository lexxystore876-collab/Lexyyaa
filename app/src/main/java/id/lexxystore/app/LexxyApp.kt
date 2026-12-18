package id.lexxystore.app

import android.app.Application
import id.lexxystore.app.data.AppGraph

class LexxyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppGraph.init(this)
    }
}
