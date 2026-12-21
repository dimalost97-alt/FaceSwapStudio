
package com.faceswapstudio

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            FaceSwapScreen()
        }
    }
}

@Composable
fun FaceSwapScreen() {

    var videoUri by remember {
        mutableStateOf<Uri?>(null)
    }

    var photoUri by remember {
        mutableStateOf<Uri?>(null)
    }

    var alignedPreview by remember {
        mutableStateOf<Bitmap?>(null)
    }

    var modelStatus by remember {
        mutableStateOf("Модель ещё не проверена")
    }

    var checking by remember {
        mutableStateOf(false)
    }

    val context = LocalContext.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        videoUri = uri
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        photoUri = uri
        alignedPreview = null
        modelStatus = "Фотография выбрана"
    }

    MaterialTheme {

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF10131C)
        ) {

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Text(
                    text = "FaceSwap Studio",
                    color = Color.White,
                    fontSize = 30.sp
                )

                Spacer(modifier = Modifier.height(25.dp))

                Button(
                    onClick = {
                        videoPicker.launch("video/*")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Выбрать видео")
                }

                Text(
                    text = if (videoUri != null)
                        "Видео загружено ✓"
                    else
                        "Видео не выбрано",
                    color = Color.LightGray
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        photoPicker.launch("image/*")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Выбрать фотографию лица")
                }

                Text(
                    text = if (photoUri != null)
                        "Фотография загружена ✓"
                    else
                        "Фото не выбрано",
                    color = Color.LightGray
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = {
                        if (checking) return@Button

                        checking = true
                        modelStatus = "Проверяем модель..."

                        thread {
                            val result = try {
                                val detector = FaceDetector(context)

                                try {
                                    detector.loadModelFromAssets()
                                    "Модель загружена успешно!\n" +
                                        detector.getModelInfo()
                                } finally {
                                    detector.close()
                                }

                            } catch (e: Exception) {
                                "Ошибка модели: ${e.message}"
                            }

                            mainHandler.post {
                                modelStatus = result
                                checking = false
                            }
                        }
                    },
                    enabled = !checking,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Проверить модель лица")
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        val selectedPhoto = photoUri

                        if (selectedPhoto == null || checking) {
                            return@Button
                        }

                        checking = true
                        modelStatus = "Ищем лицо..."

                        thread {
                            var preview: Bitmap? = null

                            val result = try {

                                val bitmap = context.contentResolver
                                    .openInputStream(selectedPhoto)
                                    ?.use { stream ->
                                        BitmapFactory.decodeStream(stream)
                                    }
                                    ?: throw Exception(
                                        "Не удалось открыть фотографию"
                                    )

                                try {
                                    val detector = FaceDetector(context)

                                    try {
                                        detector.loadModelFromAssets()

                                        val faces =
                                            detector.detectFaces(bitmap)

                                        if (faces.isNotEmpty()) {

                                            val aligned =
                                                FaceAligner().alignFace(
                                                    bitmap,
                                                    faces[0]
                                                )

                                            try {
                                                preview = aligned.copy(
                                                    Bitmap.Config.ARGB_8888,
                                                    false
                                                )
                                            } finally {
                                                aligned.recycle()
                                            }

                                            "Найдено лиц: ${faces.size}\n" +
                                                "Выравнивание успешно!\n" +
                                                "Размер: 112x112"

                                        } else {
                                            "Лицо не найдено"
                                        }

                                    } finally {
                                        detector.close()
                                    }

                                } finally {
                                    bitmap.recycle()
                                }

                            } catch (e: Exception) {
                                "Ошибка: ${e.message}"
                            }

                            mainHandler.post {
                                preview?.let {
                                    alignedPreview = it
                                }

                                modelStatus = result
                                checking = false
                            }
                        }
                    },
                    enabled = photoUri != null && !checking,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Найти лицо на фотографии")
                }

                Spacer(modifier = Modifier.height(16.dp))

                alignedPreview?.let { preview ->
                    Image(
                        bitmap = preview.asImageBitmap(),
                        contentDescription = "Выровненное лицо",
                        modifier = Modifier.size(180.dp)
                    )
                }

                Text(
                    text = modelStatus,
                    color = Color(0xFFB8E6C1),
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = {
                        modelStatus =
                            "Подготовка к замене лица. " +
                            "Нейросетевой движок ещё не подключён."
                    },
                    enabled = videoUri != null &&
                        photoUri != null &&
                        !checking,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Заменить лицо")
                }
            }
        }
    }
}
