package com.faceswapstudio

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import kotlin.math.sqrt

class FaceAligner {

    companion object {
        private const val OUTPUT_SIZE = 112

        private val TEMPLATE = arrayOf(
            Pair(38.2946f, 51.6963f),
            Pair(73.5318f, 51.5014f),
            Pair(56.0252f, 71.7366f),
            Pair(41.5493f, 92.3655f),
            Pair(70.7299f, 92.2041f)
        )
    }

    fun alignFace(
        bitmap: Bitmap,
        face: DetectedFace
    ): Bitmap {

        require(face.landmarks.size >= 5) {
            "Для выравнивания нужны 5 точек лица"
        }

        val source = face.landmarks.take(5)

        val srcCenterX = source.map { it.first }.average().toFloat()
        val srcCenterY = source.map { it.second }.average().toFloat()

        val dstCenterX = TEMPLATE.map { it.first }.average().toFloat()
        val dstCenterY = TEMPLATE.map { it.second }.average().toFloat()

        var denominator = 0f
        var sumA = 0f
        var sumB = 0f

        for (i in 0 until 5) {
            val x = source[i].first - srcCenterX
            val y = source[i].second - srcCenterY

            val u = TEMPLATE[i].first - dstCenterX
            val v = TEMPLATE[i].second - dstCenterY

            denominator += x * x + y * y
            sumA += x * u + y * v
            sumB += x * v - y * u
        }

        require(denominator > 0.0001f) {
            "Некорректные координаты лица"
        }

        val a = sumA / denominator
        val b = sumB / denominator

        val scale = sqrt(a * a + b * b)

        val tx = dstCenterX - a * srcCenterX + b * srcCenterY
        val ty = dstCenterY - b * srcCenterX - a * srcCenterY

        val matrix = Matrix()

        matrix.setValues(
            floatArrayOf(
                a, -b, tx,
                b,  a, ty,
                0f, 0f, 1f
            )
        )

        val output = Bitmap.createBitmap(
            OUTPUT_SIZE,
            OUTPUT_SIZE,
            Bitmap.Config.ARGB_8888
        )

        val canvas = Canvas(output)
        canvas.drawColor(Color.BLACK)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(bitmap, matrix, paint)

        return output
    }
}
