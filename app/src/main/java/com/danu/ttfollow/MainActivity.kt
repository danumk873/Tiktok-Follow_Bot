package com.danu.ttfollow

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    private val permLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent { MaterialTheme { App() } }
    }
}

@Composable
fun App() {
    var userId by remember { mutableStateOf("") }
    var secUid by remember { mutableStateOf("") }
    var count by remember { mutableStateOf("100") }
    var log by remember { mutableStateOf(listOf<String>()) }
    var accCount by remember { mutableStateOf(com.danu.ttfollow.data.AccountStore.load().size) }
    val ctx = androidx.compose.ui.platform.LocalContext.current

    DisposableEffect(Unit) {
        FollowService.logSink = { msg -> log = (log + msg).takeLast(200) }
        onDispose { FollowService.logSink = null }
    }

    Column(Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("TT Follow Bot", style = MaterialTheme.typography.headlineSmall)
        Text("Akun bot: $accCount", style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(userId, { userId = it }, label = { Text("Target User ID") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(secUid, { secUid = it }, label = { Text("Target sec_user_id") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(count, { count = it }, label = { Text("Total follow") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                if (userId.isNotBlank() && secUid.isNotBlank()) {
                    FollowService.start(ctx, userId, secUid, count.toIntOrNull() ?: 100)
                }
            }, enabled = !FollowService.isRunning) { Text("Start") }
            OutlinedButton(onClick = { FollowService.stop(ctx) }, enabled = FollowService.isRunning) { Text("Stop") }
        }
        Button(onClick = { accCount = com.danu.ttfollow.data.AccountStore.load().size }) {
            Text("Refresh Akun")
        }
        Divider()
        Text("Log:", style = MaterialTheme.typography.titleSmall)
        log.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
    }
}
