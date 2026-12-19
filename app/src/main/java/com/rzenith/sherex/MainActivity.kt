
package com.rzenith.sherex

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {

    private val capturingState = mutableStateOf(false)
    private val pausedState = mutableStateOf(false)

    private val captureLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->

            if (result.resultCode == Activity.RESULT_OK &&
                result.data != null
            ) {
                val serviceIntent = Intent(
                    this,
                    CaptureService::class.java
                ).apply {
                    action = "START"
                    putExtra("resultCode", result.resultCode)
                    putExtra("data", result.data)
                }

                startForegroundService(serviceIntent)

                capturingState.value = true
                pausedState.value = false

            } else {
                capturingState.value = false
                pausedState.value = false
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            SherexScreen(
                capturing = capturingState.value,
                paused = pausedState.value,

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
                    pausedState.value = true
                },

                onResume = {
                    startService(
                        Intent(this, CaptureService::class.java).apply {
                            action = "RESUME"
                        }
                    )
                    pausedState.value = false
                },

                onStop = {
                    startService(
                        Intent(this, CaptureService::class.java).apply {
                            action = "STOP"
                        }
                    )
                    capturingState.value = false
                    pausedState.value = false
                }
            )
        }
    }
}

@Composable
fun SherexScreen(
    capturing: Boolean,
    paused: Boolean,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit
) {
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
                    onClick = onStart,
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
                        } else {
                            onPause()
                        }
                    },
                    enabled = capturing,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (paused) "CONTINUAR"
                        else "PAUSAR"
                    )
                }

                Spacer(Modifier.height(12.dp))

                Button(
                    onClick = onStop,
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
