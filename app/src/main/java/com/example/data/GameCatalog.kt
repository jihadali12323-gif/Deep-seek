package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Represents a real installed game or user-launchable application discovered via PackageManager.
 */
data class GameEntry(
  val packageName: String,
  val label: String,
  val versionName: String,
  val versionCode: Long,
  val targetSdk: Int,
  val isFlaggedAsGame: Boolean,
  val isLaunchable: Boolean,
  val isSystemApp: Boolean,
  val icon: ImageBitmap?,
  val runningPid: String? = null,
)

/**
 * Discovers installed games and launchable user applications using standard Android
 * PackageManager queries (no QUERY_ALL_PACKAGES required).
 */
object GameCatalog {

  private val knownGamePackageHints = listOf(
    "com.tencent.ig",
    "com.pubg.",
    "com.dts.freefire",
    "com.activision.callofduty",
    "com.mihoyo.",
    "com.hoyoverse.",
    "com.supercell.",
    "com.mojang.minecraft",
    "com.roblox.",
    "com.epicgames.",
    "com.ea.game.",
    "com.gameloft.",
    "com.nianticlabs.",
    "com.mobile.legends",
    "com.garena.",
    "com.riotgames.",
    "com.krafton.",
    "com.bandainamcoent.",
    "com.netmarble.",
    "com.nexon.",
    "com.kurogame.",
    "com.innersloth.",
  )

  suspend fun loadInstalledApps(context: Context): List<GameEntry> = withContext(Dispatchers.IO) {
    val pm = context.packageManager
    val selfPackage = context.packageName
    val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
      addCategory(Intent.CATEGORY_LAUNCHER)
    }

    val resolved = try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.queryIntentActivities(
          launcherIntent,
          PackageManager.ResolveInfoFlags.of(0L),
        )
      } else {
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(launcherIntent, 0)
      }
    } catch (_: Throwable) {
      emptyList()
    }

    val seenPackages = HashSet<String>()
    val entries = ArrayList<GameEntry>(resolved.size)

    for (info in resolved) {
      val appInfo = info.activityInfo?.applicationInfo ?: continue
      val pkg = appInfo.packageName ?: continue
      if (pkg == selfPackage || !seenPackages.add(pkg)) continue

      val isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
        (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0

      val isGame = isGameApplication(appInfo, pkg)
      val pkgInfo = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L))
        } else {
          @Suppress("DEPRECATION")
          pm.getPackageInfo(pkg, 0)
        }
      } catch (_: Throwable) {
        null
      }

      val label = try {
        info.loadLabel(pm).toString().ifBlank { pkg }
      } catch (_: Throwable) {
        pkg
      }

      val versionName = pkgInfo?.versionName?.takeIf { it.isNotBlank() } ?: "1.0"
      val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        pkgInfo?.longVersionCode ?: 0L
      } else {
        @Suppress("DEPRECATION")
        pkgInfo?.versionCode?.toLong() ?: 0L
      }

      val iconBitmap = try {
        drawableToImageBitmap(info.loadIcon(pm))
      } catch (_: Throwable) {
        null
      }

      entries.add(
        GameEntry(
          packageName = pkg,
          label = label,
          versionName = versionName,
          versionCode = versionCode,
          targetSdk = appInfo.targetSdkVersion,
          isFlaggedAsGame = isGame,
          isLaunchable = pm.getLaunchIntentForPackage(pkg) != null,
          isSystemApp = isSystemApp,
          icon = iconBitmap,
        )
      )
    }

    entries.sortWith(
      compareByDescending<GameEntry> { it.isFlaggedAsGame }
        .thenBy { it.isSystemApp }
        .thenBy { it.label.lowercase() }
    )
    entries
  }

  /**
   * Launches the selected installed game/application via its standard launcher intent.
   */
  fun launchPackage(context: Context, packageName: String): Boolean {
    return try {
      val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
      launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      context.startActivity(launchIntent)
      true
    } catch (_: Throwable) {
      false
    }
  }

  private fun isGameApplication(appInfo: ApplicationInfo, packageName: String): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
      appInfo.category == ApplicationInfo.CATEGORY_GAME
    ) {
      return true
    }
    @Suppress("DEPRECATION")
    if ((appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0) {
      return true
    }
    val lowerPkg = packageName.lowercase()
    return knownGamePackageHints.any { hint -> lowerPkg.contains(hint) }
  }

  private fun drawableToImageBitmap(drawable: Drawable, targetSizePx: Int = 112): ImageBitmap? {
    return try {
      if (drawable is BitmapDrawable && drawable.bitmap != null) {
        return drawable.bitmap.asImageBitmap()
      }
      val width = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth.coerceAtMost(targetSizePx) else targetSizePx
      val height = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight.coerceAtMost(targetSizePx) else targetSizePx
      val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(bitmap)
      drawable.setBounds(0, 0, canvas.width, canvas.height)
      drawable.draw(canvas)
      bitmap.asImageBitmap()
    } catch (_: Throwable) {
      null
    }
  }
}
