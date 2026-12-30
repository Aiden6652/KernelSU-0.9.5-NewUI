package me.weishu.kernelsu

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Plain Android activity (no Compose) so the crash stack is always visible on old EMUI. */
class CrashActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val stack = intent.getStringExtra("stack") ?: "Unknown crash"
        val pad = 24
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(pad, pad, pad, pad)
        root.setBackgroundColor(0xFF202020.toInt())

        val title = TextView(this)
        title.text = "KernelSU 启动崩溃堆栈（截图发我）"
        title.textSize = 18f
        title.setTextColor(0xFFFF8080.toInt())
        title.setPadding(0, 0, 0, 16)
        root.addView(title)

        val detail = TextView(this)
        detail.text = stack
        detail.textSize = 12f
        detail.setTextColor(0xFFE0E0E0.toInt())
        detail.typeface = android.graphics.Typeface.MONOSPACE

        val scroll = ScrollView(this)
        scroll.addView(detail)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val copy = Button(this)
        copy.text = "复制堆栈"
        copy.setOnClickListener {
            val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("ksu_crash", stack))
        }
        root.addView(copy, ViewGroup.LayoutParams(-1, -2))
        setContentView(root)
    }
}
