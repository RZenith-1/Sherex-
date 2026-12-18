
package com.rzenith.sherex

import android.app.Activity
import android.media.projection.MediaProjectionManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            SherexScreen(
                onStart = {
                    val manager = getSystemService(
                        MEDIA_PROJECTION_SERVICE
                    ) as MediaProjectionManager

                    captureLauncher.launch(
                        manager.createScreenCaptureIntent()
                    )
                },
                onPause = {
                    startService(
                        Intent(this, CaptureService::class.java).apply {
                            action = "PAUSE"
                        }
                    )
                },
                onResume = {
                    startService(
                        Intent(this, CaptureService::class.java).apply {
                            action = "RESUME"
                        }
                    )
                },
                onStop = {
                    startService(
                        Intent(this, CaptureService::class.java).apply {
                            action = "STOP"
                        }
                    )
                }
            )
        }
    }

    private val captureLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val serviceIntent = Intent(
                    this,
                    CaptureService::class.java
                ).apply {
                    action = "START"
                    putExtra("resultCode", result.resultCode)
                    putExtra("data", result.data)
                }

                startForegroundService(serviceIntent)
            }
        }
}

@Composable
fun SherexScreen(
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit
) {
    var capturing by remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(false) }

    val background = Color(0xFF090B10)
    val blue = Color(0xFF3185FF)

    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    "SHEREX",
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )

                Text(
                    "AUTOMATIC SCREEN CAPTURE",
                    fontSize = 11.sp,
                    color = blue,
                    letterSpacing = 3.sp
                )

                Spacer(Modifier.height(48.dp))

                Text(
                    if (!capturing) "READY"
                    else if (paused) "PAUSED"
                    else "CAPTURING",
                    color = if (capturing && !paused)
                        blue else Color.LightGray,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(30.dp))

                Button(
                    onClick = {
                        onStart()
                        capturing = true
                        paused = false
                    },
                    enabled = !capturing,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = blue
                    )
                ) {
                    Text("INICIAR")
                }

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = {
                        if (paused) {
                            onResume()
                            paused = false
                        } else {
                            onPause()
                            paused = true
                        }
                    },
                    enabled = capturing,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (paused) "CONTINUAR" else "PAUSAR")
                }

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = {
                        onStop()
                        capturing = false
                        paused = false
                    },
                    enabled = capturing,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFB83232)
                    )
                ) {
                    Text("PARAR")
                }

                Spacer(Modifier.height(36.dp))

                Text(
                    "SHEREX • VERSION 1.0",
                    color = Color.Gray,
                    fontSize = 11.sp
                )
            }
        }
    }
}
