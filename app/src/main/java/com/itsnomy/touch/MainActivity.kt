package com.itsnomy.touch

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var statusView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }

        root.addView(TextView(this).apply {
            text = "Touch"
            textSize = 24f
        })

        root.addView(TextView(this).apply {
            text = """
                Arrows move pointer. Enter or Space clicks. PageUp scrolls earlier. PageDown scrolls later. Volume Up or Volume Down shows power menu. Physical mouse keeps normal Android behavior.
            """.trimIndent()
            setPadding(0, 24, 0, 24)
        })

        statusView = TextView(this).apply {
            textSize = 16f
            setPadding(0, 16, 0, 16)
        }
        root.addView(statusView)

        addButton(root, "Open accessibility settings") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        addButton(root, "Allow display over other apps") { requestOverlayPermission() }
        addButton(root, "Refresh status") { refreshStatus() }

        setContentView(root)
        refreshStatus()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun addButton(root: LinearLayout, label: String, onClick: () -> Unit) {
        root.addView(Button(this).apply {
            text = label
            setOnClickListener { onClick() }
        })
    }

    fun requestOverlayPermission() {
        if (Settings.canDrawOverlays(this)) return
        startActivity(
            Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName"),
            ),
        )
    }

    fun refreshStatus() {
        val accessibilityStatus = if (TouchAccessibilityService.isConnected()) {
            "Accessibility service: connected"
        } else {
            "Accessibility service: not connected"
        }
        val overlayStatus = if (Settings.canDrawOverlays(this)) {
            "Display over other apps: granted"
        } else {
            "Display over other apps: not granted"
        }

        statusView.text = "$accessibilityStatus\n$overlayStatus"
    }
}
