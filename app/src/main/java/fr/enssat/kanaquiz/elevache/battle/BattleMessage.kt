package fr.enssat.kanaquiz.elevache.battle

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

const val PROTOCOL_VERSION = 1
const val DRAW = "draw"

object Kind {
    const val JOIN = "join"
    const val JOIN_ACK = "joinACK"
    const val READY = "ready"
    const val START_GAME = "start_game"
    const val SEND_QUESTION = "send_question"
    const val SUBMIT_ANSWER = "submit_answer"
    const val END_QUESTION = "end_question"
    const val END_GAME = "end_game"
    const val LEAVE = "leave"
}

object QuestionKind {
    const val KANJI = "kanji"
    const val WORD = "word"
}

@Serializable
data class BattleMessage(
    val version: Int = PROTOCOL_VERSION,
    val kind: String,
    val payload: JsonObject,
    val timestamp: String,
    val user: String
)

@Serializable
data class JoinPayload(
    val user: String,
    val grade: Int
)

@Serializable
data class StartGamePayload(
    val amount: Int,
    val grade: Int
)

@Serializable
data class BattleQuestion(
    val kind: String,
    val answers: List<String>,
    val enonce: String
)

@Serializable
data class SendQuestionPayload(
    val question: BattleQuestion,
    @SerialName("question_number")
    val questionNumber: Int
)

@Serializable
data class SubmitAnswerPayload(
    @SerialName("question_number")
    val questionNumber: Int,
    val answer: String
)

@Serializable
data class EndQuestionPayload(
    @SerialName("question_number")
    val questionNumber: Int,
    val answer: String,
    @SerialName("score_host")
    val scoreHost: Int,
    @SerialName("score_client")
    val scoreClient: Int
)

@Serializable
data class EndGamePayload(
    val winner: String,
    @SerialName("score_host")
    val scoreHost: Int,
    @SerialName("score_client")
    val scoreClient: Int
)
