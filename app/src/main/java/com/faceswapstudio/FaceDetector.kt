package com.faceswapstudio

import android.graphics.Bitmap
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession

class FaceDetector {

    private val environment = OrtEnvironment.getEnvironment()

    private var session: OrtSession? = null

    fun loadModel(modelBytes: ByteArray) {
        session = environment.createSession(modelBytes)
    }

    fun isModelLoaded(): Boolean {
        return session != null
    }

    fun close() {
        session?.close()
        session = null
    }
}
