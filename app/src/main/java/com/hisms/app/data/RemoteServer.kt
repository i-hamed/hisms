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
    private const val REMOTE_NOTIF_ID = 4242
    private val eventClients = java.util.concurrent.CopyOnWriteArrayList<java.io.OutputStream>()

    private class Response(
        val status: String,
        val type: String,
        val body: String,
        val setCookie: String? = null
    )

    /** A notification that stays while the computer control is on, so it cannot be forgotten. */
    private fun updateRemoteNotification() {
        val ctx = appContext ?: return
        val manager = androidx.core.app.NotificationManagerCompat.from(ctx)
        if (!running) {
            manager.cancel(REMOTE_NOTIF_ID)
            return
        }
        val channelId = "remote_control"
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            ctx.getSystemService(android.app.NotificationManager::class.java)?.createNotificationChannel(
                android.app.NotificationChannel(channelId, "کنترل از کامپیوتر", android.app.NotificationManager.IMPORTANCE_LOW)
            )
        }
        val ip = connectedIp
        val notification = androidx.core.app.NotificationCompat.Builder(ctx, channelId)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle("کنترل از کامپیوتر فعال است")
            .setContentText(if (ip != null) "متصل: $ip" else "منتظر جفت‌سازی")
            .setOngoing(true)
            .setAutoCancel(false)
            .build()
        try {
            manager.notify(REMOTE_NOTIF_ID, notification)
        } catch (e: SecurityException) {
            // notifications are not allowed
        }
    }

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
        updateRemoteNotification()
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
        updateRemoteNotification()
    }

    /** Ends the current connection and makes a new code. */
    fun disconnect() {
        connectedIp = null
        token = ""
        pairingCode = newCode()
        updateRemoteNotification()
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

            if (authed && path == "/api/events") {
                streamEvents(sock)
                return
            }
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
        if (path == "/pair" && method == "GET") return Response("200 OK", "text/html", loginPage())
        if (path == "/pair") {
            val code = parseForm(body)["code"].orEmpty()
            return when {
                connectedIp != null && connectedIp != ip ->
                    Response("409 Conflict", "text/plain", "یک کامپیوتر دیگر متصل است")
                code.isNotEmpty() && code == pairingCode -> {
                    connectedIp = ip
                    token = newToken()
                    updateRemoteNotification()
                    Response("200 OK", "text/html", page(), setCookie = "hisms=$token; Path=/; HttpOnly")
                }
                else -> Response("403 Forbidden", "text/plain", "کد اشتباه است")
            }
        }
        if (!authed) return Response("200 OK", "text/html", loginPage())
        return when (path) {
            "/" -> Response("200 OK", "text/html", page())
            "/api/conversations" -> Response("200 OK", "application/json", conversationsJson())
            "/api/phrases" -> Response("200 OK", "application/json", phrasesJson())
            "/api/messages" -> Response("200 OK", "application/json", messagesJson(query["address"].orEmpty()))
            "/api/send" ->
                if (method == "POST") send(body)
                else Response("405 Method Not Allowed", "text/plain", "")
            else -> Response("404 Not Found", "text/plain", "یافت نشد")
        }
    }

    /** Keeps a connection open; the page is told when something changed. */
    private fun streamEvents(sock: Socket) {
        val out = sock.getOutputStream()
        out.write("HTTP/1.1 200 OK\r\nContent-Type: text/event-stream; charset=utf-8\r\nCache-Control: no-cache\r\nConnection: keep-alive\r\n\r\n".toByteArray())
        out.flush()
        eventClients.add(out)
        try {
            while (running && !sock.isClosed) {
                Thread.sleep(15000)
                out.write(": ping\n\n".toByteArray())
                out.flush()
            }
        } catch (e: Exception) {
            // the computer disconnected
        } finally {
            eventClients.remove(out)
        }
    }

    /** Called when a message arrives or changes, so open pages refresh at once. */
    fun notifyChanged() {
        eventClients.forEach { out ->
            try {
                out.write("data: changed\n\n".toByteArray())
                out.flush()
            } catch (e: Exception) {
                eventClients.remove(out)
            }
        }
    }

    private fun nameFor(address: String): String {
        val ctx = appContext ?: return address
        val map = ContactsResolver(ctx).loadList()
            .flatMap { entry -> entry.numbers.map { phoneKey(it) to entry.name } }
            .toMap()
        return contactName(map, address)
    }

    private fun phrasesJson(): String {
        val ctx = appContext ?: return "[]"
        return AppSettings(ctx).phrases().joinToString(",", "[", "]") { jsonString(it) }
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
        val ctx = appContext
        if (ctx != null && AppSettings(ctx).remoteNoConfirm()) {
            val error = SmsRepository(ctx).sendSms(address, text)
            val message = error ?: "ارسال شد"
            return Response("200 OK", "application/json", "{\"ok\":${error == null},\"message\":${jsonString(message)}}")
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
            "{\"threadId\":${c.threadId},\"name\":${jsonString(nameFor(c.address))}," +
                "\"address\":${jsonString(c.address)},\"last\":${jsonString(c.lastMessage)}," +
                "\"time\":${c.lastTimestamp},\"unread\":${c.unreadCount}}"
        }
    }

    private fun messagesJson(address: String): String {
        val repo = SmsRepository(appContext ?: return "[]")
        val messages = repo.readAllMessages()
            .filter { phoneKey(it.address) == phoneKey(address) }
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
<meta name="viewport" content="width=device-width,initial-scale=1"><title>Hisms</title>
<style>
:root{--bg:#0e1420;--panel:#151d2c;--line:#243047;--text:#e6eaf2;--muted:#8a96ab;--accent:#3b82f6}
@media (prefers-color-scheme: light){:root{--bg:#f4f6fb;--panel:#ffffff;--line:#e3e8f2;--text:#1b2433;--muted:#6b7689;--accent:#2563eb}}
body{margin:0;min-height:100vh;display:flex;align-items:center;justify-content:center;background:var(--bg);color:var(--text);font-family:system-ui,Tahoma,sans-serif}
.card{background:var(--panel);border:1px solid var(--line);border-radius:20px;padding:28px;width:min(360px,92vw);text-align:center}
h2{margin:0 0 6px}p{color:var(--muted);margin:0 0 18px;font-size:14px}
input{width:100%;font-size:22px;letter-spacing:6px;text-align:center;padding:12px;border-radius:12px;border:1px solid var(--line);background:var(--bg);color:var(--text)}
button{margin-top:14px;width:100%;padding:12px;border:0;border-radius:12px;background:var(--accent);color:#fff;font-size:16px;cursor:pointer}
</style></head><body><div class="card"><h2>اتصال به Hisms</h2><p>کد ۶ رقمی که روی گوشی نشان داده می‌شود را وارد کن.</p>
<form method="post" action="/pair"><input name="code" inputmode="numeric" maxlength="6" autofocus><button>اتصال</button></form></div></body></html>"""

    private fun page(): String = """<!doctype html><html lang="fa" dir="rtl"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1"><title>Hisms</title>
<style>
:root{--bg:#0e1420;--panel:#151d2c;--line:#243047;--text:#e6eaf2;--muted:#8a96ab;--accent:#3b82f6;--in:#1e2738;--out:#2563eb}
@media (prefers-color-scheme: light){:root{--bg:#f4f6fb;--panel:#ffffff;--line:#e3e8f2;--text:#1b2433;--muted:#6b7689;--accent:#2563eb;--in:#eef2f8}}
*{box-sizing:border-box}
html,body{height:100%;margin:0}
body{font-family:system-ui,Tahoma,sans-serif;background:var(--bg);color:var(--text);display:flex;flex-direction:column}
header{padding:12px 16px;background:var(--panel);border-bottom:1px solid var(--line)}
header h1{font-size:18px;margin:0}
.wrap{flex:1;display:flex;min-height:0}
aside{width:340px;max-width:100%;background:var(--panel);border-left:1px solid var(--line);display:flex;flex-direction:column}
#search{margin:10px;padding:10px 12px;border-radius:12px;border:1px solid var(--line);background:var(--bg);color:var(--text);font-size:15px;outline:none}
#convs{overflow:auto;flex:1}
.row{display:flex;gap:10px;padding:10px 12px;cursor:pointer;align-items:center}
.row:hover,.row.active{background:var(--bg)}
.av{width:44px;height:44px;border-radius:50%;color:#fff;display:flex;align-items:center;justify-content:center;font-weight:700;flex:none}
.meta{flex:1;min-width:0}
.name{font-weight:600;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.last{font-size:13px;color:var(--muted);white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.side{text-align:start;font-size:12px;color:var(--muted);flex:none}
.badge{display:inline-block;background:var(--accent);color:#fff;border-radius:10px;padding:1px 7px;font-size:12px;margin-top:4px}
.small{font-size:12px;color:var(--muted)}
main{flex:1;display:flex;flex-direction:column;min-width:0;min-height:0;overflow:hidden}
#empty{margin:auto;color:var(--muted)}
#chatHead{display:none;padding:12px 16px;background:var(--panel);border-bottom:1px solid var(--line);align-items:center;gap:10px}
#msgs{flex:1;min-height:0;overflow:auto;padding:16px;display:none;flex-direction:column;gap:6px}
.b{max-width:72%;padding:8px 12px;border-radius:16px;line-height:1.7;white-space:pre-wrap;word-wrap:break-word;font-size:15px}
.b.in{background:var(--in);align-self:flex-start;border-bottom-right-radius:4px}
.b.out{background:var(--out);color:#fff;align-self:flex-end;border-bottom-left-radius:4px}
.t{font-size:11px;opacity:.7;margin-top:3px}
.day{align-self:center;font-size:12px;color:var(--muted);background:var(--panel);padding:3px 10px;border-radius:10px;margin:6px 0}
#status{font-size:12px;color:var(--muted);padding:0 16px}
#composer{display:none;padding:10px;background:var(--panel);border-top:1px solid var(--line);gap:8px;align-items:flex-end}
#text{flex:1;resize:none;max-height:140px;border-radius:14px;border:1px solid var(--line);background:var(--bg);color:var(--text);padding:10px 12px;font:inherit;font-size:15px;outline:none}
#send{background:var(--accent);color:#fff;border:0;border-radius:14px;padding:10px 18px;font-size:15px;cursor:pointer}
#send:disabled{opacity:.5;cursor:default}
.back{display:none;background:none;border:0;color:var(--accent);font-size:15px;cursor:pointer;padding:4px 8px}
#toast{position:fixed;bottom:20px;left:50%;transform:translateX(-50%);background:#111827;color:#fff;padding:10px 16px;border-radius:12px;display:none;font-size:14px}
#composer{flex-direction:column;align-items:stretch}
.crow{display:flex;gap:8px;align-items:flex-end}
.ic{background:none;border:0;font-size:22px;cursor:pointer;padding:4px}
#quick{display:flex;gap:6px;overflow-x:auto;padding-bottom:4px}
.chip{white-space:nowrap;border:1px solid var(--line);border-radius:50px;padding:6px 12px;background:var(--bg);color:var(--text);cursor:pointer;font-size:13px}
#emojis{display:none;grid-template-columns:repeat(8,1fr);gap:4px;max-height:170px;overflow:auto;padding:6px;background:var(--bg);border-radius:12px}
#emojis span{font-size:24px;cursor:pointer;text-align:center;padding:4px}
@media (max-width:700px){aside{width:100%}main{display:none}body.chat-open aside{display:none}body.chat-open main{display:flex}.back{display:inline-block}}
</style></head><body>
<header><h1>Hisms</h1></header>
<div class="wrap">
<aside><input id="search" placeholder="جستجو در گفتگوها"><div id="convs"></div></aside>
<main>
<div id="chatHead"><button class="back" onclick="closeChat()">بازگشت</button><div id="headAvWrap"></div><div><div class="name" id="headName"></div><div class="small" id="headAddr"></div></div></div>
<div id="empty">یک گفتگو را انتخاب کن</div>
<div id="msgs"></div>
<div id="status"></div>
<div id="composer"><div id="quick"></div><div id="emojis"></div><div class="crow"><button class="ic" onclick="toggleEmoji()">🙂</button><textarea id="text" rows="1" placeholder="پیام بنویس..."></textarea><button id="send" onclick="sendMsg()">ارسال</button></div></div>
</main></div>
<div id="toast"></div>
<script>
var convs=[],cur=null,timer=null;
var palette=["#26a69a","#5c6bc0","#ef5350","#ab47bc","#ffa726","#42a5f5","#66bb6a","#ec407a"];
function esc(s){return String(s==null?"":s).replace(/&/g,"&amp;").replace(/</g,"&lt;").replace(/>/g,"&gt;").replace(/"/g,"&quot;");}
function colorOf(s){var h=0,t=String(s||"");for(var i=0;i<t.length;i++){h=(h*31+t.charCodeAt(i))|0;}return palette[Math.abs(h)%palette.length];}
function letter(s){var t=String(s||"?").trim();return t.charAt(0).toUpperCase();}
function avatar(name,size){return '<div class="av" style="background:'+colorOf(name)+';width:'+size+'px;height:'+size+'px">'+esc(letter(name))+'</div>';}
function fmt(t){var d=new Date(t),n=new Date();if(d.toDateString()===n.toDateString()){return d.toLocaleTimeString("fa-IR",{hour:"2-digit",minute:"2-digit"});}return d.toLocaleDateString("fa-IR",{month:"short",day:"numeric"});}
function toast(msg){var el=document.getElementById("toast");el.textContent=msg;el.style.display="block";clearTimeout(el.t);el.t=setTimeout(function(){el.style.display="none";},2600);}
function setStatus(s){document.getElementById("status").textContent=s;}
var lastUnread=-1;
function loadList(){fetch("/api/conversations").then(function(r){return r.json();}).then(function(list){
 convs=list;renderList();
 var total=0;list.forEach(function(c){total+=c.unread;});
 if(lastUnread>=0&&total>lastUnread){beep();}
 document.title=total>0?("("+total+") Hisms"):"Hisms";
 lastUnread=total;
}).catch(function(){});}
function beep(){try{var A=window.AudioContext||window.webkitAudioContext;if(!A)return;var c=new A();var o=c.createOscillator();var g=c.createGain();o.connect(g);g.connect(c.destination);o.frequency.value=880;g.gain.value=0.05;o.start();o.stop(c.currentTime+0.15);}catch(e){}}
function renderList(){var q=document.getElementById("search").value.trim().toLowerCase();var h="";
 convs.filter(function(c){return !q||(String(c.name)+" "+String(c.address)).toLowerCase().indexOf(q)>=0;}).forEach(function(c){
  h+='<div class="row'+(cur&&cur.id===c.threadId?' active':'')+'" onclick="openChat('+c.threadId+')">'+avatar(c.name,44)+
   '<div class="meta"><div class="name">'+esc(c.name)+'</div><div class="last">'+esc(c.last)+'</div></div>'+
   '<div class="side">'+fmt(c.time)+(c.unread>0?'<br><span class="badge">'+c.unread+'</span>':'')+'</div></div>';});
 document.getElementById("convs").innerHTML=h||'<div class="small" style="padding:16px">گفتگویی پیدا نشد</div>';}
function openChat(id){var c=null;convs.forEach(function(x){if(x.threadId===id)c=x;});if(!c)return;
 cur=c;document.body.classList.add("chat-open");
 document.getElementById("empty").style.display="none";
 document.getElementById("chatHead").style.display="flex";
 document.getElementById("composer").style.display="flex";
 document.getElementById("msgs").style.display="flex";
 document.getElementById("headAvWrap").innerHTML=avatar(c.name,40);
 document.getElementById("headName").textContent=c.name;
 document.getElementById("headAddr").textContent=c.address;
 renderList();loadMsgs(true);
 clearInterval(timer);timer=setInterval(function(){loadMsgs(false);},4000);}
function closeChat(){cur=null;clearInterval(timer);document.body.classList.remove("chat-open");
 document.getElementById("empty").style.display="block";
 document.getElementById("chatHead").style.display="none";
 document.getElementById("composer").style.display="none";
 document.getElementById("msgs").style.display="none";
 renderList();}
function loadMsgs(scrollDown){if(!cur)return;var id=cur.id;
 fetch("/api/messages?address="+encodeURIComponent(cur.address)).then(function(r){return r.json();}).then(function(list){
  if(!cur||cur.id!==id)return;
  var box=document.getElementById("msgs");var nearBottom=box.scrollHeight-box.scrollTop-box.clientHeight<90;
  var h="",lastDay="";
  list.forEach(function(m){var d=new Date(m.time).toDateString();
   if(d!==lastDay){lastDay=d;h+='<div class="day">'+esc(new Date(m.time).toLocaleDateString("fa-IR",{weekday:"long",month:"long",day:"numeric"}))+'</div>';}
   h+='<div class="b '+(m.incoming?"in":"out")+'">'+esc(m.body)+'<div class="t">'+fmt(m.time)+(m.incoming?"":" ✓")+'</div></div>';});
  box.innerHTML=h;
  if(scrollDown||nearBottom){setTimeout(function(){box.scrollTop=box.scrollHeight;},0);}
 }).catch(function(){});}
function sendMsg(){var box=document.getElementById("text");var t=box.value.trim();if(!t||!cur)return;
 var btn=document.getElementById("send");btn.disabled=true;setStatus("منتظر تأیید روی گوشی...");
 fetch("/api/send",{method:"POST",headers:{"Content-Type":"application/x-www-form-urlencoded"},
  body:"address="+encodeURIComponent(cur.address)+"&text="+encodeURIComponent(t)})
 .then(function(r){return r.json();}).then(function(j){btn.disabled=false;setStatus("");toast(j.message);
  if(j.ok){box.value="";box.style.height="auto";loadMsgs(true);loadList();}})
 .catch(function(){btn.disabled=false;setStatus("");toast("اتصال قطع شد");});}
var textBox=document.getElementById("text");
textBox.addEventListener("input",function(){this.style.height="auto";this.style.height=Math.min(this.scrollHeight,140)+"px";});
textBox.addEventListener("keydown",function(e){if(e.key==="Enter"&&!e.shiftKey){e.preventDefault();sendMsg();}});
document.getElementById("search").addEventListener("input",renderList);
var EMO=["😀","😂","😍","🥰","😊","😎","🤔","😢","😡","👍","👏","🙏","❤️","🔥","🎉","💯","✅","❌","🤝","🌹","😘","🙈","😴","😅","👌","🥳","😭","🤩","💪","🎁"];
(function(){var box=document.getElementById("emojis");var h="";EMO.forEach(function(e){h+='<span onclick="insertText(\''+e+'\')">'+e+'</span>';});box.innerHTML=h;})();
function toggleEmoji(){var b=document.getElementById("emojis");b.style.display=b.style.display==="grid"?"none":"grid";}
function insertText(t){var box=document.getElementById("text");var s=box.selectionStart||box.value.length;box.value=box.value.slice(0,s)+t+box.value.slice(s);box.focus();}
function loadPhrases(){fetch("/api/phrases").then(function(r){return r.json();}).then(function(list){var h="";list.forEach(function(p){h+='<span class="chip" onclick="insertText(this.textContent)">'+esc(p)+'</span>';});document.getElementById("quick").innerHTML=h;}).catch(function(){});}
loadList();
loadPhrases();
setInterval(loadList,10000);
try{var es=new EventSource("/api/events");es.onmessage=function(){loadList();if(cur)loadMsgs(false);};}catch(e){}
</script></body></html>"""

    private fun localIpOrNull(): String? = localIp()
}
