package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.root.RootEnvironmentInfo
import com.example.root.RootStatus
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSemanticColors

/**
 * Startup verification gate & Root Access Required screen.
 * Strictly zero login interface: launches straight into real libsu root verification.
 */
@Composable
fun RootGateScreen(
  rootStatus: RootStatus,
  isStartupAnimating: Boolean,
  onRetryRoot: () -> Unit,
  onCopyDiagnostics: () -> Unit,
) {
  val isChecking = isStartupAnimating || rootStatus is RootStatus.Checking
  val bgBrush = Brush.verticalGradient(
    colors = listOf(
      MaterialTheme.colorScheme.background,
      MaterialTheme.colorScheme.surface,
      MaterialTheme.colorScheme.background,
    )
  )

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(bgBrush)
      .windowInsetsPadding(WindowInsets.safeDrawing),
    contentAlignment = Alignment.Center,
  ) {
    AnimatedContent(
      targetState = isChecking,
      transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(220)) },
      label = "root_gate_transition",
    ) { checking ->
      if (checking) {
        val checkingState = rootStatus as? RootStatus.Checking
          ?: RootStatus.Checking(stepIndex = 0, stepLabel = stringResource(R.string.gate_step_binary))
        StartupVerificationView(
          stepIndex = checkingState.stepIndex,
          stepLabel = checkingState.stepLabel,
        )
      } else {
        RootRequiredView(
          rootStatus = rootStatus,
          onRetryRoot = onRetryRoot,
          onCopyDiagnostics = onCopyDiagnostics,
        )
      }
    }
  }
}

@Composable
private fun StartupVerificationView(
  stepIndex: Int,
  stepLabel: String,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "startup_pulse")
  val pulseScale by infiniteTransition.animateFloat(
    initialValue = 0.94f,
    targetValue = 1.07f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "pulse_scale",
  )
  val glowAlpha by infiniteTransition.animateFloat(
    initialValue = 0.25f,
    targetValue = 0.6f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "glow_alpha",
  )

  val steps = listOf(
    stringResource(R.string.gate_step_binary),
    stringResource(R.string.gate_step_shell),
    stringResource(R.string.gate_step_verify),
  )

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .widthIn(max = 480.dp)
      .padding(horizontal = 24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(
      modifier = Modifier.size(204.dp),
      contentAlignment = Alignment.Center,
    ) {
      Box(
        modifier = Modifier
          .size(188.dp)
          .scale(pulseScale)
          .alpha(glowAlpha)
          .clip(CircleShape)
          .background(
            Brush.radialGradient(
              colors = listOf(
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                Color.Transparent,
              )
            )
          )
      )
      Image(
        painter = painterResource(id = R.drawable.img_root_shield),
        contentDescription = stringResource(R.string.cd_app_emblem),
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .size(164.dp)
          .clip(RoundedCornerShape(36.dp)),
      )
    }

    Spacer(modifier = Modifier.height(24.dp))

    Text(
      text = stringResource(R.string.app_name),
      style = MaterialTheme.typography.displaySmall,
      color = MaterialTheme.colorScheme.onBackground,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = stringResource(R.string.gate_initializing),
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.primary,
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = stringResource(R.string.gate_checking_subtitle),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )

    Spacer(modifier = Modifier.height(28.dp))

    Surface(
      shape = MaterialTheme.shapes.large,
      color = MaterialTheme.colorScheme.surfaceContainer,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        steps.forEachIndexed { idx, label ->
          val isDone = idx < stepIndex
          val isActive = idx == stepIndex
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            when {
              isDone -> Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = LocalSemanticColors.current.success,
                modifier = Modifier.size(20.dp),
              )
              isActive -> CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary,
              )
              else -> Box(
                modifier = Modifier
                  .size(18.dp)
                  .padding(4.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.outline)
              )
            }
            Text(
              text = if (isActive) stepLabel else label,
              style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
              ),
              color = when {
                isDone -> MaterialTheme.colorScheme.onSurface
                isActive -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurfaceVariant
              },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun RootRequiredView(
  rootStatus: RootStatus,
  onRetryRoot: () -> Unit,
  onCopyDiagnostics: () -> Unit,
) {
  val reasonBody = when (rootStatus) {
    is RootStatus.Denied -> stringResource(R.string.root_required_denied_desc)
    is RootStatus.Unavailable -> stringResource(R.string.root_required_unavailable_desc)
    is RootStatus.Error -> stringResource(R.string.root_required_error_desc)
    else -> stringResource(R.string.root_required_unavailable_desc)
  }

  val statusTag = when (rootStatus) {
    is RootStatus.Denied -> "PERMISSION DENIED"
    is RootStatus.Unavailable -> "NO ROOT DETECTED"
    is RootStatus.Error -> "SHELL ERROR"
    else -> "VERIFICATION REQUIRED"
  }

  val detailMessage = when (rootStatus) {
    is RootStatus.Denied -> rootStatus.reason
    is RootStatus.Unavailable -> rootStatus.reason
    is RootStatus.Error -> rootStatus.message
    else -> ""
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .widthIn(max = 520.dp)
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 24.dp, vertical = 20.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier.size(144.dp),
      contentAlignment = Alignment.Center,
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_root_shield),
        contentDescription = stringResource(R.string.cd_app_emblem),
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .size(132.dp)
          .clip(RoundedCornerShape(30.dp))
          .alpha(0.75f),
      )
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.error),
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .size(44.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(24.dp),
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(18.dp))

    Surface(
      shape = RoundedCornerShape(50),
      color = MaterialTheme.colorScheme.errorContainer,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
    ) {
      Text(
        text = statusTag,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      )
    }

    Spacer(modifier = Modifier.height(14.dp))

    Text(
      text = stringResource(R.string.root_required_title),
      style = MaterialTheme.typography.headlineMedium,
      color = MaterialTheme.colorScheme.onBackground,
      textAlign = TextAlign.Center,
    )

    Spacer(modifier = Modifier.height(8.dp))

    Text(
      text = reasonBody,
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )

    if (detailMessage.isNotBlank()) {
      Spacer(modifier = Modifier.height(14.dp))
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Icon(
            imageVector = Icons.Rounded.Terminal,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = detailMessage,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(18.dp))

    RootProbeSummaryCard(info = rootStatus.info)

    Spacer(modifier = Modifier.height(22.dp))

    Button(
      onClick = onRetryRoot,
      modifier = Modifier
        .fillMaxWidth()
        .height(54.dp)
        .testTag("retry_root_button"),
      shape = MaterialTheme.shapes.medium,
      colors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
      ),
    ) {
      Icon(
        imageVector = Icons.Rounded.Refresh,
        contentDescription = null,
        modifier = Modifier.size(20.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = stringResource(R.string.action_retry_root),
        style = MaterialTheme.typography.labelLarge,
      )
    }

    Spacer(modifier = Modifier.height(10.dp))

    OutlinedButton(
      onClick = onCopyDiagnostics,
      modifier = Modifier
        .fillMaxWidth()
        .height(48.dp)
        .testTag("copy_gate_diagnostics_button"),
      shape = MaterialTheme.shapes.medium,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
      Icon(
        imageVector = Icons.Rounded.ContentCopy,
        contentDescription = null,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = stringResource(R.string.action_copy_diagnostics),
        style = MaterialTheme.typography.labelLarge,
      )
    }
  }
}

@Composable
private fun RootProbeSummaryCard(info: RootEnvironmentInfo) {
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
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Security,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "Live Probe Results",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      ProbeRow("su binary", if (info.isSuBinaryPresent) info.suBinaryPath else "Not found")
      ProbeRow("Magisk", if (info.isMagiskDetected) "Detected" else "Not found")
      ProbeRow("KernelSU", if (info.isKernelSuDetected) "Detected" else "Not found")
      ProbeRow("APatch", if (info.isApatchDetected) "Detected" else "Not found")
      ProbeRow("Kernel", info.kernelVersion)
      ProbeRow("Android", info.androidRelease)
    }
  }
}

@Composable
private fun ProbeRow(label: String, value: String) {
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
    )
  }
}
