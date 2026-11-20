package app.prayerhelper.android.core.ai

import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

/** A tiny local stand-in for the AI proxy (plain sockets), so the client and its checks run without a network. */
class FakeAiServer(private val status: Int = 200, var body: String = "", private val delayMillis: Long = 0) : AutoCloseable {
    private val socket = ServerSocket(0, 5, InetAddress.getByName("127.0.0.1"))
    val requests = CopyOnWriteArrayList<String>()
    val contentTypes = CopyOnWriteArrayList<String>()
    val url: String get() = "http://127.0.0.1:${socket.localPort}/ai"

    private val worker = thread(isDaemon = true) {
        while (!socket.isClosed) {
            val client = try { socket.accept() } catch (_: Exception) { break }
            runCatching {
                client.use {
                    val input = it.getInputStream().buffered()
                    fun line(): String {
                        val sb = StringBuilder()
                        while (true) { val c = input.read(); if (c < 0 || c == '\n'.code) break; if (c != '\r'.code) sb.append(c.toChar()) }
                        return sb.toString()
                    }
                    var length = 0
                    line() // request line
                    while (true) {
                        val header = line()
                        if (header.isEmpty()) break
                        if (header.startsWith("Content-Length:", true)) length = header.substringAfter(':').trim().toInt()
                        if (header.startsWith("Content-Type:", true)) contentTypes += header.substringAfter(':').trim()
                    }
                    requests += String(input.readNBytes(length), Charsets.UTF_8)
                    if (delayMillis > 0) Thread.sleep(delayMillis)
                    val payload = body.toByteArray()
                    val head = "HTTP/1.1 $status X\r\nContent-Type: application/json\r\nContent-Length: ${payload.size}\r\nConnection: close\r\n\r\n"
                    it.getOutputStream().apply { write(head.toByteArray()); write(payload); flush() }
                }
            }
        }
    }

    override fun close() { socket.close() }
}
