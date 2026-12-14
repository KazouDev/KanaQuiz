package fr.enssat.kanaquiz.elevache

import fr.enssat.kanaquiz.elevache.quiz.AnswerResult
import fr.enssat.kanaquiz.elevache.quiz.Question
import fr.enssat.kanaquiz.elevache.quiz.QuestionType
import fr.enssat.kanaquiz.elevache.stats.GradeCalculator
import fr.enssat.kanaquiz.elevache.stats.QuizResult
import org.junit.Assert.assertEquals
import org.junit.Test

class GradeCalculatorTest {

    private fun result(score: Double): QuizResult {
        return QuizResult(date = 0, title = "Test", correctCount = 5, questionCount = 10, score = score)
    }

    @Test
    fun quizScoreUsesDifficulty() {
        val question = Question(QuestionType.CHARACTER_TO_MEANING, "水", null, listOf("Water"), "Water", "すい", 4)
        val questions = List(10) { question }
        val results = List(8) { AnswerResult.CORRECT } + AnswerResult.WRONG + AnswerResult.NOT_ANSWERED

        assertEquals(3.2, GradeCalculator.quizScore(questions, results), 0.001)
    }

    @Test
    fun gradeIsZeroWithoutResult() {
        assertEquals(0.0, GradeCalculator.grade(emptyList()), 0.001)
        assertEquals(1, GradeCalculator.quizGrade(emptyList()))
    }

    @Test
    fun gradeUsesOnlyLastTenQuizzes() {
        val results = List(5) { result(9.0) } + List(10) { result(2.0) }

        assertEquals(2.0, GradeCalculator.grade(results), 0.001)
    }

    @Test
    fun quizGradeIsLimitedToEight() {
        assertEquals(8, GradeCalculator.quizGrade(listOf(result(9.0))))
    }
}
