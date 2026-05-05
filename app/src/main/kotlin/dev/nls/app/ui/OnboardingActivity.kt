package dev.nls.app.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import dev.nls.app.R
import dev.nls.app.service.NLService

class OnboardingActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var notificationAccessBtn: Button
    private lateinit var batteryOptBtn: Button
    private lateinit var doneBtn: Button

    private enum class RecoveryState { IDLE, REBINDING, ESCALATING, FAILED }

    private val handler = Handler(Looper.getMainLooper())
    private val componentToggleStep = Runnable { tryComponentToggle() }
    private val rebindCheck = Runnable { showRebindFailedDialogIfNeeded() }
    private val connectionPoll = Runnable { pollConnection() }
    private var rebindFailedDialog: AlertDialog? = null
    private var recoveryState = RecoveryState.IDLE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()

        if (isNotificationAccessGranted() && isBatteryOptDisabled() && NLService.isConnected) {
            finish()
            return
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(48, 96, 48, 48)
        }

        statusText = TextView(this).apply {
            text = getString(R.string.onboarding_status)
            textSize = 16f
        }
        layout.addView(statusText)

        notificationAccessBtn = Button(this).apply {
            text = getString(R.string.grant_notification_access)
            setOnClickListener { openNotificationAccessSettings() }
        }
        layout.addView(notificationAccessBtn)

        batteryOptBtn = Button(this).apply {
            text = getString(R.string.disable_battery_opt)
            setOnClickListener { requestBatteryOptExemption() }
        }
        layout.addView(batteryOptBtn)

        doneBtn = Button(this).apply {
            text = getString(R.string.done)
            isEnabled = false
            setOnClickListener { finish() }
        }
        layout.addView(doneBtn)

        setContentView(layout)
    }

    override fun onResume() {
        super.onResume()
        requestRebindIfNeeded()
        updateState()
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(componentToggleStep)
        handler.removeCallbacks(rebindCheck)
        handler.removeCallbacks(connectionPoll)
        rebindFailedDialog?.dismiss()
        rebindFailedDialog = null
    }

    private fun updateState() {
        val granted = isNotificationAccessGranted()
        val connected = NLService.isConnected
        val hasBattery = isBatteryOptDisabled()

        val nlsLine = when {
            !granted -> "✗ Notification Access"
            connected -> "✓ Notification Access"
            recoveryState == RecoveryState.REBINDING -> "⟳ Notification Access — reconnecting…"
            recoveryState == RecoveryState.ESCALATING -> "⟳ Notification Access — retrying…"
            recoveryState == RecoveryState.FAILED -> "⚠ Notification Access — disconnected"
            else -> "⟳ Notification Access — reconnecting…"
        }

        notificationAccessBtn.isEnabled = !granted || !connected
        batteryOptBtn.isEnabled = !hasBattery
        doneBtn.isEnabled = granted && connected && hasBattery

        statusText.text = nlsLine + "\n" +
            (if (hasBattery) "✓" else "✗") + " Battery Optimisation Disabled"
    }

    private fun isNotificationAccessGranted(): Boolean {
        val enabledPackages = NotificationManagerCompat.getEnabledListenerPackages(this)
        return enabledPackages.contains(packageName)
    }

    private fun isBatteryOptDisabled(): Boolean {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(packageName)
    }

    private fun openNotificationAccessSettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
        intent.putExtra(
            Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
            ComponentName(this, NLService::class.java).flattenToString()
        )
        startActivity(intent)
    }

    private fun requestBatteryOptExemption() {
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:$packageName")
        }
        startActivity(intent)
    }

    private fun requestRebindIfNeeded() {
        handler.removeCallbacks(componentToggleStep)
        handler.removeCallbacks(rebindCheck)
        handler.removeCallbacks(connectionPoll)
        if (!isNotificationAccessGranted() || NLService.isConnected) {
            recoveryState = RecoveryState.IDLE
            return
        }
        recoveryState = RecoveryState.REBINDING
        try {
            NotificationListenerService.requestRebind(
                ComponentName(this, NLService::class.java)
            )
        } catch (_: Exception) {
        }
        handler.postDelayed(componentToggleStep, 3_000L)
        handler.postDelayed(connectionPoll, 500L)
    }

    private fun tryComponentToggle() {
        if (isFinishing || isDestroyed) return
        if (!isNotificationAccessGranted()) return
        if (NLService.isConnected) {
            recoveryState = RecoveryState.IDLE
            updateState()
            return
        }
        recoveryState = RecoveryState.ESCALATING
        updateState()
        val component = ComponentName(this, NLService::class.java)
        try {
            packageManager.setComponentEnabledSetting(
                component,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP,
            )
            packageManager.setComponentEnabledSetting(
                component,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
        } catch (_: Exception) {
        }
        handler.postDelayed(rebindCheck, 3_000L)
    }

    private fun pollConnection() {
        if (isFinishing || isDestroyed) return
        if (NLService.isConnected) {
            recoveryState = RecoveryState.IDLE
            handler.removeCallbacks(componentToggleStep)
            handler.removeCallbacks(rebindCheck)
            updateState()
            return
        }
        handler.postDelayed(connectionPoll, 500L)
    }

    private fun showRebindFailedDialogIfNeeded() {
        if (isFinishing || isDestroyed) return
        if (!isNotificationAccessGranted()) return
        if (NLService.isConnected) {
            recoveryState = RecoveryState.IDLE
            updateState()
            return
        }
        recoveryState = RecoveryState.FAILED
        handler.removeCallbacks(connectionPoll)
        updateState()
        if (rebindFailedDialog?.isShowing == true) return
        rebindFailedDialog = AlertDialog.Builder(this)
            .setTitle("Listener not connected")
            .setMessage(
                "Notification access is granted but the listener isn't running. " +
                    "This usually happens after the app is force-stopped. " +
                    "Toggle the permission off and on again in Settings to reconnect."
            )
            .setPositiveButton("Open Settings") { _, _ -> openNotificationAccessSettings() }
            .setNegativeButton("Dismiss", null)
            .show()
    }
}
