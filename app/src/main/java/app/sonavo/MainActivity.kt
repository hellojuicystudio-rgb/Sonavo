package app.sonavo

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    private val viewModel: SonavoViewModel by viewModels()

    private val audioPermission: String
        get() = if (Build.VERSION.SDK_INT >= 33) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            // Se o app fechou na última vez, mostra o relatório e abre em modo seguro (sem blur do dock).
            val crashAtStart = remember { CrashLogger.consume(this@MainActivity) }
            var crashReport by remember { mutableStateOf(crashAtStart) }
            val clipboard = LocalClipboardManager.current
            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
            ) { granted ->
                viewModel.onPermissionStatusChanged(granted)
            }

            LaunchedEffect(Unit) {
                val granted = ContextCompat.checkSelfPermission(
                    this@MainActivity,
                    audioPermission,
                ) == PackageManager.PERMISSION_GRANTED
                viewModel.onPermissionStatusChanged(granted)
            }

            SonavoApp(
                viewModel = viewModel,
                widthSizeClass = windowSizeClass.widthSizeClass,
                onRequestAudioPermission = {
                    permissionLauncher.launch(audioPermission)
                },
                dockBlurEnabled = crashAtStart == null,
            )

            crashReport?.let { report ->
                AlertDialog(
                    onDismissRequest = { crashReport = null },
                    title = { Text("O Sonavo fechou inesperadamente") },
                    text = {
                        Text(
                            text = report.take(2_500),
                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                            modifier = Modifier
                                .heightIn(max = 320.dp)
                                .verticalScroll(rememberScrollState()),
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = { clipboard.setText(AnnotatedString(report)) }) {
                            Text("Copiar relatório")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { crashReport = null }) { Text("Fechar") }
                    },
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.connectPlayer()
    }

    override fun onStop() {
        viewModel.disconnectPlayer()
        super.onStop()
    }
}
