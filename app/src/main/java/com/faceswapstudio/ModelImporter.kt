
package com.faceswapstudio

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.TensorInfo

class ModelImporter(private val context: Context) {

    private val modelsDir =
        File(context.filesDir, "models")

    private fun modelFile(name: String) =
        File(modelsDir, name)

    fun importModel(uri: Uri): File {
        return importFile(uri, "ghost_1_256.onnx")
    }

    fun importCrossfaceModel(uri: Uri): File {
        return importFile(uri, "crossface_ghost.onnx")
    }

    private fun importFile(uri: Uri, name: String): File {
        if (!modelsDir.exists() && !modelsDir.mkdirs()) {
            throw IllegalStateException("Не удалось создать папку моделей")
        }

        val destination = modelFile(name)
        val temp = File(modelsDir, "$name.tmp")

        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Не удалось открыть файл")

            input.use { source ->
                FileOutputStream(temp).use { output ->
                    source.copyTo(output)
                    output.fd.sync()
                }
            }

            if (!temp.exists() || temp.length() < 1_000_000L) {
                throw IllegalStateException("Файл слишком маленький")
            }

            if (destination.exists()) destination.delete()

            if (!temp.renameTo(destination)) {
                throw IllegalStateException("Не удалось сохранить модель")
            }

            return destination
        } catch (e: Exception) {
            temp.delete()
            throw e
        }
    }

    fun checkModel(): String {
        return checkFile("ghost_1_256.onnx", "GHOST")
    }

    fun checkCrossfaceModel(): String {
        return checkFile("crossface_ghost.onnx", "CROSSFACE GHOST")
    }

    private fun checkFile(name: String, title: String): String {
        val model = modelFile(name)

        if (!model.exists()) {
            return "$title не найдена"
        }

        val environment = OrtEnvironment.getEnvironment()

        return try {
            val options = OrtSession.SessionOptions()

            try {
                environment.createSession(
                    model.absolutePath,
                    options
                ).use { session ->
                    buildString {
                        appendLine("$title открыта успешно!")
                        appendLine("Размер: ${model.length() / 1048576} МБ")
                        appendLine()
                        appendLine("ВХОДЫ:")

                        session.inputInfo.forEach { (name, node) ->
                            val tensor = node.info as? TensorInfo
                            appendLine("Имя: $name")
                            appendLine("Информация: ${tensor ?: node.info}")
                        }

                        appendLine()
                        appendLine("ВЫХОДЫ:")

                        session.outputInfo.forEach { (name, node) ->
                            val tensor = node.info as? TensorInfo
                            appendLine("Имя: $name")
                            appendLine("Информация: ${tensor ?: node.info}")
                        }
                    }
                }
            } finally {
                options.close()
            }
        } catch (e: Exception) {
            "Ошибка $title:\n${e.message}"
        }
    }
}
