package fr.enssat.kanaquiz.elevache

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.enssat.kanaquiz.elevache.quiz.Question
import fr.enssat.kanaquiz.elevache.quiz.QuizGenerator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
        for (player in 0..1) {
            if (answers[player] == correctAnswer) {
                newScores[player]++
            }
        }
        scores = newScores
        showCorrection = true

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
