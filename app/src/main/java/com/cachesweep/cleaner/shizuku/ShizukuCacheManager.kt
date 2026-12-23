package com.cachesweep.cleaner.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.net.Uri
import android.os.IBinder
import com.cachesweep.cleaner.BuildConfig
import com.cachesweep.cleaner.model.ShizukuStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku
import kotlin.coroutines.resume

class ShizukuCacheManager(private val context: Context) {

    private val _status = MutableStateFlow(computeStatus())
    val status: StateFlow<ShizukuStatus> = _status.asStateFlow()

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshStatus()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        refreshStatus()
    }

    private val permissionResultListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, _ ->
            if (requestCode == SHIZUKU_PERMISSION_REQUEST_CODE) {
                refreshStatus()
            }
        }

    init {
        runCatching {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(permissionResultListener)
        }
        refreshStatus()
    }

    fun refreshStatus(): ShizukuStatus {
        val current = computeStatus()
        _status.value = current
        return current
    }

    private fun computeStatus(): ShizukuStatus {
        val installed = isShizukuInstalled()
        val running = try {
            Shizuku.pingBinder()
        } catch (_: Throwable) {
            false
        }

        if (!running) {
            return if (installed) ShizukuStatus.STOPPED else ShizukuStatus.NOT_INSTALLED
        }

        val granted = try {
            !Shizuku.isPreV11() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) {
            false
        }

        return if (granted) ShizukuStatus.READY else ShizukuStatus.NEEDS_PERMISSION
    }

    fun isShizukuInstalled(): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
            true
        }.getOrDefault(false)
    }

    fun requestPermission(): Boolean {
        return try {
            if (Shizuku.isPreV11() || !Shizuku.pingBinder()) return false
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                refreshStatus()
                return true
            }
            Shizuku.requestPermission(SHIZUKU_PERMISSION_REQUEST_CODE)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun openShizukuOrDownload() {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(launchIntent) }
            return
        }
        val playIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$SHIZUKU_PACKAGE")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/download/")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(playIntent) }
            .onFailure { runCatching { context.startActivity(webIntent) } }
    }

    /**
     * Binds [CacheTrimUserService] inside Shizuku, executes `pm trim-caches`,
     * and cleanly destroys/unbinds the temporary service afterward.
     */
    suspend fun trimAllCaches(): Result<Unit> = withContext(Dispatchers.IO) {
        if (refreshStatus() != ShizukuStatus.READY) {
            return@withContext Result.failure(IllegalStateException("Shizuku is not ready."))
        }

        val args = Shizuku.UserServiceArgs(
            ComponentName(context.packageName, CacheTrimUserService::class.java.name),
        )
            .daemon(false)
            .processNameSuffix("shizuku_trim")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)
            .tag("cache_trim_service")

        var connectionRef: ServiceConnection? = null
        try {
            val service = withTimeoutOrNull(BIND_TIMEOUT_MS) {
                withContext(Dispatchers.Main.immediate) {
                    suspendCancellableCoroutine<ICacheTrimService?> { cont ->
                        val connection = object : ServiceConnection {
                            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                                val stub = if (binder != null && binder.pingBinder()) {
                                    ICacheTrimService.Stub.asInterface(binder)
                                } else {
                                    null
                                }
                                if (cont.isActive) cont.resume(stub)
                            }

                            override fun onServiceDisconnected(name: ComponentName?) {
                                if (cont.isActive) cont.resume(null)
                            }
                        }
                        connectionRef = connection
                        try {
                            Shizuku.bindUserService(args, connection)
                        } catch (_: Throwable) {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                }
            } ?: return@withContext Result.failure(
                IllegalStateException("Timed out connecting to Shizuku service. Open Shizuku and verify it is running."),
            )

            val exitCode = service.trimAllCaches()
            if (exitCode == 0) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Android returned exit code $exitCode while trimming caches."))
            }
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            connectionRef?.let { conn ->
                withContext(NonCancellable + Dispatchers.Main.immediate) {
                    runCatching { Shizuku.unbindUserService(args, conn, true) }
                }
            }
        }
    }

    companion object {
        const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
        private const val SHIZUKU_PERMISSION_REQUEST_CODE = 4202
        private const val BIND_TIMEOUT_MS = 10_000L
    }
}
