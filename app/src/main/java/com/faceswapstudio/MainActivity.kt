
package com.faceswapstudio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
    var videoSelected by remember { mutableStateOf(false) }
    var photoSelected by remember { mutableStateOf(false) }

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

                Spacer(modifier = Modifier.height(35.dp))

                Button(
                    onClick = { videoSelected = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Выбрать видео")
                }

                Text(
                    if (videoSelected) "Видео выбрано" else "Видео не выбрано",
                    color = Color.LightGray
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = { photoSelected = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Выбрать фотографию лица")
                }

                Text(
                    if (photoSelected) "Фото выбрано" else "Фото не выбрано",
                    color = Color.LightGray
                )

                Spacer(modifier = Modifier.height(35.dp))

                Button(
                    onClick = {},
                    enabled = videoSelected && photoSelected,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Заменить лицо")
                }
            }
        }
    }
}
