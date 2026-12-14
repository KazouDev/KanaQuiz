package fr.enssat.kanaquiz.elevache

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.enssat.kanaquiz.elevache.stats.GradeCalculator
import fr.enssat.kanaquiz.elevache.ui.BattleScreen
import fr.enssat.kanaquiz.elevache.ui.CreditsScreen
import fr.enssat.kanaquiz.elevache.ui.HomeScreen
import fr.enssat.kanaquiz.elevache.ui.KanaScreen
import fr.enssat.kanaquiz.elevache.ui.LocalBattleScreen
import fr.enssat.kanaquiz.elevache.ui.QuitDialog
import fr.enssat.kanaquiz.elevache.ui.QuizScreen
import fr.enssat.kanaquiz.elevache.ui.QuizSettingsScreen
import fr.enssat.kanaquiz.elevache.ui.SettingsScreen
import fr.enssat.kanaquiz.elevache.ui.StatsScreen
import fr.enssat.kanaquiz.elevache.ui.theme.MyApplicationTheme

enum class Screen {
    HOME,
    EXPLORE,
    QUIZ_SETTINGS,
    QUIZ,
    STATS,
    LOCAL_BATTLE,
    BATTLE,
    SETTINGS,
    CREDITS
}

class NavigationViewModel : ViewModel() {
    var screen by mutableStateOf(Screen.HOME)
    var showQuitDialog by mutableStateOf(false)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                val navigation: NavigationViewModel = viewModel()
                val kanaViewModel: KanaViewModel = viewModel()
                val quizViewModel: QuizViewModel = viewModel()
                val statsViewModel: StatsViewModel = viewModel()
                val battleViewModel: BattleViewModel = viewModel()
                val localBattleViewModel: LocalBattleViewModel = viewModel()
                val results by statsViewModel.results.collectAsState()
                val quizGrade = GradeCalculator.quizGrade(results)

                val isPlaying = when (navigation.screen) {
                    Screen.QUIZ -> !quizViewModel.isFinished
                    Screen.LOCAL_BATTLE -> !localBattleViewModel.isFinished
                    Screen.BATTLE -> battleViewModel.phase == BattlePhase.PLAYING
                    else -> false
                }

                fun quit() {
                    navigation.showQuitDialog = false
                    when (navigation.screen) {
                        Screen.QUIZ -> {
                            quizViewModel.abandon()
                            navigation.screen = Screen.QUIZ_SETTINGS
                        }

                        Screen.BATTLE -> {
                            if (battleViewModel.phase == BattlePhase.PLAYING) {
                                battleViewModel.forfeit()
                            } else {
                                battleViewModel.leave()
                                navigation.screen = Screen.HOME
                            }
                        }

                        else -> navigation.screen = Screen.HOME
                    }
                }

                fun askQuit() {
                    if (isPlaying) {
                        navigation.showQuitDialog = true
                    } else {
                        quit()
                    }
                }

                LaunchedEffect(navigation.screen) {
                    requestedOrientation = if (navigation.screen == Screen.LOCAL_BATTLE) {
                        ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    } else {
                        ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    }
                }

                LaunchedEffect(isPlaying) {
                    if (!isPlaying) {
                        navigation.showQuitDialog = false
                    }
                }

                BackHandler(enabled = navigation.screen != Screen.HOME) {
                    askQuit()
                }

                if (navigation.showQuitDialog && isPlaying) {
                    QuitDialog(
                        message = when (navigation.screen) {
                            Screen.BATTLE -> "Si tu abandonnes, tu perds la battle et ton adversaire gagne."
                            Screen.QUIZ -> if (quizViewModel.settings.debug) {
                                "Ce quiz est en mode debug, il ne sera pas enregistré."
                            } else {
                                "Si tu as déjà répondu à une question, le quiz est enregistré et les questions restantes comptent comme fausses."
                            }
                            else -> "La battle en cours sera perdue."
                        },
                        confirmText = if (navigation.screen == Screen.BATTLE) "Abandonner" else "Quitter",
                        onConfirm = { quit() },
                        onDismiss = { navigation.showQuitDialog = false }
                    )
                }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val modifier = Modifier.padding(innerPadding)
                    when (navigation.screen) {
                        Screen.HOME -> HomeScreen(
                            isLoading = kanaViewModel.isLoading,
                            error = kanaViewModel.error,
                            grade = GradeCalculator.grade(results),
                            onStats = { navigation.screen = Screen.STATS },
                            onQuiz = { navigation.screen = Screen.QUIZ_SETTINGS },
                            onExplore = { navigation.screen = Screen.EXPLORE },
                            onLocalBattle = {
                                localBattleViewModel.start(kanaViewModel.createGenerator(), quizGrade)
                                navigation.screen = Screen.LOCAL_BATTLE
                            },
                            onBattle = { navigation.screen = Screen.BATTLE },
                            onSettings = { navigation.screen = Screen.SETTINGS },
                            onCredits = { navigation.screen = Screen.CREDITS },
                            modifier = modifier
                        )

                        Screen.EXPLORE -> KanaScreen(
                            viewModel = kanaViewModel,
                            onBack = { navigation.screen = Screen.HOME },
                            modifier = modifier
                        )

                        Screen.QUIZ_SETTINGS -> QuizSettingsScreen(
                            initialSettings = quizViewModel.settings,
                            quizGrade = quizGrade,
                            onStart = { settings ->
                                quizViewModel.start(settings, kanaViewModel.createGenerator())
                                navigation.screen = Screen.QUIZ
                            },
                            onBack = { navigation.screen = Screen.HOME },
                            modifier = modifier
                        )

                        Screen.QUIZ -> QuizScreen(
                            viewModel = quizViewModel,
                            onReplay = { quizViewModel.replay(quizGrade) },
                            onSettings = { askQuit() },
                            onHome = { navigation.screen = Screen.HOME },
                            modifier = modifier
                        )

                        Screen.STATS -> StatsScreen(
                            results = results,
                            onBack = { navigation.screen = Screen.HOME },
                            modifier = modifier
                        )

                        Screen.LOCAL_BATTLE -> LocalBattleScreen(
                            viewModel = localBattleViewModel,
                            onHome = { askQuit() },
                            modifier = modifier
                        )

                        Screen.BATTLE -> {
                            LaunchedEffect(Unit) {
                                battleViewModel.open(quizGrade, kanaViewModel.createGenerator())
                            }
                            BattleScreen(
                                viewModel = battleViewModel,
                                onQuit = { askQuit() },
                                modifier = modifier
                            )
                        }

                        Screen.SETTINGS -> SettingsScreen(
                            onBack = { navigation.screen = Screen.HOME },
                            modifier = modifier
                        )

                        Screen.CREDITS -> CreditsScreen(
                            onBack = { navigation.screen = Screen.HOME },
                            modifier = modifier
                        )
                    }
                }
            }
        }
    }
}
