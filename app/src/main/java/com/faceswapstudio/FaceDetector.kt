
package com.faceswapstudio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.TensorInfo
import java.io.ByteArrayOutputStream
import java.nio.FloatBuffer
import kotlin.math.max
import kotlin.math.min

data class DetectedFace(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val confidence: Float,
    val landmarks: List<Pair<Float, Float>>
)

class FaceDetector(private val context: Context) {

    private val environment = OrtEnvironment.getEnvironment()
    private var session: OrtSession? = null

    private val inputSize = 640
    private val strides = intArrayOf(8, 16, 32)

    fun loadModelFromAssets(
        fileName: String = "2.5g_bnkps.onnx"
    ) {
        val modelBytes = context.assets.open(fileName).use { stream ->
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
            session = environment.createSession(modelBytes, options)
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

    fun detectFaces(
        bitmap: Bitmap,
        confidenceThreshold: Float = 0.5f
    ): List<DetectedFace> {

        val currentSession = session
            ?: throw IllegalStateException("Сначала загрузите модель SCRFD")

        val originalWidth = bitmap.width
        val originalHeight = bitmap.height

        val scale = min(
            inputSize.toFloat() / originalWidth,
            inputSize.toFloat() / originalHeight
        )

        val resizedWidth = (originalWidth * scale).toInt().coerceAtLeast(1)
        val resizedHeight = (originalHeight * scale).toInt().coerceAtLeast(1)

        val resizedBitmap = Bitmap.createScaledBitmap(
            bitmap,
            resizedWidth,
            resizedHeight,
            true
        )

        val inputBuffer = FloatBuffer.allocate(
            3 * inputSize * inputSize
        )

        val planeSize = inputSize * inputSize
        val pixels = IntArray(resizedWidth * resizedHeight)

        resizedBitmap.getPixels(
            pixels,
            0,
            resizedWidth,
            0,
            0,
            resizedWidth,
            resizedHeight
        )

        for (y in 0 until resizedHeight) {
            for (x in 0 until resizedWidth) {
                val pixel = pixels[y * resizedWidth + x]
                val index = y * inputSize + x

                val r = Color.red(pixel)
                val g = Color.green(pixel)
                val b = Color.blue(pixel)

                inputBuffer.put(
                    index,
                    (r - 127.5f) / 128.0f
                )

                inputBuffer.put(
                    planeSize + index,
                    (g - 127.5f) / 128.0f
                )

                inputBuffer.put(
                    2 * planeSize + index,
                    (b - 127.5f) / 128.0f
                )
            }
        }

        resizedBitmap.recycle()

        inputBuffer.rewind()

        val inputName = currentSession.inputInfo.keys.first()
        val inputTensor = OnnxTensor.createTensor(
            environment,
            inputBuffer,
            longArrayOf(1, 3, 640, 640)
        )

        val detections = mutableListOf<DetectedFace>()

        try {
            currentSession.run(
                mapOf(inputName to inputTensor)
            ).use { result ->

                for (stride in strides) {
                    val suffix = stride.toString()

                    val scores = result.get("score_$suffix")
                        .get().value as Array<Array<FloatArray>>

                    val boxes = result.get("bbox_$suffix")
                        .get().value as Array<Array<FloatArray>>

                    val keypoints = result.get("kps_$suffix")
                        .get().value as Array<Array<FloatArray>>

                    val gridSize = inputSize / stride
                    val anchorCount = gridSize * gridSize * 2

                    for (index in 0 until anchorCount) {
                        val confidence = scores[0][index][0]

                        if (confidence < confidenceThreshold) {
                            continue
                        }

                        val cell = index / 2
                        val gridX = cell % gridSize
                        val gridY = cell / gridSize

                        val centerX = gridX * stride.toFloat()
                        val centerY = gridY * stride.toFloat()

                        val box = boxes[0][index]

                        val x1 = (centerX - box[0] * stride) / scale
                        val y1 = (centerY - box[1] * stride) / scale
                        val x2 = (centerX + box[2] * stride) / scale
                        val y2 = (centerY + box[3] * stride) / scale

                        val points = keypoints[0][index]
                        val landmarks = mutableListOf<Pair<Float, Float>>()

                        for (point in 0 until 5) {
                            val px = (
                                centerX + points[point * 2] * stride
                            ) / scale

                            val py = (
                                centerY + points[point * 2 + 1] * stride
                            ) / scale

                            landmarks.add(
                                Pair(
                                    px.coerceIn(0f, originalWidth.toFloat()),
                                    py.coerceIn(0f, originalHeight.toFloat())
                                )
                            )
                        }

                        detections.add(
                            DetectedFace(
                                x1.coerceIn(0f, originalWidth.toFloat()),
                                y1.coerceIn(0f, originalHeight.toFloat()),
                                x2.coerceIn(0f, originalWidth.toFloat()),
                                y2.coerceIn(0f, originalHeight.toFloat()),
                                confidence,
                                landmarks
                            )
                        )
                    }
                }
            }
        } finally {
            inputTensor.close()
        }

        return applyNms(detections, 0.4f)
    }

    private fun applyNms(
        faces: List<DetectedFace>,
        threshold: Float
    ): List<DetectedFace> {

        val sorted = faces.sortedByDescending { it.confidence }
        val selected = mutableListOf<DetectedFace>()

        for (face in sorted) {
            val overlaps = selected.any { existing ->
                calculateIou(face, existing) > threshold
            }

            if (!overlaps) {
                selected.add(face)
            }
        }

        return selected
    }

    private fun calculateIou(
        a: DetectedFace,
        b: DetectedFace
    ): Float {

        val intersectionX1 = max(a.x1, b.x1)
        val intersectionY1 = max(a.y1, b.y1)
        val intersectionX2 = min(a.x2, b.x2)
        val intersectionY2 = min(a.y2, b.y2)

        val intersectionWidth = max(0f, intersectionX2 - intersectionX1)
        val intersectionHeight = max(0f, intersectionY2 - intersectionY1)

        val intersection = intersectionWidth * intersectionHeight

        val areaA = max(0f, a.x2 - a.x1) *
                max(0f, a.y2 - a.y1)

        val areaB = max(0f, b.x2 - b.x1) *
                max(0f, b.y2 - b.y1)

        val union = areaA + areaB - intersection

        return if (union <= 0f) 0f else intersection / union
    }

    fun close() {
        session?.close()
        session = null
    }
}
