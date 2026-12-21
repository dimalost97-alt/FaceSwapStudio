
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
import java.io.File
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
    val context = LocalContext.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var alignedPreview by remember { mutableStateOf<Bitmap?>(null) }

    var modelStatus by remember {
        mutableStateOf("Модель ещё не проверена")
    }

    var checking by remember { mutableStateOf(false) }

    var ghostModelLoaded by remember {
        mutableStateOf(
            File(context.filesDir, "models/ghost_1_256.onnx").exists()
        )
    }

    var ghostModelValid by remember {
        mutableStateOf(false)
    }

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) {
        videoUri = it
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) {
        photoUri = it
        alignedPreview = null
        modelStatus = "Фотография выбрана"
    }

    val ghostPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && !checking) {
            checking = true
            modelStatus = "Импортируем GHOST..."

            thread {
                var imported = false

                val result = try {
                    val file = ModelImporter(context).importModel(uri)
                    imported = true

                    "GHOST импортирована!\n" +
                        "Размер: ${file.length() / (1024 * 1024)} МБ\n" +
                        "Теперь проверь модель."
                } catch (e: Exception) {
                    "Ошибка импорта: ${e.message}"
                }

                mainHandler.post {
                    if (imported) {
                        ghostModelLoaded = true
                        ghostModelValid = false
                    }

                    modelStatus = result
                    checking = false
                }
            }
        }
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
                    "FaceSwap Studio",
                    color = Color.White,
                    fontSize = 30.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = { videoPicker.launch("video/*") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Выбрать видео")
                }

                Text(
                    if (videoUri != null) "Видео загружено ✓"
                    else "Видео не выбрано",
                    color = Color.LightGray
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = { photoPicker.launch("image/*") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Выбрать фотографию лица")
                }

                Text(
                    if (photoUri != null) "Фотография загружена ✓"
                    else "Фото не выбрано",
                    color = Color.LightGray
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        ghostPicker.launch(
                            arrayOf(
                                "application/octet-stream",
                                "application/x-onnx",
                                "*/*"
                            )
                        )
                    },
                    enabled = !checking,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Импортировать модель GHOST")
                }

                Text(
                    when {
                        ghostModelValid -> "GHOST проверена ✓"
                        ghostModelLoaded -> "Файл GHOST найден ✓"
                        else -> "GHOST ещё не импортирована"
                    },
                    color = Color.LightGray
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        if (checking) return@Button

                        checking = true
                        modelStatus = "Проверяем GHOST через ONNX Runtime..."

                        thread {
                            val result = try {
                                ModelImporter(context).checkModel()
                            } catch (e: Exception) {
                                "Ошибка проверки GHOST:\n${e.message}"
                            }

                            val valid = result.startsWith(
                                "GHOST открыта успешно!"
                            )

                            mainHandler.post {
                                ghostModelValid = valid
                                modelStatus = result
                                checking = false
                            }
                        }
                    },
                    enabled = ghostModelLoaded && !checking,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Проверить GHOST")
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        if (checking) return@Button

                        checking = true
                        modelStatus = "Проверяем модель SCRFD..."

                        thread {
                            val result = try {
                                val detector = FaceDetector(context)

                                try {
                                    detector.loadModelFromAssets()
                                    "Модель SCRFD загружена!\n" +
                                        detector.getModelInfo()
                                } finally {
                                    detector.close()
                                }
                            } catch (e: Exception) {
                                "Ошибка: ${e.message}"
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
                    Text("Проверить модель лица (SCRFD)")
                }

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
                                    ?.use {
                                        BitmapFactory.decodeStream(it)
                                    }
                                    ?: throw Exception("Не удалось открыть фото")

                                try {
                                    val detector = FaceDetector(context)

                                    try {
                                        detector.loadModelFromAssets()

                                        val faces = detector.detectFaces(bitmap)

                                        if (faces.isNotEmpty()) {
                                            val aligned = FaceAligner().alignFace(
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

                alignedPreview?.let {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = "Выровненное лицо",
                        modifier = Modifier.size(180.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    modelStatus,
                    color = Color(0xFFB8E6C1),
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = {
                        modelStatus =
                            "GHOST проверена: $ghostModelValid.\n" +
                            "Полноценный движок замены лица ещё не подключён."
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
