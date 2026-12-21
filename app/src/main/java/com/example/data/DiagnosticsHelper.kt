package com.example.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.example.BuildConfig
import com.example.root.RootCommandResult
import com.example.root.RootManager
import com.example.root.RootStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DeviceTelemetry(
  val manufacturer: String = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() },
  val model: String = Build.MODEL.orEmpty(),
  val androidVersion: String = Build.VERSION.RELEASE.orEmpty(),
  val sdkInt: Int = Build.VERSION.SDK_INT,
  val primaryAbi: String = Build.SUPPORTED_ABIS.firstOrNull() ?: "Unknown",
  val cpuCores: Int = Runtime.getRuntime().availableProcessors(),
  val totalRamMb: Long = 0L,
  val availableRamMb: Long = 0L,
  val overlayGranted: Boolean = false,
) {
  val usedRamPercent: Float
    get() = if (totalRamMb > 0L) {
      ((totalRamMb - availableRamMb).toFloat() / totalRamMb.toFloat()).coerceIn(0f, 1f)
    } else {
      0f
    }
}

object DiagnosticsHelper {

  fun readDeviceTelemetry(context: Context): DeviceTelemetry {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    am?.getMemoryInfo(memInfo)

    val overlayGranted = try {
      Settings.canDrawOverlays(context)
    } catch (_: Throwable) {
      false
    }

    return DeviceTelemetry(
      manufacturer = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() },
      model = Build.MODEL.orEmpty(),
      androidVersion = Build.VERSION.RELEASE.orEmpty(),
      sdkInt = Build.VERSION.SDK_INT,
      primaryAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "Unknown",
      cpuCores = Runtime.getRuntime().availableProcessors(),
      totalRamMb = memInfo.totalMem / (1024L * 1024L),
      availableRamMb = memInfo.availMem / (1024L * 1024L),
      overlayGranted = overlayGranted,
    )
  }

  fun openOverlayPermissionSettings(context: Context): Boolean {
    return try {
      val intent = Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}"),
      ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
      true
    } catch (_: Throwable) {
      false
    }
  }

  fun formatTimestamp(epochMs: Long): String {
    val formatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    return formatter.format(Date(epochMs))
  }

  fun buildDiagnosticsReport(
    status: RootStatus,
    telemetry: DeviceTelemetry,
    selectedPackage: String?,
    gamesCount: Int,
    recentLogs: List<RootCommandResult>,
  ): String = buildString {
    val info = status.info
    appendLine("=== DeepSeek 2.2 Diagnostics ===")
    appendLine("App Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
    appendLine("Package: ${BuildConfig.APPLICATION_ID}")
    appendLine("libsu Version: ${RootManager.LIBSU_VERSION}")
    appendLine("Timestamp: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())}")
    appendLine()
    appendLine("--- Root Engine ---")
    appendLine("Status: ${status::class.simpleName}")
    appendLine("Root Shell Alive: ${info.isShellAlive}")
    appendLine("su Binary Present: ${info.isSuBinaryPresent}")
    appendLine("su Path: ${info.suBinaryPath}")
    appendLine("Manager Type: ${info.managerType.displayName}")
    appendLine("Manager Version: ${info.managerVersion}")
    appendLine("Magisk Detected: ${info.isMagiskDetected}")
    appendLine("KernelSU Detected: ${info.isKernelSuDetected}")
    appendLine("APatch Detected: ${info.isApatchDetected}")
    appendLine("UID Output: ${info.uidOutput}")
    appendLine("SELinux Mode: ${info.selinuxMode}")
    appendLine("Kernel Release: ${info.kernelVersion}")
    appendLine()
    appendLine("--- Device & Permissions ---")
    appendLine("Device: ${telemetry.manufacturer} ${telemetry.model}")
    appendLine("Android: ${telemetry.androidVersion} (API ${telemetry.sdkInt})")
    appendLine("ABI / Cores: ${telemetry.primaryAbi} / ${telemetry.cpuCores} cores")
    appendLine("RAM Available: ${telemetry.availableRamMb} MB / ${telemetry.totalRamMb} MB")
    appendLine("Overlay Permission: ${if (telemetry.overlayGranted) "GRANTED" else "DENIED"}")
    appendLine("Detected Games: $gamesCount")
    appendLine("Selected Game: ${selectedPackage ?: "None"}")
    if (recentLogs.isNotEmpty()) {
      appendLine()
      appendLine("--- Recent Allowlisted Shell Logs ---")
      recentLogs.takeLast(8).forEach { entry ->
        appendLine("[${formatTimestamp(entry.executedAtEpochMs)}] $ ${entry.commandLine} -> exit=${entry.exitCode} (${entry.durationMs}ms)")
        appendLine("  ${entry.combinedOutput.replace("\n", "\n  ")}")
      }
    }
  }
}
