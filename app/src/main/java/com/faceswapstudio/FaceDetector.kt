
package com.faceswapstudio

import android.content.Context
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession

class FaceDetector(context: Context) {

    private val environment = OrtEnvironment.getEnvironment()
    private var session: OrtSession? = null

    fun loadModelFromAssets(
        fileName: String = "2.5g_bnkps.onnx"
    ) {
    val inputStream = context.assets.open(fileName)
val modelBytes = inputStream.use { stream ->
    stream.readBytes()
}

        val options = OrtSession.SessionOptions()

        try {
            session = environment.createSession(
                modelBytes,
                options
            )
        } finally {
            options.close()
        }
    }

    fun isModelLoaded(): Boolean {
        return session != null
    }

    fun getModelInfo(): String {
        val currentSession = session
            ?: return "Модель не загружена"

        return buildString {
            appendLine("SCRFD загружена")
            appendLine("Входы:")
            currentSession.inputNames.forEach {
                appendLine(it)
            }

            appendLine("Выходы:")
            currentSession.outputNames.forEach {
                appendLine(it)
            }
        }
    }

    fun close() {
        session?.close()
        session = null
    }
}
