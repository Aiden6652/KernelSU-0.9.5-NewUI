package me.weishu.kernelsu

import android.app.Application
import android.content.pm.ApplicationInfo
import android.system.Os
import android.util.Log
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import okhttp3.OkHttpClient
import java.io.File

lateinit var ksuApp: KernelSUApplication

class KernelSUApplication : Application(), ViewModelStoreOwner {

    companion object {
        fun setEnableOnBackInvokedCallback(appInfo: ApplicationInfo, enable: Boolean) {
            try {
                val method = ApplicationInfo::class.java.getDeclaredMethod(
                    "setEnableOnBackInvokedCallback", Boolean::class.javaPrimitiveType
                )
                method.isAccessible = true
                method.invoke(appInfo, enable)
            } catch (error: ReflectiveOperationException) {
                Log.w("KernelSUApplication", "Could not configure predictive back", error)
            }
        }
    }

    // Required by the ported v3.x UI data layer; no startup side effects.
    var okhttpClient: OkHttpClient = OkHttpClient.Builder().build()
    val updateHttpClient: OkHttpClient by lazy {
        okhttpClient.newBuilder().build()
    }
    private val appViewModelStore by lazy { ViewModelStore() }
    override val viewModelStore: ViewModelStore get() = appViewModelStore

    override fun onCreate() {
        Diag.install(this)
        Diag.step("Application.onCreate before super")
        super.onCreate()
        Diag.step("Application.onCreate after super")
        ksuApp = this

        val webroot = File(dataDir, "webroot")
        if (!webroot.exists()) {
            webroot.mkdir()
        }

        // Provide working env for rust's temp_dir() (libksud.so).
        Os.setenv("TMPDIR", cacheDir.absolutePath, true)
        Diag.step("Application.onCreate done")
    }
}
