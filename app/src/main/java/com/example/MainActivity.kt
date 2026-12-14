package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.KinaRepository
import com.example.ui.KinaViewModel
import com.example.ui.components.AuthMode
import com.example.ui.components.KinaBottomTab
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DeliverablesWallScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NewDeliverableScreen
import com.example.ui.screens.RefugioScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TwoFactorScreen
import com.example.ui.theme.KinaTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.MultiFactorResolver
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

private const val ROUTE_SPLASH = "splash"
private const val ROUTE_AUTH_LOGIN = "auth/login"
private const val ROUTE_AUTH_REGISTER = "auth/register"

private const val ROUTE_HOME = "home"
private const val ROUTE_WALL = "wall"
private const val ROUTE_NEW_DELIVERABLE = "new_deliverable"
private const val ROUTE_REFUGIO = "refugio"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KinaTheme {
                KinaAppRoot()
            }
        }
    }
}

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun KinaAppRoot(auth: FirebaseAuth = FirebaseAuth.getInstance()) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var preferredSignupName by remember { mutableStateOf<String?>(null) }
    var pendingMultiFactorResolver by remember { mutableStateOf<MultiFactorResolver?>(null) }
    var forceLoginRoute by remember { mutableStateOf(false) }
    // Segundo factor: guarda el uid que ya pasó el paso 2. Firebase ya considera "logueado" al usuario
    // tras la contraseña, así que este estado es el que realmente protege el Panel Principal.
    var secondFactorUid by rememberSaveable { mutableStateOf<String?>(null) }

    val user = currentUser
    // Block direct Home access if currentUser is null or if a 2FA challenge is pending
    if (user == null || pendingMultiFactorResolver != null) {
        UnauthenticatedFlow(
            startAtLogin = forceLoginRoute || pendingMultiFactorResolver != null,
            pendingMultiFactorResolver = pendingMultiFactorResolver,
            onMultiFactorRequired = { resolver ->
                pendingMultiFactorResolver = resolver
            },
            onClearMultiFactor = {
                pendingMultiFactorResolver = null
            },
            onAuthSuccess = { chosenName ->
                forceLoginRoute = false
                preferredSignupName = chosenName
            }
        )
    } else if (secondFactorUid != user.uid) {
        // Estado intermedio: contraseña correcta, falta el código TOTP. NO se compone el Panel Principal.
        TwoFactorScreen(
            uid = user.uid,
            accountLabel = user.email ?: user.uid,
            onVerified = { secondFactorUid = user.uid },
            onCancel = {
                secondFactorUid = null
                forceLoginRoute = true
                auth.signOut()
            }
        )
    } else {
        key(user.uid) {
            AuthenticatedFlow(
                user = user,
                preferredSignupName = preferredSignupName,
                onSignOutClick = {
                    secondFactorUid = null
                    preferredSignupName = null
                    pendingMultiFactorResolver = null
                    forceLoginRoute = true
                    auth.signOut()
                },
                onSessionInvalidated = {
                    secondFactorUid = null
                    preferredSignupName = null
                    pendingMultiFactorResolver = null
                    forceLoginRoute = true
                }
            )
        }
    }
}

@Composable
private fun UnauthenticatedFlow(
    startAtLogin: Boolean,
    pendingMultiFactorResolver: MultiFactorResolver?,
    onMultiFactorRequired: (MultiFactorResolver) -> Unit,
    onClearMultiFactor: () -> Unit,
    onAuthSuccess: (preferredName: String?) -> Unit
) {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = if (startAtLogin) ROUTE_AUTH_LOGIN else ROUTE_SPLASH,
        enterTransition = {
            fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 10 }
        },
        exitTransition = { fadeOut(tween(180)) },
        popEnterTransition = {
            fadeIn(tween(220)) + slideInHorizontally(tween(220)) { -it / 10 }
        },
        popExitTransition = {
            fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { it / 10 }
        }
    ) {
        composable(ROUTE_SPLASH) {
            SplashScreen(
                onStartClick = { navController.navigate(ROUTE_AUTH_LOGIN) },
                onRegisterClick = { navController.navigate(ROUTE_AUTH_REGISTER) }
            )
        }
        composable(ROUTE_AUTH_LOGIN) {
            BackHandler {
                onClearMultiFactor()
                if (!navController.popBackStack(ROUTE_SPLASH, inclusive = false)) {
                    navController.navigate(ROUTE_SPLASH) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
            AuthScreen(
                initialMode = AuthMode.LOGIN,
                pendingMultiFactorResolver = pendingMultiFactorResolver,
                onMultiFactorRequired = onMultiFactorRequired,
                onClearMultiFactor = onClearMultiFactor,
                onBackToSplash = {
                    onClearMultiFactor()
                    if (!navController.popBackStack(ROUTE_SPLASH, inclusive = false)) {
                        navController.navigate(ROUTE_SPLASH) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                },
                onAuthSuccess = onAuthSuccess
            )
        }
        composable(ROUTE_AUTH_REGISTER) {
            BackHandler {
                onClearMultiFactor()
                if (!navController.popBackStack(ROUTE_SPLASH, inclusive = false)) {
                    navController.navigate(ROUTE_SPLASH) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
            AuthScreen(
                initialMode = AuthMode.REGISTER,
                pendingMultiFactorResolver = pendingMultiFactorResolver,
                onMultiFactorRequired = onMultiFactorRequired,
                onClearMultiFactor = onClearMultiFactor,
                onBackToSplash = {
                    onClearMultiFactor()
                    if (!navController.popBackStack(ROUTE_SPLASH, inclusive = false)) {
                        navController.navigate(ROUTE_SPLASH) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                },
                onAuthSuccess = onAuthSuccess
            )
        }
    }
}

@Composable
private fun AuthenticatedFlow(
    user: FirebaseUser,
    preferredSignupName: String?,
    onSignOutClick: () -> Unit,
    onSessionInvalidated: () -> Unit
) {
    val viewModel: KinaViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val repository = KinaRepository(db = db, auth = FirebaseAuth.getInstance())
                KinaViewModel(
                    repository = repository,
                    currentUserId = user.uid,
                    initialDisplayName = user.displayName.orEmpty(),
                    initialEmail = user.email.orEmpty(),
                    preferredNameOnSignup = preferredSignupName
                )
            }
        }
    )

    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val deliverablesState by viewModel.deliverablesState.collectAsStateWithLifecycle()
    val checkinsState by viewModel.checkinsState.collectAsStateWithLifecycle()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()
    val aiStepsState by viewModel.aiStepsState.collectAsStateWithLifecycle()

    val navController = rememberNavController()

    val navigateTab: (KinaBottomTab) -> Unit = { tab ->
        val route = when (tab) {
            KinaBottomTab.TAREAS -> ROUTE_WALL
            KinaBottomTab.HOME -> ROUTE_HOME
            KinaBottomTab.EMOCIONES -> ROUTE_REFUGIO
        }
        navController.navigate(route) {
            popUpTo(ROUTE_HOME) { inclusive = false }
            launchSingleTop = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = ROUTE_HOME,
        enterTransition = { fadeIn(tween(200)) },
        exitTransition = { fadeOut(tween(160)) },
        popEnterTransition = { fadeIn(tween(200)) },
        popExitTransition = { fadeOut(tween(160)) }
    ) {
        composable(ROUTE_HOME) {
            HomeScreen(
                userProfile = userProfile,
                deliverablesState = deliverablesState,
                checkinsState = checkinsState,
                actionError = actionError,
                onClearError = viewModel::clearActionError,
                onSignOutClick = onSignOutClick,
                onOpenRefugio = { navigateTab(KinaBottomTab.EMOCIONES) },
                onOpenWall = { navigateTab(KinaBottomTab.TAREAS) },
                onToggleMicroTask = viewModel::toggleMicroTask,
                onSelectBottomTab = navigateTab,
                onSessionInvalidated = onSessionInvalidated
            )
        }

        composable(ROUTE_WALL) {
            BackHandler {
                navigateTab(KinaBottomTab.HOME)
            }
            DeliverablesWallScreen(
                deliverablesState = deliverablesState,
                onBackHome = { navigateTab(KinaBottomTab.HOME) },
                onCreateNewDeliverable = {
                    navController.navigate(ROUTE_NEW_DELIVERABLE)
                },
                onToggleMicroTask = viewModel::toggleMicroTask,
                onDeleteDeliverable = viewModel::deleteDeliverable,
                onSelectBottomTab = navigateTab
            )
        }

        composable(
            route = ROUTE_NEW_DELIVERABLE,
            enterTransition = {
                fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 8 }
            },
            popExitTransition = {
                fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { it / 8 }
            }
        ) {
            BackHandler {
                navController.popBackStack()
            }
            NewDeliverableScreen(
                aiStepsState = aiStepsState,
                onGenerateAiSteps = viewModel::generateAiSteps,
                onClearAiStepsState = viewModel::clearAiStepsState,
                onBackClick = { navController.popBackStack() },
                onSaveDeliverable = { title, description, dueDate, priority, microTasks, onDone, onError ->
                    viewModel.createDeliverable(
                        title = title,
                        description = description,
                        dueDate = dueDate,
                        priority = priority,
                        microTasks = microTasks,
                        onSuccess = onDone,
                        onError = onError
                    )
                }
            )
        }

        composable(ROUTE_REFUGIO) {
            BackHandler {
                navigateTab(KinaBottomTab.HOME)
            }
            RefugioScreen(
                checkinsState = checkinsState,
                onBackHome = { navigateTab(KinaBottomTab.HOME) },
                onRecordCheckin = { emotion ->
                    viewModel.recordEmotionalCheckin(emotion)
                },
                onSelectBottomTab = navigateTab
            )
        }
    }
}
