package fr.enssat.kanaquiz.elevache.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.enssat.kanaquiz.elevache.Category
import fr.enssat.kanaquiz.elevache.QuizViewModel
import fr.enssat.kanaquiz.elevache.quiz.AnswerResult
import fr.enssat.kanaquiz.elevache.quiz.HistoryEntry
import fr.enssat.kanaquiz.elevache.quiz.Question
import fr.enssat.kanaquiz.elevache.quiz.QuestionType
import fr.enssat.kanaquiz.elevache.quiz.QuizSettings
import fr.enssat.kanaquiz.elevache.ui.theme.correctTextColor
import fr.enssat.kanaquiz.elevache.ui.theme.MyApplicationTheme
import fr.enssat.kanaquiz.elevache.ui.theme.wrongTextColor

@Composable
fun QuizScreen(
    viewModel: QuizViewModel,
    onReplay: () -> Unit,
    onSettings: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (viewModel.questions.isEmpty()) {
        return
    }
    if (viewModel.isFinished) {
        QuizResult(
            score = viewModel.score(),
            results = viewModel.results,
            history = viewModel.history,
            onReplay = onReplay,
            onSettings = onSettings,
            onHome = onHome,
            modifier = modifier
        )
    } else {
        QuizQuestion(
            question = viewModel.currentQuestion(),
            number = viewModel.index + 1,
            settings = viewModel.settings,
            results = viewModel.results,
            selectedAnswer = viewModel.selectedAnswer,
            onSelect = { viewModel.selectAnswer(it) },
            onNext = { viewModel.next() },
            onListen = { viewModel.speakQuestion() },
            onQuit = onSettings,
            modifier = modifier
        )
    }
}

@Composable
private fun QuizQuestion(
    question: Question,
    number: Int,
    settings: QuizSettings,
    results: List<AnswerResult>,
    selectedAnswer: String?,
    onSelect: (String) -> Unit,
    onNext: () -> Unit,
    onListen: () -> Unit,
    onQuit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Question $number / ${results.size}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onQuit) {
                    Text("Quitter")
                }
            }

            ResultBar(results = results, currentIndex = number - 1)

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = question.type.instruction,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center
                    )
                    QuizText(
                        text = question.prompt,
                        inJapanese = question.type.promptInJapanese,
                        fontSize = if (question.type.promptInJapanese) 96.sp else 36.sp
                    )
                    if (question.hint != null) {
                        Text(
                            text = question.hint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (settings.debug) {
                        Text(
                            text = "Debug : bonne réponse = ${question.correctAnswer}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    if (settings.tts && question.type.canListen) {
                        Spacer(modifier = Modifier.height(8.dp))
                        FilledTonalButton(onClick = onListen) {
                            Text("Écouter")
                        }
                    }
                }
            }

            for (choice in question.choices) {
                AnswerButton(
                    text = choice,
                    inJapanese = question.type.answerInJapanese,
                    isCorrect = choice == question.correctAnswer,
                    isSelected = choice == selectedAnswer,
                    showCorrection = selectedAnswer != null,
                    onClick = { onSelect(choice) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (selectedAnswer != null) {
            AnswerFeedback(
                isCorrect = selectedAnswer == question.correctAnswer,
                correctAnswer = question.correctAnswer,
                onNext = onNext
            )
        }
    }
}

@Composable
private fun AnswerFeedback(isCorrect: Boolean, correctAnswer: String, onNext: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = if (isCorrect) "Bonne réponse !" else "Raté, la bonne réponse était : $correctAnswer",
            color = if (isCorrect) correctTextColor() else wrongTextColor(),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
        if (!isCorrect) {
            Button(onClick = onNext, modifier = Modifier.fillMaxWidth()) {
                Text("Suivant")
            }
        }
    }
}

@Composable
private fun QuizResult(
    score: Int,
    results: List<AnswerResult>,
    history: List<HistoryEntry>,
    onReplay: () -> Unit,
    onSettings: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val message = when {
        score == results.size -> "Parfait !"
        score >= results.size * 0.7 -> "Très bien !"
        score >= results.size * 0.4 -> "Pas mal, continue !"
        else -> "Courage, entraîne-toi encore !"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(text = "Quiz terminé", style = MaterialTheme.typography.headlineMedium)
        Text(
            text = "$score / ${results.size}",
            fontSize = 72.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(text = message, style = MaterialTheme.typography.titleMedium)
        ResultBar(results = results, currentIndex = -1)
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onReplay, modifier = Modifier.fillMaxWidth()) {
            Text("Rejouer")
        }
        OutlinedButton(onClick = onSettings, modifier = Modifier.fillMaxWidth()) {
            Text("Changer les paramètres")
        }
        TextButton(onClick = onHome) {
            Text("Accueil")
        }
        GameHistory(history)
    }
}

@Preview(showBackground = true)
@Composable
fun QuizQuestionPreview() {
    val question = Question(
        type = QuestionType.CHARACTER_TO_MEANING,
        prompt = "水",
        hint = "Lecture : すい",
        choices = listOf("Fire", "Water", "Tree", "Gold"),
        correctAnswer = "Water",
        pronunciation = "すい",
        difficulty = 2
    )
    MyApplicationTheme {
        QuizQuestion(
            question = question,
            number = 3,
            settings = QuizSettings(category = Category.KANJI),
            results = listOf(AnswerResult.CORRECT, AnswerResult.WRONG) + List(8) { AnswerResult.NOT_ANSWERED },
            selectedAnswer = null,
            onSelect = {},
            onNext = {},
            onListen = {},
            onQuit = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun QuizResultPreview() {
    MyApplicationTheme {
        QuizResult(
            score = 7,
            results = List(7) { AnswerResult.CORRECT } + List(3) { AnswerResult.WRONG },
            history = emptyList(),
            onReplay = {},
            onSettings = {},
            onHome = {}
        )
    }
}
