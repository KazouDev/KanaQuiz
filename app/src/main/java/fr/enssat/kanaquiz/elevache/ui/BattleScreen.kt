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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.enssat.kanaquiz.elevache.BattlePhase
import fr.enssat.kanaquiz.elevache.BattleViewModel
import fr.enssat.kanaquiz.elevache.instructionOf
import fr.enssat.kanaquiz.elevache.battle.BattleQuestion
import fr.enssat.kanaquiz.elevache.battle.DRAW
import fr.enssat.kanaquiz.elevache.battle.QuestionKind
import fr.enssat.kanaquiz.elevache.stats.MAX_KANJI_GRADE
import fr.enssat.kanaquiz.elevache.ui.theme.CorrectGreen
import fr.enssat.kanaquiz.elevache.ui.theme.WrongRed

@Composable
fun BattleScreen(
    viewModel: BattleViewModel,
    onQuit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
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
                text = "Battle à distance",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onQuit) {
                Text("Quitter")
            }
        }

        val error = viewModel.error
        if (error != null) {
            Text(text = error, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
        }

        if (viewModel.opponentLeft) {
            Text(
                text = "Ton adversaire a quitté la partie.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.titleMedium
            )
            Button(onClick = onQuit, modifier = Modifier.fillMaxWidth()) {
                Text("Retour à l'accueil")
            }
            return@Column
        }

        when (viewModel.phase) {
            BattlePhase.CONNECTING -> {
                if (error == null) {
                    CircularProgressIndicator()
                    Text("Connexion au serveur…")
                } else {
                    Button(onClick = { viewModel.connect() }) {
                        Text("Réessayer")
                    }
                }
            }

            BattlePhase.LOBBY -> Lobby(viewModel)

            BattlePhase.WAITING_OPPONENT -> {
                CircularProgressIndicator()
                if (viewModel.isHost) {
                    Text("Room « ${viewModel.roomName} » créée.\nEn attente d'un adversaire…", textAlign = TextAlign.Center)
                } else {
                    Text("Connexion à l'hôte de « ${viewModel.roomName} »…", textAlign = TextAlign.Center)
                }
            }

            BattlePhase.WAITING_READY -> WaitingReady(viewModel)

            BattlePhase.PLAYING -> Playing(viewModel)

            BattlePhase.FINISHED -> Finished(viewModel, onQuit)
        }
    }
}

@Composable
private fun Lobby(viewModel: BattleViewModel) {
    var newRoom by rememberSaveable { mutableStateOf("") }

    OutlinedTextField(
        value = viewModel.myName,
        onValueChange = { viewModel.myName = it.take(50) },
        label = { Text("Pseudo") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    Text(
        text = "Niveau : kanji de grade <= ${viewModel.myGrade}",
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.fillMaxWidth()
    )
    for (row in (1..MAX_KANJI_GRADE).chunked(4)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (grade in row) {
                FilterChip(
                    selected = viewModel.myGrade == grade,
                    onClick = { viewModel.myGrade = grade },
                    label = { Text("Grade $grade") },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
    Text(
        text = "Si tu crées la room, c'est le niveau de la partie.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth()
    )

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = "Créer une room", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = newRoom,
                onValueChange = { newRoom = it.take(50) },
                label = { Text("Nom de la room") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(onClick = { viewModel.createRoom(newRoom.trim()) }, modifier = Modifier.fillMaxWidth()) {
                Text("Créer")
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Rooms disponibles",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = { viewModel.refreshRooms() }) {
            Text("Actualiser")
        }
    }

    if (viewModel.rooms.isEmpty()) {
        Text(
            text = "Aucune room pour le moment",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    for (room in viewModel.rooms) {
        OutlinedButton(onClick = { viewModel.joinRoom(room) }, modifier = Modifier.fillMaxWidth()) {
            Text("Rejoindre « $room »")
        }
    }
}

@Composable
private fun WaitingReady(viewModel: BattleViewModel) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "Adversaire", style = MaterialTheme.typography.bodyLarge)
            Text(
                text = viewModel.opponentName ?: "",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(text = "Grade ${viewModel.opponentGrade}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    if (viewModel.isHost) {
        CircularProgressIndicator()
        Text("En attente que l'adversaire soit prêt…")
    } else if (viewModel.isReady) {
        CircularProgressIndicator()
        Text("En attente du lancement de la partie…")
    } else {
        Button(
            onClick = { viewModel.setReady() },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text("Je suis prêt", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun Playing(viewModel: BattleViewModel) {
    Scores(viewModel)
    ResultBars(viewModel, viewModel.questionNumber)

    val question = viewModel.question
    if (question == null) {
        CircularProgressIndicator()
        Text("La partie commence…")
        return
    }

    Text(
        text = "Question ${viewModel.questionNumber + 1} / ${viewModel.amount} · Niveau ${viewModel.gameGrade}",
        style = MaterialTheme.typography.titleMedium
    )

    QuestionCard(question)

    val answerInJapanese = question.kind == QuestionKind.WORD
    for (answer in question.answers) {
        BattleAnswerButton(
            text = answer,
            inJapanese = answerInJapanese,
            myAnswer = viewModel.myAnswer,
            correctAnswer = viewModel.correctAnswer,
            onClick = { viewModel.selectAnswer(answer) }
        )
    }

    val correctAnswer = viewModel.correctAnswer
    val opponentAnswer = viewModel.opponentAnswer
    if (correctAnswer != null && opponentAnswer != null) {
        Text(
            text = "${viewModel.opponentName ?: "Adversaire"} a répondu : $opponentAnswer",
            color = if (opponentAnswer == correctAnswer) CorrectGreen else WrongRed,
            style = MaterialTheme.typography.titleMedium
        )
    }

    if (viewModel.myAnswer != null && viewModel.correctAnswer == null) {
        Text(
            text = "En attente de la réponse de l'adversaire…",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun Scores(viewModel: BattleViewModel) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = viewModel.myName, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = viewModel.myScore().toString(),
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Text(text = "VS", style = MaterialTheme.typography.titleMedium)
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = viewModel.opponentName ?: "", style = MaterialTheme.typography.bodyMedium)
            Text(
                text = viewModel.opponentScore().toString(),
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ResultBars(viewModel: BattleViewModel, currentIndex: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PlayerResultBar(viewModel.myName, viewModel.myResults(), currentIndex)
        PlayerResultBar(viewModel.opponentName ?: "Adversaire", viewModel.opponentResults(), currentIndex)
    }
}

@Composable
private fun QuestionCard(question: BattleQuestion) {
    val promptInJapanese = question.kind == QuestionKind.KANJI
    val instruction = instructionOf(question.kind)

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = instruction, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            Text(
                text = question.enonce,
                fontSize = if (promptInJapanese) 96.sp else 36.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun BattleAnswerButton(
    text: String,
    inJapanese: Boolean,
    myAnswer: String?,
    correctAnswer: String?,
    onClick: () -> Unit
) {
    var backgroundColor = MaterialTheme.colorScheme.primary
    var textColor = MaterialTheme.colorScheme.onPrimary
    if (correctAnswer != null) {
        if (text == correctAnswer) {
            backgroundColor = CorrectGreen
            textColor = Color.White
        } else if (text == myAnswer) {
            backgroundColor = WrongRed
            textColor = Color.White
        }
    } else if (myAnswer != null && text == myAnswer) {
        backgroundColor = MaterialTheme.colorScheme.tertiary
        textColor = MaterialTheme.colorScheme.onTertiary
    }

    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = backgroundColor,
            contentColor = textColor
        )
    ) {
        Text(
            text = text,
            fontSize = if (inJapanese) 28.sp else 18.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun Finished(viewModel: BattleViewModel, onQuit: () -> Unit) {
    val message = when (viewModel.winner) {
        DRAW -> "Égalité !"
        viewModel.myName -> "Victoire !"
        else -> "Défaite…"
    }

    Spacer(modifier = Modifier.height(32.dp))
    Text(text = "Battle terminée", style = MaterialTheme.typography.headlineMedium)
    Text(
        text = message,
        fontSize = 48.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
    )
    Scores(viewModel)
    ResultBars(viewModel, -1)
    Spacer(modifier = Modifier.height(16.dp))
    Button(onClick = onQuit, modifier = Modifier.fillMaxWidth()) {
        Text("Retour à l'accueil")
    }
    GameHistory(viewModel.history)
}
