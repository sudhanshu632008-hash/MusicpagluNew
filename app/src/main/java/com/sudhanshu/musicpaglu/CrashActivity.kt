package com.sudhanshu.musicpaglu

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class CrashActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val trace = intent?.getStringExtra(EXTRA_TRACE).orEmpty().ifBlank { "No stack trace captured." }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#111114"))
            setPadding(36, 96, 36, 48)
        }

        val title = TextView(this).apply {
            text = "Music Paglu Crash Report"
            setTextColor(Color.WHITE)
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
        }

        val copyBtn = Button(this).apply {
            text = "Copy Crash Log"
            setOnClickListener {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("MusicPagluCrash", trace))
                Toast.makeText(this@CrashActivity, "Crash log copied!", Toast.LENGTH_SHORT).show()
            }
        }

        val scroll = ScrollView(this).apply {
            val tv = TextView(this@CrashActivity).apply {
                text = trace
                setTextColor(Color.parseColor("#FFD2D2"))
                textSize = 11.5f
                typeface = Typeface.MONOSPACE
                setTextIsSelectable(true)
            }
            addView(tv)
        }

        root.addView(title)
        root.addView(copyBtn)
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            0,
            1f,
        ))
        setContentView(root)
    }

    companion object {
        const val EXTRA_TRACE = "extra_crash_trace"
    }
}
