package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.AiTutorRepository
import com.example.data.LiveVoiceRepository
import com.example.data.StudyProgressRepository
import com.example.firebase.authStateFlow
import com.example.firebase.configureAppCheck
import com.example.firebase.signOut
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CurriculumHubScreen
import com.example.ui.screens.LiveVoiceScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.TutorStudioScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.ExplainsStudyTheme
import com.example.ui.viewmodel.LiveVoiceViewModel
import com.example.ui.viewmodel.QuizViewModel
import com.example.ui.viewmodel.StudyHubViewModel
import com.example.ui.viewmodel.TutorStudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object StudyRoutes {
    const val HOME = "curriculum_hub"
    const val STUDIO = "tutor_studio"
    const val VOICE = "live_voice"
    const val QUIZ = "practice_quiz"
    const val VAULT = "study_vault"
}

private data class StudyNavItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before rendering UI or creating ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            AppRoot()
        }
    }
}

@Composable
private fun AppRoot() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        ExplainsStudyTheme {
            Surface(modifier = Modifier.fillMaxSize()) {
                AuthScreen(onAuthSuccess = { })
            }
        }
    } else {
        key(user.uid) {
            AuthenticatedStudyApp(
                currentUserId = user.uid,
                displayName = user.displayName ?: "Student",
                userEmail = user.email
            )
        }
    }
}

@Composable
private fun AuthenticatedStudyApp(
    currentUserId: String,
    displayName: String,
    userEmail: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val hubViewModel: StudyHubViewModel = viewModel(
        key = "hub_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                StudyHubViewModel(StudyProgressRepository(db), currentUserId, displayName)
            }
        }
    )

    val studioViewModel: TutorStudioViewModel = viewModel(
        key = "studio_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                TutorStudioViewModel(AiTutorRepository(), StudyProgressRepository(db), currentUserId)
            }
        }
    )

    val voiceViewModel: LiveVoiceViewModel = viewModel(
        key = "voice_$currentUserId",
        factory = viewModelFactory {
            initializer {
                LiveVoiceViewModel(LiveVoiceRepository())
            }
        }
    )

    val quizViewModel: QuizViewModel = viewModel(
        key = "quiz_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                QuizViewModel(AiTutorRepository(), StudyProgressRepository(db), currentUserId)
            }
        }
    )

    val track by hubViewModel.track.collectAsStateWithLifecycle()
    val subjects by hubViewModel.visibleSubjects.collectAsStateWithLifecycle()
    val activeSubject by hubViewModel.activeSubject.collectAsStateWithLifecycle()
    val profileState by hubViewModel.profileState.collectAsStateWithLifecycle()
    val notesState by hubViewModel.notesState.collectAsStateWithLifecycle()
    val attemptsState by hubViewModel.quizAttemptsState.collectAsStateWithLifecycle()
    val darkOverride by hubViewModel.darkThemeOverride.collectAsStateWithLifecycle()
    val hubMessage by hubViewModel.statusMessage.collectAsStateWithLifecycle()

    val promptText by studioViewModel.promptText.collectAsStateWithLifecycle()
    val attachedBitmap by studioViewModel.attachedBitmap.collectAsStateWithLifecycle()
    val tutorState by studioViewModel.tutorState.collectAsStateWithLifecycle()
    val visualState by studioViewModel.visualState.collectAsStateWithLifecycle()
    val isSaving by studioViewModel.isSaving.collectAsStateWithLifecycle()
    val saveFeedback by studioViewModel.saveFeedback.collectAsStateWithLifecycle()

    val voiceState by voiceViewModel.uiState.collectAsStateWithLifecycle()
    val quizState by quizViewModel.uiState.collectAsStateWithLifecycle()

    val isDark = darkOverride ?: isSystemInDarkTheme()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: StudyRoutes.HOME
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(hubMessage) {
        if (hubMessage != null) {
            snackbarHostState.showSnackbar(hubMessage.orEmpty())
            hubViewModel.clearStatusMessage()
        }
    }

    val navItems = remember {
        listOf(
            StudyNavItem(StudyRoutes.HOME, R.string.nav_home, Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook, "nav_home"),
            StudyNavItem(StudyRoutes.STUDIO, R.string.nav_tutor, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_studio"),
            StudyNavItem(StudyRoutes.VOICE, R.string.nav_voice, Icons.Filled.GraphicEq, Icons.Outlined.GraphicEq, "nav_voice"),
            StudyNavItem(StudyRoutes.QUIZ, R.string.nav_quiz, Icons.Filled.Quiz, Icons.Outlined.Quiz, "nav_quiz"),
            StudyNavItem(StudyRoutes.VAULT, R.string.nav_vault, Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder, "nav_vault")
        )
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    ExplainsStudyTheme(darkTheme = isDark) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 700.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar {
                            navItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(item.labelRes)) },
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            navItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(item.labelRes)) },
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = StudyRoutes.HOME,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(StudyRoutes.HOME) {
                            CurriculumHubScreen(
                                track = track,
                                subjects = subjects,
                                profileState = profileState,
                                notesState = notesState,
                                attemptsState = attemptsState,
                                isDarkTheme = isDark,
                                onSelectStage = hubViewModel::selectStage,
                                onSelectGrade = hubViewModel::selectGrade,
                                onSelectBranch = hubViewModel::selectBranch,
                                onToggleLanguage = hubViewModel::toggleLanguage,
                                onToggleDarkMode = { hubViewModel.toggleDarkMode(isDark) },
                                onExplainSubject = { subject ->
                                    hubViewModel.selectSubject(subject.id)
                                    navigateTopLevel(StudyRoutes.STUDIO)
                                },
                                onVoiceSubject = { subject ->
                                    hubViewModel.selectSubject(subject.id)
                                    navigateTopLevel(StudyRoutes.VOICE)
                                },
                                onQuizSubject = { subject ->
                                    hubViewModel.selectSubject(subject.id)
                                    navigateTopLevel(StudyRoutes.QUIZ)
                                }
                            )
                        }

                        composable(StudyRoutes.STUDIO) {
                            TutorStudioScreen(
                                track = track,
                                subjects = subjects,
                                activeSubject = activeSubject,
                                promptText = promptText,
                                attachedBitmap = attachedBitmap,
                                tutorState = tutorState,
                                visualState = visualState,
                                isSaving = isSaving,
                                saveFeedback = saveFeedback,
                                snackbarHostState = snackbarHostState,
                                onSelectSubject = hubViewModel::selectSubject,
                                onPromptChange = studioViewModel::setPrompt,
                                onAttachBitmap = studioViewModel::attachBitmap,
                                onAskTutor = { promptOverride, generateVisual ->
                                    studioViewModel.explainLesson(
                                        subject = activeSubject,
                                        stage = track.stage,
                                        grade = track.grade,
                                        language = track.language,
                                        promptOverride = promptOverride,
                                        generateVisualMontage = generateVisual
                                    )
                                },
                                onRetryVisual = {
                                    studioViewModel.generateDiagramOnly(
                                        subject = activeSubject,
                                        stage = track.stage,
                                        grade = track.grade,
                                        language = track.language
                                    )
                                },
                                onSaveNote = {
                                    studioViewModel.saveCurrentLessonToVault(
                                        subject = activeSubject,
                                        stage = track.stage,
                                        grade = track.grade,
                                        language = track.language
                                    )
                                },
                                onClearSaveFeedback = studioViewModel::clearSaveFeedback
                            )
                        }

                        composable(StudyRoutes.VOICE) {
                            LiveVoiceScreen(
                                track = track,
                                subjects = subjects,
                                activeSubject = activeSubject,
                                voiceState = voiceState,
                                onSelectSubject = hubViewModel::selectSubject,
                                onStartVoice = {
                                    voiceViewModel.startVoiceConversation(
                                        subject = activeSubject,
                                        stage = track.stage,
                                        grade = track.grade,
                                        language = track.language
                                    )
                                },
                                onStopVoice = voiceViewModel::stopVoiceConversation,
                                onSendNudge = voiceViewModel::sendQuickTopicNudge
                            )
                        }

                        composable(StudyRoutes.QUIZ) {
                            QuizScreen(
                                track = track,
                                subjects = subjects,
                                activeSubject = activeSubject,
                                quizState = quizState,
                                onSelectSubject = hubViewModel::selectSubject,
                                onGenerateQuiz = { topic ->
                                    quizViewModel.generateQuiz(
                                        subject = activeSubject,
                                        stage = track.stage,
                                        grade = track.grade,
                                        language = track.language,
                                        topic = topic
                                    )
                                },
                                onSelectAnswer = quizViewModel::selectAnswer,
                                onSubmitQuiz = {
                                    quizViewModel.submitQuiz(
                                        subject = activeSubject,
                                        language = track.language
                                    )
                                },
                                onResetQuiz = quizViewModel::resetQuiz
                            )
                        }

                        composable(StudyRoutes.VAULT) {
                            VaultScreen(
                                language = track.language,
                                notesState = notesState,
                                attemptsState = attemptsState,
                                userEmail = userEmail,
                                onOpenNote = { note ->
                                    hubViewModel.selectSubject(note.subjectId)
                                    studioViewModel.loadSavedNote(note)
                                    navigateTopLevel(StudyRoutes.STUDIO)
                                },
                                onDeleteNote = hubViewModel::deleteNote,
                                onSignOut = {
                                    voiceViewModel.stopVoiceConversation()
                                    signOut(credentialManager = credentialManager, scope = scope)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
