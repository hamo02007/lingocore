package com.m7mdov.lingocore

import android.app.Application
import com.m7mdov.lingocore.audio.AmbientEngine
import com.m7mdov.lingocore.audio.Speech
import com.m7mdov.lingocore.data.Repository
import com.m7mdov.lingocore.perf.GlassTier
import com.m7mdov.lingocore.perf.PerfTier

class LingoApp : Application() {
    lateinit var repository: Repository
        private set
    lateinit var ambient: AmbientEngine
        private set
    val speech: Speech by lazy { Speech(this, ambient) }
    lateinit var detectedTier: GlassTier
        private set

    override fun onCreate() {
        super.onCreate()
        repository = Repository(this)
        ambient = AmbientEngine()
        detectedTier = PerfTier.detect(this)
    }
}
