package fr.enssat.kanaquiz.elevache.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)

val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)

val CorrectGreen = Color(0xFF2E7D32)
val WrongRed = Color(0xFFC62828)
val UnansweredGrey = Color(0xFF9E9E9E)

@Composable
fun correctTextColor(): Color {
    return if (isSystemInDarkTheme()) Color(0xFF81C784) else Color(0xFF1B5E20)
}

@Composable
fun wrongTextColor(): Color {
    return if (isSystemInDarkTheme()) Color(0xFFEF9A9A) else Color(0xFFB71C1C)
}
