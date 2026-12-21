package com.faceswapstudio

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF

class FaceBlender {

    fun blendFace(
        target: Bitmap,
        sourceFace: Bitmap,
        face: DetectedFace
    ): Bitmap {

        val result = target.copy(
            Bitmap.Config.ARGB_8888,
            true
        )

        val canvas = Canvas(result)
        val paint = Paint(
            Paint.ANTI_ALIAS_FLAG or
            Paint.FILTER_BITMAP_FLAG
        )

        val destination = RectF(
            face.x1,
            face.y1,
            face.x2,
            face.y2
        )

        canvas.drawBitmap(
            sourceFace,
            null,
            destination,
            paint
        )

        return result
    }
}
