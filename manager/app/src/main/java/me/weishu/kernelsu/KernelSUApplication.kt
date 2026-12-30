package me.weishu.kernelsu

import android.app.Application
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import okhttp3.OkHttpClient
import java.io.File

lateinit var ksuApp: KernelSUApplication

class KernelSUApplication : Application(), ViewModelStoreOwner {

    // Required by the ported v3.x UI data layer; no startup side effects.
    var okhttpClient: OkHttpClient = OkHttpClient.Builder().build()
    val updateHttpClient: OkHttpClient by lazy {
        okhttpClient.newBuilder().build()
    }
    private val appViewModelStore by lazy { ViewModelStore() }
    override val viewModelStore: ViewModelStore get() = appViewModelStore

    override fun onCreate() {
        super.onCreate()
        ksuApp = this

        val webroot = File(dataDir, "webroot")
        if (!webroot.exists()) {
            webroot.mkdir()
        }
    }
}
