package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.DiagnosticsHelper
import com.example.data.ThemeMode
import com.example.root.RootManager
import com.example.root.RootStatus
import com.example.ui.MainUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSemanticColors

@Composable
fun SettingsScreen(
  uiState: MainUiState,
  diagnosticsText: String,
  onRefreshStatus: () -> Unit,
  onVerifyShell: () -> Unit,
  onOpenOverlaySettings: () -> Unit,
  onCopyDiagnostics: () -> Unit,
  onCopyShellLog: () -> Unit,
  onSelectThemeMode: (ThemeMode) -> Unit,
  onReverifyRootGate: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val info = uiState.rootStatus.info
  val semantic = LocalSemanticColors.current
  val isGranted = uiState.rootStatus is RootStatus.Granted
  var showDiagnostics by remember { mutableStateOf(false) }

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
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.settings_title),
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = stringResource(R.string.settings_subtitle),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(
            onClick = onRefreshStatus,
            modifier = Modifier.testTag("settings_refresh_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = stringResource(R.string.cd_refresh_status),
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      // Root Status & Manager Detection
      item {
        SettingsCard(
          title = stringResource(R.string.settings_root_status),
          icon = Icons.Rounded.Shield,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Authorization",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            MiniBadge(
              label = if (isGranted) "GRANTED (UID 0)" else uiState.rootStatus::class.simpleName.orEmpty().uppercase(),
              color = if (isGranted) semantic.success else MaterialTheme.colorScheme.error,
              container = if (isGranted) semantic.successContainer else MaterialTheme.colorScheme.errorContainer,
              textColor = if (isGranted) semantic.onSuccessContainer else MaterialTheme.colorScheme.onErrorContainer,
            )
          }
          SettingsDetailRow("Identity (id)", info.uidOutput)
          SettingsDetailRow("Effective user", info.whoAmI)
          SettingsDetailRow("su binary path", info.suBinaryPath)
          SettingsDetailRow("SELinux mode", info.selinuxMode)
          SettingsDetailRow("Kernel release", info.kernelVersion)
          Spacer(modifier = Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
              onClick = onRefreshStatus,
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("settings_refresh_root_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(stringResource(R.string.action_refresh), maxLines = 1)
            }
            OutlinedButton(
              onClick = onReverifyRootGate,
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("settings_reverify_gate_button"),
            ) {
              Text("Re-check Gate", maxLines = 1)
            }
          }
        }
      }

      // Magisk / KernelSU / APatch Detection
      item {
        SettingsCard(
          title = stringResource(R.string.settings_manager_detection),
          icon = Icons.Rounded.Security,
        ) {
          SettingsDetailRow("Primary Manager", "${info.managerType.displayName} (${info.managerVersion})")
          DetectionStatusRow("Magisk", info.isMagiskDetected)
          DetectionStatusRow("KernelSU", info.isKernelSuDetected)
          DetectionStatusRow("APatch", info.isApatchDetected)
          SettingsDetailRow("libsu engine", "v${RootManager.LIBSU_VERSION}")
        }
      }

      // Root Shell Verification
      item {
        SettingsCard(
          title = stringResource(R.string.settings_shell_verification),
          icon = Icons.Rounded.Terminal,
          trailingAction = {
            IconButton(
              onClick = onCopyShellLog,
              enabled = uiState.shellLogs.isNotEmpty(),
              modifier = Modifier.testTag("copy_shell_log_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = stringResource(R.string.cd_copy_log),
                modifier = Modifier.size(18.dp),
              )
            }
          },
        ) {
          Text(
            text = "Runs only allowlisted read-only checks (id, whoami, uname -r, getenforce, command -v su) after explicit confirmation.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Button(
            onClick = onVerifyShell,
            enabled = !uiState.isRunningShellCheck,
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("settings_verify_shell_button"),
          ) {
            if (uiState.isRunningShellCheck) {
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

          if (uiState.shellLogs.isNotEmpty()) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLowest,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                uiState.shellLogs.takeLast(6).forEach { log ->
                  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = "[${DiagnosticsHelper.formatTimestamp(log.executedAtEpochMs)}] $ ${log.commandLine}",
                      style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                      ),
                      color = if (log.isSuccess) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    )
                    Text(
                      text = log.combinedOutput,
                      style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Overlay Permission Status
      item {
        val overlayGranted = uiState.telemetry.overlayGranted
        SettingsCard(
          title = stringResource(R.string.settings_overlay_status),
          icon = Icons.Rounded.Layers,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "SYSTEM_ALERT_WINDOW",
              style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            MiniBadge(
              label = if (overlayGranted) "GRANTED" else "NOT GRANTED",
              color = if (overlayGranted) semantic.success else semantic.warning,
              container = if (overlayGranted) semantic.successContainer else semantic.warningContainer,
              textColor = if (overlayGranted) semantic.onSuccessContainer else semantic.onWarningContainer,
            )
          }
          OutlinedButton(
            onClick = onOpenOverlaySettings,
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("settings_open_overlay_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Layers,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.action_open_overlay_settings))
          }
        }
      }

      // Diagnostics Report
      item {
        SettingsCard(
          title = stringResource(R.string.settings_diagnostics),
          icon = Icons.Rounded.BugReport,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = onCopyDiagnostics,
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("settings_copy_diagnostics_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(stringResource(R.string.action_copy_diagnostics), maxLines = 1)
            }
            TextButton(
              onClick = { showDiagnostics = !showDiagnostics },
              modifier = Modifier
                .height(48.dp)
                .testTag("toggle_diagnostics_preview_button"),
            ) {
              Text(if (showDiagnostics) "Hide" else "Preview")
              Icon(
                imageVector = if (showDiagnostics) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
              )
            }
          }
          AnimatedVisibility(visible = showDiagnostics) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLowest,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = diagnosticsText,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(12.dp),
              )
            }
          }
        }
      }

      // Theme Appearance
      item {
        SettingsCard(
          title = stringResource(R.string.settings_appearance),
          icon = Icons.Rounded.Palette,
        ) {
          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            ThemeMode.entries.forEachIndexed { index, mode ->
              SegmentedButton(
                selected = uiState.themeMode == mode,
                onClick = { onSelectThemeMode(mode) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = ThemeMode.entries.size),
                modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
              ) {
                Text(mode.label)
              }
            }
          }
        }
      }

      // Application Information
      item {
        SettingsCard(
          title = stringResource(R.string.settings_app_info),
          icon = Icons.Rounded.Info,
        ) {
          SettingsDetailRow("Application", stringResource(R.string.app_name))
          SettingsDetailRow("Version", "${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})")
          SettingsDetailRow("Package", BuildConfig.APPLICATION_ID)
          SettingsDetailRow("Root Library", "libsu ${RootManager.LIBSU_VERSION} (topjohnwu)")
          SettingsDetailRow("Authentication", "Disabled (Direct Root Gate)")
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          Text(
            text = stringResource(R.string.settings_safety_notice),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
  }
}

@Composable
private fun SettingsCard(
  title: String,
  icon: ImageVector,
  trailingAction: (@Composable () -> Unit)? = null,
  content: @Composable () -> Unit,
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
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .background(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp),
              ),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(18.dp),
            )
          }
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        trailingAction?.invoke()
      }
      content()
    }
  }
}

@Composable
private fun SettingsDetailRow(label: String, value: String) {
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
private fun DetectionStatusRow(name: String, detected: Boolean) {
  val semantic = LocalSemanticColors.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = name,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (detected) {
        Icon(
          imageVector = Icons.Rounded.CheckCircle,
          contentDescription = null,
          tint = semantic.success,
          modifier = Modifier.size(14.dp),
        )
      }
      Text(
        text = if (detected) "Detected" else "Not found",
        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
        color = if (detected) semantic.success else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
