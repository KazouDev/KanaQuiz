package fr.enssat.kanaquiz.elevache

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.enssat.kanaquiz.elevache.quiz.AnswerResult
import fr.enssat.kanaquiz.elevache.quiz.HistoryEntry
import fr.enssat.kanaquiz.elevache.quiz.PlayerAnswer
import fr.enssat.kanaquiz.elevache.quiz.Question
import fr.enssat.kanaquiz.elevache.quiz.QuizGenerator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

val LOCAL_PLAYER_NAMES = listOf("Joueur du bas", "Joueur du haut")

class LocalBattleViewModel : ViewModel() {

    private var generator: QuizGenerator? = null
    private var grade = 1
    private var nextJob: Job? = null

    var questions by mutableStateOf(emptyList<Question>())
        private set
    var index by mutableIntStateOf(0)
        private set
    var answers by mutableStateOf(listOf<String?>(null, null))
        private set
    var scores by mutableStateOf(listOf(0, 0))
        private set
    var showCorrection by mutableStateOf(false)
        private set
    var isFinished by mutableStateOf(false)
        private set
    var history by mutableStateOf(emptyList<HistoryEntry>())
        private set
    var playerResults by mutableStateOf(listOf(emptyList<AnswerResult>(), emptyList()))
        private set

    fun start(newGenerator: QuizGenerator, newGrade: Int) {
        generator = newGenerator
        grade = newGrade
        replay()
    }

    fun replay() {
        val currentGenerator = generator ?: return
        nextJob?.cancel()
        questions = currentGenerator.generateBattle(grade, BATTLE_QUESTION_COUNT)
        index = 0
        answers = listOf(null, null)
        scores = listOf(0, 0)
        showCorrection = false
        isFinished = false
        history = emptyList()
        playerResults = List(2) { List(questions.size) { AnswerResult.NOT_ANSWERED } }
    }

    fun currentQuestion(): Question {
        return questions[index]
    }

    fun selectAnswer(player: Int, answer: String) {
        if (answers[player] != null || showCorrection) {
            return
        }
        val newAnswers = answers.toMutableList()
        newAnswers[player] = answer
        answers = newAnswers

        if (answers[0] != null && answers[1] != null) {
            endQuestion()
        }
    }

    private fun endQuestion() {
        val correctAnswer = currentQuestion().correctAnswer
        val newScores = scores.toMutableList()
        val newResults = playerResults.map { it.toMutableList() }
        for (player in 0..1) {
            if (answers[player] == correctAnswer) {
                newScores[player]++
                newResults[player][index] = AnswerResult.CORRECT
            } else {
                newResults[player][index] = AnswerResult.WRONG
            }
        }
        scores = newScores
        playerResults = newResults
        showCorrection = true
        val question = currentQuestion()
        history = history + HistoryEntry(
            instruction = question.type.instruction,
            prompt = question.prompt,
            correctAnswer = correctAnswer,
            answers = listOf(
                PlayerAnswer(LOCAL_PLAYER_NAMES[0], answers[0]),
                PlayerAnswer(LOCAL_PLAYER_NAMES[1], answers[1])
            )
        )

        nextJob = viewModelScope.launch {
            delay(1500)
            showCorrection = false
            answers = listOf(null, null)
            if (index < questions.size - 1) {
                index++
            } else {
                isFinished = true
            }
        }
    }
}
