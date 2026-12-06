package com.example

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.example.data.FocusSettingsRepository

class AppLauncherActivity : Activity() {
    companion object {
        const val EXTRA_PACKAGE_NAME = "EXTRA_PACKAGE_NAME"
        const val EXTRA_APP_LABEL = "EXTRA_APP_LABEL"
        private const val COLD_START_TRAMPOLINE_WINDOW_MS = 4_000L
        private const val NORMAL_COLD_START_WINDOW_MS = 2_500L
    }

    private var hasPaused = false
    private var launchStartedAtMs = 0L
    private var launchedPackageName: String = ""
    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingMaximizeRunnable: Runnable? = null

    private fun cancelPendingMaximize() {
        pendingMaximizeRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingMaximizeRunnable = null
    }

    private fun maximizeAndCloseNow() {
        cancelPendingMaximize()
        if (isFinishing || isDestroyed) return
        sendLockAction("MAXIMIZE")
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    private fun sendLockAction(actionName: String) {
        if (!LockService.isRunning) return
        runCatching {
            startService(Intent(this, LockService::class.java).apply { action = actionName })
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sendLockAction("MINIMIZE")
        hasPaused = false
        cancelPendingMaximize()
        launchTarget(intent)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        sendLockAction("MINIMIZE")
        hasPaused = false
        cancelPendingMaximize()
        launchTarget(intent)
    }

    private fun launchTarget(intent: Intent?) {
        val packageName = intent?.getStringExtra(EXTRA_PACKAGE_NAME).orEmpty()
        val label = intent?.getStringExtra(EXTRA_APP_LABEL).orEmpty().ifBlank { "App" }
        launchedPackageName = packageName

        var launched = false
        if (packageName.isNotBlank()) {
            val launchIntent = resolveAppLaunchIntent(packageName)
            if (launchIntent != null) {
                try {
                    launchIntent.addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
                    )
                    launchStartedAtMs = System.currentTimeMillis()
                    startActivity(launchIntent)
                    launched = true
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        if (!launched) {
            Toast.makeText(this, "$label could not be launched", Toast.LENGTH_SHORT).show()
            sendLockAction("MAXIMIZE")
            finish()
        }
    }

    private fun resolveAppLaunchIntent(packageName: String): Intent? {
        packageManager.getLaunchIntentForPackage(packageName)?.let { return it }

        return try {
            val mainIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                setPackage(packageName)
            }
            val resolved = packageManager.queryIntentActivities(mainIntent, 0).firstOrNull()
            val activityInfo = resolved?.activityInfo
            if (activityInfo != null) {
                Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    component = ComponentName(activityInfo.packageName, activityInfo.name)
                }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    override fun onPause() {
        super.onPause()
        hasPaused = true
        // Another activity (e.g. cold-started host such as Gemini -> Google App) came to foreground.
        cancelPendingMaximize()
    }

    override fun onResume() {
        super.onResume()
        if (!hasPaused || launchStartedAtMs <= 0L) return
        val elapsed = System.currentTimeMillis() - launchStartedAtMs
        if (elapsed <= 150L) return

        val isTrampolinePkg = launchedPackageName in FocusSettingsRepository.TRAMPOLINE_COLD_START_PACKAGES
        val coldWindowMs = if (isTrampolinePkg) COLD_START_TRAMPOLINE_WINDOW_MS else NORMAL_COLD_START_WINDOW_MS

        if (elapsed > coldWindowMs) {
            maximizeAndCloseNow()
            return
        }

        // During cold-start trampoline handoffs (e.g. Gemini stub finishing while Google App host cold-boots),
        // defer MAXIMIZE briefly so the target host pauses us instead of prematurely snapping back to Lock.
        cancelPendingMaximize()
        val confirmDelayMs = if (isTrampolinePkg) 850L else 600L
        val runnable = Runnable { maximizeAndCloseNow() }
        pendingMaximizeRunnable = runnable
        mainHandler.postDelayed(runnable, confirmDelayMs)
    }

    override fun onDestroy() {
        cancelPendingMaximize()
        super.onDestroy()
    }
}
