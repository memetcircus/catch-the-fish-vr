package com.akifacar.catchthefish.platform

import android.app.Application
import com.pico.spatial.ui.foundation.dsl.launch
import com.akifacar.catchthefish.mainApp

class SpatialApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        launch(::mainApp)
    }
}
