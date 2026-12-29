package com.joyodigitama.huaweiwear

import expo.modules.kotlin.functions.Coroutine
import expo.modules.kotlin.modules.ModuleDefinitionBuilder
import expo.modules.kotlin.records.Field
import expo.modules.kotlin.records.Record

/** `MapsNavConfigUpdate` in `HuaweiWearMapsNav.types.ts`. */
class MapsNavConfigRecord : Record {
  @Field var enabled: Boolean = false
  @Field var displayMode: String = MapsNavDisplayMode.NOTIFICATION.wire
  @Field var style: String = MapsNavStyle.NOTHING.wire
  @Field var cadence: String = MapsNavCadence.ESSENTIAL.wire
}

/**
 * Google Maps turn-by-turn relay bindings (`getMapsNavConfig`, `setMapsNavConfig`,
 * `testMapsNavAlert`, `restoreMapsNavWatchface` in `HuaweiWearModule.ts`; [MapsNavRelay]).
 */
internal fun ModuleDefinitionBuilder.mapsNavApi(runtime: () -> WearRuntime) {
  Function("getMapsNavConfig") {
    runtime().mapsNav.status()
  }

  AsyncFunction("setMapsNavConfig") { config: MapsNavConfigRecord ->
    runtime().mapsNav.setConfig(config.enabled, config.displayMode, config.style, config.cadence)
  }

  AsyncFunction("testMapsNavAlert") Coroutine { direction: String ->
    runtime().mapsNav.sendTestAlert(direction)
  }

  AsyncFunction("restoreMapsNavWatchface") Coroutine { ->
    runtime().mapsNav.restoreWatchface()
  }
}
