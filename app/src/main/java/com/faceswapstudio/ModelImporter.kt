
package com.faceswapstudio

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

class ModelImporter(private val context: Context) {

    fun importModel(uri: Uri): File {
        val modelsDir = File(context.filesDir, "models")

        if (!modelsDir.exists()) {
            modelsDir.mkdirs()
        }

        val destination = File(modelsDir, "ghost_1_256.onnx")

        val input = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Не удалось открыть файл модели")

        input.use { source ->
            FileOutputStream(destination).use { output ->
                source.copyTo(output)
            }
        }

        if (!destination.exists() || destination.length() == 0L) {
            throw IllegalStateException("Файл модели не скопировался")
        }

        return destination
    }
}
