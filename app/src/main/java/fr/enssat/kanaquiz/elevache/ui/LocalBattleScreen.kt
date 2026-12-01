package fr.enssat.kanaquiz.elevache.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.enssat.kanaquiz.elevache.LOCAL_PLAYER_NAMES
import fr.enssat.kanaquiz.elevache.LocalBattleViewModel
import fr.enssat.kanaquiz.elevache.quiz.AnswerResult
import fr.enssat.kanaquiz.elevache.quiz.Question
import fr.enssat.kanaquiz.elevache.quiz.QuestionType
import fr.enssat.kanaquiz.elevache.ui.theme.CorrectGreen
import fr.enssat.kanaquiz.elevache.ui.theme.MyApplicationTheme
import fr.enssat.kanaquiz.elevache.ui.theme.WrongRed

@Composable
fun LocalBattleScreen(
    viewModel: LocalBattleViewModel,
    onHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (viewModel.questions.isEmpty()) {
        return
    }

    var showHistory by rememberSaveable { mutableStateOf(false) }
    if (viewModel.isFinished && showHistory) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "${LOCAL_PLAYER_NAMES[0]} ${viewModel.scores[0]} - ${viewModel.scores[1]} ${LOCAL_PLAYER_NAMES[1]}",
                style = MaterialTheme.typography.titleMedium
            )
            Button(onClick = { showHistory = false }, modifier = Modifier.fillMaxWidth()) {
                Text("Retour")
            }
            GameHistory(viewModel.history)
        }
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        for (player in listOf(1, 0)) {
            var panelModifier = Modifier
                .weight(1f)
                .fillMaxWidth()
            if (player == 1) {
                panelModifier = panelModifier.rotate(180f)
            }
            val myScore = viewModel.scores[player]
            val otherScore = viewModel.scores[1 - player]

            if (viewModel.isFinished) {
                FinishedPanel(
                    myScore = myScore,
                    otherScore = otherScore,
                    onReplay = { viewModel.replay() },
                    onHistory = { showHistory = true },
                    onHome = onHome,
                    modifier = panelModifier
                )
            } else {
                PlayerPanel(
                    question = viewModel.currentQuestion(),
                    number = viewModel.index + 1,
                    total = viewModel.questions.size,
                    myScore = myScore,
                    otherScore = otherScore,
                    myResults = viewModel.playerResults[player],
                    otherResults = viewModel.playerResults[1 - player],
                    myAnswer = viewModel.answers[player],
                    otherAnswer = viewModel.answers[1 - player],
                    showCorrection = viewModel.showCorrection,
                    onSelect = { viewModel.selectAnswer(player, it) },
                    modifier = panelModifier
                )
            }

            if (player == 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HorizontalDivider(
                        thickness = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    if (!viewModel.isFinished) {
                        OutlinedButton(
                            onClick = onHome,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Text("Arrêter")
                        }
                    }
                    HorizontalDivider(
                        thickness = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerPanel(
    question: Question,
    number: Int,
    total: Int,
    myScore: Int,
    otherScore: Int,
    myResults: List<AnswerResult>,
    otherResults: List<AnswerResult>,
    myAnswer: String?,
    otherAnswer: String?,
    showCorrection: Boolean,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Question $number / $total",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Toi $myScore - $otherScore Adversaire",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        PlayerResultBar("Toi", myResults, number - 1, 12.dp)
        PlayerResultBar("Adversaire", otherResults, number - 1, 12.dp)

        Card(modifier = Modifier
            .fillMaxWidth()
            .weight(1f)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = question.type.instruction,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = question.prompt,
                    fontSize = if (question.type.promptInJapanese) 56.sp else 28.sp,
                    textAlign = TextAlign.Center
                )
                if (showCorrection && otherAnswer != null) {
                    Text(
                        text = "Adversaire : $otherAnswer",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (otherAnswer == question.correctAnswer) CorrectGreen else WrongRed
                    )
                }
                if (myAnswer != null && !showCorrection) {
                    Text(
                        text = "En attente de l'adversaire…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        for (row in question.choices.chunked(2)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (choice in row) {
                    PlayerAnswerButton(
                        text = choice,
                        inJapanese = question.type.answerInJapanese,
                        isCorrect = choice == question.correctAnswer,
                        myAnswer = myAnswer,
                        showCorrection = showCorrection,
                        onClick = { onSelect(choice) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerAnswerButton(
    text: String,
    inJapanese: Boolean,
    isCorrect: Boolean,
    myAnswer: String?,
    showCorrection: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var backgroundColor = MaterialTheme.colorScheme.primary
    var textColor = MaterialTheme.colorScheme.onPrimary
    if (showCorrection) {
        if (isCorrect) {
            backgroundColor = CorrectGreen
            textColor = Color.White
        } else if (text == myAnswer) {
            backgroundColor = WrongRed
            textColor = Color.White
        }
    } else if (text == myAnswer) {
        backgroundColor = MaterialTheme.colorScheme.tertiary
        textColor = MaterialTheme.colorScheme.onTertiary
    }

    Button(
        onClick = onClick,
        modifier = modifier.height(56.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = backgroundColor,
            contentColor = textColor
        )
    ) {
        Text(
            text = text,
            fontSize = if (inJapanese) 24.sp else 14.sp,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}

@Composable
private fun FinishedPanel(
    myScore: Int,
    otherScore: Int,
    onReplay: () -> Unit,
    onHistory: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val message = when {
        myScore > otherScore -> "Victoire !"
        myScore < otherScore -> "Défaite…"
        else -> "Égalité !"
    }

    Column(
        modifier = modifier.padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
    ) {
        Text(
            text = message,
            fontSize = 40.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(text = "Toi $myScore - $otherScore Adversaire", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onReplay) {
                Text("Rejouer")
            }
            OutlinedButton(onClick = onHome) {
                Text("Accueil")
            }
        }
        TextButton(onClick = onHistory) {
            Text("Voir l'historique")
        }
    }
}

@Preview(showBackground = true, heightDp = 400)
@Composable
fun PlayerPanelPreview() {
    val question = Question(
        type = QuestionType.CHARACTER_TO_MEANING,
        prompt = "水",
        hint = null,
        choices = listOf("Fire", "Water", "Tree", "Gold"),
        correctAnswer = "Water",
        pronunciation = "すい",
        difficulty = 2
    )
    MyApplicationTheme {
        PlayerPanel(
            question = question,
            number = 3,
            total = 10,
            myScore = 2,
            otherScore = 1,
            myResults = listOf(AnswerResult.CORRECT, AnswerResult.WRONG) + List(8) { AnswerResult.NOT_ANSWERED },
            otherResults = List(2) { AnswerResult.CORRECT } + List(8) { AnswerResult.NOT_ANSWERED },
            myAnswer = null,
            otherAnswer = null,
            showCorrection = false,
            onSelect = {}
        )
    }
}
