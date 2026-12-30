package me.weishu.kernelsu

import android.content.pm.PackageManager
import android.os.Parcelable
import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable
import me.weishu.kernelsu.Natives.Profile.RootProfileFlag
import me.weishu.kernelsu.ui.util.rootAvailable

/**
 * KernelSU 0.9.5 native interface + compatibility bridge for the new (v3.x) manager UI.
 *
 * The native library (libkernelsu.so) is kept 100% from v0.9.5 so this manager works with
 * 0.9.5 kernels. APIs introduced by newer kernels are emulated / degraded in Kotlin so the
 * latest UI compiles and runs without UnsatisfiedLinkError.
 */
object Natives {
    // minimal supported kernel version
    // 10915: allowlist breaking change, add app profile
    // 10931: app profile struct add 'version' field
    // 10946: add capabilities
    // 10977: change groups_count and groups to avoid overflow write
    // 11071: Fix the issue of failing to set a custom SELinux type.
    const val MINIMAL_SUPPORTED_KERNEL = 10915

    // 11640: Support query working mode, LKM or GKI
    // when MINIMAL_SUPPORTED_KERNEL > 11640, we can remove this constant.
    const val MINIMAL_SUPPORTED_KERNEL_LKM = 11648
    const val KERNEL_SU_DOMAIN = "u:r:su:s0"

    const val ROOT_UID = 0
    const val ROOT_GID = 0

    init {
        System.loadLibrary("kernelsu")
    }

    // become root manager, return true if success. (0.9.5 native)
    external fun becomeManager(pkg: String?): Boolean
    val version: Int
        external get

    // get the uid list of allowed su processes. (0.9.5 native)
    val allowList: IntArray
        external get

    val isSafeMode: Boolean
        external get

    val isLkmMode: Boolean
        external get

    external fun uidShouldUmount(uid: Int): Boolean

    /**
     * Get the profile of the given package.
     * @param key usually the package name
     * @return return null if failed.
     */
    external fun getAppProfile(key: String?, uid: Int): Profile
    external fun setAppProfile(profile: Profile?): Boolean

    private const val NON_ROOT_DEFAULT_PROFILE_KEY = "$"
    private const val NOBODY_UID = 9999

    fun setDefaultUmountModules(umountModules: Boolean): Boolean {
        Profile(
            NON_ROOT_DEFAULT_PROFILE_KEY,
            NOBODY_UID,
            false,
            umountModules = umountModules
        ).let {
            return setAppProfile(it)
        }
    }

    fun isDefaultUmountModules(): Boolean {
        getAppProfile(NON_ROOT_DEFAULT_PROFILE_KEY, NOBODY_UID).let {
            return it.umountModules
        }
    }

    fun requireNewKernel(): Boolean {
        return version < MINIMAL_SUPPORTED_KERNEL
    }

    // ---- Compatibility layer for the new UI (no matching 0.9.5 kernel ioctl) ----

    private var cachedIsManager: Boolean? = null

    val isManager: Boolean
        get() = cachedIsManager ?: runCatching {
            becomeManager(ksuApp.packageName)
        }.getOrDefault(false).also { cachedIsManager = it }

    // 0.9.5 kernels have no KMI/UAPI version; report the kernel version for both so
    // the new UI treats the installed 0.9.5 kernel as fully featured and matched.
    val kernelUAPIVersion: Int get() = version
    val managerUAPIVersion: Int get() = version

    fun isFullFeatured(): Boolean {
        // On 0.9.5, becomeManager() succeeding already proves the kernel accepted this APK's
        // signature and granted manager/root access. Calling rootAvailable() here would eagerly
        // initialize KsuCli's root shells on the Compose main thread and freeze startup.
        return isManager && kernelUAPIVersion == managerUAPIVersion
    }

    val isLkmBundled: Boolean get() = false
    val isLateLoadMode: Boolean get() = false
    val isPrBuild: Boolean get() = false

    private const val COMPAT_PREFS = "ksu_095_compat"

    private fun compatPrefs() =
        ksuApp.getSharedPreferences(COMPAT_PREFS, android.content.Context.MODE_PRIVATE)

    // 0.9.5 has no runtime su toggle ioctl; keep the UI switch state locally.
    fun isSuEnabled(): Boolean = compatPrefs().getBoolean("su_enabled", true)
    fun setSuEnabled(enabled: Boolean): Boolean {
        compatPrefs().edit().putBoolean("su_enabled", enabled).apply()
        return true
    }

    fun isKernelUmountEnabled(): Boolean = isDefaultUmountModules()
    fun setKernelUmountEnabled(enabled: Boolean): Boolean = setDefaultUmountModules(enabled)

    fun isSelinuxHideEnabled(): Boolean = false
    fun setSelinuxHideEnabled(enabled: Boolean): Int = -1 // unsupported on 0.9.5

    fun getUserName(uid: Int): String? {
        return try {
            val pm = ksuApp.packageManager
            val pkgs = pm.getPackagesForUid(uid)
            pkgs?.firstOrNull() ?: pm.getNameForUid(uid) ?: uid.toString()
        } catch (_: PackageManager.NameNotFoundException) {
            uid.toString()
        }
    }

    fun getSuperuserCount(): Int = runCatching { allowList.size }.getOrDefault(0)

    @Keep
    @Immutable
    @Parcelize
    @Serializable
    data class Profile(
        // and there is a default profile for root and non-root
        val name: String,
        // current uid for the package, this is convinent for kernel to check
        // if the package name doesn't match uid, then it should be invalidated.
        val currentUid: Int = 0,

        // if this is true, kernel will grant root permission to this package
        val allowSu: Boolean = false,

        // these are used for root profile
        val rootUseDefault: Boolean = true,
        val rootTemplate: String? = null,
        val uid: Int = ROOT_UID,
        val gid: Int = ROOT_GID,
        val groups: List<Int> = mutableListOf(),
        val capabilities: List<Int> = mutableListOf(),
        val context: String = KERNEL_SU_DOMAIN,
        val namespace: Int = Namespace.INHERITED.ordinal,

        val nonRootUseDefault: Boolean = true,
        val umountModules: Boolean = true,
        var rules: String = "", // this field is save in ksud!!

        val flags: Long = FLAG_KSU_NO_NEW_PRIVS,
    ) : Parcelable {
        @Keep
        enum class RootProfileFlag(val display: String, val desc: Int) {
            NO_NEW_PRIVS(
                "NO_NEW_PRIVS",
                R.string.profile_flags_desc_no_new_privs
            )
        }

        enum class Namespace {
            INHERITED,
            GLOBAL,
            INDIVIDUAL,
        }

        constructor() : this("")
    }

    const val FLAG_KSU_NO_NEW_PRIVS = 1L
}

fun List<RootProfileFlag>.toRawFlags(): Long =
    fold(0L) { acc, flag -> acc.or(1L.shl(flag.ordinal)) }

fun List<RootProfileFlag>.toOrdinalList(): List<Int> =
    map { it.ordinal }

fun Long.toRootProfileFlags(): List<RootProfileFlag> =
    RootProfileFlag.entries.filter { 1L.shl(it.ordinal).and(this) != 0L }.toList()
