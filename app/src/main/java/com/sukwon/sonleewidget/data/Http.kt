package com.sukwon.sonleewidget.data

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** 의존성 없이 쓰는 아주 얇은 HTTP GET. */
internal object Http {

    fun get(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection)
        try {
            conn.connectTimeout = 12_000
            conn.readTimeout = 15_000
            conn.instanceFollowRedirects = true
            conn.requestMethod = "GET"
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) SonLeeWidget/1.0")
            conn.setRequestProperty("Accept", "*/*")
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw IOException("HTTP $code: $url")
            return body
        } finally {
            conn.disconnect()
        }
    }
}
