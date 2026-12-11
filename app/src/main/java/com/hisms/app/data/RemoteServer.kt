package com.hisms.app.data

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import android.content.Context
import androidx.compose.runtime.mutableStateOf
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.random.Random

/** A message the computer asked to send. The phone must approve it first. */
class PendingSend(val address: String, val text: String) {
    val latch = CountDownLatch(1)
    @Volatile var result: String? = null
}

/**
 * A small server that runs only while the user turns it on. It listens on the phone's
 * Wi-Fi address, accepts one computer at a time after the 6-digit code, and never
 * contacts the internet. Sending from the computer needs approval on the phone.
 */
object RemoteServer {
    const val PORT = 8080

    var running by mutableStateOf(false)
    var pairingCode by mutableStateOf("")
    var connectedIp by mutableStateOf<String?>(null)
    var pendingSend by mutableStateOf<PendingSend?>(null)

    private var token = ""
    private var server: ServerSocket? = null
    private var appContext: Context? = null

    private class Response(
        val status: String,
        val type: String,
        val body: String,
        val setCookie: String? = null
    )

    fun newCode(): String = (100000 + Random.nextInt(900000)).toString()

    /** The phone's address on the Wi-Fi network, e.g. 192.168.1.20. */
    fun localIp(): String? {
        val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
        return Collections.list(interfaces)
            .flatMap { Collections.list(it.inetAddresses) }
            .firstOrNull { it is Inet4Address && !it.isLoopbackAddress && !it.isLinkLocalAddress }
            ?.hostAddress
    }

    fun start(context: Context) {
        if (running) return
        appContext = context.applicationContext
        val socket = ServerSocket(PORT)
        server = socket
        pairingCode = newCode()
        running = true
        thread(isDaemon = true) {
            while (running) {
                try {
                    val client = socket.accept()
                    thread(isDaemon = true) { handle(client) }
                } catch (e: Exception) {
                    break
                }
            }
        }
    }

    fun stop() {
        running = false
        connectedIp = null
        token = ""
        pendingSend?.let {
            it.result = "سرور متوقف شد"
            it.latch.countDown()
        }
        pendingSend = null
        try {
            server?.close()
        } catch (e: Exception) {
            // already closed
        }
        server = null
    }

    /** Ends the current connection and makes a new code. */
    fun disconnect() {
        connectedIp = null
        token = ""
        pairingCode = newCode()
    }

    private fun handle(client: Socket) {
        client.use { sock ->
            val input = sock.getInputStream().bufferedReader(Charsets.UTF_8)
            val requestLine = input.readLine() ?: return
            val parts = requestLine.split(" ")
            val method = parts.getOrElse(0) { "GET" }
            val target = parts.getOrElse(1) { "/" }

            val headers = HashMap<String, String>()
            while (true) {
                val line = input.readLine() ?: break
                if (line.isEmpty()) break
                val colon = line.indexOf(':')
                if (colon > 0) headers[line.substring(0, colon).trim().lowercase()] = line.substring(colon + 1).trim()
            }
            val length = headers["content-length"]?.toIntOrNull() ?: 0
            val body = if (length > 0) {
                val buffer = CharArray(length)
                var read = 0
                while (read < length) {
                    val n = input.read(buffer, read, length - read)
                    if (n <= 0) break
                    read += n
                }
                String(buffer, 0, read)
            } else ""

            val path = target.substringBefore("?")
            val query = parseForm(target.substringAfter("?", ""))
            val ip = sock.inetAddress.hostAddress
            val authed = connectedIp == ip && token.isNotEmpty() &&
                cookieValue(headers["cookie"]) == token

            val response = route(method, path, query, body, ip, authed)
            val bytes = response.body.toByteArray(Charsets.UTF_8)
            val head = StringBuilder()
            head.append("HTTP/1.1 ").append(response.status).append("\r\n")
            head.append("Content-Type: ").append(response.type).append("; charset=utf-8\r\n")
            head.append("Content-Length: ").append(bytes.size).append("\r\n")
            response.setCookie?.let { head.append("Set-Cookie: ").append(it).append("\r\n") }
            head.append("Connection: close\r\n\r\n")
            sock.getOutputStream().write(head.toString().toByteArray(Charsets.UTF_8) + bytes)
            sock.getOutputStream().flush()
        }
    }

    private fun route(method: String, path: String, query: Map<String, String>, body: String, ip: String, authed: Boolean): Response {
        if (path == "/pair") {
            val code = query["code"].orEmpty()
            return when {
                connectedIp != null && connectedIp != ip ->
                    Response("409 Conflict", "text/plain", "یک کامپیوتر دیگر متصل است")
                code.isNotEmpty() && code == pairingCode -> {
                    connectedIp = ip
                    token = newToken()
                    Response("200 OK", "text/html", page(), setCookie = "hisms=$token; Path=/; HttpOnly")
                }
                else -> Response("403 Forbidden", "text/plain", "کد اشتباه است")
            }
        }
        if (!authed) return Response("200 OK", "text/html", loginPage())
        return when (path) {
            "/" -> Response("200 OK", "text/html", page())
            "/api/conversations" -> Response("200 OK", "application/json", conversationsJson())
            "/api/messages" -> Response("200 OK", "application/json", messagesJson(query["thread"]?.toLongOrNull() ?: -1L))
            "/api/send" ->
                if (method == "POST") send(body)
                else Response("405 Method Not Allowed", "text/plain", "")
            else -> Response("404 Not Found", "text/plain", "یافت نشد")
        }
    }

    private fun send(body: String): Response {
        val form = parseForm(body)
        val address = form["address"].orEmpty()
        val text = form["text"].orEmpty().trim()
        if (address.isEmpty() || text.isEmpty()) {
            return Response("400 Bad Request", "application/json", "{\"ok\":false,\"message\":\"اطلاعات ناقص است\"}")
        }
        if (pendingSend != null) {
            return Response("409 Conflict", "application/json", "{\"ok\":false,\"message\":\"یک درخواست دیگر منتظر تأیید است\"}")
        }
        val request = PendingSend(address, text)
        pendingSend = request
        val answered = request.latch.await(60, TimeUnit.SECONDS)
        pendingSend = null
        val result = if (answered) request.result.orEmpty() else "زمان تأیید تمام شد"
        val ok = result == "ارسال شد"
        return Response("200 OK", "application/json", "{\"ok\":$ok,\"message\":${jsonString(result)}}")
    }

    private fun conversationsJson(): String {
        val repo = SmsRepository(appContext ?: return "[]")
        val conversations = repo.buildConversations(repo.readAllMessages())
        return conversations.joinToString(",", "[", "]") { c ->
            "{\"threadId\":${c.threadId},\"name\":${jsonString(c.displayName)}," +
                "\"address\":${jsonString(c.address)},\"last\":${jsonString(c.lastMessage)}," +
                "\"time\":${c.lastTimestamp},\"unread\":${c.unreadCount}}"
        }
    }

    private fun messagesJson(threadId: Long): String {
        val repo = SmsRepository(appContext ?: return "[]")
        val messages = repo.readAllMessages()
            .filter { it.threadId == threadId }
            .sortedBy { it.timestamp }
            .takeLast(100)
        return messages.joinToString(",", "[", "]") { m ->
            "{\"body\":${jsonString(m.body)},\"incoming\":${m.isIncoming},\"time\":${m.timestamp}}"
        }
    }

    private fun jsonString(text: String): String =
        "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "") + "\""

    private fun parseForm(text: String): Map<String, String> =
        text.split("&").filter { it.contains("=") }.associate { part ->
            URLDecoder.decode(part.substringBefore("="), "UTF-8") to
                URLDecoder.decode(part.substringAfter("="), "UTF-8")
        }

    private fun cookieValue(header: String?): String? =
        header?.split(";")?.map { it.trim() }?.firstOrNull { it.startsWith("hisms=") }?.substringAfter("=")

    private fun newToken(): String = (1..32).map { "0123456789abcdef"[Random.nextInt(16)] }.joinToString("")

    private fun loginPage(): String = """<!doctype html><html lang="fa" dir="rtl"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1"><title>Hisms</title></head>
<body style="font-family:sans-serif;background:#0f1420;color:#e5e7eb;padding:24px">
<h3>اتصال به Hisms</h3><p>کد ۶ رقمی روی گوشی را وارد کن.</p>
<form method="get" action="/pair"><input name="code" inputmode="numeric" maxlength="6" style="font-size:20px;padding:8px">
<button style="font-size:18px;padding:8px 16px">اتصال</button></form></body></html>"""

    private fun page(): String = """<!doctype html><html lang="fa" dir="rtl"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1"><title>Hisms</title>
<style>
body{font-family:sans-serif;margin:0;background:#0f1420;color:#e5e7eb}
#list,#chat{padding:8px}.c{padding:10px;border-bottom:1px solid #223;cursor:pointer}
.m{padding:6px 10px;margin:6px;border-radius:12px;max-width:75%}.in{background:#1e2636}.out{background:#2563eb;margin-right:auto}
#bar{position:sticky;bottom:0;background:#0f1420;padding:8px;display:flex;gap:6px}
textarea{flex:1;border-radius:10px;padding:8px;background:#1a2233;color:#fff;border:1px solid #334}
button{padding:8px 14px;border-radius:10px;border:0;background:#2563eb;color:#fff}.small{font-size:12px;color:#94a3b8}
</style></head><body>
<div id="list"></div>
<div id="chat" style="display:none"><button onclick="back()">بازگشت</button><div id="msgs"></div>
<div id="bar"><textarea id="t" rows="2"></textarea><button onclick="sendMsg()">ارسال</button></div></div>
<script>
var cur=null;
function esc(s){return String(s).replace(/&/g,"&amp;").replace(/</g,"&lt;").replace(/>/g,"&gt;");}
function loadList(){fetch("/api/conversations").then(function(r){return r.json()}).then(function(list){
 var h="";list.forEach(function(c){
  h+='<div class="c" onclick="openChat('+c.threadId+',\'' + esc(c.address).replace(/'/g,"") + '\')"><b>'+esc(c.name)+'</b>'+(c.unread>0?' <span class="small">('+c.unread+')</span>':'')+'<div class="small">'+esc(c.last)+'</div></div>';
 });document.getElementById("list").innerHTML=h;});}
function openChat(id,addr){cur={id:id,address:addr};document.getElementById("list").style.display="none";document.getElementById("chat").style.display="block";loadMsgs();}
function loadMsgs(){fetch("/api/messages?thread="+cur.id).then(function(r){return r.json()}).then(function(list){
 var h="";list.forEach(function(m){h+='<div class="m '+(m.incoming?"in":"out")+'">'+esc(m.body)+'</div>';});
 document.getElementById("msgs").innerHTML=h;window.scrollTo(0,document.body.scrollHeight);});}
function back(){document.getElementById("chat").style.display="none";document.getElementById("list").style.display="block";loadList();}
function sendMsg(){var t=document.getElementById("t").value.trim();if(!t||!cur)return;
 var body="address="+encodeURIComponent(cur.address)+"&text="+encodeURIComponent(t);
 fetch("/api/send",{method:"POST",headers:{"Content-Type":"application/x-www-form-urlencoded"},body:body})
 .then(function(r){return r.json()}).then(function(j){alert(j.message);if(j.ok){document.getElementById("t").value="";loadMsgs();}});}
loadList();
</script></body></html>"""

    private fun localIpOrNull(): String? = localIp()
}
