package com.example.questtweaks

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.*
import dadb.AdbKeyPair
import dadb.Dadb
import java.io.File

class MainActivity : Activity() {
    private lateinit var log: TextView

    private val bg = Color.parseColor("#121212")
    private val btnBg = Color.parseColor("#2A2A2A")

    // Edit these if you want different values, then rebuild.
    private val port = 5555
    private val cmds = listOf(
        "setprop debug.oculus.textureWidth 500",
        "setprop debug.oculus.textureHeight 500",
        "setprop debug.oculus.foveation.level 4",
        "setprop debug.oculus.foveation.dynamic 1",
        "setprop debug.oculus.refreshRate 120",
        "setprop debug.oculus.cpuLevel 5",
        "setprop debug.oculus.gpuLevel 5"
    )

    private fun darkButton(label: String, size: Float, onClick: () -> Unit) =
        Button(this).apply {
            text = label
            textSize = size
            setTextColor(Color.WHITE)
            setBackgroundColor(btnBg)
            setOnClickListener { onClick() }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(bg)
            setPadding(48, 48, 48, 48)
        }
        root.addView(darkButton("OPTIMIZE", 28f) { optimize() },
            LinearLayout.LayoutParams(700, 220))
        root.addView(darkButton("POP1 GUI", 22f) { showPop1() },
            LinearLayout.LayoutParams(700, 160).apply { topMargin = 24 })

        log = TextView(this).apply { textSize = 16f; setTextColor(Color.LTGRAY) }
        root.addView(ScrollView(this).apply { addView(log) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
    }

    private fun showPop1() {
        val dlg = Dialog(this)
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(48, 48, 48, 48)
        }
        box.addView(TextView(this).apply {
            text = "POP1 GUI"
            textSize = 30f
            setTextColor(Color.WHITE)
        })
        box.addView(View(this), LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        box.addView(darkButton("Close", 22f) { dlg.dismiss() })
        dlg.setContentView(box)
        dlg.show()
        val dm = resources.displayMetrics
        dlg.window?.setBackgroundDrawable(ColorDrawable(bg))
        dlg.window?.setLayout((dm.widthPixels * 0.9).toInt(), (dm.heightPixels * 0.9).toInt())
    }

    private fun say(msg: String) = runOnUiThread { log.append(msg + "\n") }

    private fun optimize() {
        Thread {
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
            } catch (e: Exception) {
                say("Error: ${e.message}")
            }
        }.start()
    }
}
