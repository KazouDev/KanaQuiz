package fr.enssat.kanaquiz.elevache

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import fr.enssat.kanaquiz.elevache.battle.BattleMessage
import fr.enssat.kanaquiz.elevache.battle.BattleQuestion
import fr.enssat.kanaquiz.elevache.battle.BattleSocket
import fr.enssat.kanaquiz.elevache.battle.DRAW
import fr.enssat.kanaquiz.elevache.battle.EndGamePayload
import fr.enssat.kanaquiz.elevache.battle.EndQuestionPayload
import fr.enssat.kanaquiz.elevache.battle.JoinPayload
import fr.enssat.kanaquiz.elevache.battle.Kind
import fr.enssat.kanaquiz.elevache.battle.PROTOCOL_VERSION
import fr.enssat.kanaquiz.elevache.battle.QuestionKind
import fr.enssat.kanaquiz.elevache.battle.SendQuestionPayload
import fr.enssat.kanaquiz.elevache.battle.ServerSettings
import fr.enssat.kanaquiz.elevache.battle.StartGamePayload
import fr.enssat.kanaquiz.elevache.battle.SubmitAnswerPayload
import fr.enssat.kanaquiz.elevache.quiz.AnswerResult
import fr.enssat.kanaquiz.elevache.quiz.HistoryEntry
import fr.enssat.kanaquiz.elevache.quiz.PlayerAnswer
import fr.enssat.kanaquiz.elevache.quiz.Question
import fr.enssat.kanaquiz.elevache.quiz.QuestionType
import fr.enssat.kanaquiz.elevache.quiz.QuizGenerator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.random.Random

const val BATTLE_QUESTION_COUNT = 10

enum class BattlePhase {
    CONNECTING,
    LOBBY,
    WAITING_OPPONENT,
    WAITING_READY,
    PLAYING,
    FINISHED
}

class BattleViewModel(application: Application) : AndroidViewModel(application) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val socket = BattleSocket(
        settings = ServerSettings(application),
        onMessage = { text -> viewModelScope.launch { receive(text) } },
        onError = { message -> viewModelScope.launch { error = message } },
        onConnected = {
            viewModelScope.launch {
                error = null
                if (phase == BattlePhase.LOBBY) {
                    refreshRooms()
                }
            }
        }
    )

    private var generator: QuizGenerator? = null
    private var questions = emptyList<Question>()
    private var hostAnswer: String? = null
    private var clientAnswer: String? = null
    private var nextJob: Job? = null
    private var connectJob: Job? = null

    var phase by mutableStateOf(BattlePhase.CONNECTING)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var rooms by mutableStateOf(emptyList<String>())
        private set
    var myName by mutableStateOf("Joueur" + Random.nextInt(100, 1000))
    var myGrade by mutableIntStateOf(1)
    var roomName by mutableStateOf("")
        private set
    var isHost by mutableStateOf(false)
        private set
    var opponentName by mutableStateOf<String?>(null)
        private set
    var opponentGrade by mutableIntStateOf(0)
        private set
    var isReady by mutableStateOf(false)
        private set
    var opponentLeft by mutableStateOf(false)
        private set
    var hasForfeited by mutableStateOf(false)
        private set
    var amount by mutableIntStateOf(0)
        private set
    var gameGrade by mutableIntStateOf(1)
        private set
    var questionNumber by mutableIntStateOf(0)
        private set
    var question by mutableStateOf<BattleQuestion?>(null)
        private set
    var myAnswer by mutableStateOf<String?>(null)
        private set
    var correctAnswer by mutableStateOf<String?>(null)
        private set
    var scoreHost by mutableIntStateOf(0)
        private set
    var scoreClient by mutableIntStateOf(0)
        private set
    var winner by mutableStateOf<String?>(null)
        private set
    var opponentAnswer by mutableStateOf<String?>(null)
        private set
    var history by mutableStateOf(emptyList<HistoryEntry>())
        private set
    var hostResults by mutableStateOf(emptyList<AnswerResult>())
        private set
    var clientResults by mutableStateOf(emptyList<AnswerResult>())
        private set

    fun open(grade: Int, newGenerator: QuizGenerator) {
        generator = newGenerator
        if (phase == BattlePhase.CONNECTING && connectJob?.isActive != true) {
            myGrade = grade
            connect()
        }
    }

    fun connect() {
        socket.disconnect()
        reset()
        phase = BattlePhase.CONNECTING
        error = null
        connectJob = viewModelScope.launch {
            try {
                val token = withContext(Dispatchers.IO) { socket.login() }
                socket.connect(token)
                phase = BattlePhase.LOBBY
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "Erreur de connexion"
            }
        }
    }

    fun refreshRooms() {
        socket.getRooms { list ->
            viewModelScope.launch { rooms = list }
        }
    }

    fun createRoom(name: String) {
        if (name.isBlank() || myName.isBlank()) {
            error = "Choisis un pseudo et un nom de room"
            return
        }
        if (name in rooms) {
            error = "Cette room existe déjà"
            return
        }
        enterRoom(name, true)
    }

    fun joinRoom(name: String) {
        if (myName.isBlank()) {
            error = "Choisis un pseudo"
            return
        }
        enterRoom(name, false)
    }

    private fun enterRoom(name: String, host: Boolean) {
        error = null
        socket.signin(myName, name) { signinError ->
            viewModelScope.launch {
                if (signinError != null) {
                    error = signinError
                } else {
                    roomName = name
                    isHost = host
                    phase = BattlePhase.WAITING_OPPONENT
                    if (!host) {
                        send(Kind.JOIN, json.encodeToJsonElement(JoinPayload(myName, myGrade)).jsonObject)
                    }
                }
            }
        }
    }

    fun setReady() {
        isReady = true
        send(Kind.READY, JsonObject(emptyMap()))
    }

    fun selectAnswer(answer: String) {
        if (myAnswer != null || correctAnswer != null) {
            return
        }
        myAnswer = answer
        if (isHost) {
            hostAnswer = answer
            checkEndQuestion()
        } else {
            send(Kind.SUBMIT_ANSWER, json.encodeToJsonElement(SubmitAnswerPayload(questionNumber, answer)).jsonObject)
        }
    }

    fun forfeit() {
        if (phase != BattlePhase.PLAYING) {
            return
        }
        nextJob?.cancel()
        send(Kind.LEAVE, JsonObject(emptyMap()))
        hasForfeited = true
        winner = opponentName ?: ""
        phase = BattlePhase.FINISHED
    }

    private fun receiveLeave() {
        nextJob?.cancel()
        opponentLeft = true
        if (phase == BattlePhase.PLAYING) {
            winner = myName
            phase = BattlePhase.FINISHED
        }
    }

    fun leave() {
        connectJob?.cancel()
        if (phase == BattlePhase.WAITING_OPPONENT || phase == BattlePhase.WAITING_READY || phase == BattlePhase.PLAYING) {
            send(Kind.LEAVE, JsonObject(emptyMap()))
        }
        socket.disconnect()
        reset()
        phase = BattlePhase.CONNECTING
    }

    fun myScore(): Int {
        return if (isHost) scoreHost else scoreClient
    }

    fun opponentScore(): Int {
        return if (isHost) scoreClient else scoreHost
    }

    private fun reset() {
        nextJob?.cancel()
        questions = emptyList()
        hostAnswer = null
        clientAnswer = null
        roomName = ""
        isHost = false
        opponentName = null
        opponentGrade = 0
        isReady = false
        opponentLeft = false
        hasForfeited = false
        amount = 0
        questionNumber = 0
        question = null
        myAnswer = null
        correctAnswer = null
        scoreHost = 0
        scoreClient = 0
        winner = null
        opponentAnswer = null
        history = emptyList()
        hostResults = emptyList()
        clientResults = emptyList()
        rooms = emptyList()
    }

    private fun send(kind: String, payload: JsonObject) {
        val message = BattleMessage(
            version = PROTOCOL_VERSION,
            kind = kind,
            payload = payload,
            timestamp = now(),
            user = myName
        )
        socket.send(json.encodeToString(message))
    }

    private fun now(): String {
        val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        format.timeZone = TimeZone.getTimeZone("UTC")
        return format.format(Date())
    }

    private fun receive(text: String) {
        val message = try {
            json.decodeFromString<BattleMessage>(text)
        } catch (e: Exception) {
            return
        }
        if (message.version != PROTOCOL_VERSION || message.user == myName || phase == BattlePhase.FINISHED) {
            return
        }
        try {
            if (isHost) {
                receiveAsHost(message)
            } else {
                receiveAsClient(message)
            }
        } catch (e: Exception) {
            error = "Message invalide reçu : ${message.kind}"
        }
    }

    private fun receiveAsHost(message: BattleMessage) {
        when (message.kind) {
            Kind.JOIN -> {
                if (opponentName != null) {
                    return
                }
                val payload = json.decodeFromJsonElement<JoinPayload>(message.payload)
                opponentName = payload.user
                opponentGrade = payload.grade
                phase = BattlePhase.WAITING_READY
                send(Kind.JOIN_ACK, json.encodeToJsonElement(JoinPayload(myName, myGrade)).jsonObject)
            }

            Kind.READY -> {
                if (phase == BattlePhase.WAITING_READY && message.user == opponentName) {
                    startGame()
                }
            }

            Kind.SUBMIT_ANSWER -> {
                if (message.user != opponentName) {
                    return
                }
                val payload = json.decodeFromJsonElement<SubmitAnswerPayload>(message.payload)
                if (payload.questionNumber == questionNumber && clientAnswer == null && correctAnswer == null) {
                    clientAnswer = payload.answer
                    checkEndQuestion()
                }
            }

            Kind.LEAVE -> receiveLeave()
        }
    }

    private fun receiveAsClient(message: BattleMessage) {
        when (message.kind) {
            Kind.JOIN_ACK -> {
                val payload = json.decodeFromJsonElement<JoinPayload>(message.payload)
                opponentName = payload.user
                opponentGrade = payload.grade
                phase = BattlePhase.WAITING_READY
            }

            Kind.START_GAME -> {
                val payload = json.decodeFromJsonElement<StartGamePayload>(message.payload)
                amount = payload.amount
                gameGrade = payload.grade
                scoreHost = 0
                scoreClient = 0
                history = emptyList()
                resetResults()
                phase = BattlePhase.PLAYING
            }

            Kind.SEND_QUESTION -> {
                val payload = json.decodeFromJsonElement<SendQuestionPayload>(message.payload)
                questionNumber = payload.questionNumber
                question = payload.question
                myAnswer = null
                opponentAnswer = null
                correctAnswer = null
                phase = BattlePhase.PLAYING
            }

            Kind.SUBMIT_ANSWER -> {
                val payload = json.decodeFromJsonElement<SubmitAnswerPayload>(message.payload)
                if (payload.questionNumber == questionNumber) {
                    opponentAnswer = payload.answer
                }
            }

            Kind.END_QUESTION -> {
                val payload = json.decodeFromJsonElement<EndQuestionPayload>(message.payload)
                if (payload.questionNumber == questionNumber && correctAnswer == null) {
                    correctAnswer = payload.answer
                    addToHistory(payload.answer)
                    saveResults(payload.scoreHost > scoreHost, payload.scoreClient > scoreClient)
                }
                scoreHost = payload.scoreHost
                scoreClient = payload.scoreClient
            }

            Kind.END_GAME -> {
                val payload = json.decodeFromJsonElement<EndGamePayload>(message.payload)
                winner = payload.winner
                scoreHost = payload.scoreHost
                scoreClient = payload.scoreClient
                phase = BattlePhase.FINISHED
            }

            Kind.LEAVE -> receiveLeave()
        }
    }

    private fun startGame() {
        val currentGenerator = generator ?: return
        gameGrade = myGrade
        questions = currentGenerator.generateBattle(gameGrade, BATTLE_QUESTION_COUNT)
        amount = questions.size
        scoreHost = 0
        scoreClient = 0
        history = emptyList()
        resetResults()
        send(Kind.START_GAME, json.encodeToJsonElement(StartGamePayload(amount, gameGrade)).jsonObject)
        phase = BattlePhase.PLAYING
        sendQuestion(0)
    }

    private fun sendQuestion(number: Int) {
        val current = questions[number]
        val kind = if (current.type == QuestionType.CHARACTER_TO_MEANING) QuestionKind.KANJI else QuestionKind.WORD
        val battleQuestion = BattleQuestion(kind, current.choices, current.prompt)

        questionNumber = number
        question = battleQuestion
        myAnswer = null
        opponentAnswer = null
        correctAnswer = null
        hostAnswer = null
        clientAnswer = null
        send(Kind.SEND_QUESTION, json.encodeToJsonElement(SendQuestionPayload(battleQuestion, number)).jsonObject)
    }

    private fun checkEndQuestion() {
        if (hostAnswer == null || clientAnswer == null) {
            return
        }
        val answer = questions[questionNumber].correctAnswer
        if (hostAnswer == answer) {
            scoreHost++
        }
        if (clientAnswer == answer) {
            scoreClient++
        }
        correctAnswer = answer
        opponentAnswer = clientAnswer
        addToHistory(answer)
        saveResults(hostAnswer == answer, clientAnswer == answer)
        send(Kind.SUBMIT_ANSWER, json.encodeToJsonElement(SubmitAnswerPayload(questionNumber, hostAnswer ?: "")).jsonObject)
        val payload = EndQuestionPayload(questionNumber, answer, scoreHost, scoreClient)
        send(Kind.END_QUESTION, json.encodeToJsonElement(payload).jsonObject)

        nextJob = viewModelScope.launch {
            delay(2000)
            if (questionNumber < amount - 1) {
                sendQuestion(questionNumber + 1)
            } else {
                endGame()
            }
        }
    }

    fun myResults(): List<AnswerResult> {
        return if (isHost) hostResults else clientResults
    }

    fun opponentResults(): List<AnswerResult> {
        return if (isHost) clientResults else hostResults
    }

    private fun resetResults() {
        hostResults = List(amount) { AnswerResult.NOT_ANSWERED }
        clientResults = List(amount) { AnswerResult.NOT_ANSWERED }
    }

    private fun saveResults(hostCorrect: Boolean, clientCorrect: Boolean) {
        if (questionNumber >= hostResults.size) {
            return
        }
        val newHost = hostResults.toMutableList()
        val newClient = clientResults.toMutableList()
        newHost[questionNumber] = if (hostCorrect) AnswerResult.CORRECT else AnswerResult.WRONG
        newClient[questionNumber] = if (clientCorrect) AnswerResult.CORRECT else AnswerResult.WRONG
        hostResults = newHost
        clientResults = newClient
    }

    private fun addToHistory(answer: String) {
        val current = question ?: return
        history = history + HistoryEntry(
            instruction = instructionOf(current.kind),
            prompt = current.enonce,
            correctAnswer = answer,
            answers = listOf(
                PlayerAnswer(myName, myAnswer),
                PlayerAnswer(opponentName ?: "Adversaire", opponentAnswer)
            )
        )
    }

    private fun endGame() {
        winner = when {
            scoreHost > scoreClient -> myName
            scoreClient > scoreHost -> opponentName ?: ""
            else -> DRAW
        }
        send(Kind.END_GAME, json.encodeToJsonElement(EndGamePayload(winner ?: DRAW, scoreHost, scoreClient)).jsonObject)
        phase = BattlePhase.FINISHED
    }

    override fun onCleared() {
        socket.disconnect()
        super.onCleared()
    }
}

fun instructionOf(kind: String): String {
    if (kind == QuestionKind.KANJI) {
        return QuestionType.CHARACTER_TO_MEANING.instruction
    }
    return QuestionType.MEANING_TO_CHARACTER.instruction
}
