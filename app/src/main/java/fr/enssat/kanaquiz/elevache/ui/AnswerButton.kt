package fr.enssat.kanaquiz.elevache.ui

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import fr.enssat.kanaquiz.elevache.ui.theme.CorrectGreen
import fr.enssat.kanaquiz.elevache.ui.theme.MyApplicationTheme
import fr.enssat.kanaquiz.elevache.ui.theme.WrongRed

@Composable
fun japaneseStyle(): TextStyle {
    return LocalTextStyle.current.copy(localeList = LocaleList("ja"))
}

@Composable
fun QuizText(text: String, inJapanese: Boolean, fontSize: TextUnit, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontSize = fontSize,
        lineHeight = 1.2.em,
        textAlign = TextAlign.Center,
        style = if (inJapanese) japaneseStyle() else LocalTextStyle.current,
        modifier = modifier
    )
}

@Composable
fun AnswerButton(
    text: String,
    inJapanese: Boolean,
    isCorrect: Boolean,
    isSelected: Boolean,
    showCorrection: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    var backgroundColor = MaterialTheme.colorScheme.primary
    var textColor = MaterialTheme.colorScheme.onPrimary
    var mark = ""
    var state = ""
    if (showCorrection && isCorrect) {
        backgroundColor = CorrectGreen
        textColor = Color.White
        mark = " ✓"
        state = "Bonne réponse"
    } else if (showCorrection && isSelected) {
        backgroundColor = WrongRed
        textColor = Color.White
        mark = " ✗"
        state = "Mauvaise réponse"
    } else if (isSelected) {
        backgroundColor = MaterialTheme.colorScheme.tertiary
        textColor = MaterialTheme.colorScheme.onTertiary
        state = "Réponse choisie"
    }

    val fontSize = when {
        compact && inJapanese -> 24.sp
        compact -> 14.sp
        inJapanese -> 28.sp
        else -> 18.sp
    }

    Button(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = if (compact) 56.dp else 64.dp)
            .semantics { stateDescription = state },
        colors = ButtonDefaults.buttonColors(
            containerColor = backgroundColor,
            contentColor = textColor
        )
    ) {
        QuizText(text, inJapanese, fontSize, Modifier.weight(1f, fill = false))
        if (mark.isNotEmpty()) {
            Text(text = mark, fontSize = fontSize, modifier = Modifier.clearAndSetSemantics {})
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AnswerButtonPreview() {
    MyApplicationTheme {
        AnswerButton(
            text = "Water",
            inJapanese = false,
            isCorrect = true,
            isSelected = true,
            showCorrection = true,
            onClick = {}
        )
    }
}
