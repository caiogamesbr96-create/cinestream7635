package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import com.example.BuildConfig
import com.example.data.model.DEFAULT_GITHUB_VERSION_JSON_URL
import com.example.data.model.GitHubUpdateState
import com.example.data.model.PlayerAdvancedSettings
import com.example.data.model.StorageBreakdown
import com.example.data.model.SubtitleBgPref
import com.example.data.model.SubtitleColorPref
import com.example.data.model.SubtitleSizePref
import com.example.data.model.VideoQualityPref
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.EmeraldActive
import com.example.ui.util.LocalIsTvMode
import com.example.ui.util.tvFocusHighlight

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlaybackSettingsSection(
    settings: PlayerAdvancedSettings,
    onUpdate: (PlayerAdvancedSettings) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderRow(icon = Icons.Rounded.PlayCircleOutline, title = "Reprodução")

        SettingsToggleCard(
            title = "Reprodução Automática do Próximo Episódio",
            subtitle = "Carrega e inicia o próximo episódio automaticamente quando o atual termina.",
            checked = settings.autoPlayNextEpisode,
            onCheckedChange = { onUpdate(settings.copy(autoPlayNextEpisode = it)) },
            tag = "toggle_autoplay_next",
        )
        SettingsToggleCard(
            title = "Botão Pular Intro (+85s)",
            subtitle = "Exibe o botão flutuante para pular abertura nos primeiros minutos.",
            checked = settings.showSkipIntroButton,
            onCheckedChange = { onUpdate(settings.copy(showSkipIntroButton = it)) },
            tag = "toggle_skip_intro",
        )
        SettingsToggleCard(
            title = "Manter Tela Sempre Ligada",
            subtitle = "Impede o bloqueio da tela enquanto um vídeo estiver rodando.",
            checked = settings.keepScreenOn,
            onCheckedChange = { onUpdate(settings.copy(keepScreenOn = it)) },
            tag = "toggle_keep_screen_on",
        )

        Text(
            text = "Qualidade Preferida de Vídeo",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = cs.onSurface,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            VideoQualityPref.entries.forEach { q ->
                SelectableOptionChip(
                    label = q.label,
                    selected = settings.preferredQuality == q,
                    onClick = { onUpdate(settings.copy(preferredQuality = q)) },
                    tag = "quality_${q.name.lowercase()}",
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubtitleSettingsSection(
    settings: PlayerAdvancedSettings,
    onUpdate: (PlayerAdvancedSettings) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderRow(icon = Icons.Rounded.Subtitles, title = "Legendas Personalizadas")

        // Live preview card simulating the video frame
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0D1117))
                .border(1.dp, cs.outlineVariant, RoundedCornerShape(14.dp))
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            val previewBg = when (settings.subtitleBackground) {
                SubtitleBgPref.TRANSPARENT -> Color.Transparent
                SubtitleBgPref.SHADOW -> Color.Transparent
                SubtitleBgPref.BLACK_BOX -> Color.Black.copy(alpha = 0.82f)
            }
            Text(
                text = "Exemplo de legenda no cinema",
                fontSize = (settings.subtitleSize.textSizeSp * 0.85f).sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(settings.subtitleColor.argb.toInt()),
                style = MaterialTheme.typography.bodyMedium.copy(
                    shadow = if (settings.subtitleBackground == SubtitleBgPref.SHADOW) {
                        Shadow(color = Color.Black, blurRadius = 8f)
                    } else null
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(previewBg)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }

        Text(
            text = "Tamanho da Fonte",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = cs.onSurface,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SubtitleSizePref.entries.forEach { size ->
                SelectableOptionChip(
                    label = size.labelPt,
                    selected = settings.subtitleSize == size,
                    onClick = { onUpdate(settings.copy(subtitleSize = size)) },
                    tag = "sub_size_${size.name.lowercase()}",
                )
            }
        }

        Text(
            text = "Cor do Texto",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = cs.onSurface,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SubtitleColorPref.entries.forEach { col ->
                SelectableOptionChip(
                    label = col.labelPt,
                    selected = settings.subtitleColor == col,
                    onClick = { onUpdate(settings.copy(subtitleColor = col)) },
                    tag = "sub_color_${col.name.lowercase()}",
                )
            }
        }

        Text(
            text = "Fundo da Legenda",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = cs.onSurface,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SubtitleBgPref.entries.forEach { bg ->
                SelectableOptionChip(
                    label = bg.labelPt,
                    selected = settings.subtitleBackground == bg,
                    onClick = { onUpdate(settings.copy(subtitleBackground = bg)) },
                    tag = "sub_bg_${bg.name.lowercase()}",
                )
            }
        }
    }
}

@Composable
fun NetworkStorageSettingsSection(
    settings: PlayerAdvancedSettings,
    useCorsProxy: Boolean,
    corsProxyPrefix: String,
    storageBreakdown: StorageBreakdown,
    cacheClearMessage: String?,
    onUpdateSettings: (PlayerAdvancedSettings) -> Unit,
    onUpdateCorsProxy: (Boolean, String) -> Unit,
    onClearCache: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme
    var proxyInput by remember(corsProxyPrefix) { mutableStateOf(corsProxyPrefix) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderRow(icon = Icons.Rounded.Public, title = "Internet e Armazenamento")

        SettingsToggleCard(
            title = "Baixar Apenas no Wi-Fi",
            subtitle = "Pausa downloads automáticos em redes móveis 4G/5G.",
            checked = settings.wifiOnlyDownloads,
            onCheckedChange = { onUpdateSettings(settings.copy(wifiOnlyDownloads = it)) },
            tag = "toggle_wifi_only",
        )
        SettingsToggleCard(
            title = "Modo Economia de Dados",
            subtitle = "Limita a taxa máxima de bits em dados móveis para evitar consumo excessivo.",
            checked = settings.dataSaverMode,
            onCheckedChange = { onUpdateSettings(settings.copy(dataSaverMode = it)) },
            tag = "toggle_data_saver",
        )

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = cs.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, cs.outlineVariant, RoundedCornerShape(14.dp)),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Uso de Armazenamento do Aplicativo",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface,
                )
                Text(
                    text = "Cache temporário (catálogos, capas e P2P): ${formatHumanSize(storageBreakdown.cacheBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
                Text(
                    text = "Vídeos baixados offline: ${formatHumanSize(storageBreakdown.offlineDownloadsBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
                if (!cacheClearMessage.isNullOrBlank()) {
                    Text(
                        text = cacheClearMessage,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = EmeraldActive,
                    )
                }
                OutlinedButton(
                    onClick = onClearCache,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, cs.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("clear_temp_cache_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CleaningServices,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Limpar Cache Temporário",
                        color = cs.onSurface,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = cs.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    1.dp,
                    if (useCorsProxy) cs.primary else cs.outlineVariant,
                    RoundedCornerShape(14.dp),
                ),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.settingsCorsToggle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface,
                        )
                        Text(
                            text = strings.settingsCorsDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = useCorsProxy,
                        onCheckedChange = { onUpdateCorsProxy(it, proxyInput) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = EmeraldActive,
                        ),
                        modifier = Modifier.testTag("cors_proxy_switch"),
                    )
                }
                if (useCorsProxy) {
                    StyledSingleLineField(
                        value = proxyInput,
                        onValueChange = {
                            proxyInput = it
                            onUpdateCorsProxy(true, it)
                        },
                        placeholder = strings.settingsCorsUrlPlaceholder,
                        tag = "cors_proxy_url_input",
                    )
                }
            }
        }
    }
}

@Composable
fun ParentalControlSettingsSection(
    settings: PlayerAdvancedSettings,
    onUpdateSettings: (PlayerAdvancedSettings) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var pinDraft by remember { mutableStateOf("") }
    var pinMessage by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderRow(icon = Icons.Rounded.Security, title = "Controle Parental (PIN)")

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = cs.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, cs.outlineVariant, RoundedCornerShape(14.dp)),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (settings.isParentalPinEnabled) EmeraldActive else cs.onSurfaceVariant,
                    )
                    Text(
                        text = if (settings.isParentalPinEnabled) {
                            "PIN de 4 dígitos ativo ✓"
                        } else {
                            "Nenhum PIN configurado"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                    )
                }

                StyledSingleLineField(
                    value = pinDraft,
                    onValueChange = { raw ->
                        pinDraft = raw.filter { it.isDigit() }.take(4)
                        pinMessage = null
                    },
                    placeholder = "Digite um PIN numérico de 4 dígitos",
                    keyboardType = KeyboardType.NumberPassword,
                    password = true,
                    tag = "parental_pin_config_input",
                )

                pinMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldActive,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (pinDraft.length == 4) {
                                onUpdateSettings(settings.copy(parentalPin = pinDraft))
                                pinDraft = ""
                                pinMessage = "PIN salvo com sucesso."
                            } else {
                                pinMessage = "Informe exatamente 4 números."
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.primary,
                            contentColor = cs.onPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("save_parental_pin_button"),
                    ) {
                        Text(if (settings.isParentalPinEnabled) "Alterar PIN" else "Definir PIN")
                    }

                    if (settings.isParentalPinEnabled) {
                        OutlinedButton(
                            onClick = {
                                onUpdateSettings(
                                    settings.copy(
                                        parentalPin = null,
                                        lockAdultContent = false,
                                        lockAddonManager = false,
                                    )
                                )
                                pinDraft = ""
                                pinMessage = "PIN removido."
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("remove_parental_pin_button"),
                        ) {
                            Text("Remover", color = cs.error)
                        }
                    }
                }
            }
        }

        SettingsToggleCard(
            title = "Ocultar Catálogos / Conteúdo +18",
            subtitle = "Filtra automaticamente títulos adultos nos catálogos e na busca.",
            checked = settings.lockAdultContent,
            enabled = settings.isParentalPinEnabled,
            onCheckedChange = { onUpdateSettings(settings.copy(lockAdultContent = it)) },
            tag = "toggle_lock_adult",
        )
        SettingsToggleCard(
            title = "Travar Gerenciador de Addons com PIN",
            subtitle = "Solicita o PIN antes de abrir ou modificar addons.",
            checked = settings.lockAddonManager,
            enabled = settings.isParentalPinEnabled,
            onCheckedChange = { onUpdateSettings(settings.copy(lockAddonManager = it)) },
            tag = "toggle_lock_addons",
        )
    }
}

@Composable
fun BackupUpdateSettingsSection(
    backupStatusMessage: String?,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderRow(icon = Icons.Rounded.Backup, title = "Backup Local (.json)")

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = cs.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, cs.outlineVariant, RoundedCornerShape(14.dp)),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Backup Portátil de Addons e Perfis",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface,
                )
                Text(
                    text = "Salve seus addons, perfis, favoritos e ajustes em um arquivo portátil ou restaure em outro aparelho.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
                if (!backupStatusMessage.isNullOrBlank()) {
                    Text(
                        text = backupStatusMessage,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = EmeraldActive,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onExportBackup,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("export_backup_button"),
                    ) {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Exportar JSON", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onImportBackup,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("import_backup_button"),
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Importar JSON", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun GitHubAppUpdatesSection(
    githubVersionUrl: String,
    updateState: GitHubUpdateState,
    onUrlChanged: (String) -> Unit,
    onCheckUpdates: (String) -> Unit,
    onOpenUpdateModal: () -> Unit,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var urlInput by remember { mutableStateOf(githubVersionUrl) }
    androidx.compose.runtime.LaunchedEffect(githubVersionUrl) {
        if (urlInput.isBlank() && githubVersionUrl.isNotBlank()) {
            urlInput = githubVersionUrl
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderRow(
            icon = Icons.Rounded.SystemUpdate,
            title = "🔄 Atualizações do Aplicativo (GitHub)",
        )

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = cs.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, cs.primary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .testTag("github_updates_section"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Versão Atual: ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                        modifier = Modifier.testTag("current_app_version_text"),
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = cs.primaryContainer,
                    ) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                Text(
                    text = "Link Raw do versao.json no GitHub (salvo automaticamente):",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                )

                StyledSingleLineField(
                    value = urlInput,
                    onValueChange = { updated ->
                        urlInput = updated
                        onUrlChanged(updated)
                    },
                    placeholder = DEFAULT_GITHUB_VERSION_JSON_URL,
                    keyboardType = KeyboardType.Uri,
                    tag = "github_repo_input",
                )

                when (updateState) {
                    GitHubUpdateState.Idle -> Unit
                    GitHubUpdateState.Checking -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text(
                                text = "Buscando versao.json sem cache...",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }
                    is GitHubUpdateState.UpToDate -> {
                        Text(
                            text = "Você já está na versão mais recente (${updateState.versionName}) ✓",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = EmeraldActive,
                        )
                    }
                    is GitHubUpdateState.UpdateAvailable -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Nova versão disponível: ${updateState.latestVersion} (atual ${updateState.currentVersion})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.primary,
                            )
                            if (updateState.releaseNotes.isNotBlank()) {
                                Text(
                                    text = updateState.releaseNotes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 3,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = onOpenUpdateModal,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("open_update_notes_modal_button"),
                                ) {
                                    Text("Ver Novidades", maxLines = 1)
                                }
                                Button(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, updateState.releaseUrl.toUri()))
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("inline_download_github_button"),
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Baixar no GitHub", maxLines = 1)
                                }
                            }
                        }
                    }
                    is GitHubUpdateState.Error -> {
                        Text(
                            text = updateState.message,
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.error,
                        )
                    }
                }

                Button(
                    onClick = { onCheckUpdates(urlInput) },
                    enabled = updateState !is GitHubUpdateState.Checking,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("check_github_updates_button"),
                ) {
                    Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Verificar Atualizações no GitHub", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun GitHubUpdateAvailableDialog(
    update: GitHubUpdateState.UpdateAvailable,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = cs.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 480.dp)
                .border(1.dp, cs.primary.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                .testTag("github_update_modal"),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NewReleases,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(26.dp),
                        )
                        Column {
                            Text(
                                text = "Atualização Disponível!",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface,
                            )
                            Text(
                                text = "Versão ${update.latestVersion} (atual ${update.currentVersion})",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.primary,
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_github_update_modal_button"),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = cs.onSurface)
                    }
                }

                HorizontalDivider(color = cs.outlineVariant)

                Text(
                    text = "Notas da versão:",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface,
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, cs.outlineVariant, RoundedCornerShape(12.dp)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                    ) {
                        Text(
                            text = update.releaseNotes.ifBlank {
                                "Nova versão ${update.latestVersion} disponível para download no GitHub."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurface,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dismiss_github_update_modal_button"),
                    ) {
                        Text("Depois")
                    }
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, update.releaseUrl.toUri()))
                            }
                            onDismiss()
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.primary,
                            contentColor = cs.onPrimary,
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("github_download_update_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Baixar no GitHub", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
) {
    val cs = MaterialTheme.colorScheme
    val isTvMode = LocalIsTvMode.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = cs.primary,
            modifier = Modifier.size(if (isTvMode) 18.dp else 20.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = if (isTvMode) 13.sp else 15.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = cs.onSurface,
        )
    }
}

@Composable
private fun SettingsToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
    enabled: Boolean = true,
) {
    val cs = MaterialTheme.colorScheme
    val isTvMode = LocalIsTvMode.current
    val shape = RoundedCornerShape(if (isTvMode) 11.dp else 14.dp)
    Surface(
        onClick = { if (enabled) onCheckedChange(!checked) },
        enabled = enabled,
        shape = shape,
        color = cs.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusHighlight(shape = shape, focusedScale = 1.03f)
            .border(1.dp, if (checked) cs.primary.copy(alpha = 0.65f) else cs.outlineVariant, shape),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (isTvMode) 12.dp else 14.dp,
                vertical = if (isTvMode) 8.dp else 12.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = if (enabled) cs.onSurface else cs.onSurfaceVariant,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = if (isTvMode) 11.sp else 12.sp,
                    ),
                    color = cs.onSurfaceVariant,
                )
            }
            Switch(
                checked = checked,
                enabled = enabled,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = EmeraldActive,
                ),
                modifier = Modifier.testTag(tag),
            )
        }
    }
}

@Composable
private fun SelectableOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
) {
    val cs = MaterialTheme.colorScheme
    val isTvMode = LocalIsTvMode.current
    val shape = RoundedCornerShape(9.dp)
    Box(
        modifier = Modifier
            .tvFocusHighlight(shape = shape, focusedScale = 1.05f)
            .then(if (isTvMode) Modifier else Modifier.minimumInteractiveComponentSize())
            .clip(shape)
            .background(if (selected) cs.primary else cs.surfaceVariant)
            .border(1.dp, if (selected) cs.primary else cs.outlineVariant, shape)
            .clickable(onClick = onClick)
            .padding(
                horizontal = if (isTvMode) 12.dp else 14.dp,
                vertical = if (isTvMode) 7.dp else 10.dp,
            )
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = if (isTvMode) 12.sp else 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) cs.onPrimary else cs.onSurface,
        )
    }
}

@Composable
private fun StyledSingleLineField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    tag: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    password: Boolean = false,
) {
    val cs = MaterialTheme.colorScheme
    val isTvMode = LocalIsTvMode.current
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (isTvMode) 40.dp else 48.dp)
            .tvFocusHighlight(shape = shape, focusedScale = 1.02f)
            .clip(shape)
            .background(cs.surfaceVariant)
            .border(1.dp, cs.outline, shape)
            .padding(horizontal = 12.dp, vertical = if (isTvMode) 8.dp else 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = if (isTvMode) 12.sp else 12.sp),
                color = cs.onSurfaceVariant,
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            visualTransformation = if (password) {
                PasswordVisualTransformation()
            } else {
                androidx.compose.ui.text.input.VisualTransformation.None
            },
            textStyle = MaterialTheme.typography.bodySmall.copy(
                fontSize = if (isTvMode) 13.sp else 12.sp,
                color = cs.onSurface,
            ),
            cursorBrush = SolidColor(cs.primary),
            modifier = Modifier.fillMaxWidth().testTag(tag),
        )
    }
}
