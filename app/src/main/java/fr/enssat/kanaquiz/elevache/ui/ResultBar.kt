package fr.enssat.kanaquiz.elevache.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.enssat.kanaquiz.elevache.quiz.AnswerResult
import fr.enssat.kanaquiz.elevache.ui.theme.CorrectGreen
import fr.enssat.kanaquiz.elevache.ui.theme.MyApplicationTheme
import fr.enssat.kanaquiz.elevache.ui.theme.UnansweredGrey
import fr.enssat.kanaquiz.elevache.ui.theme.WrongRed

@Composable
fun ResultBar(results: List<AnswerResult>, currentIndex: Int, dotSize: Dp = 24.dp) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dotSize / 4)
    ) {
        for ((rowIndex, row) in results.chunked(10).withIndex()) {
            Row(horizontalArrangement = Arrangement.spacedBy(dotSize / 4)) {
                for ((i, result) in row.withIndex()) {
                    val color = when (result) {
                        AnswerResult.CORRECT -> CorrectGreen
                        AnswerResult.WRONG -> WrongRed
                        AnswerResult.NOT_ANSWERED -> UnansweredGrey.copy(alpha = 0.4f)
                    }
                    var dot = Modifier
                        .size(dotSize)
                        .background(color, CircleShape)
                    if (rowIndex * 10 + i == currentIndex) {
                        dot = dot.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    }
                    Box(modifier = dot)
                }
            }
        }
    }
}

@Composable
fun PlayerResultBar(name: String, results: List<AnswerResult>, currentIndex: Int, dotSize: Dp = 16.dp) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(80.dp)
        )
        ResultBar(results = results, currentIndex = currentIndex, dotSize = dotSize)
    }
}

@Preview(showBackground = true)
@Composable
fun PlayerResultBarPreview() {
    MyApplicationTheme {
        PlayerResultBar(
            name = "Toi",
            results = listOf(AnswerResult.CORRECT, AnswerResult.WRONG) + List(8) { AnswerResult.NOT_ANSWERED },
            currentIndex = 2
        )
    }
}
