
package com.faceswapstudio

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.TensorInfo

class ModelImporter(private val context: Context) {

    // Импорт основной модели GHOST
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

        if (!destination.exists() || destination.length() < 100_000_000L) {
            throw IllegalStateException("Файл модели скопирован не полностью")
        }

        return destination
    }

    // Проверка модели и подробный вывод входов/выходов
    fun checkModel(): String {
        val model = File(
            context.filesDir,
            "models/ghost_1_256.onnx"
        )

        if (!model.exists()) {
            return "Модель GHOST не найдена"
        }

        if (model.length() < 100_000_000L) {
            return "Ошибка: файл модели слишком маленький"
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
                        appendLine("GHOST открыта успешно!")
                        appendLine("Размер: ${model.length() / 1048576} МБ")
                        appendLine()

                        appendLine("========== ВХОДЫ ==========")

                        session.inputInfo.forEach { (name, node) ->
                            val tensor = node.info as? TensorInfo

                            appendLine("Имя: $name")

                            if (tensor != null) {
                                appendLine("Тип: ${tensor.type}")
                                appendLine("Размерность: ${tensor.shape.contentToString()}")
                            } else {
                                appendLine("Информация: ${node.info}")
                            }

                            appendLine()
                        }

                        appendLine("========== ВЫХОДЫ ==========")

                        session.outputInfo.forEach { (name, node) ->
                            val tensor = node.info as? TensorInfo

                            appendLine("Имя: $name")

                            if (tensor != null) {
                                appendLine("Тип: ${tensor.type}")
                                appendLine("Размерность: ${tensor.shape.contentToString()}")
                            } else {
                                appendLine("Информация: ${node.info}")
                            }

                            appendLine()
                        }

                        appendLine("===========================")
                    }
                }
            } finally {
                options.close()
            }
        } catch (e: Exception) {
            "Ошибка открытия GHOST:\n${e.message}"
        }
    }
}
