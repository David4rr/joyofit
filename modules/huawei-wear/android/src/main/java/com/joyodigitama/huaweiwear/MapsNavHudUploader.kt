package com.joyodigitama.huaweiwear

import android.os.SystemClock
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Pushes full-screen Nothing-OS navigation frames to the watch's built-in Gallery / Photo watch face
 * (`PhotoFaceOps`) without deleting existing user photos, and restores the previous watch face when
 * navigation ends.
 *
 * Includes coalescing (never queues stale frames behind an active upload) and flash-wear throttling.
 */
internal class MapsNavHudUploader(
  private val settings: WearSettings,
  private val link: WearLink,
  private val events: WearEvents,
  private val scope: CoroutineScope,
) {
  private val lock = Any()
  private var uploading = false
  private var pendingNav: ParsedMapsNav? = null
  private var lastUploadedDirection: MapsDirection? = null
  private var lastUploadAtMs: Long = Long.MIN_VALUE

  /** Queues a full-screen HUD push, coalescing rapid updates and throttling same-direction writes. */
  fun submit(nav: ParsedMapsNav) {
    val now = SystemClock.elapsedRealtime()
    val startNow: Boolean
    synchronized(lock) {
      val sameDir = nav.direction == lastUploadedDirection && nav.direction != MapsDirection.ARRIVE
      val elapsed = if (lastUploadAtMs == Long.MIN_VALUE) Long.MAX_VALUE else now - lastUploadAtMs
      if (sameDir && elapsed < MIN_SAME_DIR_INTERVAL_MS) return
      if (uploading) {
        pendingNav = nav
        return
      }
      uploading = true
      pendingNav = null
      startNow = true
    }
    if (startNow) {
      scope.launch { drainLoop(nav) }
    }
  }

  /** Pushes one test frame immediately on the caller's coroutine; propagates `WearException` with the exact failure reason. */
  suspend fun pushNow(nav: ParsedMapsNav): Boolean {
    uploadOne(nav)
    return true
  }

  /** Removes temporary `jfnav_` HUD frames from the Photo Face and switches back to the saved watch face. */
  suspend fun restoreWatchface(): Boolean {
    synchronized(lock) {
      pendingNav = null
      lastUploadedDirection = null
      lastUploadAtMs = Long.MIN_VALUE
    }
    val handle = link.handle() ?: return false
    return handle.operationLock.withLock {
      val current = link.handle() ?: return@withLock false
      val watchfaces = WatchfaceOps(current.session, events)
      val photos = PhotoFaceOps(current.session, events, reportWaitMs = REPORT_WAIT_MS)
      try {
        val list = watchfaces.list()
        val photoFace = list.faces.firstOrNull { it.isPhoto }
        if (photoFace != null) {
          val info = photos.readInfo()
          val kept = info.photos.map { it.name }.filterNot { it.startsWith(HUD_PREFIX) }
          if (kept.size != info.photos.size) {
            val fields = PhotoSaveFields(
              config = PhotoFaceCodec.faceConfig(photoFace.id),
              gaussSwitch = PhotoFaceCodec.gaussSwitch(list.screen?.gaussianColour ?: -1),
            )
            photos.save(info, kept, emptyMap(), fields)
          }
        }
        val prevId = settings.mapsNavPreviousFaceId
        settings.mapsNavPreviousFaceId = null
        if (prevId != null && list.faces.any { it.id == prevId && !it.isCurrent }) {
          watchfaces.setActive(prevId)
          events.log(LogDirection.INFO, null, null, null, "MapsNav HUD: restored watchface $prevId")
        }
        true
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        events.log(LogDirection.ERROR, null, null, null, "MapsNav HUD restore failed: ${e.message ?: e.javaClass.simpleName}")
        false
      }
    }
  }

  fun onDisconnected() {
    synchronized(lock) {
      pendingNav = null
      uploading = false
      lastUploadedDirection = null
      lastUploadAtMs = Long.MIN_VALUE
    }
  }

  private suspend fun drainLoop(initial: ParsedMapsNav) {
    var next: ParsedMapsNav? = initial
    while (next != null) {
      try {
        uploadOne(next)
      } catch (e: CancellationException) {
        synchronized(lock) { uploading = false }
        throw e
      } catch (e: Exception) {
        events.log(LogDirection.ERROR, null, null, null, "MapsNav HUD upload failed: ${e.message ?: e.javaClass.simpleName}")
      }
      synchronized(lock) {
        next = pendingNav
        pendingNav = null
        if (next == null) uploading = false
      }
    }
  }

  private suspend fun uploadOne(nav: ParsedMapsNav) {
    val handle = link.handle() ?: throw WearException(ErrorCodes.NOT_CONNECTED, "Watch not connected")
    handle.operationLock.withLock {
      val current = link.handle()
      if (current == null || current.session !== handle.session) {
        throw WearException(ErrorCodes.NOT_CONNECTED, "Watch disconnected")
      }
      val watchfaces = WatchfaceOps(current.session, events)
      val photos = PhotoFaceOps(current.session, events, reportWaitMs = REPORT_WAIT_MS)
      val list = watchfaces.list()
      val photoFace = list.faces.firstOrNull { it.isPhoto }
        ?: throw WearException(ErrorCodes.UNSUPPORTED, "No Gallery / Photo watch face installed on this Band")
      val screen = list.screen
        ?: throw WearException(ErrorCodes.UNSUPPORTED, "Watch did not report its screen resolution")

      // Remember the user's non-photo face once per navigation session so we can switch back on end.
      if (settings.mapsNavPreviousFaceId == null) {
        list.faces.firstOrNull { it.isCurrent && !it.isPhoto }?.let { settings.mapsNavPreviousFaceId = it.id }
      }

      val info = photos.readInfo()
      val userPhotos = info.photos.map { it.name }.filterNot { it.startsWith(HUD_PREFIX) }
      if (info.maxPhotos > 0 && userPhotos.size >= info.maxPhotos) {
        throw WearException(ErrorCodes.INVALID_ARGUMENT, "Photo face is full (${info.maxPhotos}/${info.maxPhotos}); delete 1 photo first")
      }

      val format = PhotoBin.Format.fromOption(info.imageOption)
      val lang = settings.watchLanguage ?: Locale.getDefault().language
      val frame = withContext(Dispatchers.Default) {
        MapsNavHudRenderer.render(nav, screen.width, screen.height, format, lang)
      }

      val hudName = "${HUD_PREFIX}${System.currentTimeMillis()}.png"
      // Put the HUD frame at index 0 while preserving every existing personal photo untouched.
      val nextNames = listOf(hudName) + userPhotos
      val fields = PhotoSaveFields(
        config = PhotoFaceCodec.faceConfig(photoFace.id),
        gaussSwitch = PhotoFaceCodec.gaussSwitch(screen.gaussianColour),
      )

      events.log(
        LogDirection.INFO, null, null, null,
        "MapsNav HUD: pushing $hudName (${frame.width}x${frame.height}, ${frame.bin.size}B ${format.name})",
      )
      photos.save(info, nextNames, mapOf(hudName to PhotoFiles(frame.png, frame.bin)), fields)
      watchfaces.apply(photoFace)

      synchronized(lock) {
        lastUploadedDirection = nav.direction
        lastUploadAtMs = SystemClock.elapsedRealtime()
      }
    }
  }

  internal companion object {
    const val HUD_PREFIX = "jfnav_"
    private const val MIN_SAME_DIR_INTERVAL_MS = 12_000L
    private const val REPORT_WAIT_MS = 3_500L
  }
}
