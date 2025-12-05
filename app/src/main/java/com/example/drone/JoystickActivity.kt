package com.example.drone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import kotlin.math.pow
import kotlin.math.sqrt

class JoystickActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    JoystickControlScreen()
                }
            }
        }
    }
}

data class JoystickPosition(
    val x: Float = 0f,
    val y: Float = 0f
)

class JoystickViewModel : ViewModel() {
    var host by mutableStateOf("192.168.1.1")
    var port by mutableStateOf("8080")
    var isConnected by mutableStateOf(false)

    var leftJoystick by mutableStateOf(JoystickPosition())
    var rightJoystick by mutableStateOf(JoystickPosition())

    private var udpJob: Job? = null
    private var lastSendTime = 0L
    private val throttleDelay = 100L // 100ms

    fun startUdpStream() {
        if (udpJob?.isActive == true) return

        udpJob = viewModelScope.launch(Dispatchers.IO) {
            while (isConnected) {
                val currentTime = System.currentTimeMillis()
                if (currentTime - lastSendTime >= throttleDelay) {
                    sendUdpData()
                    lastSendTime = currentTime
                }
                delay(10) // Check every 10ms
            }
        }
    }

    fun stopUdpStream() {
        isConnected = false
        udpJob?.cancel()
        udpJob = null
    }

    private suspend fun sendUdpData() {
        try {
            val socket = DatagramSocket()
            socket.soTimeout = 100

            val message = "L:${leftJoystick.x.format()},${leftJoystick.y.format()}|" +
                    "R:${rightJoystick.x.format()},${rightJoystick.y.format()}"

            val address = InetAddress.getByName(host)
            val sendData = message.toByteArray()
            val sendPacket = DatagramPacket(sendData, sendData.size, address, port.toInt())

            socket.send(sendPacket)
            socket.close()

        } catch (e: Exception) {
            // Silently fail for throttled requests
        }
    }

    private fun Float.format() = "%.2f".format(this)

    fun updateLeftJoystick(x: Float, y: Float) {
        leftJoystick = JoystickPosition(x, y)
    }

    fun updateRightJoystick(x: Float, y: Float) {
        rightJoystick = JoystickPosition(x, y)
    }

    fun resetLeftJoystick() {
        leftJoystick = JoystickPosition()
    }

    fun resetRightJoystick() {
        rightJoystick = JoystickPosition()
    }
}

@Composable
fun JoystickControlScreen(viewModel: JoystickViewModel = viewModel()) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A1A1A))
    ) {
        // Top control bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Row(
                modifier = Modifier
                    .padding(8.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = viewModel.host,
                        onValueChange = { viewModel.host = it },
                        label = { Text("Host") },
                        modifier = Modifier.width(140.dp),
                        enabled = !viewModel.isConnected,
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = viewModel.port,
                        onValueChange = { viewModel.port = it },
                        label = { Text("Port") },
                        modifier = Modifier.width(100.dp),
                        enabled = !viewModel.isConnected,
                        singleLine = true
                    )
                }

                Button(
                    onClick = {
                        if (viewModel.isConnected) {
                            viewModel.stopUdpStream()
                        } else {
                            viewModel.isConnected = true
                            viewModel.startUdpStream()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (viewModel.isConnected)
                            Color(0xFFE53935) else Color(0xFF43A047)
                    )
                ) {
                    Text(if (viewModel.isConnected) "Disconnect" else "Connect")
                }
            }
        }

        // Joystick area
        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                JoystickView(
                    position = viewModel.leftJoystick,
                    onPositionChange = { x, y -> viewModel.updateLeftJoystick(x, y) },
                    onRelease = { viewModel.resetLeftJoystick() },
                    label = "Left"
                )

                JoystickView(
                    position = viewModel.rightJoystick,
                    onPositionChange = { x, y -> viewModel.updateRightJoystick(x, y) },
                    onRelease = { viewModel.resetRightJoystick() },
                    label = "Right"
                )
            }
        } else {
            Text(
                "Please rotate to landscape mode",
                modifier = Modifier
                    .fillMaxSize()
                    .wrapContentSize(Alignment.Center),
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall
            )
        }
    }
}

@Composable
fun JoystickView(
    position: JoystickPosition,
    onPositionChange: (Float, Float) -> Unit,
    onRelease: () -> Unit,
    label: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.titleMedium
        )

        Box(
            modifier = Modifier.size(200.dp),
            contentAlignment = Alignment.Center
        ) {
            val maxRadius = 80f

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = { onRelease() },
                            onDragCancel = { onRelease() },
                            onDrag = { change, _ ->
                                change.consume()

                                val centerX = size.width / 2f
                                val centerY = size.height / 2f

                                val touchX = change.position.x - centerX
                                val touchY = change.position.y - centerY

                                val distance = sqrt(touchX.pow(2) + touchY.pow(2))

                                val normalizedX: Float
                                val normalizedY: Float

                                if (distance > maxRadius) {
                                    val ratio = maxRadius / distance
                                    normalizedX = (touchX * ratio) / maxRadius
                                    normalizedY = (touchY * ratio) / maxRadius
                                } else {
                                    normalizedX = touchX / maxRadius
                                    normalizedY = touchY / maxRadius
                                }

                                onPositionChange(normalizedX, normalizedY)
                            }
                        )
                    }
            ) {
                val centerX = size.width / 2f
                val centerY = size.height / 2f

                // Outer circle (boundary)
                drawCircle(
                    color = Color(0xFF424242),
                    radius = maxRadius,
                    center = Offset(centerX, centerY)
                )

                // Inner circle (stick)
                val stickX = centerX + (position.x * maxRadius)
                val stickY = centerY + (position.y * maxRadius)

                drawCircle(
                    color = Color(0xFF2196F3),
                    radius = 40f,
                    center = Offset(stickX, stickY)
                )
            }
        }

        Text(
            text = "X: ${"%.2f".format(position.x)} Y: ${"%.2f".format(position.y)}",
            color = Color.White,
            style = MaterialTheme.typography.bodySmall
        )
    }
}