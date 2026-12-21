package com.example.root

import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Safe, allowlisted root command executor powered by libsu.
 *
 * Security guarantees:
 * - Only explicitly allowlisted read-only verification commands may execute.
 * - No arbitrary remote or user-supplied shell strings are accepted.
 * - Dynamic package parameters are strictly validated against Android package-name regex.
 * - Every call verifies an active real root shell before executing.
 */
object RootExecute {

  private val PACKAGE_NAME_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+$")

  enum class SafeCommand(val label: String, val command: String) {
    ID("Identity (uid/gid)", "id"),
    WHOAMI("Effective User", "whoami"),
    UNAME_KERNEL("Kernel Release", "uname -r"),
    GETENFORCE("SELinux Mode", "getenforce"),
    WHICH_SU("su Binary Path", "command -v su"),
    MAGISK_VERSION("Magisk Version", "magisk -v"),
    MAGISK_CODE("Magisk Version Code", "magisk -V"),
    KSUD_VERSION("KernelSU Daemon", "ksud -V"),
    CHECK_MAGISK_DIR("Magisk ADB Dir", "test -d /data/adb/magisk && echo present || echo absent"),
    CHECK_KSU_DIR("KernelSU ADB Dir", "test -d /data/adb/ksu && echo present || echo absent"),
    CHECK_APATCH_DIR("APatch ADB Dir", "test -d /data/adb/ap && echo present || echo absent"),
    ANDROID_RELEASE("Android Release", "getprop ro.build.version.release"),
    DEVICE_MODEL("Device Model", "getprop ro.product.model"),
  }

  /**
   * Executes one explicitly allowlisted read-only command via the active libsu root shell.
   */
  suspend fun runAllowlisted(
    safeCommand: SafeCommand,
    explicitUserAuthorized: Boolean = false,
  ): RootCommandResult = withContext(Dispatchers.IO) {
    val startNs = System.nanoTime()
    val shell = Shell.getCachedShell()
    if (shell == null || !shell.isRoot) {
      val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
      return@withContext RootCommandResult(
        commandLabel = safeCommand.label,
        commandLine = safeCommand.command,
        isSuccess = false,
        exitCode = -1,
        stdout = emptyList(),
        stderr = listOf(
          if (explicitUserAuthorized) {
            "Root shell unavailable or permission not granted."
          } else {
            "Root shell is not authorized."
          }
        ),
        durationMs = elapsedMs,
      )
    }

    return@withContext try {
      val result = Shell.cmd(safeCommand.command).exec()
      val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
      RootCommandResult(
        commandLabel = safeCommand.label,
        commandLine = safeCommand.command,
        isSuccess = result.isSuccess,
        exitCode = result.code,
        stdout = result.out.map { it.trimEnd() }.filter { it.isNotEmpty() },
        stderr = result.err.map { it.trimEnd() }.filter { it.isNotEmpty() },
        durationMs = elapsedMs,
      )
    } catch (t: Throwable) {
      val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
      RootCommandResult(
        commandLabel = safeCommand.label,
        commandLine = safeCommand.command,
        isSuccess = false,
        exitCode = -2,
        stdout = emptyList(),
        stderr = listOf(t.message ?: "Unexpected root shell execution error"),
        durationMs = elapsedMs,
      )
    }
  }

  /**
   * Executes a read-only process lookup (`pidof`) for a strictly validated Android package name.
   */
  suspend fun checkPackageRunningPid(packageName: String): RootCommandResult =
    withContext(Dispatchers.IO) {
      val startNs = System.nanoTime()
      if (!PACKAGE_NAME_REGEX.matches(packageName)) {
        return@withContext RootCommandResult(
          commandLabel = "Process Check",
          commandLine = "pidof [rejected]",
          isSuccess = false,
          exitCode = -3,
          stdout = emptyList(),
          stderr = listOf("Rejected invalid package name format."),
          durationMs = 0L,
        )
      }

      val shell = Shell.getCachedShell()
      if (shell == null || !shell.isRoot) {
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
        return@withContext RootCommandResult(
          commandLabel = "Process Check ($packageName)",
          commandLine = "pidof $packageName",
          isSuccess = false,
          exitCode = -1,
          stdout = emptyList(),
          stderr = listOf("Verified root shell is required before checking process status."),
          durationMs = elapsedMs,
        )
      }

      return@withContext try {
        val cmd = "pidof $packageName"
        val result = Shell.cmd(cmd).exec()
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
        RootCommandResult(
          commandLabel = "Process Check ($packageName)",
          commandLine = cmd,
          isSuccess = result.isSuccess,
          exitCode = result.code,
          stdout = result.out.map { it.trim() }.filter { it.isNotEmpty() },
          stderr = result.err.map { it.trim() }.filter { it.isNotEmpty() },
          durationMs = elapsedMs,
        )
      } catch (t: Throwable) {
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
        RootCommandResult(
          commandLabel = "Process Check ($packageName)",
          commandLine = "pidof $packageName",
          isSuccess = false,
          exitCode = -2,
          stdout = emptyList(),
          stderr = listOf(t.message ?: "Failed to query process ID"),
          durationMs = elapsedMs,
        )
      }
    }

  /**
   * Runs the standard read-only root shell verification suite.
   */
  suspend fun runVerificationSuite(explicitUserAuthorized: Boolean): List<RootCommandResult> {
    val commands = listOf(
      SafeCommand.ID,
      SafeCommand.WHOAMI,
      SafeCommand.UNAME_KERNEL,
      SafeCommand.GETENFORCE,
      SafeCommand.WHICH_SU,
    )
    return commands.map { runAllowlisted(it, explicitUserAuthorized = explicitUserAuthorized) }
  }
}
