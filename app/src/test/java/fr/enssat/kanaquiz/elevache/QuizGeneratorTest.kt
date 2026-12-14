package fr.enssat.kanaquiz.elevache

import fr.enssat.kanaquiz.elevache.data.Kana
import fr.enssat.kanaquiz.elevache.data.Kanji
import fr.enssat.kanaquiz.elevache.data.KanjiInfo
import fr.enssat.kanaquiz.elevache.quiz.QuestionType
import fr.enssat.kanaquiz.elevache.quiz.QuizGenerator
import fr.enssat.kanaquiz.elevache.quiz.QuizSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizGeneratorTest {

    private val kanas = List(20) { Kana("char$it", "romaji$it") }

    private fun kanji(char: String, grade: Int, vararg readings: String): Kanji {
        return Kanji(char, KanjiInfo(grade, listOf("Meaning $char"), readings.toList(), emptyList()))
    }

    @Test
    fun questionsHaveFourChoicesWithTheCorrectAnswer() {
        val generator = QuizGenerator(kanas, kanas, emptyList())
        val questions = generator.generate(QuizSettings(questionCount = 10))

        assertEquals(10, questions.size)
        assertEquals(10, questions.map { it.prompt }.distinct().size)
        for (question in questions) {
            assertEquals(4, question.choices.distinct().size)
            assertTrue(question.correctAnswer in question.choices)
        }
    }

    @Test
    fun battleUsesOnlyKanjisOfTheGrade() {
        val easy = List(10) { kanji("easy$it", 1, "a$it") }
        val hard = List(10) { kanji("hard$it", 5, "b$it") }
        val questions = QuizGenerator(kanas, kanas, easy + hard).generateBattle(1, 10)

        assertEquals(10, questions.size)
        for (question in questions) {
            assertTrue(question.choices.none { it.contains("hard") })
        }
    }

    @Test
    fun wrongChoicesNeverShareTheReading() {
        val kanjis = listOf(
            kanji("A", 1, "a"),
            kanji("B", 1, "b", "a"),
            kanji("C", 1, "c"),
            kanji("D", 1, "d"),
            kanji("E", 1, "e")
        )
        val settings = QuizSettings(
            category = Category.KANJI,
            questionType = QuestionType.READING_TO_CHARACTER,
            questionCount = 5
        )

        repeat(50) {
            val questions = QuizGenerator(kanas, kanas, kanjis).generate(settings)
            val question = questions.first { it.prompt == "a" }
            assertFalse("B" in question.choices)
        }
    }
}
