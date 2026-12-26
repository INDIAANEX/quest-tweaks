package com.example.questtweaks

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.*
import io.github.muntashirakon.adb.AbsAdbConnectionManager

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var btn: Button
    private lateinit var log: TextView
    private lateinit var scroller: ScrollView
    private lateinit var lowerBtn: Button
    private var bgAnim: ValueAnimator? = null
    private var pulse: ObjectAnimator? = null
    private var pulseY: ObjectAnimator? = null
    private var running = false

    private val bg = Color.parseColor("#121212")

    // Edit these if you want different values, then rebuild.
    private val cmds = listOf(
        "setprop debug.oculus.textureWidth 900",
        "setprop debug.oculus.textureHeight 900",
        "setprop debug.oculus.foveation.level 4",
        "setprop debug.oculus.foveation.dynamic 1",
        "setprop debug.oculus.refreshRate 120",
        "setprop debug.oculus.cpuLevel 8",
        "setprop debug.oculus.gpuLevel 7",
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

    // Same as the main list, minus swapInterval.
    private val lowerCmds get() = cmds.filter { !it.contains("swapInterval") }

    private fun outlineButton(label: String, size: Float, onClick: () -> Unit) =
        Button(this).apply {
            text = label
            textSize = size
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                cornerRadius = 60f
                setColor(Color.parseColor("#33000000"))
                setStroke(4, Color.parseColor("#00E5FF"))
            }
            setOnClickListener { onClick() }
        }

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
        root.addView(btn, LinearLayout.LayoutParams(720, 200))

        lowerBtn = Button(this).apply {
            text = "LOWER OPTIMIZATION"
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#FF9100"), Color.parseColor("#FF4081"))
            ).apply {
                cornerRadius = 70f
                setStroke(5, Color.WHITE)
            }
            setOnClickListener { optimize(lowerCmds, lowerBtn, "LOWER OPTIMIZATION") }
        }
        root.addView(lowerBtn, LinearLayout.LayoutParams(720, 140).apply { topMargin = 24 })

        root.addView(outlineButton("PAIR / CONNECT", 20f) { showPair() },
            LinearLayout.LayoutParams(720, 110).apply { topMargin = 24 })
        root.addView(outlineButton("ANDROID SETTINGS", 20f) { if (openSettings()) showPair() },
            LinearLayout.LayoutParams(720, 110).apply { topMargin = 16 })

        log = TextView(this).apply {
            textSize = 16f
            setTextColor(Color.LTGRAY)
            setTextIsSelectable(true)
            minHeight = 420
            setPadding(16, 16, 16, 16)
            setBackgroundColor(Color.parseColor("#66000000"))
            text = "Log:\n"
        }
        root.addView(log, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 40 })

        scroller = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(bg)
            addView(root, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        setContentView(scroller)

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

    // ---------- ADB helpers (always call from a background thread) ----------

    private fun manager(): AbsAdbConnectionManager =
        AdbConnectionManager.getInstance(applicationContext)

    private fun ensureConnected(m: AbsAdbConnectionManager): Boolean {
        if (m.isConnected()) return true
        return try { m.autoConnect(applicationContext, 7000) } catch (e: Exception) { false }
    }

    private fun shell(m: AbsAdbConnectionManager, cmd: String): String {
        val s = m.openStream("shell:$cmd")
        // Safety net: if the stream never finishes, close it after 6 seconds.
        val watchdog = Thread {
            try {
                Thread.sleep(6000)
                s.close()
            } catch (e: Exception) {
                // finished in time
            }
        }.apply { isDaemon = true; start() }
        val out = java.io.ByteArrayOutputStream()
        try {
            val input = s.openInputStream()
            val buf = ByteArray(4096)
            while (true) {
                // libadb can throw "Stream closed" when a command ends with little or no
                // output. The command has already run, so treat that as end of output.
                val n = try { input.read(buf) } catch (e: java.io.IOException) { -1 }
                if (n < 0) break
                out.write(buf, 0, n)
            }
        } finally {
            watchdog.interrupt()
            try { s.close() } catch (e: Exception) { }
        }
        return out.toString("UTF-8").trim()
    }

    // Runs a command; if the link went stale, reconnects once and retries.
    private fun shellRetry(m: AbsAdbConnectionManager, cmd: String): String {
        try {
            return shell(m, cmd)
        } catch (first: Exception) {
            try { m.disconnect() } catch (ignored: Exception) {}
            if (!ensureConnected(m)) throw first
            return shell(m, cmd)
        }
    }

    private fun say(msg: String) = runOnUiThread {
        log.append(msg + "\n")
        scroller.post { scroller.fullScroll(View.FOCUS_DOWN) }
    }

    // ---------- OPTIMIZE ----------

    private fun optimize(list: List<String> = cmds, b: Button = btn, label: String = "OPTIMIZE") {
        if (running) return
        running = true
        if (b === btn) stopPulse()
        b.text = "OPTIMIZING..."
        val spin = ObjectAnimator.ofFloat(b, "rotationX", 0f, 360f).apply {
            duration = 1200; repeatCount = ValueAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator(); start()
        }
        Thread {
            var ok = false
            try {
                say("Connecting...")
                val m = manager()
                if (!ensureConnected(m)) {
                    say("Not connected. Tap PAIR / CONNECT first (wireless debugging must be on).")
                } else {
                    say("Connected. Running ${list.size} commands...")
                    var applied = 0
                    for (c in list) {
                        val name = c.removePrefix("setprop debug.oculus.")
                        try {
                            val out = shellRetry(m, c)
                            say(name + (if (out.isNotEmpty()) " -> $out" else " ok"))
                            applied++
                        } catch (e: Exception) {
                            say("$name FAILED: $e")
                        }
                    }
                    try {
                        val w = shell(m, "getprop debug.oculus.textureWidth")
                        val h = shell(m, "getprop debug.oculus.textureHeight")
                        say("Check: resolution is now ${w}x${h}")
                    } catch (e: Exception) {
                        say("Check failed: $e")
                    }
                    say("$applied/${list.size} commands ran. Restart the game.")
                    ok = applied > 0
                }
            } catch (e: Exception) {
                say("Error: $e")
            }
            runOnUiThread {
                spin.cancel()
                b.rotationX = 0f
                b.text = if (ok) "DONE ✓" else "TRY AGAIN"
                running = false
                b.postDelayed({
                    if (!running) {
                        b.text = label
                        if (b === btn) startPulse()
                    }
                }, 2500)
            }
        }.start()
    }

    // ---------- PAIR / CONNECT window: just a pairing code and a port ----------

    private fun showPair() {
        val dlg = Dialog(this)
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(48, 48, 48, 48)
        }
        box.addView(TextView(this).apply {
            text = "PAIR / CONNECT"
            textSize = 30f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        })
        box.addView(TextView(this).apply {
            text = "Open Wireless debugging > Pair device with pairing code, leave that popup open, then type the code and port it shows."
            textSize = 15f
            setTextColor(Color.LTGRAY)
            setPadding(0, 16, 0, 24)
        })

        fun input(hintText: String) = EditText(this).apply {
            hint = hintText
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            textSize = 22f
            inputType = InputType.TYPE_CLASS_NUMBER
            setSingleLine()
        }
        val code = input("Pairing code")
        val port = input("Port")
        box.addView(code)
        box.addView(port)

        val status = TextView(this).apply {
            textSize = 16f
            setTextColor(Color.parseColor("#00E5FF"))
            setPadding(0, 24, 0, 24)
        }
        fun setStatus(t: String) = runOnUiThread { status.text = t }

        box.addView(outlineButton("PAIR & CONNECT", 22f) {
            val c = code.text.toString().trim()
            val p = port.text.toString().trim().toIntOrNull()
            if (c.isEmpty() || p == null) {
                status.text = "Enter both the pairing code and the port."
                return@outlineButton
            }
            status.text = "Pairing..."
            Thread {
                try {
                    val m = manager()
                    if (!m.pair(p, c)) {
                        setStatus("Pairing failed. Check the code and port, and keep the pairing popup open.")
                        return@Thread
                    }
                    setStatus("Paired. Connecting...")
                    if (ensureConnected(m)) {
                        setStatus("Connected! Close this and press OPTIMIZE.")
                    } else {
                        setStatus("Paired, but couldn't find the connect port. Keep Wireless debugging on and Wi-Fi connected, then press OPTIMIZE.")
                    }
                } catch (e: Exception) {
                    setStatus("Error: ${e.message}")
                }
            }.start()
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 140)
            .apply { topMargin = 16 })

        box.addView(status)
        box.addView(View(this), LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        box.addView(outlineButton("Close", 20f) { dlg.dismiss() },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 120))

        dlg.setContentView(box)
        dlg.show()
        val dm = resources.displayMetrics
        dlg.window?.setBackgroundDrawable(ColorDrawable(bg))
        dlg.window?.setLayout((dm.widthPixels * 0.9).toInt(), (dm.heightPixels * 0.9).toInt())
    }

    // ---------- ANDROID SETTINGS ----------

    // Opens Android Settings in its OWN window beside this app, so both stay on screen.
    private fun openSettings(): Boolean {
        val side = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_MULTIPLE_TASK or
            Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT
        try {
            val pm = packageManager
            val match = pm.getInstalledApplications(0).firstOrNull {
                pm.getApplicationLabel(it).toString()
                    .contains("system settings", ignoreCase = true)
            }
            val launch = match?.let { pm.getLaunchIntentForPackage(it.packageName) }
            if (launch != null) {
                launch.addFlags(side)
                startActivity(launch)
                return true
            }
        } catch (e: Exception) {
            // fall through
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
                i.addFlags(side)
                startActivity(i)
                return true
            } catch (e: Exception) {
                // try the next one
            }
        }
        Toast.makeText(
            this,
            "Android Settings is blocked on this headset, so the app can't open it.",
            Toast.LENGTH_LONG
        ).show()
        return false
    }

    override fun onDestroy() {
        bgAnim?.cancel(); pulse?.cancel(); pulseY?.cancel()
        super.onDestroy()
    }
}
