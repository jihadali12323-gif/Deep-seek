package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.ThemeMode
import com.example.root.RootManager
import com.example.ui.MainUiState
import com.example.ui.MainViewModel
import com.example.ui.components.ConfirmPidCheckDialog
import com.example.ui.components.ConfirmShellVerificationDialog
import com.example.ui.screens.GamesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RootGateScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.DeepSeekTheme

private sealed class AppDestination(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
) {
  data object Home : AppDestination(
    route = "dashboard",
    labelRes = R.string.nav_home,
    selectedIcon = Icons.Rounded.Home,
    unselectedIcon = Icons.Outlined.Home,
    testTag = "nav_home",
  )

  data object Games : AppDestination(
    route = "games",
    labelRes = R.string.nav_games,
    selectedIcon = Icons.Rounded.SportsEsports,
    unselectedIcon = Icons.Outlined.SportsEsports,
    testTag = "nav_games",
  )

  data object Settings : AppDestination(
    route = "settings",
    labelRes = R.string.nav_settings,
    selectedIcon = Icons.Rounded.Settings,
    unselectedIcon = Icons.Outlined.Settings,
    testTag = "nav_settings",
  )

  companion object {
    val entries = listOf(Home, Games, Settings)
  }
}

class MainActivity : ComponentActivity() {

  private val mainViewModel: MainViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    RootManager.ensureInitialized()
    enableEdgeToEdge()
    setContent {
      val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
      val systemDark = isSystemInDarkTheme()
      val useDarkTheme = when (uiState.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
      }

      DeepSeekTheme(darkTheme = useDarkTheme) {
        DeepSeekRootApp(
          uiState = uiState,
          viewModel = mainViewModel,
        )
      }
    }
  }
}

@Composable
private fun DeepSeekRootApp(
  uiState: MainUiState,
  viewModel: MainViewModel,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val snackbarHostState = remember { SnackbarHostState() }
  val coroutineScope = rememberCoroutineScope()

  // Refresh overlay permission & RAM telemetry whenever returning from Android Settings.
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.refreshTelemetryOnly()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  LaunchedEffect(uiState.toastMessage) {
    val msg = uiState.toastMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      viewModel.consumeToastMessage()
    }
  }

  val copyToClipboard: (String, String, String) -> Unit = { label, text, confirmation ->
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    coroutineScope.launch { snackbarHostState.showSnackbar(confirmation) }
  }

  val diagnosticsCopyHandler: () -> Unit = {
    val report = viewModel.buildDiagnosticsText()
    copyToClipboard("DeepSeek Diagnostics", report, context.getString(R.string.msg_diagnostics_copied))
  }

  val shellLogCopyHandler: () -> Unit = {
    val text = uiState.shellLogs.joinToString("\n\n") { log ->
      "$ ${log.commandLine}\n${log.combinedOutput}"
    }
    copyToClipboard("DeepSeek Shell Logs", text, context.getString(R.string.msg_shell_log_copied))
  }

  if (uiState.showShellConfirmDialog) {
    ConfirmShellVerificationDialog(
      onConfirm = { viewModel.executeAuthorizedShellVerification() },
      onDismiss = { viewModel.dismissShellVerificationDialog() },
    )
  }

  uiState.pendingPidCheckPackage?.let { pendingPkg ->
    ConfirmPidCheckDialog(
      packageName = pendingPkg,
      onConfirm = { viewModel.executeAuthorizedPidCheck(pendingPkg) },
      onDismiss = { viewModel.dismissPidCheckDialog() },
    )
  }

  AnimatedContent(
    targetState = uiState.isDashboardUnlocked,
    transitionSpec = { fadeIn(tween(280)) togetherWith fadeOut(tween(200)) },
    label = "root_unlock_transition",
  ) { unlocked ->
    if (!unlocked) {
      Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
      ) { _ ->
        RootGateScreen(
          rootStatus = uiState.rootStatus,
          isStartupAnimating = uiState.isStartupAnimating,
          onRetryRoot = { viewModel.startRootVerification(forceReconnect = true, playStartupSequence = true) },
          onCopyDiagnostics = {
            diagnosticsCopyHandler()
          },
        )
      }
    } else {
      UnlockedDashboardShell(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        diagnosticsText = viewModel.buildDiagnosticsText(),
        onVerifyShell = { viewModel.requestShellVerificationDialog() },
        onRefreshStatus = { viewModel.refreshEnvironmentStatus() },
        onRefreshGames = { viewModel.refreshGames() },
        onOpenOverlaySettings = { viewModel.openOverlaySettings() },
        onSearchChange = { viewModel.updateSearchQuery(it) },
        onFilterChange = { viewModel.updateFilterMode(it) },
        onSelectGame = { viewModel.selectGame(it) },
        onLaunchGame = { viewModel.launchGame(it) },
        onCheckPid = { viewModel.requestPidCheckDialog(it) },
        onCopyDiagnostics = diagnosticsCopyHandler,
        onCopyShellLog = shellLogCopyHandler,
        onSelectThemeMode = { viewModel.setThemeMode(it) },
        onReverifyRootGate = { viewModel.startRootVerification(forceReconnect = true, playStartupSequence = true) },
      )
    }
  }
}

@Composable
private fun UnlockedDashboardShell(
  uiState: MainUiState,
  snackbarHostState: SnackbarHostState,
  diagnosticsText: String,
  onVerifyShell: () -> Unit,
  onRefreshStatus: () -> Unit,
  onRefreshGames: () -> Unit,
  onOpenOverlaySettings: () -> Unit,
  onSearchChange: (String) -> Unit,
  onFilterChange: (com.example.ui.AppFilterMode) -> Unit,
  onSelectGame: (com.example.data.GameEntry) -> Unit,
  onLaunchGame: (com.example.data.GameEntry) -> Unit,
  onCheckPid: (String) -> Unit,
  onCopyDiagnostics: () -> Unit,
  onCopyShellLog: () -> Unit,
  onSelectThemeMode: (ThemeMode) -> Unit,
  onReverifyRootGate: () -> Unit,
) {
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route ?: AppDestination.Home.route

  val navigateTo: (AppDestination) -> Unit = { dest ->
    navController.navigate(dest.route) {
      popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
      }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 600.dp

    if (useNavigationRail) {
      Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
      ) { innerPadding ->
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        ) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surface,
          ) {
            Spacer(modifier = Modifier.weight(1f))
            AppDestination.entries.forEach { dest ->
              val selected = currentRoute == dest.route
              NavigationRailItem(
                selected = selected,
                onClick = { navigateTo(dest) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = stringResource(dest.labelRes),
                  )
                },
                label = { Text(stringResource(dest.labelRes)) },
                modifier = Modifier.testTag(dest.testTag),
              )
            }
            Spacer(modifier = Modifier.weight(1f))
          }

          DashboardNavHost(
            navController = navController,
            uiState = uiState,
            diagnosticsText = diagnosticsText,
            onVerifyShell = onVerifyShell,
            onRefreshStatus = onRefreshStatus,
            onRefreshGames = onRefreshGames,
            onOpenOverlaySettings = onOpenOverlaySettings,
            onSearchChange = onSearchChange,
            onFilterChange = onFilterChange,
            onSelectGame = onSelectGame,
            onLaunchGame = onLaunchGame,
            onCheckPid = onCheckPid,
            onCopyDiagnostics = onCopyDiagnostics,
            onCopyShellLog = onCopyShellLog,
            onSelectThemeMode = onSelectThemeMode,
            onReverifyRootGate = onReverifyRootGate,
            onNavigateToGames = { navigateTo(AppDestination.Games) },
            onNavigateToSettings = { navigateTo(AppDestination.Settings) },
            modifier = Modifier.weight(1f),
          )
        }
      }
    } else {
      Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
          NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
          ) {
            AppDestination.entries.forEach { dest ->
              val selected = currentRoute == dest.route
              NavigationBarItem(
                selected = selected,
                onClick = { navigateTo(dest) },
                icon = {
                  Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = stringResource(dest.labelRes),
                  )
                },
                label = { Text(stringResource(dest.labelRes)) },
                modifier = Modifier.testTag(dest.testTag),
              )
            }
          }
        },
      ) { innerPadding ->
        DashboardNavHost(
          navController = navController,
          uiState = uiState,
          diagnosticsText = diagnosticsText,
          onVerifyShell = onVerifyShell,
          onRefreshStatus = onRefreshStatus,
          onRefreshGames = onRefreshGames,
          onOpenOverlaySettings = onOpenOverlaySettings,
          onSearchChange = onSearchChange,
          onFilterChange = onFilterChange,
          onSelectGame = onSelectGame,
          onLaunchGame = onLaunchGame,
          onCheckPid = onCheckPid,
          onCopyDiagnostics = onCopyDiagnostics,
          onCopyShellLog = onCopyShellLog,
          onSelectThemeMode = onSelectThemeMode,
          onReverifyRootGate = onReverifyRootGate,
          onNavigateToGames = { navigateTo(AppDestination.Games) },
          onNavigateToSettings = { navigateTo(AppDestination.Settings) },
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        )
      }
    }
  }
}

@Composable
private fun DashboardNavHost(
  navController: androidx.navigation.NavHostController,
  uiState: MainUiState,
  diagnosticsText: String,
  onVerifyShell: () -> Unit,
  onRefreshStatus: () -> Unit,
  onRefreshGames: () -> Unit,
  onOpenOverlaySettings: () -> Unit,
  onSearchChange: (String) -> Unit,
  onFilterChange: (com.example.ui.AppFilterMode) -> Unit,
  onSelectGame: (com.example.data.GameEntry) -> Unit,
  onLaunchGame: (com.example.data.GameEntry) -> Unit,
  onCheckPid: (String) -> Unit,
  onCopyDiagnostics: () -> Unit,
  onCopyShellLog: () -> Unit,
  onSelectThemeMode: (ThemeMode) -> Unit,
  onReverifyRootGate: () -> Unit,
  onNavigateToGames: () -> Unit,
  onNavigateToSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  NavHost(
    navController = navController,
    startDestination = AppDestination.Home.route,
    modifier = modifier,
  ) {
    composable(AppDestination.Home.route) {
      HomeScreen(
        uiState = uiState,
        onVerifyShell = onVerifyShell,
        onRefreshGames = onRefreshGames,
        onOpenOverlaySettings = onOpenOverlaySettings,
        onNavigateToGames = onNavigateToGames,
        onNavigateToSettings = onNavigateToSettings,
        onLaunchGame = onLaunchGame,
        onCheckGamePid = onCheckPid,
      )
    }
    composable(AppDestination.Games.route) {
      GamesScreen(
        uiState = uiState,
        onSearchChange = onSearchChange,
        onFilterChange = onFilterChange,
        onRefreshGames = onRefreshGames,
        onSelectGame = onSelectGame,
        onLaunchGame = onLaunchGame,
        onCheckPid = onCheckPid,
      )
    }
    composable(AppDestination.Settings.route) {
      SettingsScreen(
        uiState = uiState,
        diagnosticsText = diagnosticsText,
        onRefreshStatus = onRefreshStatus,
        onVerifyShell = onVerifyShell,
        onOpenOverlaySettings = onOpenOverlaySettings,
        onCopyDiagnostics = onCopyDiagnostics,
        onCopyShellLog = onCopyShellLog,
        onSelectThemeMode = onSelectThemeMode,
        onReverifyRootGate = onReverifyRootGate,
      )
    }
  }
}
