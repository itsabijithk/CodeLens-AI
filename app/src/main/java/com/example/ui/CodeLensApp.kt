package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.deleteAccountWithReauth
import com.example.core.signOutUser
import com.example.data.CodeLensAiService
import com.example.data.CodeLensRepository
import com.example.data.UiState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DebugFlowScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LensLabScreen
import com.example.ui.screens.ProjectsSettingsScreen
import com.example.ui.screens.TutorPracticeScreen
import com.example.ui.theme.CodeLensTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private data class NavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_TABS = listOf(
    NavTab("Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    NavTab("Lens", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_lens"),
    NavTab("Debug", Icons.Filled.AccountTree, Icons.Outlined.AccountTree, "nav_debug"),
    NavTab("Tutor", Icons.Filled.Forum, Icons.Outlined.Forum, "nav_tutor"),
    NavTab("Projects", Icons.Filled.Folder, Icons.Outlined.Folder, "nav_projects")
)

@Composable
fun CodeLensAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        CodeLensTheme(darkTheme = true) {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        }
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            AuthenticatedWorkspace(uid = uid)
        }
    }
}

@Composable
private fun AuthenticatedWorkspace(uid: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: CodeLensViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                CodeLensViewModel(
                    repository = CodeLensRepository(context.applicationContext),
                    aiService = CodeLensAiService()
                )
            }
        }
    )

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val projectsState by vm.projectsState.collectAsStateWithLifecycle()
    val analysesState by vm.analysesState.collectAsStateWithLifecycle()
    val debugSessionsState by vm.debugSessionsState.collectAsStateWithLifecycle()
    val flowchartsState by vm.flowchartsState.collectAsStateWithLifecycle()
    val practiceSessionsState by vm.practiceSessionsState.collectAsStateWithLifecycle()
    val conversationsState by vm.conversationsState.collectAsStateWithLifecycle()
    val messagesState by vm.messagesState.collectAsStateWithLifecycle()
    val usageState by vm.usageState.collectAsStateWithLifecycle()
    val selectedConversationId by vm.selectedConversationId.collectAsStateWithLifecycle()
    val analysisResult by vm.analysisResult.collectAsStateWithLifecycle()
    val debugResult by vm.debugResult.collectAsStateWithLifecycle()
    val flowchartResult by vm.flowchartResult.collectAsStateWithLifecycle()
    val tutorState by vm.tutorState.collectAsStateWithLifecycle()
    val practiceBusy by vm.practiceBusy.collectAsStateWithLifecycle()
    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()
    val activeCode by vm.activeCodeDraft.collectAsStateWithLifecycle()
    val activeLanguage by vm.activeLanguage.collectAsStateWithLifecycle()
    val pendingTutorPrompt by vm.pendingTutorPrompt.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val darkTheme = when (profile?.themeMode) {
        "light" -> false
        else -> true
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var studioMode by remember { mutableStateOf("analyze") }
    var debugFlowMode by remember { mutableStateOf("debug") }
    var tutorPracticeMode by remember { mutableStateOf("tutor") }
    var isDeletingAccount by remember { mutableStateOf(false) }
    var deleteAccountError by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    val quickSaveProject: (String, String, String, String, String) -> Unit =
        { title, desc, lang, code, tagsRaw ->
            vm.saveProject(
                existingId = null,
                title = title,
                description = desc,
                language = lang,
                codeSnippet = code,
                tagsRaw = tagsRaw
            )
        }

    val openInStudio: (String, String, String) -> Unit = { code, lang, mode ->
        vm.handoffCode(code, lang)
        studioMode = mode
        selectedTab = 1
    }

    val openInDebug: (String, String) -> Unit = { code, lang ->
        vm.handoffCode(code, lang)
        debugFlowMode = "debug"
        selectedTab = 2
    }

    val openInFlowchart: (String, String) -> Unit = { code, lang ->
        vm.handoffCode(code, lang)
        debugFlowMode = "flowchart"
        selectedTab = 2
    }

    val askTutor: (String) -> Unit = { prompt ->
        vm.queueTutorPrompt(prompt)
        tutorPracticeMode = "tutor"
        selectedTab = 3
    }

    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearToast()
        }
    }

    CodeLensTheme(darkTheme = darkTheme) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            tonalElevation = 0.dp
                        ) {
                            NAV_TABS.forEachIndexed { index, tab ->
                                NavigationBarItem(
                                    selected = selectedTab == index,
                                    onClick = { selectedTab = index },
                                    modifier = Modifier.testTag(tab.testTag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selectedTab == index) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    )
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
                    if (useRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                            NAV_TABS.forEachIndexed { index, tab ->
                                NavigationRailItem(
                                    selected = selectedTab == index,
                                    onClick = { selectedTab = index },
                                    modifier = Modifier.testTag(tab.testTag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selectedTab == index) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (selectedTab) {
                            0 -> HomeScreen(
                                profileState = profileState,
                                projectsState = projectsState,
                                analysesState = analysesState,
                                usageState = usageState,
                                onOpenAnalysisMode = { mode ->
                                    studioMode = mode
                                    selectedTab = 1
                                },
                                onOpenDebugFlowMode = { mode ->
                                    debugFlowMode = mode
                                    selectedTab = 2
                                },
                                onOpenTutorPracticeMode = { mode ->
                                    tutorPracticeMode = mode
                                    selectedTab = 3
                                },
                                onHandoffToStudio = openInStudio,
                                onHandoffToDebug = openInDebug,
                                onHandoffToFlowchart = openInFlowchart,
                                onAskTutor = askTutor,
                                onSaveProject = quickSaveProject,
                                onDeleteAnalysis = vm::deleteAnalysis
                            )
                            1 -> LensLabScreen(
                                selectedMode = studioMode,
                                onModeChange = { studioMode = it },
                                codeDraft = activeCode,
                                onCodeChange = vm::updateActiveCode,
                                sourceLanguage = activeLanguage,
                                onLanguageChange = vm::updateActiveLanguage,
                                analysisState = analysisResult,
                                onRunAnalysis = vm::runCodeAnalysis,
                                onRunScreenshot = vm::runScreenshotLens,
                                onSaveProject = quickSaveProject,
                                onOpenDebug = openInDebug,
                                onOpenFlowchart = openInFlowchart,
                                onAskTutor = askTutor
                            )
                            2 -> DebugFlowScreen(
                                selectedMode = debugFlowMode,
                                onModeChange = { debugFlowMode = it },
                                codeDraft = activeCode,
                                onCodeChange = vm::updateActiveCode,
                                language = activeLanguage,
                                onLanguageChange = vm::updateActiveLanguage,
                                debugResult = debugResult,
                                debugSessionsState = debugSessionsState,
                                flowchartResult = flowchartResult,
                                flowchartsState = flowchartsState,
                                onRunDebug = vm::runDebugSession,
                                onResolveDebug = vm::resolveDebugSession,
                                onDeleteDebugSession = vm::deleteDebugSession,
                                onRunFlowchart = vm::runFlowchart,
                                onDeleteFlowchart = vm::deleteFlowchart,
                                onSaveProject = quickSaveProject,
                                onOpenInStudio = { code, lang -> openInStudio(code, lang, "analyze") },
                                onAskTutor = askTutor
                            )
                            3 -> TutorPracticeScreen(
                                selectedMode = tutorPracticeMode,
                                onModeChange = { tutorPracticeMode = it },
                                pendingTutorPrompt = pendingTutorPrompt,
                                onConsumeTutorPrompt = vm::consumeTutorPrompt,
                                conversationsState = conversationsState,
                                selectedConversationId = selectedConversationId,
                                messagesState = messagesState,
                                tutorState = tutorState,
                                practiceSessionsState = practiceSessionsState,
                                practiceBusy = practiceBusy,
                                defaultLanguage = profile?.preferredLanguage ?: "Kotlin",
                                onSelectConversation = vm::selectConversation,
                                onNewConversation = vm::startNewConversation,
                                onSendTutorMessage = vm::sendTutorPrompt,
                                onStartPractice = vm::startPracticeChallenge,
                                onSubmitPractice = vm::submitPracticeSolution,
                                onDeletePracticeSession = vm::deletePracticeSession,
                                onOpenInStudio = { code, lang -> openInStudio(code, lang, "analyze") },
                                onSaveProject = quickSaveProject
                            )
                            else -> ProjectsSettingsScreen(
                                profileState = profileState,
                                projectsState = projectsState,
                                usageState = usageState,
                                onOpenProjectInStudio = { project ->
                                    vm.loadProjectIntoWorkspace(project)
                                    studioMode = "analyze"
                                    selectedTab = 1
                                },
                                onSaveProject = vm::saveProject,
                                onDeleteProject = vm::deleteProject,
                                onUpdateProfile = vm::updateProfile,
                                onSignOut = {
                                    signOutUser(credentialManager = credentialManager, scope = scope)
                                },
                                isDeletingAccount = isDeletingAccount,
                                deleteAccountError = deleteAccountError,
                                onClearDeleteAccountError = { deleteAccountError = null },
                                onDeleteAccount = { onDismiss ->
                                    isDeletingAccount = true
                                    deleteAccountError = null
                                    deleteAccountWithReauth(
                                        context = context,
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onWipeUserData = vm::wipeUserDataForDeletion,
                                        onSuccess = {
                                            isDeletingAccount = false
                                            onDismiss()
                                        },
                                        onError = { message ->
                                            isDeletingAccount = false
                                            deleteAccountError = message
                                        },
                                        onCancelled = {
                                            isDeletingAccount = false
                                        }
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
