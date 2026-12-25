package com.example.autohotspot

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import kotlin.concurrent.thread

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val status = TextView(this)
        fun button(label: String, action: () -> Unit) = Button(this).apply {
            text = label
            setOnClickListener { action() }
        }
        fun open(i: Intent) {
            try {
                startActivity(i)
            } catch (e: Exception) {
                status.text = "Box này không có màn hình cài đặt đó"
            }
        }

        val buttons = listOf(
            button("1. Cấp quyền") {
                open(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:$packageName")))
            },
            button("2. Đặt tên và mật khẩu Wi-Fi") {
                open(Intent().setComponent(
                    ComponentName("com.android.settings", "com.android.settings.TetherSettings")))
            },
            button("3. Phát thử") {
                status.text = "Đang bật..."
                thread {
                    val msg = Hotspot.start(applicationContext).second
                    runOnUiThread { status.text = msg }
                }
            }
        )
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
            buttons.forEach { addView(it) }
            addView(status)
        })
    }
}
