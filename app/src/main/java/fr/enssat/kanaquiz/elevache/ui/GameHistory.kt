package fr.enssat.kanaquiz.elevache.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fr.enssat.kanaquiz.elevache.quiz.HistoryEntry
import fr.enssat.kanaquiz.elevache.quiz.PlayerAnswer
import fr.enssat.kanaquiz.elevache.ui.theme.correctTextColor
import fr.enssat.kanaquiz.elevache.ui.theme.MyApplicationTheme
import fr.enssat.kanaquiz.elevache.ui.theme.wrongTextColor

@Composable
fun GameHistory(entries: List<HistoryEntry>, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(text = "Historique de la partie", style = MaterialTheme.typography.titleMedium)
        if (entries.isEmpty()) {
            Text(
                text = "Aucune question jouée",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        for ((i, entry) in entries.withIndex()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${i + 1}. ${entry.instruction}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(text = entry.prompt, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Bonne réponse : ${entry.correctAnswer}",
                        color = correctTextColor(),
                        fontWeight = FontWeight.Bold
                    )
                    for (playerAnswer in entry.answers) {
                        PlayerAnswerLine(playerAnswer, entry.correctAnswer)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerAnswerLine(playerAnswer: PlayerAnswer, correctAnswer: String) {
    val answer = playerAnswer.answer
    if (answer == null) {
        Text(
            text = "${playerAnswer.player} : réponse inconnue",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    } else if (answer == correctAnswer) {
        Text(text = "${playerAnswer.player} : $answer ✓", color = correctTextColor())
    } else {
        Text(text = "${playerAnswer.player} : $answer ✗", color = wrongTextColor())
    }
}

@Preview(showBackground = true)
@Composable
fun GameHistoryPreview() {
    val entries = listOf(
        HistoryEntry(
            instruction = "Que signifie ce kanji ?",
            prompt = "水",
            correctAnswer = "Water",
            answers = listOf(PlayerAnswer("Toi", "Water"), PlayerAnswer("Adversaire", "Fire"))
        )
    )
    MyApplicationTheme {
        GameHistory(entries)
    }
}
