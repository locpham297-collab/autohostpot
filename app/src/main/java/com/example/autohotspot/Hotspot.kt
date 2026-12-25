package com.example.autohotspot

import android.content.Context
import android.net.ConnectivityManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.android.dx.stock.ProxyBuilder
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

object Hotspot {
    /** Trả về (thành công, thông báo). Không gọi trên luồng giao diện. */
    fun start(c: Context): Pair<Boolean, String> {
        if (!Settings.System.canWrite(c)) return false to "Chưa cấp quyền sửa đổi cài đặt hệ thống"
        return try {
            val done = CountDownLatch(1)
            var ok = false
            val type = Class.forName("android.net.ConnectivityManager\$OnStartTetheringCallback")
            val callback = ProxyBuilder.forClass(type)
                .dexCache(c.codeCacheDir)
                .handler { proxy, method, args ->
                    when (method.name) {
                        "onTetheringStarted" -> { ok = true; done.countDown(); null }
                        "onTetheringFailed" -> { done.countDown(); null }
                        else -> ProxyBuilder.callSuper(proxy, method, *(args ?: emptyArray()))
                    }
                }
                .build()
            val cm = c.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            ConnectivityManager::class.java
                .getDeclaredMethod("startTethering", Int::class.javaPrimitiveType,
                    Boolean::class.javaPrimitiveType, type, Handler::class.java)
                .invoke(cm, 0 /* Wi-Fi */, false, callback, Handler(Looper.getMainLooper()))
                       if (!done.await(8, TimeUnit.SECONDS)) false to "Hệ thống không phản hồi"
            else if (!ok) false to "Hệ thống từ chối bật"
            else {
                val p = ProcessBuilder("su", "-c", "ip addr add 192.168.43.1/32 dev lo")
                    .redirectErrorStream(true).start()
                val out = p.inputStream.bufferedReader().readText()
                val fixed = p.waitFor() == 0 || "File exists" in out
                true to if (fixed) "Đã bật Wi-Fi, IP 192.168.43.1" else "Đã bật Wi-Fi, chưa đặt được IP: $out"
            }       
                            } catch (e: Exception) {
            false to "Lỗi: ${e.cause ?: e}"
        }
    }
}
