package fr.enssat.kanaquiz.elevache.battle

import fr.enssat.kanaquiz.elevache.BuildConfig
import io.socket.client.Ack
import io.socket.client.IO
import io.socket.client.Manager
import io.socket.client.Socket
import io.socket.engineio.client.transports.WebSocket
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class BattleSocket(
    private val onMessage: (String) -> Unit,
    private val onError: (String) -> Unit,
    private val onConnected: () -> Unit
) {

    private var socket: Socket? = null
    private var user = ""
    private var room = ""

    fun login(): String {
        if (BuildConfig.BATTLE_SERVER_URL.isEmpty()) {
            throw Exception("URL du serveur manquante : ajoutez battle.serverUrl dans local.properties")
        }
        if (BuildConfig.BATTLE_CLIENT_ID.isEmpty()) {
            throw Exception("Identifiants manquants : ajoutez battle.clientId et battle.clientSecret dans local.properties")
        }
        val body = buildJsonObject {
            put("username", BuildConfig.BATTLE_CLIENT_ID)
            put("password", BuildConfig.BATTLE_CLIENT_SECRET)
        }

        val connection = URL("${BuildConfig.BATTLE_SERVER_URL}/auth/login").openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.setRequestProperty("accept", "application/json")
            connection.setRequestProperty("content-type", "application/json")
            connection.doOutput = true
            connection.outputStream.use { it.write(body.toString().toByteArray()) }

            if (connection.responseCode != 200) {
                throw Exception("Connexion refusée par le serveur (code ${connection.responseCode})")
            }
            val text = connection.inputStream.bufferedReader().use { it.readText() }
            return Json.parseToJsonElement(text).jsonObject.getValue("token").jsonPrimitive.content
        } finally {
            connection.disconnect()
        }
    }

    fun connect(token: String) {
        val options = IO.Options()
        options.transports = arrayOf(WebSocket.NAME)
        options.auth = mapOf("token" to token)

        val newSocket = IO.socket(BuildConfig.BATTLE_SERVER_URL, options)

        newSocket.on("message") { args ->
            val message = args.firstOrNull()
            if (message is JSONObject) {
                onMessage(message.optString("text"))
            }
        }

        newSocket.on(Socket.EVENT_CONNECT) {
            onConnected()
        }

        newSocket.on(Socket.EVENT_CONNECT_ERROR) {
            onError("Impossible de se connecter au serveur")
        }

        newSocket.on(Socket.EVENT_DISCONNECT) { args ->
            if (args.firstOrNull() == "io server disconnect") {
                newSocket.connect()
            }
        }

        newSocket.io().on(Manager.EVENT_RECONNECT) {
            if (room.isNotEmpty()) {
                val data = JSONObject().put("user", user).put("room", room)
                newSocket.emit("updateSocketId", data)
            }
        }

        newSocket.connect()
        socket = newSocket
    }

    fun getRooms(onResult: (List<String>) -> Unit) {
        socket?.emit("getRooms", Ack { args ->
            val rooms = mutableListOf<String>()
            val array = args.firstOrNull()
            if (array is JSONArray) {
                for (i in 0 until array.length()) {
                    rooms.add(array.getString(i))
                }
            }
            onResult(rooms)
        })
    }

    fun signin(newUser: String, newRoom: String, onResult: (String?) -> Unit) {
        user = newUser
        room = newRoom
        val data = JSONObject().put("user", newUser).put("room", newRoom)
        socket?.emit("signin", data, Ack { args ->
            val error = args.firstOrNull()
            if (error == null || error == JSONObject.NULL) {
                onResult(null)
            } else {
                onResult(error.toString())
            }
        })
    }

    fun send(text: String) {
        socket?.emit("sendMessage", text, Ack { args ->
            val error = args.firstOrNull()
            if (error != null && error != JSONObject.NULL) {
                onError("Message non envoyé : $error")
            }
        })
    }

    fun disconnect() {
        socket?.off()
        socket?.disconnect()
        socket = null
        user = ""
        room = ""
    }
}
