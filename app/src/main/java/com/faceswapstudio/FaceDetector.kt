package com.faceswapstudio

import ai.onnxruntime.TensorInfo
import android.content.Context
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.io.ByteArrayOutputStream

class FaceDetector(private val context: Context) {

    private val environment = OrtEnvironment.getEnvironment()
    private var session: OrtSession? = null

    fun loadModelFromAssets(
        fileName: String = "2.5g_bnkps.onnx"
    ) {
        val modelBytes: ByteArray =
            context.assets.open(fileName).use { stream ->

                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8192)

                while (true) {
                    val count = stream.read(buffer)

                    if (count < 0) break

                    output.write(buffer, 0, count)
                }

                output.toByteArray()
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
    
        fun getModelInfo(): String {
         
fun getModelInfo(): String {
    val currentSession = session
        ?: return "Модель не загружена"

    return buildString {
        appendLine("SCRFD загружена")
        appendLine("ВХОДЫ:")

        currentSession.inputInfo.forEach { (name, node) ->
            val info = node.info
            if (info is TensorInfo) {
                appendLine("$name: ${info.shape.contentToString()}")
            }
        }

        appendLine("ВЫХОДЫ:")

        currentSession.outputInfo.forEach { (name, node) ->
            val info = node.info
            if (info is TensorInfo) {
                appendLine("$name: ${info.shape.contentToString()}")
            }
        }
    }
}
 
            }
        }
    }
    }
        }
    }

    fun close() {
        session?.close()
        session = null
    }
}

 
