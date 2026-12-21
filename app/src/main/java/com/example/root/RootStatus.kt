package com.example.root

/**
 * Known Android root management solutions detected during environment verification.
 */
enum class RootManagerType(val displayName: String) {
  MAGISK("Magisk"),
  KERNEL_SU("KernelSU"),
  APATCH("APatch"),
  GENERIC_SU("Standard su"),
  NONE("None detected"),
}

/**
 * Detailed snapshot of the device's real root and kernel environment.
 */
data class RootEnvironmentInfo(
  val isSuBinaryPresent: Boolean = false,
  val suBinaryPath: String = "Not found",
  val managerType: RootManagerType = RootManagerType.NONE,
  val managerVersion: String = "Unavailable",
  val isMagiskDetected: Boolean = false,
  val isKernelSuDetected: Boolean = false,
  val isApatchDetected: Boolean = false,
  val uidOutput: String = "Unavailable",
  val whoAmI: String = "Unavailable",
  val kernelVersion: String = "Unavailable",
  val selinuxMode: String = "Unknown",
  val androidRelease: String = "Unknown",
  val deviceModel: String = "Unknown",
  val isShellAlive: Boolean = false,
  val checkedAtEpochMs: Long = System.currentTimeMillis(),
)

/**
 * Structured result returned by an allowlisted privileged command executed via libsu.
 */
data class RootCommandResult(
  val commandLabel: String,
  val commandLine: String,
  val isSuccess: Boolean,
  val exitCode: Int,
  val stdout: List<String>,
  val stderr: List<String>,
  val durationMs: Long,
  val executedAtEpochMs: Long = System.currentTimeMillis(),
) {
  val combinedOutput: String
    get() = buildString {
      if (stdout.isNotEmpty()) append(stdout.joinToString("\n"))
      if (stderr.isNotEmpty()) {
        if (isNotEmpty()) append("\n")
        append(stderr.joinToString("\n"))
      }
      if (isEmpty()) append("(no output)")
    }
}

/**
 * Sealed state representing real root authorization status.
 * Root authorization is never faked or bypassed.
 */
sealed interface RootStatus {
  val info: RootEnvironmentInfo

  data class Checking(
    val stepIndex: Int = 0,
    val stepLabel: String = "Probing su binary & managers",
    override val info: RootEnvironmentInfo = RootEnvironmentInfo(),
  ) : RootStatus

  data class Granted(
    override val info: RootEnvironmentInfo,
    val verifiedAtEpochMs: Long = System.currentTimeMillis(),
  ) : RootStatus

  data class Denied(
    val reason: String,
    override val info: RootEnvironmentInfo,
  ) : RootStatus

  data class Unavailable(
    val reason: String,
    override val info: RootEnvironmentInfo,
  ) : RootStatus

  data class Error(
    val message: String,
    override val info: RootEnvironmentInfo,
  ) : RootStatus
}
