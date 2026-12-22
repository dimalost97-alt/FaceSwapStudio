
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
        setContent { FaceSwapScreen() }
    }
}

@Composable
fun FaceSwapScreen() {
    val context = LocalContext.current
    val handler = remember { Handler(Looper.getMainLooper()) }
    val importer = remember { ModelImporter(context) }

    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var preview by remember { mutableStateOf<Bitmap?>(null) }

    var status by remember {
        mutableStateOf("Модели ещё не проверены")
    }

    var checking by remember { mutableStateOf(false) }

    var ghostLoaded by remember {
        mutableStateOf(File(context.filesDir,
            "models/ghost_1_256.onnx").exists())
    }

    var crossfaceLoaded by remember {
        mutableStateOf(File(context.filesDir,
            "models/crossface_ghost.onnx").exists())
    }

    var ghostValid by remember { mutableStateOf(false) }
    var crossfaceValid by remember { mutableStateOf(false) }

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { videoUri = it }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) {
        photoUri = it
        preview = null
        status = "Фотография выбрана"
    }

    val ghostPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && !checking) {
            checking = true
            status = "Импортируем GHOST..."

            thread {
                var imported = false
                val result = try {
                    val file = importer.importModel(uri)
                    imported = true
                    "GHOST импортирована: ${file.length() / 1048576} МБ"
                } catch (e: Exception) {
                    "Ошибка импорта GHOST: ${e.message}"
                }

                handler.post {
                    if (imported) {
                        ghostLoaded = true
                        ghostValid = false
                    }
                    status = result
                    checking = false
                }
            }
        }
    }

    val crossfacePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && !checking) {
            checking = true
            status = "Импортируем CROSSFACE GHOST..."

            thread {
                var imported = false
                val result = try {
                    val file = importer.importCrossfaceModel(uri)
                    imported = true
                    "CROSSFACE GHOST импортирована: ${file.length() / 1048576} МБ"
                } catch (e: Exception) {
                    "Ошибка импорта CROSSFACE: ${e.message}"
                }

                handler.post {
                    if (imported) {
                        crossfaceLoaded = true
                        crossfaceValid = false
                    }
                    status = result
                    checking = false
                }
            }
        }
    }

    fun checkModel(isCrossface: Boolean) {
        if (checking) return

        checking = true
        status = if (isCrossface)
            "Проверяем CROSSFACE GHOST..."
        else
            "Проверяем GHOST..."

        thread {
            val result = try {
                if (isCrossface) importer.checkCrossfaceModel()
                else importer.checkModel()
            } catch (e: Exception) {
                "Ошибка проверки: ${e.message}"
            }

            val valid = result.contains("открыта успешно!")

            handler.post {
                if (isCrossface) crossfaceValid = valid
                else ghostValid = valid

                status = result
                checking = false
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

                Spacer(modifier = Modifier.height(20.dp))

                Text("ОСНОВНАЯ МОДЕЛЬ GHOST",
                    color = Color.White)

                Button(
                    onClick = {
                        ghostPicker.launch(arrayOf("*/*"))
                    },
                    enabled = !checking,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Импортировать GHOST")
                }

                Text(
                    if (ghostLoaded) "Файл GHOST найден ✓"
                    else "GHOST не импортирована",
                    color = Color.LightGray
                )

                Button(
                    onClick = { checkModel(false) },
                    enabled = ghostLoaded && !checking,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Проверить GHOST")
                }

                Text(
                    if (ghostValid) "GHOST открывается ✓"
                    else "GHOST не проверена",
                    color = Color.LightGray
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text("ВСПОМОГАТЕЛЬНАЯ МОДЕЛЬ",
                    color = Color.White)

                Button(
                    onClick = {
                        crossfacePicker.launch(arrayOf("*/*"))
                    },
                    enabled = !checking,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Импортировать CROSSFACE GHOST")
                }

                Text(
                    if (crossfaceLoaded)
                        "CROSSFACE GHOST найдена ✓"
                    else
                        "CROSSFACE GHOST не импортирована",
                    color = Color.LightGray
                )

                Button(
                    onClick = { checkModel(true) },
                    enabled = crossfaceLoaded && !checking,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Проверить CROSSFACE GHOST")
                }

                Text(
                    if (crossfaceValid)
                        "CROSSFACE GHOST открывается ✓"
                    else
                        "CROSSFACE GHOST не проверена",
                    color = Color.LightGray
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = {
                        if (checking || photoUri == null) return@Button

                        checking = true
                        status = "Ищем лицо..."

                        val selectedPhoto = photoUri!!

                        thread {
                            var resultPreview: Bitmap? = null

                            val result = try {
                                val bitmap = context.contentResolver
                                    .openInputStream(selectedPhoto)
                                    ?.use { BitmapFactory.decodeStream(it) }
                                    ?: throw Exception("Не удалось открыть фото")

                                try {
                                    val detector = FaceDetector(context)
                                    try {
                                        detector.loadModelFromAssets()
                                        val faces = detector.detectFaces(bitmap)

                                        if (faces.isNotEmpty()) {
                                            val aligned =
                                                FaceAligner().alignFace(
                                                    bitmap, faces[0]
                                                )

                                            try {
                                                resultPreview = aligned.copy(
                                                    Bitmap.Config.ARGB_8888,
                                                    false
                                                )
                                            } finally {
                                                aligned.recycle()
                                            }

                                            "Найдено лиц: ${faces.size}\nВыравнивание: 112x112"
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

                            handler.post {
                                resultPreview?.let { preview = it }
                                status = result
                                checking = false
                            }
                        }
                    },
                    enabled = photoUri != null && !checking,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Найти лицо на фотографии")
                }

                preview?.let {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = "Выровненное лицо",
                        modifier = Modifier.size(180.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    status,
                    color = Color(0xFFB8E6C1),
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = {
                        status =
                            "Проверка моделей: GHOST=$ghostValid, " +
                            "CROSSFACE=$crossfaceValid.\n" +
                            "Механизм замены ещё не подключён."
                    },
                    enabled = videoUri != null &&
                        photoUri != null &&
                        !checking &&
                        ghostValid &&
                        crossfaceValid,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Заменить лицо")
                }
            }
        }
    }
}
