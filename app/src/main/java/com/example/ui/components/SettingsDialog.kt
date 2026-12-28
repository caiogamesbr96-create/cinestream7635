package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.automirrored.rounded.Logout
import com.example.BuildConfig
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import com.example.data.model.DEFAULT_GITHUB_VERSION_JSON_URL
import com.example.data.model.DeviceInterfaceMode
import com.example.data.model.GitHubUpdateState
import com.example.data.model.PlayerAdvancedSettings
import com.example.data.model.StorageBreakdown
import com.example.data.model.THEME_PRESETS
import com.example.data.model.ThemePreferences
import com.example.data.model.TvUiZoomLevel
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.ErrorRed
import androidx.compose.ui.focus.focusRequester
import com.example.ui.util.LocalIsTvLiteMode
import com.example.ui.util.LocalIsTvMode
import com.example.ui.util.rememberTvAutoFocus
import com.example.ui.util.resolveIsTvMode
import com.example.ui.util.tvFocusHighlight
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.roundToInt

private val HEX_COLOR_REGEX = Regex("^#[0-9A-F]{6}$")

private enum class SettingsCategoryTab(val label: String) {
    VISUAL("Visual e Idioma"),
    PLAYBACK("Reprodução"),
    SUBTITLES("Legendas"),
    NETWORK("Rede e Cache"),
    PARENTAL("Parental"),
    ACCOUNT_BACKUP("Conta e Backup"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsDialog(
    themePrefs: ThemePreferences,
    language: AppLanguage,
    useCorsProxy: Boolean,
    corsProxyPrefix: String,
    isGuestMode: Boolean,
    isPairedTvMode: Boolean = false,
    accountEmail: String?,
    activeProfileName: String,
    isSyncingCloud: Boolean,
    isCloudSynced: Boolean = false,
    cloudSyncMessage: String?,
    advancedSettings: PlayerAdvancedSettings = PlayerAdvancedSettings(),
    isHardwareTv: Boolean = false,
    storageBreakdown: StorageBreakdown = StorageBreakdown(),
    cacheClearMessage: String? = null,
    backupStatusMessage: String? = null,
    githubRepoSlug: String = DEFAULT_GITHUB_VERSION_JSON_URL,
    githubUpdateState: GitHubUpdateState = GitHubUpdateState.Idle,
    onConnectGoogle: () -> Unit,
    onOpenConnectTv: () -> Unit = {},
    onSyncNow: () -> Unit,
    onSwitchProfile: () -> Unit,
    onSignOutOrSwitchAccount: () -> Unit,
    onUpdateTheme: (ThemePreferences) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onUpdateCorsProxy: (enabled: Boolean, prefix: String) -> Unit,
    onUpdateAdvancedSettings: (PlayerAdvancedSettings) -> Unit = {},
    onClearTemporaryCache: () -> Unit = {},
    onExportBackupJson: () -> String = { "{}" },
    onImportBackupJson: (String) -> Unit = {},
    onGitHubUrlChanged: (String) -> Unit = {},
    onCheckGitHubUpdates: (String) -> Unit = {},
    onOpenGitHubUpdateModal: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    var editingTarget by remember { mutableIntStateOf(0) } // 0 = Accent, 1 = Background
    var selectedTab by remember { mutableStateOf(SettingsCategoryTab.VISUAL) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val payload = onExportBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(payload.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                }
                if (!text.isNullOrBlank()) {
                    onImportBackupJson(text)
                }
            }
        }
    }

    val isTvMode = LocalIsTvMode.current
    val isLiteMode = LocalIsTvLiteMode.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(if (isTvMode) 18.dp else 22.dp),
            color = if (isLiteMode) Color(0xFF0F172A) else cs.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isTvMode) 24.dp else 16.dp,
                    vertical = if (isTvMode) 20.dp else 20.dp,
                )
                .widthIn(max = if (isTvMode) 960.dp else 580.dp)
                .fillMaxHeight(if (isTvMode) 0.88f else 0.90f)
                .border(1.dp, if (isLiteMode) Color(0xFF1E293B) else cs.outlineVariant, RoundedCornerShape(if (isTvMode) 18.dp else 22.dp))
                .navigationBarsPadding(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = if (isTvMode) 18.dp else 20.dp,
                            end = 8.dp,
                            top = if (isTvMode) 10.dp else 16.dp,
                            bottom = if (isTvMode) 10.dp else 12.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isTvMode) 32.dp else 40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(cs.surfaceVariant)
                                .border(1.dp, cs.outline, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(if (isTvMode) 18.dp else 22.dp),
                            )
                        }
                        Column {
                            Text(
                                text = strings.settingsTitle,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = if (isTvMode) 16.sp else 18.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = cs.onSurface,
                            )
                            Text(
                                text = "CineStream v${BuildConfig.VERSION_NAME} • ${strings.settingsSubtitle}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = if (isTvMode) 11.sp else 12.sp,
                                ),
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .tvFocusHighlight(shape = CircleShape, filledGlow = true)
                            .testTag("close_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.close,
                            tint = cs.onSurface,
                            modifier = Modifier.size(if (isTvMode) 18.dp else 24.dp),
                        )
                    }
                }

                HorizontalDivider(color = cs.outlineVariant)

                val bodyContent: @Composable () -> Unit = {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(if (isTvMode) 16.dp else 20.dp),
                        verticalArrangement = Arrangement.spacedBy(if (isTvMode) 12.dp else 16.dp),
                    ) {
                        when (selectedTab) {
                        SettingsCategoryTab.VISUAL -> {
                            // Hybrid Interface Mode selector (Auto / Mobile Touch / Smart TV Remote)
                            val effectiveTvMode = resolveIsTvMode(advancedSettings.interfaceMode, isHardwareTv)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = if (effectiveTvMode) Icons.Rounded.Tv else Icons.Rounded.Smartphone,
                                    contentDescription = null,
                                    tint = cs.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = "Modo de Interface",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSurface,
                                )
                            }

                            Text(
                                text = "Ativo agora: " + if (effectiveTvMode) {
                                    "Smart TV (Controle Remoto)"
                                } else {
                                    "Celular (Toque)"
                                } + if (isHardwareTv) " • TV detectada" else "",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.primary,
                            )

                            val settingsEntryFocus = rememberTvAutoFocus(triggerKey = "settings_dialog_open")
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                DeviceInterfaceMode.entries.forEach { mode ->
                                    val selected = advancedSettings.interfaceMode == mode
                                    val modeIcon = when (mode) {
                                        DeviceInterfaceMode.AUTO -> Icons.Rounded.AutoAwesome
                                        DeviceInterfaceMode.MOBILE -> Icons.Rounded.Smartphone
                                        DeviceInterfaceMode.TV -> Icons.Rounded.Tv
                                    }
                                    Surface(
                                        onClick = {
                                            onUpdateAdvancedSettings(advancedSettings.copy(interfaceMode = mode))
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) cs.primaryContainer else cs.surfaceVariant,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(if (selected) Modifier.focusRequester(settingsEntryFocus) else Modifier)
                                            .tvFocusHighlight(shape = RoundedCornerShape(12.dp), focusedScale = 1.03f)
                                            .border(
                                                width = if (selected) 1.5.dp else 1.dp,
                                                color = if (selected) cs.primary else cs.outlineVariant,
                                                shape = RoundedCornerShape(12.dp),
                                            )
                                            .testTag("interface_mode_${mode.name.lowercase()}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            Icon(
                                                imageVector = modeIcon,
                                                contentDescription = mode.labelPt,
                                                tint = if (selected) cs.primary else cs.onSurfaceVariant,
                                                modifier = Modifier.size(22.dp),
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = mode.labelPt,
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                                    ),
                                                    color = cs.onSurface,
                                                )
                                                Text(
                                                    text = mode.descriptionPt,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontSize = if (isTvMode) 11.sp else 12.sp,
                                                    ),
                                                    color = cs.onSurfaceVariant,
                                                )
                                            }
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = "Selecionado",
                                                    tint = cs.primary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = cs.outlineVariant)

                            // Quick TV UI Zoom Selector (70% | 80% | 90% | 100%)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tv,
                                    contentDescription = null,
                                    tint = cs.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Tamanho da Interface (Zoom TV)",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = if (isTvMode) 13.sp else 15.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = cs.onSurface,
                                )
                            }
                            Text(
                                text = "Ajuste fino de escala na Smart TV (padrão recomendado: 80%).",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = if (isTvMode) 11.sp else 12.sp,
                                ),
                                color = cs.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TvUiZoomLevel.entries.forEach { zoomOption ->
                                    val selected = advancedSettings.tvUiZoom == zoomOption
                                    Surface(
                                        onClick = {
                                            onUpdateAdvancedSettings(advancedSettings.copy(tvUiZoom = zoomOption))
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) cs.primary else cs.surfaceVariant,
                                        modifier = Modifier
                                            .weight(1f)
                                            .tvFocusHighlight(
                                                shape = RoundedCornerShape(10.dp),
                                                focusedScale = 1.05f,
                                            )
                                            .border(
                                                width = if (selected) 1.5.dp else 1.dp,
                                                color = if (selected) cs.primary else cs.outlineVariant,
                                                shape = RoundedCornerShape(10.dp),
                                            )
                                            .testTag("tv_zoom_option_${zoomOption.label.removeSuffix("%")}"),
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(
                                                horizontal = 8.dp,
                                                vertical = if (isTvMode) 8.dp else 12.dp,
                                            ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = zoomOption.label,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontSize = 13.sp,
                                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                ),
                                                color = if (selected) cs.onPrimary else cs.onSurface,
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = cs.outlineVariant)

                            val isTvLiteEnabled = advancedSettings.effectiveLiteMode(effectiveTvMode)
                            Surface(
                                onClick = {
                                    onUpdateAdvancedSettings(
                                        advancedSettings.copy(tvLowRamLiteMode = !isTvLiteEnabled)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isTvLiteEnabled) {
                                    if (isLiteMode) Color(0xFF1E293B) else cs.primaryContainer
                                } else {
                                    cs.surfaceVariant
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tvFocusHighlight(
                                        shape = RoundedCornerShape(12.dp),
                                        focusedScale = 1.03f,
                                        onOkAction = {
                                            onUpdateAdvancedSettings(
                                                advancedSettings.copy(tvLowRamLiteMode = !isTvLiteEnabled)
                                            )
                                        },
                                    )
                                    .border(
                                        width = if (isTvLiteEnabled) 1.5.dp else 1.dp,
                                        color = if (isTvLiteEnabled) cs.primary else cs.outlineVariant,
                                        shape = RoundedCornerShape(12.dp),
                                    )
                                    .testTag("tv_low_ram_lite_card"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bolt,
                                        contentDescription = null,
                                        tint = if (isTvLiteEnabled) cs.primary else cs.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "⚡ Modo TV Box Antiga / Fraca (Ativado por padrão na TV)",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontSize = if (isTvMode) 13.sp else 14.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = cs.onSurface,
                                        )
                                        Text(
                                            text = "Remove transparências, sombras e animações pesadas, usa capas leves e limita fileiras a 12 itens para 1GB/2GB RAM.",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontSize = if (isTvMode) 11.sp else 12.sp,
                                            ),
                                            color = cs.onSurfaceVariant,
                                        )
                                    }
                                    Switch(
                                        checked = isTvLiteEnabled,
                                        onCheckedChange = { checked ->
                                            onUpdateAdvancedSettings(
                                                advancedSettings.copy(tvLowRamLiteMode = checked)
                                            )
                                        },
                                        colors = SwitchDefaults.colors(checkedTrackColor = cs.primary),
                                        modifier = Modifier.testTag("tv_low_ram_lite_switch"),
                                    )
                                }
                            }

                            HorizontalDivider(color = cs.outlineVariant)

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Language,
                                    contentDescription = null,
                                    tint = cs.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = strings.settingsLanguageSection,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSurface,
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AppLanguage.entries.forEach { langOption ->
                                    val selected = langOption == language
                                    Surface(
                                        onClick = { onSelectLanguage(langOption) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) cs.primaryContainer else cs.surfaceVariant,
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .border(
                                                1.dp,
                                                if (selected) cs.primary else cs.outlineVariant,
                                                RoundedCornerShape(12.dp),
                                            )
                                            .testTag("lang_option_${langOption.code}"),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(text = langOption.flag, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                text = when (langOption) {
                                                    AppLanguage.PT_BR -> "Português"
                                                    AppLanguage.EN -> "English"
                                                    AppLanguage.ES -> "Español"
                                                },
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (selected) cs.onSurface else cs.onSurfaceVariant,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = cs.outlineVariant)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Palette,
                                        contentDescription = null,
                                        tint = cs.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = strings.settingsAppearanceSection,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = cs.onSurface,
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onUpdateTheme(ThemePreferences()) },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("reset_theme_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RestartAlt,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = strings.settingsResetTheme,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(cs.surfaceVariant)
                                    .border(1.dp, cs.outlineVariant, RoundedCornerShape(12.dp))
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                ModeTogglePill(
                                    label = strings.settingsDarkMode,
                                    icon = Icons.Rounded.DarkMode,
                                    selected = themePrefs.isDarkMode,
                                    onClick = {
                                        if (!themePrefs.isDarkMode) {
                                            onUpdateTheme(
                                                themePrefs.copy(
                                                    isDarkMode = true,
                                                    backgroundColorArgb = ThemePreferences.DEFAULT_DARK_BG,
                                                )
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1f).testTag("mode_dark_button"),
                                )
                                ModeTogglePill(
                                    label = strings.settingsLightMode,
                                    icon = Icons.Rounded.LightMode,
                                    selected = !themePrefs.isDarkMode,
                                    onClick = {
                                        if (themePrefs.isDarkMode) {
                                            onUpdateTheme(
                                                themePrefs.copy(
                                                    isDarkMode = false,
                                                    backgroundColorArgb = ThemePreferences.DEFAULT_LIGHT_BG,
                                                )
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1f).testTag("mode_light_button"),
                                )
                            }

                            Text(
                                text = strings.settingsPresets,
                                style = MaterialTheme.typography.labelLarge,
                                color = cs.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                THEME_PRESETS.forEach { preset ->
                                    val isSelected = themePrefs.accentColorArgb == preset.accentArgb
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(Color(preset.accentArgb.toInt()))
                                            .border(
                                                width = if (isSelected) 3.dp else 1.dp,
                                                color = if (isSelected) cs.onSurface else cs.outlineVariant,
                                                shape = CircleShape,
                                            )
                                            .clickable {
                                                onUpdateTheme(
                                                    themePrefs.copy(
                                                        accentColorArgb = preset.accentArgb,
                                                        backgroundColorArgb = if (themePrefs.isDarkMode) {
                                                            preset.darkBgArgb
                                                        } else {
                                                            preset.lightBgArgb
                                                        },
                                                    )
                                                )
                                            }
                                            .testTag("theme_preset_${preset.id}"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = preset.name,
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ColorTargetCard(
                                    label = strings.settingsAccentColor,
                                    color = Color(themePrefs.accentColorArgb.toInt()),
                                    selected = editingTarget == 0,
                                    onClick = { editingTarget = 0 },
                                    modifier = Modifier.weight(1f).testTag("pick_accent_target"),
                                )
                                ColorTargetCard(
                                    label = strings.settingsBackgroundColor,
                                    color = Color(themePrefs.backgroundColorArgb.toInt()),
                                    selected = editingTarget == 1,
                                    onClick = { editingTarget = 1 },
                                    modifier = Modifier.weight(1f).testTag("pick_bg_target"),
                                )
                            }

                            val activeArgb = if (editingTarget == 0) {
                                themePrefs.accentColorArgb
                            } else {
                                themePrefs.backgroundColorArgb
                            }
                            FreeColorPicker(
                                colorArgb = activeArgb,
                                onColorChanged = { newArgb ->
                                    val updated = if (editingTarget == 0) {
                                        themePrefs.copy(accentColorArgb = newArgb)
                                    } else {
                                        themePrefs.copy(backgroundColorArgb = newArgb)
                                    }
                                    onUpdateTheme(updated)
                                },
                            )
                        }

                        SettingsCategoryTab.PLAYBACK -> {
                            PlaybackSettingsSection(
                                settings = advancedSettings,
                                onUpdate = onUpdateAdvancedSettings,
                            )
                        }

                        SettingsCategoryTab.SUBTITLES -> {
                            SubtitleSettingsSection(
                                settings = advancedSettings,
                                onUpdate = onUpdateAdvancedSettings,
                            )
                        }

                        SettingsCategoryTab.NETWORK -> {
                            NetworkStorageSettingsSection(
                                settings = advancedSettings,
                                useCorsProxy = useCorsProxy,
                                corsProxyPrefix = corsProxyPrefix,
                                storageBreakdown = storageBreakdown,
                                cacheClearMessage = cacheClearMessage,
                                onUpdateSettings = onUpdateAdvancedSettings,
                                onUpdateCorsProxy = onUpdateCorsProxy,
                                onClearCache = onClearTemporaryCache,
                            )
                        }

                        SettingsCategoryTab.PARENTAL -> {
                            ParentalControlSettingsSection(
                                settings = advancedSettings,
                                onUpdateSettings = onUpdateAdvancedSettings,
                            )
                        }

                        SettingsCategoryTab.ACCOUNT_BACKUP -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    tint = cs.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = "Conta e Nuvem",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSurface,
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = cs.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        1.dp,
                                        if (isGuestMode) AmberWarning.copy(alpha = 0.65f) else EmeraldActive.copy(alpha = 0.55f),
                                        RoundedCornerShape(14.dp),
                                    ),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = when {
                                                isPairedTvMode -> Icons.Rounded.Tv
                                                isGuestMode -> Icons.Rounded.CloudOff
                                                else -> Icons.Rounded.CloudDone
                                            },
                                            contentDescription = null,
                                            tint = if (isGuestMode) cs.tertiary else EmeraldActive,
                                            modifier = Modifier.size(22.dp),
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = when {
                                                    isPairedTvMode -> "TV Pareada • ${accountEmail ?: "Conta Google"}"
                                                    isGuestMode -> "Modo Convidado (Local)"
                                                    else -> accountEmail ?: "Conta Google Conectada"
                                                },
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = cs.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "Perfil ativo: $activeProfileName",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = cs.onSurfaceVariant,
                                            )
                                        }
                                    }

                                    if (!isGuestMode) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (isSyncingCloud) AmberWarning.copy(alpha = 0.14f)
                                                    else if (isCloudSynced) EmeraldActive.copy(alpha = 0.14f)
                                                    else cs.surfaceVariant
                                                )
                                                .border(
                                                    1.dp,
                                                    if (isSyncingCloud) AmberWarning.copy(alpha = 0.55f)
                                                    else if (isCloudSynced) EmeraldActive.copy(alpha = 0.55f)
                                                    else cs.outlineVariant,
                                                    RoundedCornerShape(10.dp),
                                                )
                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                                .testTag("settings_cloud_status_badge"),
                                        ) {
                                            Text(
                                                text = when {
                                                    isSyncingCloud -> "🟡 Sincronizando alterações na nuvem..."
                                                    isCloudSynced -> "🟢 Sincronizado na Nuvem"
                                                    else -> "🟢 Sincronizado na Nuvem"
                                                },
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = cs.onSurface,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }

                                    if (!cloudSyncMessage.isNullOrBlank()) {
                                        Text(
                                            text = cloudSyncMessage,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isGuestMode) cs.tertiary else EmeraldActive,
                                        )
                                    }

                                    if (isGuestMode) {
                                        Button(
                                            onClick = onConnectGoogle,
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = AmberWarning,
                                                contentColor = Color(0xFF111827),
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                                                .testTag("settings_connect_google_button"),
                                        ) {
                                            GoogleGLogo(size = 18.dp)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Conectar Conta Google e Salvar Dados", fontWeight = FontWeight.Bold)
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = onSyncNow,
                                            enabled = !isSyncingCloud,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                                                .testTag("settings_sync_now_button"),
                                        ) {
                                            if (isSyncingCloud) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                            } else {
                                                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (isSyncingCloud) "Sincronizando..." else "Forçar Sincronização Agora",
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }

                                    if (!isPairedTvMode) {
                                        Button(
                                            onClick = onOpenConnectTv,
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = cs.primary,
                                                contentColor = cs.onPrimary,
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                                                .testTag("settings_connect_tv_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Tv,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Conectar uma Smart TV", fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        OutlinedButton(
                                            onClick = onSwitchProfile,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("settings_switch_profile_button"),
                                        ) {
                                            Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Trocar Perfil", maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = onSignOutOrSwitchAccount,
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                contentColor = ErrorRed,
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("settings_sign_out_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Sair / Conta", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = cs.outlineVariant)

                            BackupUpdateSettingsSection(
                                backupStatusMessage = backupStatusMessage,
                                onExportBackup = {
                                    exportLauncher.launch("cinestream_backup_${System.currentTimeMillis()}.json")
                                },
                                onImportBackup = {
                                    importLauncher.launch(arrayOf("application/json", "*/*"))
                                },
                            )
                        }
                    }

                        HorizontalDivider(color = cs.outlineVariant)

                        GitHubAppUpdatesSection(
                            githubVersionUrl = githubRepoSlug,
                            updateState = githubUpdateState,
                            onUrlChanged = onGitHubUrlChanged,
                            onCheckUpdates = onCheckGitHubUpdates,
                            onOpenUpdateModal = onOpenGitHubUpdateModal,
                        )
                    }
                }

                if (isTvMode) {
                    // Two-column compact horizontal layout on Smart TV
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .width(196.dp)
                                .fillMaxHeight()
                                .background(cs.surfaceContainerLow)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SettingsCategoryTab.entries.forEach { tab ->
                                val active = tab == selectedTab
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .tvFocusHighlight(
                                            shape = RoundedCornerShape(10.dp),
                                            focusedScale = 1.04f,
                                            filledGlow = true,
                                        )
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) cs.primary else Color.Transparent)
                                        .border(
                                            1.dp,
                                            if (active) cs.primary else cs.outlineVariant.copy(alpha = 0.45f),
                                            RoundedCornerShape(10.dp),
                                        )
                                        .clickable { selectedTab = tab }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .testTag("settings_tab_${tab.name.lowercase()}"),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 13.sp,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (active) cs.onPrimary else cs.onSurface,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(cs.outlineVariant),
                        )
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            bodyContent()
                        }
                    }
                } else {
                    // Mobile tabbed layout
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SettingsCategoryTab.entries.forEach { tab ->
                            val active = tab == selectedTab
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .background(if (active) cs.primary else cs.surfaceVariant)
                                    .border(
                                        1.dp,
                                        if (active) cs.primary else cs.outlineVariant,
                                        CircleShape,
                                    )
                                    .clickable { selectedTab = tab }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                    .testTag("settings_tab_${tab.name.lowercase()}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) cs.onPrimary else cs.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = cs.outlineVariant)
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        bodyContent()
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeTogglePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) cs.primary else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) cs.onPrimary else cs.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun ColorTargetCard(
    label: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) cs.primaryContainer else cs.surfaceVariant,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) cs.primary else cs.outlineVariant,
                shape = RoundedCornerShape(12.dp),
            ),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(1.dp, cs.outline, CircleShape),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = cs.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun FreeColorPicker(
    colorArgb: Long,
    onColorChanged: (Long) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val initialHsv = remember(colorArgb) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(colorArgb.toInt(), hsv)
        hsv
    }
    var hue by remember(colorArgb) { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember(colorArgb) { mutableFloatStateOf(initialHsv[1]) }
    var value by remember(colorArgb) { mutableFloatStateOf(initialHsv[2]) }
    var hexInput by remember(colorArgb) {
        mutableStateOf(String.format(Locale.US, "#%06X", 0xFFFFFF and colorArgb.toInt()))
    }

    fun emitHsv(h: Float, s: Float, v: Float) {
        hue = h
        sat = s
        value = v
        val argbInt = android.graphics.Color.HSVToColor(floatArrayOf(h, s, v))
        val argbLong = argbInt.toLong() and 0xFFFFFFFFL
        hexInput = String.format(Locale.US, "#%06X", 0xFFFFFF and argbInt)
        onColorChanged(argbLong)
    }

    val currentEmitHsv by rememberUpdatedState(::emitHsv)
    val currentSat by rememberUpdatedState(sat)
    val currentValue by rememberUpdatedState(value)

    val previewColor = Color(colorArgb.toInt())

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, cs.outlineVariant, RoundedCornerShape(14.dp)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Rainbow Hue gradient bar
            val rainbowColors = remember {
                listOf(
                    Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            if (size.width > 0) {
                                val newHue = (offset.x / size.width).coerceIn(0f, 1f) * 360f
                                currentEmitHsv(newHue, currentSat.coerceAtLeast(0.15f), currentValue.coerceAtLeast(0.2f))
                            }
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            if (size.width > 0) {
                                val newHue = (change.position.x / size.width).coerceIn(0f, 1f) * 360f
                                currentEmitHsv(newHue, currentSat.coerceAtLeast(0.15f), currentValue.coerceAtLeast(0.2f))
                            }
                        }
                    },
            ) {
                Canvas(modifier = Modifier.fillMaxWidth().height(34.dp)) {
                    drawRect(brush = Brush.horizontalGradient(rainbowColors))
                    val thumbX = (hue / 360f) * size.width
                    drawCircle(
                        color = Color.White,
                        radius = 12.dp.toPx(),
                        center = Offset(thumbX, size.height / 2f),
                        style = Stroke(width = 3.dp.toPx()),
                    )
                }
            }

            // Saturation & Brightness sliders
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(text = "Saturação", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    Text(text = "${(sat * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = cs.onSurface)
                }
                Slider(
                    value = sat,
                    onValueChange = { emitHsv(hue, it, value) },
                    colors = SliderDefaults.colors(thumbColor = previewColor, activeTrackColor = previewColor),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(text = "Brilho", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    Text(text = "${(value * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = cs.onSurface)
                }
                Slider(
                    value = value,
                    onValueChange = { emitHsv(hue, sat, it) },
                    colors = SliderDefaults.colors(thumbColor = previewColor, activeTrackColor = previewColor),
                )
            }

            // Live swatch + Hex code input
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(previewColor)
                        .border(1.dp, cs.outline, RoundedCornerShape(10.dp)),
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(cs.surfaceVariant)
                        .border(1.dp, cs.outline, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    BasicTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            val clean = raw.uppercase().take(7)
                            hexInput = clean
                            val parsed = if (clean.matches(HEX_COLOR_REGEX)) {
                                runCatching {
                                    android.graphics.Color.parseColor(clean).toLong() and 0xFFFFFFFFL
                                }.getOrNull()
                            } else null
                            if (parsed != null) {
                                onColorChanged(parsed)
                            }
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleSmall.copy(
                            color = cs.onSurface,
                            fontWeight = FontWeight.Bold,
                        ),
                        cursorBrush = SolidColor(cs.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("color_hex_input"),
                    )
                }
                Text(
                    text = "#HEX",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                )
            }
        }
    }
}
