package com.example.privileged

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.Parcel
import android.os.Process
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.model.PrivilegedBackend
import com.example.model.RecCapConfig
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class BackendAvailability {
  AVAILABLE_AUTHORIZED,
  INSTALLED_UNAUTHORIZED,
  UNAVAILABLE,
}

enum class OptionCapabilityState {
  READY,
  ACTIVE,
  NEEDS_SHIZUKU_OR_ROOT,
  UNAVAILABLE,
}

data class PrivilegedStatusSnapshot(
  val backendAvailability: Map<PrivilegedBackend, BackendAvailability> = emptyMap(),
  val showTapsState: OptionCapabilityState = OptionCapabilityState.UNAVAILABLE,
  val immersiveState: OptionCapabilityState = OptionCapabilityState.UNAVAILABLE,
  val enhancedAudioState: OptionCapabilityState = OptionCapabilityState.UNAVAILABLE,
  val fewerConfirmationsState: OptionCapabilityState = OptionCapabilityState.UNAVAILABLE,
  val hasOverlay: Boolean = false,
  val hasAudio: Boolean = false,
  val hasCamera: Boolean = false,
  val hasNotifications: Boolean = false,
  val hasProjectMediaOp: Boolean = false,
  val hasWriteSecureSettings: Boolean = false,
  val hasCaptureAudioOutput: Boolean = false,
)

class PrivilegedAccessManager(private val context: Context) {

  companion object {
    private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    private const val SHIZUKU_PROVIDER = "moe.shizuku.privileged.api.shizuku"
    private const val SHIZUKU_PERM = "moe.shizuku.manager.permission.API_V23"

    private const val DHIZUKU_PACKAGE = "com.rosan.dhizuku"
    private const val DHIZUKU_PERM = "com.rosan.dhizuku.permission.API"
  }

  private var previousShowTaps: Int? = null
  private var previousPolicyControl: String? = null
  private var tweaksApplied = false

  suspend fun probeStatus(config: RecCapConfig): PrivilegedStatusSnapshot =
    withContext(Dispatchers.IO) {
      val shizukuStatus = probeShizuku()
      val dhizukuStatus = probeDhizuku()
      val rootStatus = probeRoot()

      val availability =
        mapOf(
          PrivilegedBackend.SHIZUKU to shizukuStatus,
          PrivilegedBackend.DHIZUKU to dhizukuStatus,
          PrivilegedBackend.ROOT to rootStatus,
          PrivilegedBackend.NONE to BackendAvailability.AVAILABLE_AUTHORIZED,
        )

      val hasOverlay = Settings.canDrawOverlays(context)
      val hasAudio = hasPermission(Manifest.permission.RECORD_AUDIO)
      val hasCamera = hasPermission(Manifest.permission.CAMERA)
      val hasNotifications =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          hasPermission(Manifest.permission.POST_NOTIFICATIONS)
        } else {
          true
        }
      val hasProjectMediaOp = checkProjectMediaAllowed()
      val hasWriteSecure = hasPermission(Manifest.permission.WRITE_SECURE_SETTINGS)
      val hasCaptureAudio = hasPermission(Manifest.permission.CAPTURE_AUDIO_OUTPUT)

      val selectedReady = availability[config.privilegedBackend] == BackendAvailability.AVAILABLE_AUTHORIZED
      val canRunShell =
        (config.privilegedBackend == PrivilegedBackend.SHIZUKU && shizukuStatus == BackendAvailability.AVAILABLE_AUTHORIZED) ||
          (config.privilegedBackend == PrivilegedBackend.ROOT && rootStatus == BackendAvailability.AVAILABLE_AUTHORIZED)
      val isDhizukuSelected = config.privilegedBackend == PrivilegedBackend.DHIZUKU

      val showTapsState =
        when {
          tweaksApplied && config.autoShowTaps -> OptionCapabilityState.ACTIVE
          canRunShell || hasWriteSecure -> OptionCapabilityState.READY
          isDhizukuSelected -> OptionCapabilityState.NEEDS_SHIZUKU_OR_ROOT
          selectedReady -> OptionCapabilityState.UNAVAILABLE
          else -> OptionCapabilityState.NEEDS_SHIZUKU_OR_ROOT
        }

      val immersiveState =
        when {
          tweaksApplied && config.autoImmersiveMode -> OptionCapabilityState.ACTIVE
          canRunShell || hasWriteSecure -> OptionCapabilityState.READY
          isDhizukuSelected -> OptionCapabilityState.NEEDS_SHIZUKU_OR_ROOT
          else -> OptionCapabilityState.NEEDS_SHIZUKU_OR_ROOT
        }

      val enhancedAudioState =
        when {
          hasCaptureAudio || (config.privilegedBackend == PrivilegedBackend.SHIZUKU && shizukuStatus == BackendAvailability.AVAILABLE_AUTHORIZED) ->
            OptionCapabilityState.READY
          isDhizukuSelected -> OptionCapabilityState.NEEDS_SHIZUKU_OR_ROOT
          else -> OptionCapabilityState.NEEDS_SHIZUKU_OR_ROOT
        }

      val fewerStepsState =
        when {
          hasProjectMediaOp -> OptionCapabilityState.ACTIVE
          canRunShell -> OptionCapabilityState.READY
          isDhizukuSelected -> OptionCapabilityState.NEEDS_SHIZUKU_OR_ROOT
          else -> OptionCapabilityState.NEEDS_SHIZUKU_OR_ROOT
        }

      PrivilegedStatusSnapshot(
        backendAvailability = availability,
        showTapsState = showTapsState,
        immersiveState = immersiveState,
        enhancedAudioState = enhancedAudioState,
        fewerConfirmationsState = fewerStepsState,
        hasOverlay = hasOverlay,
        hasAudio = hasAudio,
        hasCamera = hasCamera,
        hasNotifications = hasNotifications,
        hasProjectMediaOp = hasProjectMediaOp,
        hasWriteSecureSettings = hasWriteSecure,
        hasCaptureAudioOutput = hasCaptureAudio,
      )
    }

  suspend fun autoGrantSupportedPermissions(backend: PrivilegedBackend): Boolean =
    withContext(Dispatchers.IO) {
      val pkg = context.packageName
      when (backend) {
        PrivilegedBackend.ROOT -> {
          if (probeRoot() != BackendAvailability.AVAILABLE_AUTHORIZED) return@withContext false
          val commands = buildList {
            add("pm grant $pkg ${Manifest.permission.RECORD_AUDIO}")
            add("pm grant $pkg ${Manifest.permission.CAMERA}")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              add("pm grant $pkg ${Manifest.permission.POST_NOTIFICATIONS}")
            }
            add("pm grant $pkg ${Manifest.permission.WRITE_SECURE_SETTINGS}")
            add("pm grant $pkg ${Manifest.permission.CAPTURE_AUDIO_OUTPUT}")
            add("appops set $pkg SYSTEM_ALERT_WINDOW allow")
            add("appops set $pkg PROJECT_MEDIA allow")
          }
          runRootCommands(commands)
        }
        PrivilegedBackend.SHIZUKU -> {
          if (probeShizuku() != BackendAvailability.AVAILABLE_AUTHORIZED) return@withContext false
          val commands = buildList {
            add("pm grant $pkg ${Manifest.permission.RECORD_AUDIO}")
            add("pm grant $pkg ${Manifest.permission.CAMERA}")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              add("pm grant $pkg ${Manifest.permission.POST_NOTIFICATIONS}")
            }
            add("pm grant $pkg ${Manifest.permission.WRITE_SECURE_SETTINGS}")
            add("pm grant $pkg ${Manifest.permission.CAPTURE_AUDIO_OUTPUT}")
            add("appops set $pkg SYSTEM_ALERT_WINDOW allow")
            add("appops set $pkg PROJECT_MEDIA allow")
          }
          runShizukuShell(commands.joinToString("; "))
        }
        PrivilegedBackend.DHIZUKU -> {
          // Dhizuku uses Device Owner API for runtime permissions it supports; shell-only ops are skipped.
          if (probeDhizuku() != BackendAvailability.AVAILABLE_AUTHORIZED) return@withContext false
          grantViaDhizukuProvider()
        }
        PrivilegedBackend.NONE -> false
      }
    }

  suspend fun applyRecordingTweaks(config: RecCapConfig) =
    withContext(Dispatchers.IO) {
      val backend = config.privilegedBackend
      val canShell =
        (backend == PrivilegedBackend.ROOT && probeRoot() == BackendAvailability.AVAILABLE_AUTHORIZED) ||
          (backend == PrivilegedBackend.SHIZUKU && probeShizuku() == BackendAvailability.AVAILABLE_AUTHORIZED)
      val hasWriteSecure = hasPermission(Manifest.permission.WRITE_SECURE_SETTINGS)

      if (!canShell && !hasWriteSecure) return@withContext

      if (config.autoShowTaps) {
        previousShowTaps = runCatching { Settings.System.getInt(context.contentResolver, "show_touches", 0) }.getOrNull()
        val applied =
          if (hasWriteSecure) {
            runCatching { Settings.System.putInt(context.contentResolver, "show_touches", 1) }.getOrDefault(false)
          } else {
            false
          }
        if (!applied && canShell) {
          executeShell(backend, "settings put system show_touches 1")
        }
      }

      if (config.autoImmersiveMode) {
        previousPolicyControl =
          runCatching { Settings.Global.getString(context.contentResolver, "policy_control") }.getOrNull()
        val applied =
          if (hasWriteSecure) {
            runCatching { Settings.Global.putString(context.contentResolver, "policy_control", "immersive.full=*") }
              .getOrDefault(false)
          } else {
            false
          }
        if (!applied && canShell) {
          executeShell(backend, "settings put global policy_control immersive.full=*")
        }
      }

      tweaksApplied = config.autoShowTaps || config.autoImmersiveMode
    }

  suspend fun restoreRecordingTweaks(config: RecCapConfig) =
    withContext(Dispatchers.IO) {
      if (!tweaksApplied) return@withContext
      val backend = config.privilegedBackend
      val hasWriteSecure = hasPermission(Manifest.permission.WRITE_SECURE_SETTINGS)

      if (config.autoShowTaps) {
        val prev = previousShowTaps ?: 0
        val ok =
          if (hasWriteSecure) {
            runCatching { Settings.System.putInt(context.contentResolver, "show_touches", prev) }.getOrDefault(false)
          } else {
            false
          }
        if (!ok) executeShell(backend, "settings put system show_touches $prev")
      }

      if (config.autoImmersiveMode) {
        val prev = previousPolicyControl
        val ok =
          if (hasWriteSecure) {
            runCatching { Settings.Global.putString(context.contentResolver, "policy_control", prev) }.getOrDefault(false)
          } else {
            false
          }
        if (!ok) {
          if (prev.isNullOrBlank()) {
            executeShell(backend, "settings delete global policy_control")
          } else {
            executeShell(backend, "settings put global policy_control \"$prev\"")
          }
        }
      }

      tweaksApplied = false
      previousShowTaps = null
      previousPolicyControl = null
    }

  fun openBackendApp(backend: PrivilegedBackend) {
    val pkg =
      when (backend) {
        PrivilegedBackend.SHIZUKU -> SHIZUKU_PACKAGE
        PrivilegedBackend.DHIZUKU -> DHIZUKU_PACKAGE
        else -> return
      }
    val launch = context.packageManager.getLaunchIntentForPackage(pkg) ?: return
    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(launch) }
  }

  private fun probeShizuku(): BackendAvailability {
    if (!isPackageInstalled(SHIZUKU_PACKAGE)) return BackendAvailability.UNAVAILABLE
    val binder = fetchShizukuBinder()
    if (binder == null || !binder.pingBinder()) {
      return BackendAvailability.INSTALLED_UNAUTHORIZED
    }
    return if (hasPermission(SHIZUKU_PERM)) {
      BackendAvailability.AVAILABLE_AUTHORIZED
    } else {
      BackendAvailability.INSTALLED_UNAUTHORIZED
    }
  }

  private fun probeDhizuku(): BackendAvailability {
    if (!isPackageInstalled(DHIZUKU_PACKAGE)) return BackendAvailability.UNAVAILABLE
    return if (hasPermission(DHIZUKU_PERM)) {
      BackendAvailability.AVAILABLE_AUTHORIZED
    } else {
      BackendAvailability.INSTALLED_UNAUTHORIZED
    }
  }

  private fun probeRoot(): BackendAvailability {
    return runCatching {
      val proc = Runtime.getRuntime().exec(arrayOf("su", "-c", "id"))
      val exit =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          if (proc.waitFor(750, TimeUnit.MILLISECONDS)) proc.exitValue()
          else {
            proc.destroyForcibly()
            -1
          }
        } else {
          proc.waitFor()
        }
      if (exit == 0) BackendAvailability.AVAILABLE_AUTHORIZED else BackendAvailability.UNAVAILABLE
    }.getOrDefault(BackendAvailability.UNAVAILABLE)
  }

  private fun fetchShizukuBinder(): IBinder? {
    return runCatching {
      val uri = Uri.parse("content://$SHIZUKU_PROVIDER")
      val reply = context.contentResolver.call(uri, "getBinder", null, Bundle())
      reply?.getBinder("moe.shizuku.privileged.api.intent.extra.BINDER")
    }.getOrNull()
  }

  private fun executeShell(backend: PrivilegedBackend, cmd: String): Boolean {
    return when (backend) {
      PrivilegedBackend.ROOT -> runRootCommands(listOf(cmd))
      PrivilegedBackend.SHIZUKU -> runShizukuShell(cmd)
      else -> false
    }
  }

  private fun runRootCommands(commands: List<String>): Boolean {
    return runCatching {
      val proc = Runtime.getRuntime().exec(arrayOf("su", "-c", commands.joinToString(" && ")))
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        if (proc.waitFor(2000, TimeUnit.MILLISECONDS)) proc.exitValue() == 0
        else {
          proc.destroyForcibly()
          false
        }
      } else {
        proc.waitFor() == 0
      }
    }.getOrDefault(false)
  }

  private fun runShizukuShell(command: String): Boolean {
    val binder = fetchShizukuBinder() ?: return false
    return runCatching {
      // Call IShizukuService.newProcess(cmd[], env[], dir) transaction code 8 in Shizuku AIDL
      val data = Parcel.obtain()
      val reply = Parcel.obtain()
      try {
        data.writeInterfaceToken("moe.shizuku.server.IShizukuService")
        data.writeStringArray(arrayOf("sh", "-c", command))
        data.writeStringArray(null)
        data.writeString(null)
        val ok = binder.transact(8, data, reply, 0)
        reply.readException()
        ok
      } finally {
        data.recycle()
        reply.recycle()
      }
    }.getOrDefault(false)
  }

  private fun grantViaDhizukuProvider(): Boolean {
    return runCatching {
      val uri = Uri.parse("content://com.rosan.dhizuku.server.provider")
      val args = Bundle().apply {
        putString("packageName", context.packageName)
        putStringArray(
          "permissions",
          arrayOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.CAMERA,
            Manifest.permission.POST_NOTIFICATIONS,
          ),
        )
      }
      val result = context.contentResolver.call(uri, "grantRuntimePermissions", null, args)
      result != null
    }.getOrDefault(false)
  }

  private fun checkProjectMediaAllowed(): Boolean {
    return runCatching {
      val appOps = context.getSystemService(AppOpsManager::class.java)
      val mode =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          appOps.unsafeCheckOpNoThrow("android:project_media", Process.myUid(), context.packageName)
        } else {
          @Suppress("DEPRECATION")
          appOps.checkOpNoThrow("android:project_media", Process.myUid(), context.packageName)
        }
      mode == AppOpsManager.MODE_ALLOWED
    }.getOrDefault(false)
  }

  private fun isPackageInstalled(pkg: String): Boolean {
    return runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.packageManager.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
      } else {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(pkg, 0)
      }
      true
    }.getOrDefault(false)
  }

  private fun hasPermission(permission: String): Boolean {
    return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
  }
}
