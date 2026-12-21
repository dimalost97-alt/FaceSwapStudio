package com.faceswapstudio

import androidx.compose.ui.graphics.asImageBitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var photoUri by remember { mutableStateOf<Uri?>(null) }

    var alignedPreview by remember {
        mutableStateOf<android.graphics.Bitmap?>(null)
    }
    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var modelStatus by remember {
       var alignedPreview by remember {
    mutableStateOf<android.graphics.Bitmap?>(null)
       }
        mutableStateOf("Модель ещё не проверена")
    }
    var checking by remember { mutableStateOf(false) }

    val context = LocalContext.current

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) {
        videoUri = it
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) {
        photoUri = it
    }

    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF10131C)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    "FaceSwap Studio",
                    color = Color.White,
                    fontSize = 30.sp
                )

                Spacer(modifier = Modifier.height(30.dp))

                Button(
                    onClick = {
                        videoPicker.launch("video/*")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Выбрать видео")
                }

                Text(
                    if (videoUri != null)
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
                    if (photoUri != null)
                        "Фотография загружена ✓"
                    else
                        "Фото не выбрано",
                    color = Color.LightGray
                )

                Spacer(modifier = Modifier.height(25.dp))

                Button(
                    onClick = {
                        checking = true
                        modelStatus = "Проверяем модель..."

                        Thread {
                            val result = try {
                                val detector = FaceDetector(context)
                                detector.loadModelFromAssets()
                                val info = detector.getModelInfo()
                                detector.close()

                                "Модель загружена успешно!\n$info"
                            } catch (e: Exception) {
                                "Ошибка загрузки модели:\n${e.message}"
                            }

                            android.os.Handler(
                                context.mainLooper
                            ).post {
                                modelStatus = result
                                checking = false
                            }
                        }.start()
                    },
                    enabled = !checking,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Проверить модель лица")
                }

                Spacer(modifier = Modifier.height(12.dp))

                alignedPreview?.let { preview ->
    androidx.compose.foundation.Image(
        bitmap = preview.asImageBitmap(),
        contentDescription = "Выровненное лицо",
        modifier = Modifier.size(180.dp)
    )
                }
                Text(
                    modelStatus,
                    color = Color(0xFFB8E6C1),
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(25.dp))

                Button(
                    onClick = {
                        modelStatus =
                            "Файлы выбраны. Реальный движок замены лица ещё не подключён."
                    },
                    enabled = videoUri != null && photoUri != null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Заменить лицо") 
                    Button(
    onClick = {
        val selectedPhoto = photoUri

        if (selectedPhoto == null) {
            modelStatus = "Сначала выберите фотографию!"
        } else {
            checking = true
            modelStatus = "Ищем лицо на фотографии..."

            
Thread {
    val result = try {
        val bitmap = context.contentResolver
            .openInputStream(selectedPhoto)
            ?.use { stream ->
                android.graphics.BitmapFactory.decodeStream(stream)
            }
            ?: throw Exception("Не удалось открыть фотографию")

        val detector = FaceDetector(context)

        try {
            detector.loadModelFromAssets()

            val faces: List<DetectedFace> =
                detector.detectFaces(bitmap)

            if (faces.isNotEmpty()) {
                val aligner = FaceAligner()

                val alignedFace = aligner.alignFace(
                    bitmap,
                    faces[0]
                )
                val previewCopy = alignedFace.copy(
    android.graphics.Bitmap.Config.ARGB_8888,
    false
)

android.os.Handler(context.mainLooper).post {
    alignedPreview = previewCopy
}

                val width = alignedFace.width
                val height = alignedFace.height

                alignedFace.recycle()

                "Найдено лиц: ${faces.size}\n" +
                "Выравнивание успешно!\n" +
                "Размер: ${width}x${height}"
            } else {
                "Лицо не найдено"
            }
        } finally {
            detector.close()
            bitmap.recycle()
        }
    } catch (e: Exception) {
        "Ошибка: ${e.message}"
    }

    android.os.Handler(context.mainLooper).post {
        modelStatus = result
        checking = false
    }
}.start()
        }
    },
    enabled = photoUri != null && !checking,
    modifier = Modifier.fillMaxWidth()
) {
    Text("Найти лицо на фотографии")
}

Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}
