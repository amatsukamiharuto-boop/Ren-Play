package com.hitoya.renplay.runtime.bridge

import android.net.LocalSocket
import android.net.LocalSocketAddress
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStream

class CheatException(message: String) : Exception(message)

/**
 * Klien JSON-lines ke server hook (Python) lewat Unix domain socket.
 * Satu baris JSON per request/response, lihat docs/ipc-protocol.md.
 */
class CheatClient {
    private var socket: LocalSocket? = null
    private var reader: BufferedReader? = null
    private var out: OutputStream? = null
    private val mutex = Mutex()

    /** Menunggu server Python siap (interpreter butuh waktu untuk boot). */
    suspend fun connect(path: String, timeoutMs: Long = 180_000L): Boolean = withContext(Dispatchers.IO) {
        val deadline = SystemClock.elapsedRealtime() + timeoutMs
        while (isActive && SystemClock.elapsedRealtime() < deadline) {
            val s = LocalSocket()
            try {
                s.connect(LocalSocketAddress(path, LocalSocketAddress.Namespace.FILESYSTEM))
                s.soTimeout = 8_000
                socket = s
                reader = BufferedReader(InputStreamReader(s.inputStream, Charsets.UTF_8))
                out = s.outputStream
                return@withContext true
            } catch (e: IOException) {
                runCatching { s.close() }
                delay(500)
            }
        }
        false
    }

    /** @return field "data" dari respons (JSONObject, JSONArray, atau primitif). */
    suspend fun call(cmd: String, args: JSONObject = JSONObject()): Any? = mutex.withLock {
        withContext(Dispatchers.IO) {
            val w = out ?: throw CheatException("Not connected")
            val r = reader ?: throw CheatException("Not connected")
            val req = JSONObject().put("cmd", cmd).put("args", args)
            try {
                w.write((req.toString() + "\n").toByteArray(Charsets.UTF_8))
                w.flush()
                val line = r.readLine() ?: throw CheatException("Connection closed")
                val resp = JSONObject(line)
                if (!resp.optBoolean("ok")) throw CheatException(resp.optString("error", "Unknown error"))
                resp.opt("data")
            } catch (e: IOException) {
                throw CheatException(e.message ?: "I/O error")
            }
        }
    }

    fun close() {
        runCatching { socket?.close() }
        socket = null
        reader = null
        out = null
    }
}
