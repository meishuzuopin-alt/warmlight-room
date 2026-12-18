package com.soleilxstudio.warmlight.platform

import android.app.Application
import com.pico.spatial.ui.foundation.dsl.launch
import com.soleilxstudio.warmlight.mainApp

class SpatialApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        launch(::mainApp)
    }
}
