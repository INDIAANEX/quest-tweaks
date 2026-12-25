package com.example.questtweaks

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import dadb.AdbKeyPair
import dadb.Dadb
import java.io.File

class MainActivity : Activity() {
    private lateinit var log: TextView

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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(48, 48, 48, 48)
        }
        val btn = Button(this).apply {
            text = "OPTIMIZE"
            textSize = 28f
            setOnClickListener { optimize() }
        }
        root.addView(btn, LinearLayout.LayoutParams(700, 220))
        val pop1 = Button(this).apply {
            text = "POP1 GUI"
            textSize = 22f
            setOnClickListener {
                android.app.AlertDialog.Builder(this@MainActivity)
                    .setTitle("POP1 GUI")
                    .setNegativeButton("Close", null)
                    .show()
            }
        }
        root.addView(pop1, LinearLayout.LayoutParams(700, 160))
        log = TextView(this).apply { textSize = 16f }
        root.addView(ScrollView(this).apply { addView(log) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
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
