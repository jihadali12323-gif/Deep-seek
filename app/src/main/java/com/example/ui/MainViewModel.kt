package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppPreferences
import com.example.data.DeviceTelemetry
import com.example.data.DiagnosticsHelper
import com.example.data.GameCatalog
import com.example.data.GameEntry
import com.example.data.ThemeMode
import com.example.root.RootCommandResult
import com.example.root.RootExecute
import com.example.root.RootManager
import com.example.root.RootStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppFilterMode {
  GAMES_ONLY,
  ALL_USER_APPS,
  SELECTED,
}

data class MainUiState(
  val isStartupAnimating: Boolean = true,
  val rootStatus: RootStatus = RootStatus.Checking(),
  val telemetry: DeviceTelemetry = DeviceTelemetry(),
  val installedApps: List<GameEntry> = emptyList(),
  val isLoadingGames: Boolean = false,
  val selectedGamePackage: String? = null,
  val gameSearchQuery: String = "",
  val gameFilterMode: AppFilterMode = AppFilterMode.GAMES_ONLY,
  val shellLogs: List<RootCommandResult> = emptyList(),
  val isRunningShellCheck: Boolean = false,
  val isCheckingProcessPkg: String? = null,
  val themeMode: ThemeMode = ThemeMode.DARK,
  val showShellConfirmDialog: Boolean = false,
  val pendingPidCheckPackage: String? = null,
  val toastMessage: String? = null,
  val forceGateOverlay: Boolean = false,
) {
  val detectedGamesCount: Int
    get() = installedApps.count { it.isFlaggedAsGame }

  val selectedGame: GameEntry?
    get() = selectedGamePackage?.let { pkg -> installedApps.firstOrNull { it.packageName == pkg } }

  val filteredApps: List<GameEntry>
    get() {
      val query = gameSearchQuery.trim().lowercase()
      return installedApps.filter { app ->
        val matchesFilter = when (gameFilterMode) {
          AppFilterMode.GAMES_ONLY -> app.isFlaggedAsGame
          AppFilterMode.ALL_USER_APPS -> !app.isSystemApp || app.isFlaggedAsGame
          AppFilterMode.SELECTED -> app.packageName == selectedGamePackage
        }
        val matchesQuery = query.isEmpty() ||
          app.label.lowercase().contains(query) ||
          app.packageName.lowercase().contains(query)
        matchesFilter && matchesQuery
      }
    }

  val isDashboardUnlocked: Boolean
    get() = !isStartupAnimating && !forceGateOverlay && rootStatus is RootStatus.Granted
}

/**
 * Shared MVVM ViewModel coordinating real libsu root verification, installed game discovery,
 * allowlisted privileged checks, telemetry, and persisted user preferences.
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

  private val preferences = AppPreferences(application)

  private val _uiState = MutableStateFlow(
    MainUiState(
      telemetry = DiagnosticsHelper.readDeviceTelemetry(application),
    )
  )
  val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

  init {
    observePreferences()
    refreshGames()
    startRootVerification(forceReconnect = false, playStartupSequence = true)
  }

  private fun observePreferences() {
    viewModelScope.launch {
      preferences.selectedGamePackage.collect { pkg ->
        _uiState.update { it.copy(selectedGamePackage = pkg) }
      }
    }
    viewModelScope.launch {
      preferences.themeMode.collect { mode ->
        _uiState.update { it.copy(themeMode = mode) }
      }
    }
  }

  fun startRootVerification(
    forceReconnect: Boolean = false,
    playStartupSequence: Boolean = false,
  ) {
    viewModelScope.launch {
      val startMs = System.currentTimeMillis()
      _uiState.update {
        it.copy(
          isStartupAnimating = playStartupSequence,
          forceGateOverlay = playStartupSequence || forceReconnect,
          rootStatus = RootStatus.Checking(
            stepIndex = 0,
            stepLabel = "Probing su binary & managers",
            info = it.rootStatus.info,
          ),
        )
      }

      if (playStartupSequence) {
        delay(280)
      }

      val (status, logs) = RootManager.verifyRootAccess(
        context = getApplication(),
        forceReconnect = forceReconnect,
        onProgress = { idx, label ->
          _uiState.update { state ->
            state.copy(
              rootStatus = RootStatus.Checking(
                stepIndex = idx,
                stepLabel = label,
                info = state.rootStatus.info,
              )
            )
          }
        },
      )

      if (playStartupSequence) {
        val elapsed = System.currentTimeMillis() - startMs
        val remaining = (1150L - elapsed).coerceAtLeast(0L)
        if (remaining > 0L) delay(remaining)
      }

      val updatedTelemetry = DiagnosticsHelper.readDeviceTelemetry(getApplication())
      _uiState.update { state ->
        val mergedLogs = if (logs.isNotEmpty()) {
          (state.shellLogs + logs).takeLast(30)
        } else {
          state.shellLogs
        }
        state.copy(
          isStartupAnimating = false,
          forceGateOverlay = false,
          rootStatus = status,
          telemetry = updatedTelemetry,
          shellLogs = mergedLogs,
        )
      }
    }
  }

  fun refreshEnvironmentStatus() {
    val telemetry = DiagnosticsHelper.readDeviceTelemetry(getApplication())
    _uiState.update { it.copy(telemetry = telemetry) }
    startRootVerification(forceReconnect = false, playStartupSequence = false)
  }

  fun refreshTelemetryOnly() {
    val telemetry = DiagnosticsHelper.readDeviceTelemetry(getApplication())
    _uiState.update { it.copy(telemetry = telemetry) }
  }

  fun refreshGames() {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoadingGames = true) }
      val apps = GameCatalog.loadInstalledApps(getApplication())
      _uiState.update { state ->
        val preserved = state.installedApps.associateBy { it.packageName }
        val merged = apps.map { entry ->
          entry.copy(runningPid = preserved[entry.packageName]?.runningPid)
        }
        state.copy(
          installedApps = merged,
          isLoadingGames = false,
        )
      }
    }
  }

  fun updateSearchQuery(query: String) {
    _uiState.update { it.copy(gameSearchQuery = query) }
  }

  fun updateFilterMode(mode: AppFilterMode) {
    _uiState.update { it.copy(gameFilterMode = mode) }
  }

  fun selectGame(entry: GameEntry) {
    viewModelScope.launch {
      preferences.setSelectedGamePackage(entry.packageName)
      _uiState.update {
        it.copy(
          selectedGamePackage = entry.packageName,
          toastMessage = "Selected ${entry.label}",
        )
      }
    }
  }

  fun launchGame(entry: GameEntry) {
    val launched = GameCatalog.launchPackage(getApplication(), entry.packageName)
    if (!launched) {
      _uiState.update { it.copy(toastMessage = "Unable to launch ${entry.label}") }
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch {
      preferences.setThemeMode(mode)
    }
  }

  fun requestShellVerificationDialog() {
    if (!RootManager.isRootGranted()) {
      _uiState.update {
        it.copy(toastMessage = "Verified root access is required before running shell checks.")
      }
      return
    }
    _uiState.update { it.copy(showShellConfirmDialog = true) }
  }

  fun dismissShellVerificationDialog() {
    _uiState.update { it.copy(showShellConfirmDialog = false) }
  }

  fun executeAuthorizedShellVerification() {
    _uiState.update { it.copy(showShellConfirmDialog = false, isRunningShellCheck = true) }
    viewModelScope.launch {
      if (!RootManager.isRootGranted()) {
        _uiState.update {
          it.copy(
            isRunningShellCheck = false,
            toastMessage = "Root authorization is required before running privileged checks.",
          )
        }
        return@launch
      }

      val results = RootExecute.runVerificationSuite(explicitUserAuthorized = true)
      val idText = results.firstOrNull { it.commandLine == "id" }?.stdout?.firstOrNull()
      val kernelText = results.firstOrNull { it.commandLine == "uname -r" }?.stdout?.firstOrNull()
      val selinuxText = results.firstOrNull { it.commandLine == "getenforce" }?.stdout?.firstOrNull()

      _uiState.update { state ->
        val updatedStatus = when (val current = state.rootStatus) {
          is RootStatus.Granted -> current.copy(
            info = current.info.copy(
              uidOutput = idText ?: current.info.uidOutput,
              kernelVersion = kernelText ?: current.info.kernelVersion,
              selinuxMode = selinuxText ?: current.info.selinuxMode,
              checkedAtEpochMs = System.currentTimeMillis(),
            ),
            verifiedAtEpochMs = System.currentTimeMillis(),
          )
          else -> current
        }
        state.copy(
          isRunningShellCheck = false,
          rootStatus = updatedStatus,
          shellLogs = (state.shellLogs + results).takeLast(30),
          toastMessage = "Shell check completed (${results.count { it.isSuccess }}/${results.size} passed)",
        )
      }
    }
  }

  fun requestPidCheckDialog(packageName: String) {
    if (!RootManager.isRootGranted()) {
      _uiState.update {
        it.copy(toastMessage = "Verified root access is required before inspecting process status.")
      }
      return
    }
    _uiState.update { it.copy(pendingPidCheckPackage = packageName) }
  }

  fun dismissPidCheckDialog() {
    _uiState.update { it.copy(pendingPidCheckPackage = null) }
  }

  fun executeAuthorizedPidCheck(packageName: String) {
    _uiState.update {
      it.copy(pendingPidCheckPackage = null, isCheckingProcessPkg = packageName)
    }
    viewModelScope.launch {
      val result = RootExecute.checkPackageRunningPid(packageName)
      val pid = result.stdout.firstOrNull()?.takeIf { it.isNotBlank() }
      _uiState.update { state ->
        val updatedApps = state.installedApps.map { app ->
          if (app.packageName == packageName) {
            app.copy(runningPid = pid ?: "Idle")
          } else {
            app
          }
        }
        state.copy(
          installedApps = updatedApps,
          isCheckingProcessPkg = null,
          shellLogs = (state.shellLogs + result).takeLast(30),
          toastMessage = if (pid != null) {
            "$packageName running (PID $pid)"
          } else {
            "$packageName is currently idle"
          },
        )
      }
    }
  }

  fun openOverlaySettings() {
    val opened = DiagnosticsHelper.openOverlayPermissionSettings(getApplication())
    if (!opened) {
      _uiState.update { it.copy(toastMessage = "Overlay settings screen is unavailable on this device.") }
    }
  }

  fun buildDiagnosticsText(): String {
    val s = _uiState.value
    return DiagnosticsHelper.buildDiagnosticsReport(
      status = s.rootStatus,
      telemetry = s.telemetry,
      selectedPackage = s.selectedGamePackage,
      gamesCount = s.detectedGamesCount,
      recentLogs = s.shellLogs,
    )
  }

  fun consumeToastMessage() {
    _uiState.update { it.copy(toastMessage = null) }
  }
}
