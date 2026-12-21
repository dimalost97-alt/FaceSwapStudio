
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
       
fun checkModel(): String {
    val model = File(
        context.filesDir,
        "models/ghost_1_256.onnx"
    )

    if (!model.exists()) {
        return "Модель не найдена"
    }

    if (model.length() < 100_000_000L) {
        return "Ошибка: файл слишком маленький"
    }

    val environment = ai.onnxruntime.OrtEnvironment.getEnvironment()

    return try {
        val options = ai.onnxruntime.OrtSession.SessionOptions()

        try {
            environment.createSession(
                model.absolutePath,
                options
            ).use { session ->
                buildString {
                    appendLine("GHOST открыта успешно!")
                    appendLine("Размер: ${model.length() / 1048576} МБ")
                    appendLine("Входы:")
                    session.inputInfo.forEach { (name, info) ->
                        appendLine("$name: ${info.info}")
                    }
                    appendLine("Выходы:")
                    session.outputInfo.forEach { (name, info) ->
                        appendLine("$name: ${info.info}")
                    }
                }
            }
        } finally {
            options.close()
        }
    } catch (e: Exception) {
        "Ошибка открытия GHOST: ${e.message}"
    }
}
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
