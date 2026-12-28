package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Restore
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Save
import com.example.data.model.AddonConnectionTestState
import com.example.data.model.AddonInstallState
import com.example.data.model.InstalledAddon
import com.example.data.model.RECOMMENDED_OPEN_ADDONS
import com.example.data.model.RecommendedAddon
import com.example.data.model.isFeaturedBrAddon
import com.example.data.model.isFenixFlixAddon
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ErrorRedSoft
import com.example.ui.theme.SkyStream
import com.example.ui.util.LocalIsTvMode
import com.example.ui.util.rememberTvAutoFocus
import com.example.ui.util.tvFocusHighlight

@Composable
fun AddonManagerDialog(
    addons: List<InstalledAddon>,
    installState: AddonInstallState,
    isCinemetaInstalled: Boolean,
    connectionTests: Map<String, AddonConnectionTestState> = emptyMap(),
    onTestAddonConnection: (String) -> Unit = {},
    onInstallAddon: (String) -> Unit,
    onReplaceAddonUrl: (oldUrl: String, newUrl: String) -> Unit,
    onToggleEnabled: (String, Boolean) -> Unit,
    onRemoveAddon: (String) -> Unit,
    onRestoreCinemeta: () -> Unit,
    onClearFeedback: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme
    val isTvMode = LocalIsTvMode.current
    var urlInput by rememberSaveable { mutableStateOf("") }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Installed, 1 = Open Catalog
    var addonEditingUrl by remember { mutableStateOf<InstalledAddon?>(null) }
    val focusManager = LocalFocusManager.current
    val urlFocusRequester = remember { FocusRequester() }
    val installedTabFocus = rememberTvAutoFocus(triggerKey = "addon_manager_open_${selectedTab == 0}", enabled = selectedTab == 0)
    val catalogTabFocus = rememberTvAutoFocus(triggerKey = "addon_manager_open_${selectedTab == 1}", enabled = selectedTab == 1)
    val isInstalling = installState is AddonInstallState.Installing

    LaunchedEffect(installState) {
        if (installState is AddonInstallState.Success) {
            urlInput = ""
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(if (isTvMode) 18.dp else 22.dp),
            color = cs.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isTvMode) 24.dp else 16.dp, vertical = 20.dp)
                .widthIn(max = if (isTvMode) 980.dp else 640.dp)
                .fillMaxHeight(if (isTvMode) 0.92f else 0.90f)
                .border(1.dp, cs.outlineVariant, RoundedCornerShape(if (isTvMode) 18.dp else 22.dp))
                .navigationBarsPadding(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(cs.surfaceVariant)
                                .border(1.dp, cs.outlineVariant, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Extension,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column {
                            Text(
                                text = strings.addonManagerTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = cs.onSurface,
                            )
                            Text(
                                text = strings.addonManagerSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 2,
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .tvFocusHighlight(shape = CircleShape, focusedScale = 1.1f, filledGlow = true)
                            .testTag("close_addon_manager_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.close,
                            tint = cs.onSurface,
                        )
                    }
                }

                HorizontalDivider(color = cs.outlineVariant)

                // Custom manifest URL install section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = strings.addonUrlLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurface,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(12.dp), focusedScale = 1.01f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(cs.surfaceContainerLowest)
                            .border(1.dp, cs.outlineVariant, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (urlInput.isEmpty()) {
                                Text(
                                    text = strings.addonUrlPlaceholder,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = urlInput,
                                onValueChange = {
                                    urlInput = it
                                    if (installState !is AddonInstallState.Idle &&
                                        installState !is AddonInstallState.Installing
                                    ) {
                                        onClearFeedback()
                                    }
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurface),
                                cursorBrush = SolidColor(cs.primary),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Uri,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        focusManager.clearFocus()
                                        onInstallAddon(urlInput)
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(urlFocusRequester)
                                    .testTag("addon_url_input"),
                            )
                        }
                        if (urlInput.isNotEmpty()) {
                            IconButton(
                                onClick = { urlInput = "" },
                                modifier = Modifier
                                    .tvFocusHighlight(shape = CircleShape, focusedScale = 1.1f, filledGlow = true)
                                    .testTag("clear_addon_url_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = strings.clearSearch,
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                onInstallAddon(urlInput)
                            },
                            enabled = !isInstalling,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cs.primary,
                                contentColor = cs.onPrimary,
                                disabledContainerColor = cs.primary.copy(alpha = 0.5f),
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .tvFocusHighlight(shape = RoundedCornerShape(10.dp), focusedScale = 1.04f)
                                .testTag("install_addon_button"),
                        ) {
                            if (isInstalling) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = cs.onPrimary,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.addonValidating,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.installAddon,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }

                        if (!isCinemetaInstalled) {
                            OutlinedButton(
                                onClick = onRestoreCinemeta,
                                enabled = !isInstalling,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, cs.outline),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .tvFocusHighlight(shape = RoundedCornerShape(10.dp), focusedScale = 1.05f)
                                    .testTag("restore_cinemeta_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Restore,
                                    contentDescription = null,
                                    tint = cs.onSurface,
                                    modifier = Modifier.size(17.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Cinemeta",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = cs.onSurface,
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = installState is AddonInstallState.Error ||
                            installState is AddonInstallState.Success
                    ) {
                        when (installState) {
                            is AddonInstallState.Error -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(cs.errorContainer)
                                        .border(1.dp, cs.error.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = cs.error,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = installState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onErrorContainer,
                                    )
                                }
                            }
                            is AddonInstallState.Success -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(EmeraldActive.copy(alpha = 0.16f))
                                        .border(1.dp, EmeraldActive.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = EmeraldActive,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = strings.addonInstalledSuccess(installState.addonName),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurface,
                                    )
                                }
                            }
                            else -> Unit
                        }
                    }
                }

                // Segmented tab bar: Installed | Open Addons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(cs.surfaceContainerLowest)
                        .border(1.dp, cs.outlineVariant, RoundedCornerShape(12.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    AddonSegmentTab(
                        label = "${strings.addonTabInstalled} (${addons.size})",
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(installedTabFocus)
                            .testTag("addon_tab_installed"),
                    )
                    AddonSegmentTab(
                        label = strings.addonTabCatalog,
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(catalogTabFocus)
                            .testTag("addon_tab_catalog"),
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (selectedTab == 0) {
                    if (addons.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Extension,
                                contentDescription = null,
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(40.dp),
                            )
                            Text(
                                text = strings.addonEmptyTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface,
                            )
                            Text(
                                text = strings.addonEmptySubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = { selectedTab = 1 },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = cs.primary,
                                    contentColor = cs.onPrimary,
                                ),
                                modifier = Modifier.tvFocusHighlight(shape = RoundedCornerShape(10.dp), focusedScale = 1.05f),
                            ) {
                                Text(text = strings.addonTabCatalog)
                            }
                        }
                    } else {
                        val addonRows = remember(addons) { addons.chunked(2) }
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            item(key = "active_summary") {
                                Text(
                                    text = strings.addonActiveSummary(
                                        addons.count { it.isEnabled },
                                        addons.size,
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldActive,
                                    modifier = Modifier.padding(bottom = 2.dp),
                                )
                            }
                            if (isTvMode && addons.size > 1) {
                                items(addonRows, key = { row -> row.joinToString("|") { it.manifestUrl } }) { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        rowItems.forEach { addon ->
                                            val testState = connectionTests[addon.manifestUrl.lowercase()]
                                            Box(modifier = Modifier.weight(1f)) {
                                                InstalledAddonCard(
                                                    addon = addon,
                                                    connectionTest = testState,
                                                    onTestConnection = { targetUrl -> onTestAddonConnection(targetUrl) },
                                                    onSaveInlineUrl = { newUrl -> onReplaceAddonUrl(addon.manifestUrl, newUrl) },
                                                    onToggle = { enabled -> onToggleEnabled(addon.manifestUrl, enabled) },
                                                    onRemove = { onRemoveAddon(addon.manifestUrl) },
                                                    onUpdateManifestUrl = { addonEditingUrl = addon },
                                                )
                                            }
                                        }
                                        if (rowItems.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            } else {
                                items(addons, key = { it.manifestUrl }) { addon ->
                                    val testState = connectionTests[addon.manifestUrl.lowercase()]
                                    InstalledAddonCard(
                                        addon = addon,
                                        connectionTest = testState,
                                        onTestConnection = { targetUrl -> onTestAddonConnection(targetUrl) },
                                        onSaveInlineUrl = { newUrl -> onReplaceAddonUrl(addon.manifestUrl, newUrl) },
                                        onToggle = { enabled -> onToggleEnabled(addon.manifestUrl, enabled) },
                                        onRemove = { onRemoveAddon(addon.manifestUrl) },
                                        onUpdateManifestUrl = { addonEditingUrl = addon },
                                    )
                                }
                            }
                        }
                    }
                } else {
                    val recommendedRows = remember { RECOMMENDED_OPEN_ADDONS.chunked(2) }
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item(key = "open_catalog_header") {
                            Text(
                                text = strings.addonOpenCatalogTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface,
                                modifier = Modifier.padding(bottom = 4.dp),
                            )
                        }
                        if (isTvMode) {
                            items(recommendedRows, key = { row -> row.joinToString("|") { it.id } }) { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    rowItems.forEach { item ->
                                        val isAlreadyInstalled = item.manifestUrl != null && addons.any {
                                            it.manifestUrl.equals(item.manifestUrl, ignoreCase = true)
                                        }
                                        Box(modifier = Modifier.weight(1f)) {
                                            RecommendedAddonCard(
                                                item = item,
                                                isInstalled = isAlreadyInstalled,
                                                isInstalling = isInstalling,
                                                onInstallClick = {
                                                    val url = item.manifestUrl
                                                    if (url != null) {
                                                        onInstallAddon(url)
                                                    } else {
                                                        runCatching { urlFocusRequester.requestFocus() }
                                                    }
                                                },
                                            )
                                        }
                                    }
                                    if (rowItems.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        } else {
                            items(RECOMMENDED_OPEN_ADDONS, key = { it.id }) { item ->
                                val isAlreadyInstalled = item.manifestUrl != null && addons.any {
                                    it.manifestUrl.equals(item.manifestUrl, ignoreCase = true)
                                }
                                RecommendedAddonCard(
                                    item = item,
                                    isInstalled = isAlreadyInstalled,
                                    isInstalling = isInstalling,
                                    onInstallClick = {
                                        val url = item.manifestUrl
                                        if (url != null) {
                                            onInstallAddon(url)
                                        } else {
                                            runCatching { urlFocusRequester.requestFocus() }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    addonEditingUrl?.let { targetAddon ->
        UpdateManifestUrlDialog(
            addon = targetAddon,
            isInstalling = isInstalling,
            onSave = { newUrl ->
                onReplaceAddonUrl(targetAddon.manifestUrl, newUrl)
                addonEditingUrl = null
            },
            onDismiss = { addonEditingUrl = null },
        )
    }
}

@Composable
private fun UpdateManifestUrlDialog(
    addon: InstalledAddon,
    isInstalling: Boolean,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var draftUrl by remember(addon.manifestUrl) { mutableStateOf(addon.manifestUrl) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cs.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 480.dp)
                .border(1.dp, AmberWarning.copy(alpha = 0.7f), RoundedCornerShape(18.dp)),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Atualizar URL do Manifesto",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface,
                )
                Text(
                    text = "Cole o novo link manifest.json de ${addon.manifest.name} sem precisar remover e instalar novamente.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
                val inputFocus = rememberTvAutoFocus(triggerKey = addon.manifestUrl)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .tvFocusHighlight(shape = RoundedCornerShape(12.dp), focusedScale = 1.02f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(cs.surfaceContainerLowest)
                        .border(1.dp, cs.outline, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    BasicTextField(
                        value = draftUrl,
                        onValueChange = { draftUrl = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurface),
                        cursorBrush = SolidColor(cs.primary),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Done,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(inputFocus)
                            .testTag("update_manifest_url_input"),
                    )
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
                            .tvFocusHighlight(shape = RoundedCornerShape(10.dp), focusedScale = 1.05f),
                    ) {
                        Text("Cancelar")
                    }
                    Button(
                        onClick = { if (draftUrl.isNotBlank()) onSave(draftUrl.trim()) },
                        enabled = !isInstalling && draftUrl.isNotBlank(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberWarning,
                            contentColor = Color(0xFF111827),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(10.dp), focusColor = AmberWarning, focusedScale = 1.05f)
                            .testTag("save_updated_manifest_url_button"),
                    ) {
                        Text("Atualizar URL", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddonSegmentTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .tvFocusHighlight(shape = RoundedCornerShape(9.dp), focusedScale = 1.04f)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) cs.surfaceContainerHigh else Color.Transparent)
            .border(
                1.dp,
                if (selected) cs.outlineVariant else Color.Transparent,
                RoundedCornerShape(9.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) cs.onSurface else cs.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecommendedAddonCard(
    item: RecommendedAddon,
    isInstalled: Boolean,
    isInstalling: Boolean,
    onInstallClick: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (isInstalled) EmeraldActive.copy(alpha = 0.5f) else cs.outlineVariant,
                RoundedCornerShape(14.dp),
            ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(cs.surfaceContainerLowest)
                        .border(1.dp, cs.outlineVariant, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (item.isCustomPrompt) Icons.Rounded.Link else Icons.Rounded.Extension,
                        contentDescription = null,
                        tint = if (isInstalled) EmeraldActive else cs.primary,
                        modifier = Modifier.size(21.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(cs.surfaceVariant)
                                .border(1.dp, cs.outlineVariant, RoundedCornerShape(5.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = item.badge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.secondary,
                            )
                        }
                    }
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                    item.manifestUrl?.let { url ->
                        Text(
                            text = url,
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    item.tags.forEach { tag ->
                        val chipColor = when (tag) {
                            "stream" -> cs.secondary
                            "subtitles", "meta" -> EmeraldActive
                            else -> cs.onSurface
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(cs.surfaceVariant)
                                .border(1.dp, cs.outlineVariant, CircleShape)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = chipColor,
                            )
                        }
                    }
                }

                when {
                    isInstalled -> {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(EmeraldSoft)
                                .border(1.dp, EmeraldActive.copy(alpha = 0.5f), RoundedCornerShape(9.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldActive,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = strings.addonInstalledBadge,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = EmeraldActive,
                            )
                        }
                    }
                    item.isCustomPrompt -> {
                        OutlinedButton(
                            onClick = onInstallClick,
                            shape = RoundedCornerShape(9.dp),
                            border = BorderStroke(1.dp, cs.outline),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .tvFocusHighlight(shape = RoundedCornerShape(9.dp), focusedScale = 1.05f)
                                .testTag("focus_custom_addon_url_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = null,
                                tint = cs.onSurface,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.addonPasteCustomUrl,
                                color = cs.onSurface,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                    else -> {
                        Button(
                            onClick = onInstallClick,
                            enabled = !isInstalling,
                            shape = RoundedCornerShape(9.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cs.primary,
                                contentColor = cs.onPrimary,
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .tvFocusHighlight(shape = RoundedCornerShape(9.dp), focusedScale = 1.05f)
                                .testTag("one_click_install_${item.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.addonInstallOneClick,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InstalledAddonCard(
    addon: InstalledAddon,
    connectionTest: AddonConnectionTestState?,
    onTestConnection: (String) -> Unit,
    onSaveInlineUrl: (String) -> Unit,
    onToggle: (Boolean) -> Unit,
    onRemove: () -> Unit,
    onUpdateManifestUrl: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme
    val isFeatured = remember(addon) { isFeaturedBrAddon(addon) }
    val isFenix = remember(addon) { isFenixFlixAddon(addon) }
    val isKydra = remember(addon) { com.example.data.model.isKydraWebAddon(addon) }
    val cardTagSlug = when {
        isFenix -> "fenix"
        isKydra -> "kydra"
        else -> "kingcine"
    }
    var inlineUrl by remember(addon.manifestUrl) { mutableStateOf(addon.manifestUrl) }
    val accentColor = when {
        isFenix -> AmberWarning
        isKydra -> EmeraldActive
        else -> SkyStream
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = when {
            isFeatured && addon.isEnabled -> accentColor.copy(alpha = 0.08f)
            addon.isEnabled -> cs.surfaceContainerHigh
            else -> cs.surfaceVariant.copy(alpha = 0.65f)
        },
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isFeatured) 1.5.dp else 1.dp,
                color = when {
                    isFeatured -> accentColor.copy(alpha = 0.85f)
                    addon.isEnabled -> cs.outline.copy(alpha = 0.6f)
                    else -> cs.outlineVariant
                },
                shape = RoundedCornerShape(14.dp),
            ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(cs.surfaceContainerLowest)
                        .border(1.dp, cs.outlineVariant, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!addon.manifest.logo.isNullOrBlank()) {
                        SubcomposeAsyncImage(
                            model = addon.manifest.logo,
                            contentDescription = addon.manifest.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            error = {
                                Icon(
                                    imageVector = Icons.Rounded.Extension,
                                    contentDescription = null,
                                    tint = cs.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                            },
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Extension,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = addon.manifest.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Text(
                            text = "v${addon.manifest.version}",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                        )
                        if (addon.isDefault) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(cs.primary.copy(alpha = 0.2f))
                                    .padding(horizontal = 5.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = strings.addonDefaultBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.primary,
                                )
                            }
                        }
                    }

                    if (addon.manifest.description.isNotBlank()) {
                        Text(
                            text = addon.manifest.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Text(
                        text = addon.manifestUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    val resourceNames = addon.manifest.resources
                        .map { it.name.lowercase() }
                        .distinct()
                        .ifEmpty { if (addon.manifest.catalogs.isNotEmpty()) listOf("catalog") else emptyList() }
                    resourceNames.forEach { res ->
                        val chipColor = when (res) {
                            "stream" -> cs.secondary
                            "meta", "subtitles" -> EmeraldActive
                            else -> cs.onSurface
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(cs.surfaceVariant)
                                .border(1.dp, cs.outlineVariant, CircleShape)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = res,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = chipColor,
                            )
                        }
                    }
                    if (addon.manifest.catalogs.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(cs.surfaceVariant)
                                .border(1.dp, cs.outlineVariant, CircleShape)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = strings.addonCatalogsCount(addon.manifest.catalogs.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = addon.isEnabled,
                        onCheckedChange = onToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = EmeraldActive,
                            uncheckedThumbColor = cs.onSurfaceVariant,
                            uncheckedTrackColor = cs.surfaceContainerLowest,
                            uncheckedBorderColor = cs.outline,
                        ),
                        modifier = Modifier
                            .tvFocusHighlight(shape = CircleShape, focusedScale = 1.08f)
                            .testTag("toggle_addon_${addon.manifest.id}"),
                    )
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier
                            .tvFocusHighlight(shape = CircleShape, focusColor = ErrorRed, focusedScale = 1.1f, filledGlow = true)
                            .testTag("remove_addon_${addon.manifest.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = strings.addonRemove,
                            tint = ErrorRed,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            if (isFeatured) {
                val activeTest = connectionTest
                val isTesting = activeTest?.isTesting == true
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(cs.surfaceContainerLowest)
                        .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "URL do manifesto (manifest.json):",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSurface,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(10.dp), focusedScale = 1.02f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(cs.surface)
                            .border(1.dp, cs.outlineVariant, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        BasicTextField(
                            value = inlineUrl,
                            onValueChange = { inlineUrl = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(color = cs.onSurface),
                            cursorBrush = SolidColor(cs.primary),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (inlineUrl.isNotBlank()) {
                                        onSaveInlineUrl(inlineUrl.trim())
                                    }
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("inline_manifest_input_$cardTagSlug"),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { if (inlineUrl.isNotBlank()) onSaveInlineUrl(inlineUrl.trim()) },
                            enabled = inlineUrl.isNotBlank(),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.8f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = accentColor.copy(alpha = 0.14f),
                                contentColor = cs.onSurface,
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .tvFocusHighlight(shape = RoundedCornerShape(10.dp), focusColor = accentColor, focusedScale = 1.04f)
                                .testTag("save_inline_manifest_$cardTagSlug"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Save,
                                contentDescription = null,
                                tint = cs.onSurface,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Salvar URL",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Button(
                            onClick = { onTestConnection(inlineUrl.trim().ifEmpty { addon.manifestUrl }) },
                            enabled = !isTesting,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cs.primary,
                                contentColor = cs.onPrimary,
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .tvFocusHighlight(shape = RoundedCornerShape(10.dp), focusedScale = 1.04f)
                                .testTag("test_connection_${cardTagSlug}_button"),
                        ) {
                            if (isTesting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = cs.onPrimary,
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Testando...",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.NetworkCheck,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Testar Conexão",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    if (activeTest != null && (activeTest.isTesting || activeTest.baseUrl.isNotBlank() || activeTest.message != null)) {
                        val isOk = activeTest.success == true
                        val isErr = activeTest.success == false
                        val boxBg = when {
                            isOk -> EmeraldActive.copy(alpha = 0.14f)
                            isErr -> ErrorRed.copy(alpha = 0.14f)
                            else -> cs.surfaceVariant
                        }
                        val boxBorder = when {
                            isOk -> EmeraldActive.copy(alpha = 0.55f)
                            isErr -> ErrorRed.copy(alpha = 0.55f)
                            else -> cs.outlineVariant
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(boxBg)
                                .border(1.dp, boxBorder, RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            if (activeTest.baseUrl.isNotBlank()) {
                                Text(
                                    text = "baseUrl: ${activeTest.baseUrl}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = cs.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (activeTest.isTesting) {
                                Text(
                                    text = "Tentando Direto → Proxy 1 (corsproxy.io) → Proxy 2 (allorigins.win)...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                )
                            } else {
                                if (isOk) {
                                    Text(
                                        text = "Rota: ${activeTest.routeUsed ?: "Direto"} • ${activeTest.catalogCount} catálogos • ${activeTest.streamCount} fontes",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = EmeraldActive,
                                    )
                                }
                                activeTest.message?.takeIf { it.isNotBlank() }?.let { msg ->
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isErr) cs.error else cs.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
