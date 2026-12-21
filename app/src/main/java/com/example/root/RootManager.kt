package com.example.root

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.BuildConfig
import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Manages real root detection, libsu shell initialization, Magisk/KernelSU/APatch identification,
 * and strict superuser authorization verification.
 */
object RootManager {

  const val LIBSU_VERSION = "6.0.0"

  private val initialized = AtomicBoolean(false)

  private val suCandidatePaths = listOf(
    "/system/bin/su",
    "/system/xbin/su",
    "/sbin/su",
    "/vendor/bin/su",
    "/system/sd/xbin/su",
    "/su/bin/su",
    "/data/local/su",
    "/data/local/bin/su",
    "/data/local/xbin/su",
    "/data/adb/ksu/bin/su",
    "/data/adb/magisk/magisk",
    "/data/adb/ap/bin/su",
  )

  private val magiskPackageHints = listOf(
    "com.topjohnwu.magisk",
    "io.github.vvb2060.magisk",
    "io.github.huskydg.magisk",
  )

  private val kernelSuPackageHints = listOf(
    "me.weishu.kernelsu",
    "com.rifsxd.ksunext",
  )

  private val apatchPackageHints = listOf(
    "me.bmax.apatch",
  )

  /**
   * Configures libsu default builder once before creating any shell instance.
   */
  fun ensureInitialized() {
    if (initialized.compareAndSet(false, true)) {
      try {
        Shell.enableVerboseLogging = BuildConfig.DEBUG
        Shell.setDefaultBuilder(
          Shell.Builder.create()
            .setTimeout(10)
        )
      } catch (_: Throwable) {
        // Builder may already be configured or running in a restricted unit-test host.
      }
    }
  }

  /**
   * Checks cached root status synchronously without spawning a new shell process.
   */
  fun isRootGranted(): Boolean {
    return try {
      Shell.getCachedShell()?.isRoot == true
    } catch (_: Throwable) {
      false
    }
  }

  /**
   * Performs real root binary probing, manager package inspection, and libsu root shell request.
   * Never fakes root authorization: returns Denied/Unavailable/Error when UID 0 is not granted.
   */
  suspend fun verifyRootAccess(
    context: Context,
    forceReconnect: Boolean = false,
    onProgress: (stepIndex: Int, stepLabel: String) -> Unit = { _, _ -> },
  ): Pair<RootStatus, List<RootCommandResult>> = withContext(Dispatchers.IO) {
    ensureInitialized()

    onProgress(0, "Probing su binary & managers")
    val detectedSuPath = findSuBinaryOnFilesystem()
    val hasMagiskPkg = isAnyPackageInstalled(context, magiskPackageHints)
    val hasKernelSuPkg = isAnyPackageInstalled(context, kernelSuPackageHints)
    val hasApatchPkg = isAnyPackageInstalled(context, apatchPackageHints)
    val kernelReleaseProp = System.getProperty("os.version") ?: "Unknown"

    val baseManagerType = when {
      hasKernelSuPkg -> RootManagerType.KERNEL_SU
      hasApatchPkg -> RootManagerType.APATCH
      hasMagiskPkg -> RootManagerType.MAGISK
      detectedSuPath != null -> RootManagerType.GENERIC_SU
      else -> RootManagerType.NONE
    }

    val baselineInfo = RootEnvironmentInfo(
      isSuBinaryPresent = detectedSuPath != null || hasMagiskPkg || hasKernelSuPkg || hasApatchPkg,
      suBinaryPath = detectedSuPath ?: "Not found",
      managerType = baseManagerType,
      isMagiskDetected = hasMagiskPkg,
      isKernelSuDetected = hasKernelSuPkg,
      isApatchDetected = hasApatchPkg,
      kernelVersion = kernelReleaseProp,
      androidRelease = Build.VERSION.RELEASE ?: "Unknown",
      deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
    )

    onProgress(1, "Requesting libsu root shell")
    val shell: Shell
    try {
      if (forceReconnect) {
        try {
          Shell.getCachedShell()?.close()
        } catch (_: Throwable) {
          // Safe to ignore close errors during retry.
        }
      }
      shell = Shell.getShell()
    } catch (t: Throwable) {
      val errorStatus = RootStatus.Error(
        message = t.message?.takeIf { it.isNotBlank() }
          ?: "Failed to initialize libsu shell session.",
        info = baselineInfo.copy(checkedAtEpochMs = System.currentTimeMillis()),
      )
      return@withContext errorStatus to emptyList()
    }

    if (!shell.isRoot) {
      val looksLikeRootExists =
        detectedSuPath != null || hasMagiskPkg || hasKernelSuPkg || hasApatchPkg || hasSuInPath()
      val status = if (looksLikeRootExists) {
        RootStatus.Denied(
          reason = "A root binary or manager was detected, but UID 0 permission was denied or revoked.",
          info = baselineInfo.copy(
            isSuBinaryPresent = true,
            isShellAlive = false,
            checkedAtEpochMs = System.currentTimeMillis(),
          ),
        )
      } else {
        RootStatus.Unavailable(
          reason = "No su binary, Magisk, KernelSU, or APatch environment responded with root privileges.",
          info = baselineInfo.copy(
            isSuBinaryPresent = false,
            isShellAlive = false,
            checkedAtEpochMs = System.currentTimeMillis(),
          ),
        )
      }
      return@withContext status to emptyList()
    }

    // Real UID 0 root shell obtained via libsu. Verify environment using allowlisted read-only checks.
    onProgress(2, "Validating UID 0 & SELinux")
    val idRes = RootExecute.runAllowlisted(RootExecute.SafeCommand.ID)
    val whoRes = RootExecute.runAllowlisted(RootExecute.SafeCommand.WHOAMI)
    val kernelRes = RootExecute.runAllowlisted(RootExecute.SafeCommand.UNAME_KERNEL)
    val selinuxRes = RootExecute.runAllowlisted(RootExecute.SafeCommand.GETENFORCE)
    val whichSuRes = RootExecute.runAllowlisted(RootExecute.SafeCommand.WHICH_SU)
    val magiskVerRes = RootExecute.runAllowlisted(RootExecute.SafeCommand.MAGISK_VERSION)
    val magiskCodeRes = RootExecute.runAllowlisted(RootExecute.SafeCommand.MAGISK_CODE)
    val ksuVerRes = RootExecute.runAllowlisted(RootExecute.SafeCommand.KSUD_VERSION)
    val magiskDirRes = RootExecute.runAllowlisted(RootExecute.SafeCommand.CHECK_MAGISK_DIR)
    val ksuDirRes = RootExecute.runAllowlisted(RootExecute.SafeCommand.CHECK_KSU_DIR)
    val apatchDirRes = RootExecute.runAllowlisted(RootExecute.SafeCommand.CHECK_APATCH_DIR)

    val logs = listOf(idRes, whoRes, kernelRes, selinuxRes, whichSuRes)
    val uidText = idRes.stdout.firstOrNull().orEmpty()
    val hasUidZero = uidText.contains("uid=0") || whoRes.stdout.firstOrNull() == "root"

    val magiskDetected = hasMagiskPkg ||
      magiskDirRes.stdout.any { it.equals("present", ignoreCase = true) } ||
      (magiskVerRes.isSuccess && magiskVerRes.stdout.isNotEmpty())
    val kernelVersion = kernelRes.stdout.firstOrNull() ?: kernelReleaseProp
    val kernelSuDetected = hasKernelSuPkg ||
      ksuDirRes.stdout.any { it.equals("present", ignoreCase = true) } ||
      (ksuVerRes.isSuccess && ksuVerRes.stdout.isNotEmpty()) ||
      kernelVersion.contains("kernelsu", ignoreCase = true) ||
      kernelVersion.contains("-ksu", ignoreCase = true)
    val apatchDetected = hasApatchPkg ||
      apatchDirRes.stdout.any { it.equals("present", ignoreCase = true) }

    val resolvedManager = when {
      kernelSuDetected -> RootManagerType.KERNEL_SU
      apatchDetected -> RootManagerType.APATCH
      magiskDetected -> RootManagerType.MAGISK
      else -> RootManagerType.GENERIC_SU
    }

    val resolvedManagerVersion = when (resolvedManager) {
      RootManagerType.MAGISK -> {
        val ver = magiskVerRes.stdout.firstOrNull()
        val code = magiskCodeRes.stdout.firstOrNull()
        when {
          !ver.isNullOrBlank() && !code.isNullOrBlank() -> "$ver ($code)"
          !ver.isNullOrBlank() -> ver
          else -> "Detected"
        }
      }
      RootManagerType.KERNEL_SU -> ksuVerRes.stdout.firstOrNull()?.takeIf { it.isNotBlank() } ?: "Detected"
      RootManagerType.APATCH -> "Detected"
      RootManagerType.GENERIC_SU -> "Active su"
      RootManagerType.NONE -> "Unavailable"
    }

    val resolvedSuPath = whichSuRes.stdout.firstOrNull()?.takeIf { it.isNotBlank() }
      ?: detectedSuPath
      ?: "Resolved via libsu"

    val verifiedInfo = baselineInfo.copy(
      isSuBinaryPresent = true,
      suBinaryPath = resolvedSuPath,
      managerType = resolvedManager,
      managerVersion = resolvedManagerVersion,
      isMagiskDetected = magiskDetected,
      isKernelSuDetected = kernelSuDetected,
      isApatchDetected = apatchDetected,
      uidOutput = uidText.ifBlank { "uid=0(root)" },
      whoAmI = whoRes.stdout.firstOrNull() ?: "root",
      kernelVersion = kernelVersion,
      selinuxMode = selinuxRes.stdout.firstOrNull() ?: "Unknown",
      isShellAlive = hasUidZero,
      checkedAtEpochMs = System.currentTimeMillis(),
    )

    if (!hasUidZero) {
      return@withContext RootStatus.Error(
        message = "Shell opened but UID 0 identity check failed (${uidText.ifBlank { "empty output" }}).",
        info = verifiedInfo,
      ) to logs
    }

    return@withContext RootStatus.Granted(
      info = verifiedInfo,
      verifiedAtEpochMs = System.currentTimeMillis(),
    ) to logs
  }

  private fun findSuBinaryOnFilesystem(): String? {
    return suCandidatePaths.firstOrNull { path ->
      try {
        File(path).exists()
      } catch (_: Throwable) {
        false
      }
    }
  }

  private fun hasSuInPath(): Boolean {
    return try {
      val pathEnv = System.getenv("PATH") ?: return false
      pathEnv.split(":").any { dir ->
        dir.isNotBlank() && File(dir, "su").exists()
      }
    } catch (_: Throwable) {
      false
    }
  }

  private fun isAnyPackageInstalled(context: Context, packages: List<String>): Boolean {
    val pm = context.packageManager
    return packages.any { pkg ->
      try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
        } else {
          @Suppress("DEPRECATION")
          pm.getPackageInfo(pkg, 0)
        }
        true
      } catch (_: PackageManager.NameNotFoundException) {
        false
      } catch (_: Throwable) {
        false
      }
    }
  }
}
