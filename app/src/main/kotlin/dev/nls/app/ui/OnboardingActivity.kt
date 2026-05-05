package dev.nls.app.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import dev.nls.app.R
import dev.nls.app.service.NLService
import dev.nls.app.service.RelayForegroundService

class OnboardingActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var notificationAccessBtn: Button
    private lateinit var batteryOptBtn: Button
    private lateinit var doneBtn: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()

        if (NLService.isConnected && isBatteryOptDisabled()) {
            startRelayService()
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
            setOnClickListener {
                markSetupComplete()
                startRelayService()
                finish()
            }
        }
        layout.addView(doneBtn)

        setContentView(layout)
    }

    override fun onResume() {
        super.onResume()
        updateState()
    }

    private fun updateState() {
        val hasNLS = NLService.isConnected
        val hasBattery = isBatteryOptDisabled()

        notificationAccessBtn.isEnabled = !hasNLS
        batteryOptBtn.isEnabled = !hasBattery
        doneBtn.isEnabled = hasNLS && hasBattery

        val status = buildString {
            append(if (hasNLS) "✓" else "✗")
            append(" Notification Access\n")
            append(if (hasBattery) "✓" else "✗")
            append(" Battery Optimisation Disabled")
        }
        statusText.text = status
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

    private fun startRelayService() {
        startForegroundService(Intent(this, RelayForegroundService::class.java))
    }

    private fun isSetupComplete(): Boolean {
        return getPreferences(Context.MODE_PRIVATE).getBoolean("setup_complete", false)
            && isNotificationAccessGranted()
            && isBatteryOptDisabled()
    }

    private fun markSetupComplete() {
        getPreferences(Context.MODE_PRIVATE).edit()
            .putBoolean("setup_complete", true)
            .apply()
    }
}
