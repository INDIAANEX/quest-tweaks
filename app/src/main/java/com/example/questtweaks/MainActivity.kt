package com.example.questtweaks

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.*
import dadb.AdbKeyPair
import dadb.Dadb
import java.io.File

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var btn: Button
    private lateinit var log: TextView
    private var bgAnim: ValueAnimator? = null
    private var pulse: ObjectAnimator? = null
    private var pulseY: ObjectAnimator? = null
    private var running = false

    // Edit these if you want different values, then rebuild.
    private val port = 5555
    private val cmds = listOf(
        "setprop debug.oculus.textureWidth 500",
        "setprop debug.oculus.textureHeight 500",
        "setprop debug.oculus.foveation.level 4",
        "setprop debug.oculus.foveation.dynamic 1",
        "setprop debug.oculus.refreshRate 120",
        "setprop debug.oculus.cpuLevel 5",
        "setprop debug.oculus.gpuLevel 5",
        "setprop debug.oculus.swapInterval 0",
        "setprop debug.oculus.forcePacing 0",
        "setprop debug.oculus.framePacing 0",
        "setprop debug.oculus.asyncReprojection 0",
        "setprop debug.oculus.fixedFoveatedRendering 0",
        "setprop debug.oculus.lowPersistence 1",
        "setprop debug.oculus.bloomEnabled 0",
        "setprop debug.oculus.colorCorrection 0",
        "setprop debug.oculus.latencyMode 0",
        "setprop debug.oculus.vsync 0",
        "setprop debug.oculus.multisample 0",
        "setprop debug.oculus.sharpening 0",
        "setprop debug.oculus.motionSmoothing 0"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(48, 64, 48, 48)
        }

        root.addView(TextView(this).apply {
            text = "INDIAN Optimization"
            textSize = 36f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setShadowLayer(28f, 0f, 0f, Color.CYAN)
        }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = 64 })

        btn = Button(this).apply {
            text = "OPTIMIZE"
            textSize = 30f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#00E5FF"), Color.parseColor("#7C4DFF"))
            ).apply {
                cornerRadius = 80f
                setStroke(6, Color.WHITE)
            }
            setOnClickListener { optimize() }
        }
        root.addView(btn, LinearLayout.LayoutParams(720, 240))

        val settingsBtn = Button(this).apply {
            text = "ANDROID SETTINGS"
            textSize = 20f
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                cornerRadius = 60f
                setColor(Color.parseColor("#33000000"))
                setStroke(4, Color.parseColor("#00E5FF"))
            }
            setOnClickListener { openSettings() }
        }
        root.addView(settingsBtn, LinearLayout.LayoutParams(720, 140).apply { topMargin = 32 })

        log = TextView(this).apply { textSize = 16f; setTextColor(Color.LTGRAY) }
        root.addView(ScrollView(this).apply { addView(log) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
                .apply { topMargin = 48 })
        setContentView(root)

        // Animated background: slowly shifting dark neon gradient.
        bgAnim = ValueAnimator.ofFloat(0f, 360f).apply {
            duration = 14000
            repeatCount = ValueAnimator.INFINITE
            interpolator = android.view.animation.LinearInterpolator()
            addUpdateListener {
                val h = it.animatedValue as Float
                val c1 = Color.HSVToColor(floatArrayOf(h, 0.85f, 0.28f))
                val c2 = Color.HSVToColor(floatArrayOf((h + 70f) % 360f, 0.85f, 0.12f))
                root.background = GradientDrawable(
                    GradientDrawable.Orientation.TL_BR, intArrayOf(c1, c2))
            }
            start()
        }

        startPulse()
    }

    // Idle animation: gentle breathing pulse.
    private fun startPulse() {
        pulse = ObjectAnimator.ofFloat(btn, "scaleX", 1f, 1.06f).apply {
            duration = 900; repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator(); start()
        }
        pulseY = ObjectAnimator.ofFloat(btn, "scaleY", 1f, 1.06f).apply {
            duration = 900; repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator(); start()
        }
    }

    private fun stopPulse() {
        pulse?.cancel(); pulseY?.cancel()
        btn.scaleX = 1f; btn.scaleY = 1f
    }

    // Opens the real Android Settings app (com.android.settings), not Quest's own menu.
    // Tries wireless debugging first, then developer options, then the main Android settings.
    private fun openSettings() {
        // First: find the app named "System Settings" and launch it.
        try {
            val pm = packageManager
            val match = pm.getInstalledApplications(0).firstOrNull {
                pm.getApplicationLabel(it).toString()
                    .contains("system settings", ignoreCase = true)
            }
            val launch = match?.let { pm.getLaunchIntentForPackage(it.packageName) }
            if (launch != null) {
                startActivity(launch)
                return
            }
        } catch (e: Exception) {
            // fall through to the other attempts
        }
        val pkg = "com.android.settings"
        val attempts = listOf(
            Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
                .setPackage(pkg)
                .putExtra(":settings:fragment_args_key", "toggle_adb_wireless"),
            Intent().setClassName(pkg, "$pkg.Settings\$DevelopmentSettingsDashboardActivity"),
            Intent().setClassName(pkg, "$pkg.Settings"),
            Intent(Settings.ACTION_SETTINGS).setPackage(pkg)
        )
        for (i in attempts) {
            try {
                startActivity(i)
                return
            } catch (e: Exception) {
                // try the next one
            }
        }
        Toast.makeText(
            this,
            "Android Settings is blocked on this headset, so the app can't open it.",
            Toast.LENGTH_LONG
        ).show()
    }

    private fun say(msg: String) = runOnUiThread { log.append(msg + "\n") }

    private fun optimize() {
        if (running) return
        running = true
        stopPulse()
        btn.text = "OPTIMIZING..."
        // Spin animation while working.
        val spin = ObjectAnimator.ofFloat(btn, "rotationX", 0f, 360f).apply {
            duration = 1200; repeatCount = ValueAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator(); start()
        }
        Thread {
            var ok = false
            try {
                val priv = File(filesDir, "adbkey")
                val pub = File(filesDir, "adbkey.pub")
                if (!priv.exists()) AdbKeyPair.generate(priv, pub)
                val keys = AdbKeyPair.read(priv, pub)
                say("Connecting...")
                Dadb.create("localhost", port, keys).use { d ->
                    for (c in cmds) {
                        val r = d.shell(c)
                        say(c.removePrefix("setprop debug.oculus.") + " " + r.allOutput.trim())
                    }
                }
                say("Done. Restart the game.")
                ok = true
            } catch (e: Exception) {
                say("Error: ${e.message}")
            }
            runOnUiThread {
                spin.cancel()
                btn.rotationX = 0f
                btn.text = if (ok) "DONE ✓" else "TRY AGAIN"
                running = false
                btn.postDelayed({
                    if (!running) { btn.text = "OPTIMIZE"; startPulse() }
                }, 2500)
            }
        }.start()
    }

    override fun onDestroy() {
        bgAnim?.cancel(); pulse?.cancel(); pulseY?.cancel()
        super.onDestroy()
    }
}
