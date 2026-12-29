package com.joyodigitama.huaweiwear

import android.app.Notification
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import android.service.notification.StatusBarNotification
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Intercepts ongoing Google Maps turn-by-turn notifications and relays throttled, Band-formatted
 * alerts directly over BLE `02/01` via [NotificationForwarder].
 *
 * Independent of the general "forward all notifications" switch (matching [VoipCallNotifications]):
 * riders can mute chat notifications while keeping live Google Maps cues on their Huawei Band.
 */
internal class MapsNavRelay(
  context: Context,
  private val settings: WearSettings,
  private val link: WearLink,
  private val forwarder: NotificationForwarder,
  private val events: WearEvents,
  private val scope: CoroutineScope,
) {
  private val appContext = context.applicationContext
  private val lock = Any()
  private val gate = MapsNavGate()

  private var activeKey: String? = null
  private var lastIconHash: Int = 0
  private var lastIconResult: MapsArrowClassifier.Classification? = null
  private var hasLastIconHash: Boolean = false

  /**
   * Returns `true` when [sbn] is an active Google Maps navigation notification handled by this relay,
   * preventing it from leaking into ordinary notification forwarding.
   */
  fun onPosted(sbn: StatusBarNotification): Boolean {
    if (sbn.packageName != GOOGLE_MAPS_PACKAGE) return false
    val notification = sbn.notification ?: return false
    if (!isNavigationNotification(notification)) return false

    val config = settings.mapsNavConfig
    if (!config.enabled) return false

    val extras = notification.extras ?: return true
    val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
    val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
    val text = if (!bigText.isNullOrBlank()) bigText else extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
    val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()
    val chipText = extras.getCharSequence(EXTRA_SHORT_CRITICAL_TEXT)?.toString().orEmpty()

    val icon = classifyLargeIcon(notification)
    val parsed = MapsNavParser.parse(
      MapsNoticeInput(
        title = title,
        text = text,
        subText = subText,
        chipText = chipText,
        iconDirection = icon?.direction,
        iconRoundabout = icon?.roundabout == true,
      ),
    ) ?: return true

    val nowMs = SystemClock.elapsedRealtime()
    val shouldDeliver = synchronized(lock) {
      activeKey = sbn.key
      gate.shouldSend(parsed, nowMs, config.cadence)
    }
    if (!shouldDeliver) return true

    val alert = MapsNavFormatter.format(
      nav = parsed,
      style = config.style,
      languageTag = activeLanguageTag(),
      contentLength = forwarder.currentContentLength(),
    )
    events.log(
      LogDirection.INFO,
      null,
      null,
      null,
      "MapsNav: relay ${parsed.direction.wire} (${parsed.distanceText ?: "no-dist"}, style=${config.style.wire})",
    )
    scope.launch { forwarder.sendNavigationAlert(alert.title, alert.body) }
    return true
  }

  fun onRemoved(sbn: StatusBarNotification) {
    if (sbn.packageName != GOOGLE_MAPS_PACKAGE) return
    val clearNeeded = synchronized(lock) {
      val matches = activeKey != null && (sbn.key == activeKey || sbn.notification?.let(::isNavigationNotification) == true)
      if (matches) {
        activeKey = null
        gate.reset()
        hasLastIconHash = false
        lastIconResult = null
      }
      matches
    }
    if (clearNeeded) {
      events.log(LogDirection.INFO, null, null, null, "MapsNav: session ended; clearing band alert")
      scope.launch { forwarder.clearNavigationAlert() }
    }
  }

  fun onLinkState(state: LinkState) {
    if (state == LinkState.DISCONNECTED) {
      synchronized(lock) {
        gate.reset()
        activeKey = null
        hasLastIconHash = false
        lastIconResult = null
      }
    }
  }

  fun status(): Map<String, Any?> {
    val cfg = settings.mapsNavConfig
    return mapOf(
      "enabled" to cfg.enabled,
      "style" to cfg.style.wire,
      "cadence" to cfg.cadence.wire,
      "connected" to (link.handle() != null),
      "watchName" to (link.lastAttemptName ?: settings.watchName),
    )
  }

  fun setConfig(enabled: Boolean, styleWire: String, cadenceWire: String) {
    val style = MapsNavStyle.fromWire(styleWire)
      ?: throw WearException(ErrorCodes.INVALID_ARGUMENT, "Unknown maps nav style '$styleWire'")
    val cadence = MapsNavCadence.fromWire(cadenceWire)
      ?: throw WearException(ErrorCodes.INVALID_ARGUMENT, "Unknown maps nav cadence '$cadenceWire'")
    val next = MapsNavConfig(enabled = enabled, style = style, cadence = cadence)
    settings.mapsNavConfig = next
    if (!enabled) {
      synchronized(lock) {
        gate.reset()
        activeKey = null
      }
      scope.launch { forwarder.clearNavigationAlert() }
    }
  }

  suspend fun sendTestAlert(directionWire: String): Boolean {
    val direction = MapsDirection.fromWire(directionWire)
      ?: throw WearException(ErrorCodes.INVALID_ARGUMENT, "Unknown maps nav direction '$directionWire'")
    val cfg = settings.mapsNavConfig
    val lang = activeLanguageTag()
    val isIndonesian = lang.lowercase(Locale.ROOT).startsWith("id") || lang.lowercase(Locale.ROOT).startsWith("in")
    val sample = ParsedMapsNav(
      direction = direction,
      distanceText = if (direction == MapsDirection.ARRIVE) null else "200 m",
      distanceMeters = if (direction == MapsDirection.ARRIVE) 0 else 200,
      road = if (isIndonesian) "Jl. Jend. Sudirman" else "Sudirman St",
      roundabout = direction == MapsDirection.ROUNDABOUT,
    )
    val alert = MapsNavFormatter.format(
      nav = sample,
      style = cfg.style,
      languageTag = lang,
      contentLength = forwarder.currentContentLength(),
    )
    return forwarder.sendNavigationAlert(alert.title, alert.body)
  }

  private fun isNavigationNotification(notification: Notification): Boolean =
    (notification.flags and ONGOING_MASK) != 0 || notification.category == Notification.CATEGORY_NAVIGATION

  private fun activeLanguageTag(): String =
    settings.watchLanguage ?: Locale.getDefault().language

  private fun classifyLargeIcon(notification: Notification): MapsArrowClassifier.Classification? {
    val icon = notification.getLargeIcon() ?: return null
    val drawable = try {
      icon.loadDrawable(appContext)
    } catch (_: Exception) {
      return null
    } ?: return null

    val size = MapsArrowClassifier.GRID_SIZE
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(size * size)
    try {
      val canvas = Canvas(bitmap)
      drawable.setBounds(0, 0, size, size)
      drawable.draw(canvas)
      bitmap.getPixels(pixels, 0, size, 0, 0, size, size)
    } finally {
      bitmap.recycle()
    }

    val hash = pixels.contentHashCode()
    synchronized(lock) {
      if (hasLastIconHash && hash == lastIconHash) return lastIconResult
    }
    val classified = MapsArrowClassifier.classify(pixels)
    synchronized(lock) {
      lastIconHash = hash
      lastIconResult = classified
      hasLastIconHash = true
    }
    return classified
  }

  internal companion object {
    const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"
    private const val ONGOING_MASK = Notification.FLAG_ONGOING_EVENT or Notification.FLAG_FOREGROUND_SERVICE
    private const val EXTRA_SHORT_CRITICAL_TEXT = "android.shortCriticalText"
  }
}
