package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DiagnosticsHelper
import com.example.data.GameEntry
import com.example.root.RootCommandResult
import com.example.root.RootEnvironmentInfo
import com.example.ui.MainUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSemanticColors

@Composable
fun HomeScreen(
  uiState: MainUiState,
  onVerifyShell: () -> Unit,
  onRefreshGames: () -> Unit,
  onOpenOverlaySettings: () -> Unit,
  onNavigateToGames: () -> Unit,
  onNavigateToSettings: () -> Unit,
  onLaunchGame: (GameEntry) -> Unit,
  onCheckGamePid: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val info = uiState.rootStatus.info
  val telemetry = uiState.telemetry
  val lastLog = uiState.shellLogs.lastOrNull()

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 760.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        HeroStatusBanner(
          info = info,
          isRunningCheck = uiState.isRunningShellCheck,
          onVerifyShell = onVerifyShell,
        )
      }

      item {
        SectionHeader(title = stringResource(R.string.dashboard_metrics_header))
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          MetricTile(
            title = "Manager",
            value = info.managerType.displayName,
            subtitle = info.managerVersion,
            icon = Icons.Rounded.VerifiedUser,
            accentColor = MaterialTheme.colorScheme.primary,
            onClick = onNavigateToSettings,
            modifier = Modifier.weight(1f),
          )
          MetricTile(
            title = "SELinux",
            value = info.selinuxMode,
            subtitle = info.whoAmI.uppercase(),
            icon = Icons.Rounded.Shield,
            accentColor = if (info.selinuxMode.equals("Enforcing", ignoreCase = true)) {
              LocalSemanticColors.current.success
            } else {
              LocalSemanticColors.current.warning
            },
            onClick = onNavigateToSettings,
            modifier = Modifier.weight(1f),
          )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          MetricTile(
            title = "Overlay Guard",
            value = if (telemetry.overlayGranted) "Granted" else "Required",
            subtitle = if (telemetry.overlayGranted) "Ready" else "Tap to configure",
            icon = Icons.Rounded.Layers,
            accentColor = if (telemetry.overlayGranted) {
              LocalSemanticColors.current.success
            } else {
              LocalSemanticColors.current.warning
            },
            onClick = onOpenOverlaySettings,
            modifier = Modifier.weight(1f),
          )
          MetricTile(
            title = "Games Found",
            value = uiState.detectedGamesCount.toString(),
            subtitle = "${uiState.installedApps.size} launchable apps",
            icon = Icons.Rounded.SportsEsports,
            accentColor = MaterialTheme.colorScheme.secondary,
            onClick = onNavigateToGames,
            modifier = Modifier.weight(1f),
          )
        }
      }

      item {
        SectionHeader(title = stringResource(R.string.dashboard_active_game))
        Spacer(modifier = Modifier.height(8.dp))
        ActiveGameCard(
          selectedGame = uiState.selectedGame,
          overlayGranted = telemetry.overlayGranted,
          isCheckingPid = uiState.isCheckingProcessPkg != null &&
            uiState.isCheckingProcessPkg == uiState.selectedGame?.packageName,
          onBrowseGames = onNavigateToGames,
          onLaunchGame = onLaunchGame,
          onCheckPid = onCheckGamePid,
        )
      }

      item {
        SectionHeader(title = stringResource(R.string.dashboard_quick_actions))
        Spacer(modifier = Modifier.height(8.dp))
        QuickActionsGrid(
          onVerifyShell = onVerifyShell,
          onRefreshGames = onRefreshGames,
          onOpenOverlaySettings = onOpenOverlaySettings,
          onOpenDiagnostics = onNavigateToSettings,
        )
      }

      item {
        SectionHeader(title = stringResource(R.string.dashboard_device_snapshot))
        Spacer(modifier = Modifier.height(8.dp))
        HardwareSnapshotCard(
          manufacturer = telemetry.manufacturer,
          model = telemetry.model,
          androidVersion = telemetry.androidVersion,
          sdkInt = telemetry.sdkInt,
          abi = telemetry.primaryAbi,
          cpuCores = telemetry.cpuCores,
          availableRamMb = telemetry.availableRamMb,
          totalRamMb = telemetry.totalRamMb,
          usedRamPercent = telemetry.usedRamPercent,
          kernelVersion = info.kernelVersion,
        )
      }

      if (lastLog != null) {
        item {
          SectionHeader(title = stringResource(R.string.dashboard_shell_preview))
          Spacer(modifier = Modifier.height(8.dp))
          LastShellLogCard(
            result = lastLog,
            onOpenSettings = onNavigateToSettings,
          )
        }
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
  }
}

@Composable
private fun HeroStatusBanner(
  info: RootEnvironmentInfo,
  isRunningCheck: Boolean,
  onVerifyShell: () -> Unit,
) {
  val semantic = LocalSemanticColors.current
  Surface(
    shape = MaterialTheme.shapes.extraLarge,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
    color = Color(0xFF09111C),
    modifier = Modifier
      .fillMaxWidth()
      .animateContentSize(),
  ) {
    Box(modifier = Modifier.fillMaxWidth()) {
      Image(
        painter = painterResource(id = R.drawable.img_root_hero),
        contentDescription = stringResource(R.string.cd_root_hero),
        contentScale = ContentScale.Crop,
        modifier = Modifier.matchParentSize(),
      )
      Box(
        modifier = Modifier
          .matchParentSize()
          .background(
            Brush.horizontalGradient(
              colors = listOf(
                Color(0xEE070B12),
                Color(0xCC070B12),
                Color(0x66070B12),
              )
            )
          )
      )

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(50),
            color = semantic.successContainer.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, semantic.success.copy(alpha = 0.6f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = stringResource(R.string.cd_verified_badge),
                tint = semantic.success,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = stringResource(R.string.hero_status_granted),
                style = MaterialTheme.typography.labelSmall,
                color = semantic.onSuccessContainer,
              )
            }
          }

          Surface(
            shape = RoundedCornerShape(50),
            color = Color(0xAA0D1420),
            border = BorderStroke(1.dp, Color(0x5522D3EE)),
          ) {
            Text(
              text = "v2.2.0",
              style = MaterialTheme.typography.labelSmall,
              color = Color(0xFF22D3EE),
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displaySmall,
            color = Color(0xFFF1F5F9),
          )
          Text(
            text = stringResource(R.string.hero_status_uid) + " • ${info.managerType.displayName}",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFCBD5E1),
          )
          Text(
            text = info.uidOutput,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = Color(0xFF22D3EE),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Button(
            onClick = onVerifyShell,
            enabled = !isRunningCheck,
            modifier = Modifier
              .height(48.dp)
              .testTag("hero_verify_shell_button"),
            shape = RoundedCornerShape(14.dp),
          ) {
            if (isRunningCheck) {
              CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
              )
            } else {
              Icon(
                imageVector = Icons.Rounded.Terminal,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.action_verify_shell))
          }
        }
      }
    }
  }
}

@Composable
private fun SectionHeader(title: String) {
  Text(
    text = title,
    style = MaterialTheme.typography.titleMedium,
    color = MaterialTheme.colorScheme.onBackground,
    modifier = Modifier.padding(horizontal = 2.dp),
  )
}

@Composable
private fun MetricTile(
  title: String,
  value: String,
  subtitle: String,
  icon: ImageVector,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier
      .clip(MaterialTheme.shapes.large)
      .clickable(onClick = onClick),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Box(
          modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(16.dp),
          )
        }
      }
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun ActiveGameCard(
  selectedGame: GameEntry?,
  overlayGranted: Boolean,
  isCheckingPid: Boolean,
  onBrowseGames: () -> Unit,
  onLaunchGame: (GameEntry) -> Unit,
  onCheckPid: (String) -> Unit,
) {
  val semantic = LocalSemanticColors.current
  Surface(
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    if (selectedGame == null) {
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier = Modifier
              .size(48.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.SportsEsports,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(24.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.dashboard_no_game_selected),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = stringResource(R.string.dashboard_no_game_hint),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        FilledTonalButton(
          onClick = onBrowseGames,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("dashboard_browse_games_button"),
        ) {
          Text(stringResource(R.string.action_browse_games))
          Spacer(modifier = Modifier.width(6.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    } else {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (selectedGame.icon != null) {
            Image(
              bitmap = selectedGame.icon,
              contentDescription = stringResource(R.string.cd_game_icon),
              modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(14.dp)),
              contentScale = ContentScale.Crop,
            )
          } else {
            Box(
              modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.SportsEsports,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
              )
            }
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = selectedGame.label,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = selectedGame.packageName,
              style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              MiniBadge(
                label = "Root Ready",
                color = semantic.success,
                container = semantic.successContainer,
                textColor = semantic.onSuccessContainer,
              )
              MiniBadge(
                label = if (overlayGranted) "Overlay OK" else "Overlay Off",
                color = if (overlayGranted) semantic.success else semantic.warning,
                container = if (overlayGranted) semantic.successContainer else semantic.warningContainer,
                textColor = if (overlayGranted) semantic.onSuccessContainer else semantic.onWarningContainer,
              )
            }
          }
        }

        if (selectedGame.runningPid != null) {
          Text(
            text = if (selectedGame.runningPid == "Idle") {
              "Process status: Idle"
            } else {
              "Process status: Active (PID ${selectedGame.runningPid})"
            },
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = MaterialTheme.colorScheme.primary,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = { onCheckPid(selectedGame.packageName) },
            enabled = !isCheckingPid,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("dashboard_check_pid_button"),
          ) {
            if (isCheckingPid) {
              CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
              Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.action_verify_readiness), maxLines = 1)
          }
          Button(
            onClick = { onLaunchGame(selectedGame) },
            enabled = selectedGame.isLaunchable,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("dashboard_launch_game_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.PlayArrow,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.action_launch))
          }
        }
      }
    }
  }
}

@Composable
private fun QuickActionsGrid(
  onVerifyShell: () -> Unit,
  onRefreshGames: () -> Unit,
  onOpenOverlaySettings: () -> Unit,
  onOpenDiagnostics: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      ActionChipCard(
        label = "Run Shell Check",
        subtitle = "id • uname • selinux",
        icon = Icons.Rounded.Terminal,
        onClick = onVerifyShell,
        testTag = "quick_action_shell",
        modifier = Modifier.weight(1f),
      )
      ActionChipCard(
        label = "Rescan Games",
        subtitle = "PackageManager",
        icon = Icons.Rounded.Refresh,
        onClick = onRefreshGames,
        testTag = "quick_action_rescan",
        modifier = Modifier.weight(1f),
      )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      ActionChipCard(
        label = "Overlay Access",
        subtitle = "Android Settings",
        icon = Icons.Rounded.Layers,
        onClick = onOpenOverlaySettings,
        testTag = "quick_action_overlay",
        modifier = Modifier.weight(1f),
      )
      ActionChipCard(
        label = "Diagnostics",
        subtitle = "Versions & logs",
        icon = Icons.Rounded.Memory,
        onClick = onOpenDiagnostics,
        testTag = "quick_action_diagnostics",
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun ActionChipCard(
  label: String,
  subtitle: String,
  icon: ImageVector,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier
      .clip(MaterialTheme.shapes.medium)
      .clickable(onClick = onClick)
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(20.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = label,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun HardwareSnapshotCard(
  manufacturer: String,
  model: String,
  androidVersion: String,
  sdkInt: Int,
  abi: String,
  cpuCores: Int,
  availableRamMb: Long,
  totalRamMb: Long,
  usedRamPercent: Float,
  kernelVersion: String,
) {
  Surface(
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      InfoLine("Device", "$manufacturer $model".trim())
      InfoLine("Android", "$androidVersion (API $sdkInt)")
      InfoLine("Architecture", "$abi • $cpuCores cores")
      InfoLine("Kernel", kernelVersion)
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Memory Usage",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "${totalRamMb - availableRamMb} / $totalRamMb MB",
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        LinearProgressIndicator(
          progress = { usedRamPercent },
          modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(50)),
          color = MaterialTheme.colorScheme.primary,
          trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
      }
    }
  }
}

@Composable
private fun LastShellLogCard(
  result: RootCommandResult,
  onOpenSettings: () -> Unit,
) {
  Surface(
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier
      .fillMaxWidth()
      .clip(MaterialTheme.shapes.large)
      .clickable(onClick = onOpenSettings),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "$ ${result.commandLine}",
          style = MaterialTheme.typography.bodySmall.copy(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
          ),
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = "${DiagnosticsHelper.formatTimestamp(result.executedAtEpochMs)} • ${result.durationMs}ms",
          style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Text(
        text = result.combinedOutput,
        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun InfoLine(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.width(12.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun MiniBadge(
  label: String,
  color: Color,
  container: Color,
  textColor: Color,
) {
  Surface(
    shape = RoundedCornerShape(50),
    color = container,
    border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = textColor,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
    )
  }
}
