// Copyright 2026 Badhusha K — Licensed under the Apache License, Version 2.0.
package dev.badhusha.droidpilot

import android.app.Application
import dev.badhusha.droidpilot.runtime.DroidPilotRuntime

class DroidPilotApp : Application() {
    val runtime: DroidPilotRuntime by lazy { DroidPilotRuntime(this) }
}
