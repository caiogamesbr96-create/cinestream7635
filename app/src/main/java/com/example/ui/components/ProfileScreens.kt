package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.MAX_PROFILES
import com.example.data.model.ProfileAvatar
import com.example.data.model.THEME_PRESETS
import com.example.data.model.ThemePreferences
import com.example.data.model.ViewingProfile
import com.example.ui.theme.ErrorRed
import com.example.ui.util.LocalIsTvLiteMode
import com.example.ui.util.LocalIsTvMode
import com.example.ui.util.rememberTvAutoFocus
import com.example.ui.util.tvFocusHighlight

fun profileAvatarIcon(avatar: ProfileAvatar): ImageVector = when (avatar) {
    ProfileAvatar.MOVIE -> Icons.Rounded.Movie
    ProfileAvatar.STAR -> Icons.Rounded.Star
    ProfileAvatar.HEART -> Icons.Rounded.Favorite
    ProfileAvatar.GAME -> Icons.Rounded.SportsEsports
    ProfileAvatar.ROCKET -> Icons.Rounded.RocketLaunch
    ProfileAvatar.MUSIC -> Icons.Rounded.MusicNote
    ProfileAvatar.PETS -> Icons.Rounded.Pets
    ProfileAvatar.PERSON -> Icons.Rounded.Person
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfilePickerScreen(
    profiles: List<ViewingProfile>,
    activeProfileId: String,
    isGuestMode: Boolean,
    accountLabel: String?,
    onSelectProfile: (ViewingProfile) -> Unit,
    onCreateProfile: (name: String, avatarId: String, theme: ThemePreferences) -> Unit,
    onUpdateProfile: (ViewingProfile) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onSwitchAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val isTvMode = LocalIsTvMode.current
    val isLiteMode = LocalIsTvLiteMode.current
    var editMode by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<ViewingProfile?>(null) }
    var isCreating by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (isLiteMode) {
                    Modifier.background(Color(0xFF0F172A))
                } else {
                    Modifier.background(
                        Brush.verticalGradient(
                            listOf(cs.primary.copy(alpha = 0.18f), Color(0xFF0C101C), Color(0xFF07090F))
                        )
                    )
                }
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = if (isTvMode) 760.dp else 580.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = if (isTvMode) 20.dp else 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isTvMode) 16.dp else 22.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "Quem está assistindo?",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (isGuestMode) {
                        "Modo Convidado • Dados apenas neste aparelho"
                    } else {
                        "Sincronizado com ${accountLabel ?: "Conta Google"}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF94A3B8),
                    textAlign = TextAlign.Center,
                )
            }

            val profileAutoFocus = rememberTvAutoFocus(triggerKey = "profile_picker_${activeProfileId ?: profiles.firstOrNull()?.id}")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                profiles.forEachIndexed { idx, profile ->
                    val accent = Color(profile.themePreferences.accentColorArgb.toInt())
                    val isCurrent = profile.id == activeProfileId
                    val isAutoFocusTarget = isCurrent || (activeProfileId == null && idx == 0)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .width(120.dp)
                            .then(if (isAutoFocusTarget) Modifier.focusRequester(profileAutoFocus) else Modifier)
                            .tvFocusHighlight(
                                shape = RoundedCornerShape(16.dp),
                                focusColor = accent,
                                focusedScale = 1.06f,
                                filledGlow = true,
                            )
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                if (editMode) {
                                    editingProfile = profile
                                } else {
                                    onSelectProfile(profile)
                                }
                            }
                            .padding(6.dp)
                            .testTag("profile_card_${profile.id}"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .then(
                                    if (isLiteMode) {
                                        Modifier.background(accent)
                                    } else {
                                        Modifier.background(
                                            Brush.linearGradient(
                                                listOf(accent, accent.copy(alpha = 0.55f))
                                            )
                                        )
                                    }
                                )
                                .border(
                                    width = if (isCurrent && !editMode) 3.dp else 1.5.dp,
                                    color = if (isCurrent && !editMode) Color.White else Color.White.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(22.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = profileAvatarIcon(profile.avatar),
                                contentDescription = profile.name,
                                tint = Color.White,
                                modifier = Modifier.size(44.dp),
                            )
                            if (editMode) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.48f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Editar",
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = profile.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        val countInfo = buildString {
                            val cw = profile.continueWatching.size
                            val fav = profile.favorites.size
                            if (cw > 0) append("$cw em andamento")
                            if (cw > 0 && fav > 0) append(" • ")
                            if (fav > 0) append("$fav fav")
                        }
                        if (countInfo.isNotEmpty()) {
                            Text(
                                text = countInfo,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF94A3B8),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                if (profiles.size < MAX_PROFILES) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .width(120.dp)
                            .tvFocusHighlight(
                                shape = RoundedCornerShape(16.dp),
                                focusedScale = 1.06f,
                                filledGlow = true,
                            )
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { isCreating = true }
                            .padding(6.dp)
                            .testTag("add_profile_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.5.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(22.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Adicionar Perfil",
                                tint = Color.White,
                                modifier = Modifier.size(40.dp),
                            )
                        }
                        Text(
                            text = "Novo Perfil",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                            color = Color(0xFFCBD5E1),
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { editMode = !editMode },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (editMode) cs.primary else Color.White.copy(alpha = 0.28f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (editMode) cs.primary.copy(alpha = 0.18f) else Color.Transparent,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .tvFocusHighlight(shape = RoundedCornerShape(12.dp), focusedScale = 1.05f)
                        .testTag("toggle_edit_profiles_button"),
                ) {
                    Icon(
                        imageVector = if (editMode) Icons.Rounded.Check else Icons.Rounded.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = if (editMode) "Concluir" else "Gerenciar Perfis")
                }

                OutlinedButton(
                    onClick = onSwitchAccount,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFCBD5E1)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .tvFocusHighlight(shape = RoundedCornerShape(12.dp), focusedScale = 1.05f)
                        .testTag("profile_picker_switch_account"),
                ) {
                    Text(text = "Trocar Conta")
                }
            }
        }
    }

    if (isCreating) {
        ProfileEditorDialog(
            initialProfile = null,
            canDelete = false,
            onSave = { name, avatarId, theme ->
                onCreateProfile(name, avatarId, theme)
                isCreating = false
            },
            onDelete = {},
            onDismiss = { isCreating = false },
        )
    }

    editingProfile?.let { target ->
        ProfileEditorDialog(
            initialProfile = target,
            canDelete = profiles.size > 1,
            onSave = { name, avatarId, theme ->
                onUpdateProfile(
                    target.copy(
                        name = name,
                        avatarId = avatarId,
                        themePreferences = theme,
                    )
                )
                editingProfile = null
            },
            onDelete = {
                onDeleteProfile(target.id)
                editingProfile = null
            },
            onDismiss = { editingProfile = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileEditorDialog(
    initialProfile: ViewingProfile?,
    canDelete: Boolean,
    onSave: (name: String, avatarId: String, theme: ThemePreferences) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var name by remember { mutableStateOf(initialProfile?.name.orEmpty()) }
    var selectedAvatar by remember { mutableStateOf(initialProfile?.avatar ?: ProfileAvatar.STAR) }
    var selectedAccent by remember {
        mutableLongStateOf(initialProfile?.themePreferences?.accentColorArgb ?: THEME_PRESETS.first().accentArgb)
    }
    var selectedBg by remember {
        mutableLongStateOf(initialProfile?.themePreferences?.backgroundColorArgb ?: ThemePreferences.DEFAULT_DARK_BG)
    }
    var isDark by remember {
        mutableStateOf(initialProfile?.themePreferences?.isDarkMode ?: true)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = cs.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .widthIn(max = 460.dp)
                .border(1.dp, cs.outlineVariant, RoundedCornerShape(22.dp)),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (initialProfile == null) "Criar Perfil" else "Editar Perfil",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = cs.onSurface)
                    }
                }

                // Live Preview
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    val accentColor = Color(selectedAccent.toInt())
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.linearGradient(listOf(accentColor, accentColor.copy(alpha = 0.55f))))
                            .border(2.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = profileAvatarIcon(selectedAvatar),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(32.dp),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(cs.surfaceVariant)
                            .border(1.dp, cs.outline, RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (name.isEmpty()) {
                            Text(
                                text = "Nome do perfil...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant,
                            )
                        }
                        BasicTextField(
                            value = name,
                            onValueChange = { name = it.take(30) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = cs.onSurface),
                            cursorBrush = SolidColor(cs.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_name_input"),
                        )
                    }
                }

                Text(
                    text = "Ícone do Avatar",
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ProfileAvatar.entries.forEach { av ->
                        val selected = av == selectedAvatar
                        val accentCol = Color(selectedAccent.toInt())
                        val onAccentCol = if (accentCol.luminance() > 0.55f) {
                            Color(0xFF0F172A)
                        } else {
                            Color.White
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) accentCol else cs.surfaceVariant)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) cs.onSurface else cs.outlineVariant,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .clickable { selectedAvatar = av },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = profileAvatarIcon(av),
                                contentDescription = av.label,
                                tint = if (selected) onAccentCol else cs.onSurfaceVariant,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }

                Text(
                    text = "Cor do Perfil",
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    THEME_PRESETS.forEach { preset ->
                        val isSelected = selectedAccent == preset.accentArgb
                        val presetColor = Color(preset.accentArgb.toInt())
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(presetColor)
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) cs.onSurface else cs.outlineVariant,
                                    shape = CircleShape,
                                )
                                .clickable {
                                    selectedAccent = preset.accentArgb
                                    selectedBg = if (isDark) preset.darkBgArgb else preset.lightBgArgb
                                },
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (canDelete) {
                        OutlinedButton(
                            onClick = onDelete,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("delete_profile_button"),
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Excluir")
                        }
                    }
                    Button(
                        onClick = {
                            val cleanName = name.trim().ifEmpty { "Perfil" }
                            onSave(
                                cleanName,
                                selectedAvatar.id,
                                ThemePreferences(
                                    isDarkMode = isDark,
                                    accentColorArgb = selectedAccent,
                                    backgroundColorArgb = selectedBg,
                                ),
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.primary,
                            contentColor = cs.onPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("save_profile_button"),
                    ) {
                        Text(
                            text = if (initialProfile == null) "Criar Perfil" else "Salvar Perfil",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }
    }
}
