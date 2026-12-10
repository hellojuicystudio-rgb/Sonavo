package app.sonavo.feature.settings

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import app.sonavo.model.AppSettings
import app.sonavo.model.ThemePreference
import app.sonavo.updater.UpdateCheckStatus

@Composable
fun SettingsScreen(
    settings: AppSettings,
    appVersionName: String,
    updateStatus: UpdateCheckStatus,
    onBack: () -> Unit,
    onThemeChange: (ThemePreference) -> Unit,
    onPaletteChange: (app.sonavo.model.ColorPalettePreset) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onCoverFlowSimpleModeChange: (Boolean) -> Unit,
    onWifiOnlyUpdatesChange: (Boolean) -> Unit,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onOpenDownloads: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("settings_back"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
            }
            Text(
                text = "Configurações",
                style = MaterialTheme.typography.headlineSmall,
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Aparência Material 3
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Aparência Material You", style = MaterialTheme.typography.titleMedium)
                        }

                        val options = listOf(
                            ThemePreference.SYSTEM to "Sistema",
                            ThemePreference.LIGHT to "Claro",
                            ThemePreference.DARK to "Escuro",
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            options.forEachIndexed { idx, (pref, label) ->
                                SegmentedButton(
                                    selected = settings.themePreference == pref,
                                    onClick = { onThemeChange(pref) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, options.size),
                                    label = { Text(label, maxLines = 1) },
                                )
                            }
                        }

                        // Paletas do protótipo: Sage, Lavender, Terracotta, Ocean
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Paleta de cor", style = MaterialTheme.typography.bodyLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                app.sonavo.model.ColorPalettePreset.entries.forEach { preset ->
                                    val selected = !settings.useDynamicColor && settings.colorPalette == preset
                                    Surface(
                                        color = androidx.compose.ui.graphics.Color(preset.seedHex),
                                        shape = androidx.compose.foundation.shape.CircleShape,
                                        border = if (selected) {
                                            androidx.compose.foundation.BorderStroke(
                                                2.5.dp,
                                                MaterialTheme.colorScheme.onSurface,
                                            )
                                        } else null,
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clickable { onPaletteChange(preset) },
                                    ) {}
                                }
                            }
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Cores dinâmicas (Material You)", style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        "Adapta a paleta às cores do seu papel de parede",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Switch(
                                    checked = settings.useDynamicColor,
                                    onCheckedChange = onDynamicColorChange,
                                )
                            }
                        }
                    }
                }
            }

            // Cover Flow & Reprodução
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.ViewCarousel, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Cover Flow", style = MaterialTheme.typography.titleMedium)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Modo simples", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Desativa perspectiva 3D e disco girando para maior leveza",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Switch(
                                checked = settings.coverFlowSimpleMode,
                                onCheckedChange = onCoverFlowSimpleModeChange,
                            )
                        }
                        HorizontalDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenDownloads)
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Rounded.DownloadForOffline, contentDescription = null)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Downloads e armazenamento", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Política de licenças e modo offline",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Atualização no app
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Atualização no app", style = MaterialTheme.typography.titleMedium)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Baixar apenas no Wi-Fi", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Consulta o GitHub e baixa o APK oficial pelo gerenciador do Android",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Switch(
                                checked = settings.wifiOnlyUpdates,
                                onCheckedChange = onWifiOnlyUpdatesChange,
                            )
                        }
                        Button(
                            onClick = onCheckUpdates,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("settings_check_updates"),
                        ) {
                            Text("Buscar atualização (v$appVersionName)")
                        }
                        val statusText = when (updateStatus) {
                            UpdateCheckStatus.Idle -> null
                            UpdateCheckStatus.Checking -> "Verificando versão no GitHub..."
                            is UpdateCheckStatus.Downloading -> "Download da versão ${updateStatus.versionName} iniciado. Acompanhe pela notificação do Android."
                            is UpdateCheckStatus.UpToDate -> "Você já está na versão mais recente (${updateStatus.currentVersion})."
                            is UpdateCheckStatus.Available -> "Nova versão ${updateStatus.versionName}: ${updateStatus.notes}"
                            is UpdateCheckStatus.Error -> updateStatus.message
                        }
                        if (statusText != null) {
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (updateStatus is UpdateCheckStatus.Available) {
                            Text(
                                text = "Tamanho: ${"%.1f".format(updateStatus.sizeBytes / 1_048_576f)} MB",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(
                                onClick = onDownloadUpdate,
                                modifier = Modifier.fillMaxWidth().testTag("settings_download_update"),
                            ) {
                                Icon(Icons.Rounded.DownloadForOffline, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Baixar APK")
                            }
                        }
                    }
                }
            }

            // Sobre, fontes livres e créditos
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text("Sobre o Sonavo & Créditos", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "Sonavo v$appVersionName · Player livre e nativo para Android com distribuição independente.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = "Fontes e metadados: Audius (streaming com crédito aos artistas), Jamendo (Creative Commons), Internet Archive e MusicBrainz / Cover Art Archive.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(140.dp)) }
        }
    }
}
