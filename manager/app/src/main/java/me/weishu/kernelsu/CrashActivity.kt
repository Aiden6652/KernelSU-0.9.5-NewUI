package me.weishu.kernelsu

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Plain Android activity (no Compose) so the crash stack is always visible on old EMUI. */
class CrashActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = intent.getStringExtra("stack") ?: "Unknown crash"
        val pad = 24
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            setBackgroundColor(0xFF202020.toInt())
        }
        val title = TextView(this).apply {
            text = "KernelSU 启动崩溃堆栈（截图发我）"
            textSize = 18f
            setTextColor(0xFFFF8080.toInt())
            setPadding(0, 0, 0, 16)
        }
        val scroll = ScrollView(this).apply {
            addView(TextView(this).apply {
                text = text
                textSize = 12f
                setTextColor(0xFFE0E0E0.toInt())
                typeface = android.graphics.Typeface.MONOSPACE
            })
        }
        val copy = Button(this).apply {
            text = "复制堆栈"
            setOnClickListener {
                val cm = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                cm.primaryClip = android.content.ClipData.newPlainText("ksu_crash", text)
            }
        }
        root.addView(title)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(copy)
        setContentView(root)
    }
}
