package com.example.drone

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {

            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    UdpRequestScreen()
                }
            }
        }
    }
}

class UdpViewModel : ViewModel() {
    var host by mutableStateOf("")
    var port by mutableStateOf("")
    var message by mutableStateOf("")
    var response by mutableStateOf("Response will appear here")
    var isLoading by mutableStateOf(false)
    var errorMessage by mutableStateOf<String?>(null)

    fun sendUdpRequest() {
        if (host.isEmpty() || port.isEmpty() || message.isEmpty()) {
            errorMessage = "Please fill all fields"
            return
        }

        val portNum = port.toIntOrNull()
        if (portNum == null || portNum !in 1..65535) {
            errorMessage = "Invalid port number"
            return
        }

        isLoading = true
        errorMessage = null

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val socket = DatagramSocket()

                val address = InetAddress.getByName(host)
                val sendData = message.toByteArray()
                val sendPacket = DatagramPacket(sendData, sendData.size, address, portNum)

                socket.send(sendPacket)
                socket.close()

                withContext(Dispatchers.Main) {
                    response = "Message sent successfully"
                    isLoading = false
                }

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    response = "Error: ${e.message}"
                    errorMessage = "UDP request failed: ${e.message}"
                    isLoading = false
                }
            }
        }

    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UdpRequestScreen(viewModel: UdpViewModel = viewModel()) {
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel.errorMessage) {
        viewModel.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.errorMessage = null
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("UDP Request Sender") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = viewModel.host,
                onValueChange = { viewModel.host = it },
                label = { Text("Host") },
                placeholder = { Text("e.g., 192.168.1.1") },
                modifier = Modifier.fillMaxWidth(),
                enabled = !viewModel.isLoading,
                singleLine = true
            )

            OutlinedTextField(
                value = viewModel.port,
                onValueChange = { viewModel.port = it },
                label = { Text("Port") },
                placeholder = { Text("e.g., 8080") },
                modifier = Modifier.fillMaxWidth(),
                enabled = !viewModel.isLoading,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true
            )

            OutlinedTextField(
                value = viewModel.message,
                onValueChange = { viewModel.message = it },
                label = { Text("Message") },
                placeholder = { Text("Enter message to send") },
                modifier = Modifier.fillMaxWidth(),
                enabled = !viewModel.isLoading,
                minLines = 3,
                maxLines = 5
            )

            Button(
                onClick = { viewModel.sendUdpRequest() },
                modifier = Modifier.fillMaxWidth(),
                enabled = !viewModel.isLoading
            ) {
                if (viewModel.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(if (viewModel.isLoading) "Sending..." else "Send UDP Request")
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Text(
                    text = viewModel.response,
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Button(onClick = {

                val intent = Intent(context, JoystickActivity::class.java)
                context.startActivity(intent)
            }) {
                Text("Open Joystick Controller")
            }
        }
    }
}