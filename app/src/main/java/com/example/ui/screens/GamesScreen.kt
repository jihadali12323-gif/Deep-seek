package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameEntry
import com.example.ui.AppFilterMode
import com.example.ui.MainUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSemanticColors

@Composable
fun GamesScreen(
  uiState: MainUiState,
  onSearchChange: (String) -> Unit,
  onFilterChange: (AppFilterMode) -> Unit,
  onRefreshGames: () -> Unit,
  onSelectGame: (GameEntry) -> Unit,
  onLaunchGame: (GameEntry) -> Unit,
  onCheckPid: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val filtered = uiState.filteredApps
  val overlayGranted = uiState.telemetry.overlayGranted

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 760.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        GamesHeaderBanner(
          gamesCount = uiState.detectedGamesCount,
          totalAppsCount = uiState.installedApps.count { !it.isSystemApp || it.isFlaggedAsGame },
          isLoading = uiState.isLoadingGames,
          onRefresh = onRefreshGames,
        )
      }

      item {
        OutlinedTextField(
          value = uiState.gameSearchQuery,
          onValueChange = onSearchChange,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("games_search_input"),
          placeholder = { Text(stringResource(R.string.games_search_hint)) },
          leadingIcon = {
            Icon(
              imageVector = Icons.Rounded.Search,
              contentDescription = null,
            )
          },
          trailingIcon = {
            if (uiState.gameSearchQuery.isNotEmpty()) {
              IconButton(
                onClick = { onSearchChange("") },
                modifier = Modifier.testTag("clear_games_search_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Clear,
                  contentDescription = stringResource(R.string.cd_clear_search),
                )
              }
            }
          },
          singleLine = true,
          shape = MaterialTheme.shapes.medium,
        )
      }

      item {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = uiState.gameFilterMode == AppFilterMode.GAMES_ONLY,
            onClick = { onFilterChange(AppFilterMode.GAMES_ONLY) },
            label = { Text("${stringResource(R.string.games_filter_games)} (${uiState.detectedGamesCount})") },
            modifier = Modifier.testTag("filter_games_only"),
          )
          FilterChip(
            selected = uiState.gameFilterMode == AppFilterMode.ALL_USER_APPS,
            onClick = { onFilterChange(AppFilterMode.ALL_USER_APPS) },
            label = { Text(stringResource(R.string.games_filter_all)) },
            modifier = Modifier.testTag("filter_all_apps"),
          )
          FilterChip(
            selected = uiState.gameFilterMode == AppFilterMode.SELECTED,
            onClick = { onFilterChange(AppFilterMode.SELECTED) },
            label = { Text(stringResource(R.string.games_filter_selected)) },
            modifier = Modifier.testTag("filter_selected_only"),
          )
        }
      }

      if (uiState.isLoadingGames && filtered.isEmpty()) {
        item {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 48.dp),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator()
          }
        }
      } else if (filtered.isEmpty()) {
        item {
          GamesEmptyCard(
            showAllButton = uiState.gameFilterMode == AppFilterMode.GAMES_ONLY && uiState.gameSearchQuery.isBlank(),
            onShowAllApps = { onFilterChange(AppFilterMode.ALL_USER_APPS) },
          )
        }
      } else {
        items(items = filtered, key = { it.packageName }) { entry ->
          GameItemCard(
            entry = entry,
            isSelected = entry.packageName == uiState.selectedGamePackage,
            overlayGranted = overlayGranted,
            isCheckingPid = uiState.isCheckingProcessPkg == entry.packageName,
            onSelect = { onSelectGame(entry) },
            onLaunch = { onLaunchGame(entry) },
            onCheckPid = { onCheckPid(entry.packageName) },
          )
        }
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
  }
}

@Composable
private fun GamesHeaderBanner(
  gamesCount: Int,
  totalAppsCount: Int,
  isLoading: Boolean,
  onRefresh: () -> Unit,
) {
  Surface(
    shape = MaterialTheme.shapes.extraLarge,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    color = Color(0xFF09111C),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Box(modifier = Modifier.fillMaxWidth()) {
      Image(
        painter = painterResource(id = R.drawable.img_games_banner),
        contentDescription = stringResource(R.string.cd_games_banner),
        contentScale = ContentScale.Crop,
        modifier = Modifier.matchParentSize(),
      )
      Box(
        modifier = Modifier
          .matchParentSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(Color(0xB8070B12), Color(0xE8070B12))
            )
          )
      )
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = stringResource(R.string.games_title),
            style = MaterialTheme.typography.headlineMedium,
            color = Color(0xFFF1F5F9),
          )
          Text(
            text = stringResource(R.string.games_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFCBD5E1),
          )
          Spacer(modifier = Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniBadge(
              label = "$gamesCount Games",
              color = Color(0xFF22D3EE),
              container = Color(0x440891B2),
              textColor = Color(0xFFB3F3FF),
            )
            MiniBadge(
              label = "$totalAppsCount User Apps",
              color = Color(0xFF60A5FA),
              container = Color(0x441E3A8A),
              textColor = Color(0xFFD0E4FF),
            )
          }
        }
        IconButton(
          onClick = onRefresh,
          enabled = !isLoading,
          modifier = Modifier.testTag("refresh_games_button"),
        ) {
          if (isLoading) {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              strokeWidth = 2.dp,
              color = Color(0xFF22D3EE),
            )
          } else {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = stringResource(R.string.cd_refresh_games),
              tint = Color(0xFF22D3EE),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun GameItemCard(
  entry: GameEntry,
  isSelected: Boolean,
  overlayGranted: Boolean,
  isCheckingPid: Boolean,
  onSelect: () -> Unit,
  onLaunch: () -> Unit,
  onCheckPid: () -> Unit,
) {
  val semantic = LocalSemanticColors.current
  val borderColor = if (isSelected) {
    MaterialTheme.colorScheme.primary
  } else {
    MaterialTheme.colorScheme.outlineVariant
  }

  Surface(
    shape = MaterialTheme.shapes.large,
    color = if (isSelected) {
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
    } else {
      MaterialTheme.colorScheme.surfaceContainer
    },
    border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("game_card_${entry.packageName}"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (entry.icon != null) {
          Image(
            bitmap = entry.icon,
            contentDescription = stringResource(R.string.cd_game_icon),
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .size(52.dp)
              .clip(RoundedCornerShape(14.dp)),
          )
        } else {
          Box(
            modifier = Modifier
              .size(52.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.SportsEsports,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(26.dp),
            )
          }
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = entry.label,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            if (isSelected) {
              Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
            }
          }
          Text(
            text = entry.packageName,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            MiniBadge(
              label = "v${entry.versionName}",
              color = MaterialTheme.colorScheme.outline,
              container = MaterialTheme.colorScheme.surfaceContainerHigh,
              textColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (entry.isFlaggedAsGame) {
              MiniBadge(
                label = "GAME",
                color = MaterialTheme.colorScheme.secondary,
                container = MaterialTheme.colorScheme.secondaryContainer,
                textColor = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
            MiniBadge(
              label = if (overlayGranted) "Ready" else "Overlay Off",
              color = if (overlayGranted) semantic.success else semantic.warning,
              container = if (overlayGranted) semantic.successContainer else semantic.warningContainer,
              textColor = if (overlayGranted) semantic.onSuccessContainer else semantic.onWarningContainer,
            )
          }
        }
      }

      if (entry.runningPid != null) {
        Text(
          text = if (entry.runningPid == "Idle") {
            "Root probe: Process idle"
          } else {
            "Root probe: Active PID ${entry.runningPid}"
          },
          style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
          color = MaterialTheme.colorScheme.primary,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (isSelected) {
          FilledTonalButton(
            onClick = onSelect,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("select_game_${entry.packageName}"),
          ) {
            Icon(
              imageVector = Icons.Rounded.CheckCircle,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.action_selected), maxLines = 1)
          }
        } else {
          OutlinedButton(
            onClick = onSelect,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("select_game_${entry.packageName}"),
          ) {
            Text(stringResource(R.string.action_select), maxLines = 1)
          }
        }

        OutlinedButton(
          onClick = onCheckPid,
          enabled = !isCheckingPid,
          modifier = Modifier
            .height(48.dp)
            .testTag("pid_check_${entry.packageName}"),
        ) {
          if (isCheckingPid) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
          } else {
            Icon(
              imageVector = Icons.Rounded.Security,
              contentDescription = stringResource(R.string.action_verify_readiness),
              modifier = Modifier.size(18.dp),
            )
          }
        }

        Button(
          onClick = onLaunch,
          enabled = entry.isLaunchable,
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("launch_game_${entry.packageName}"),
        ) {
          Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(stringResource(R.string.action_launch), maxLines = 1)
        }
      }
    }
  }
}

@Composable
private fun GamesEmptyCard(
  showAllButton: Boolean,
  onShowAllApps: () -> Unit,
) {
  Surface(
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.SportsEsports,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(44.dp),
      )
      Text(
        text = stringResource(R.string.games_empty_title),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      Text(
        text = stringResource(R.string.games_empty_desc),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      if (showAllButton) {
        Spacer(modifier = Modifier.height(4.dp))
        Button(
          onClick = onShowAllApps,
          modifier = Modifier
            .height(48.dp)
            .testTag("empty_show_all_apps_button"),
        ) {
          Text(stringResource(R.string.games_show_all_cta))
        }
      }
    }
  }
}
