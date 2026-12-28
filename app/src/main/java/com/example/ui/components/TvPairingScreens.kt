package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.BuildConfig
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import com.example.data.firebase.TvPairingRepository
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.ErrorRed
import com.example.ui.util.LocalIsTvLiteMode
import com.example.ui.util.tvFocusHighlight

@Composable
fun TvQrPairingLoginScreen(
    pairingCode: String?,
    statusMessage: String?,
    isLoading: Boolean,
    errorMessage: String?,
    onRegenerateCode: () -> Unit,
    onContinueAsGuest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val isLiteMode = LocalIsTvLiteMode.current
    val guestFocus = remember { FocusRequester() }

    val qrUrl = remember(pairingCode) {
        pairingCode?.let { code ->
            TvPairingRepository.buildQrImageUrl(TvPairingRepository.buildPairingUrl(code), sizePx = 280)
        }
    }

    val pulseAlpha = if (isLiteMode) {
        1f
    } else {
        val pulseTransition = rememberInfiniteTransition(label = "tv_pair_pulse")
        val animated by pulseTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1000),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "tv_pair_pulse_alpha",
        )
        animated
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (isLiteMode) {
                    Modifier.background(Color(0xFF0F172A))
                } else {
                    Modifier.background(
                        Brush.radialGradient(
                            colors = listOf(
                                cs.primary.copy(alpha = 0.16f),
                                cs.background,
                                Color(0xFF050608),
                            ),
                        ),
                    )
                }
            )
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        val isWide = maxWidth >= 680.dp
        val scrollState = rememberScrollState()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
            .padding(horizontal = 24.dp, vertical = if (isWide) 18.dp else 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Brand Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isWide) 38.dp else 46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(cs.primary.copy(alpha = 0.18f))
                        .border(1.5.dp, cs.primary.copy(alpha = 0.7f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tv,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(if (isWide) 22.dp else 26.dp),
                    )
                }
                Column {
                    Text(
                        text = "CineStream TV",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = if (isWide) 18.sp else 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = cs.onBackground,
                    )
                    Text(
                        text = "Pareamento rápido com seu celular",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = cs.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (isWide) 18.dp else 18.dp))

            // Main Pairing Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isLiteMode) Color(0xFF1E293B) else cs.surface.copy(alpha = 0.94f),
                modifier = Modifier
                    .widthIn(max = 780.dp)
                    .fillMaxWidth()
                    .border(1.dp, cs.outlineVariant, RoundedCornerShape(20.dp)),
            ) {
                if (isWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                    ) {
                        QrCodeFrame(
                            qrUrl = qrUrl,
                            pairingCode = pairingCode,
                            isLoading = isLoading,
                            hasError = !errorMessage.isNullOrBlank(),
                        )
                        PairingInstructionsColumn(
                            pairingCode = pairingCode,
                            statusMessage = statusMessage,
                            isLoading = isLoading,
                            errorMessage = errorMessage,
                            pulseAlpha = pulseAlpha,
                            onRegenerateCode = onRegenerateCode,
                            onContinueAsGuest = onContinueAsGuest,
                            guestFocus = guestFocus,
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        QrCodeFrame(
                            qrUrl = qrUrl,
                            pairingCode = pairingCode,
                            isLoading = isLoading,
                            hasError = !errorMessage.isNullOrBlank(),
                        )
                        PairingInstructionsColumn(
                            pairingCode = pairingCode,
                            statusMessage = statusMessage,
                            isLoading = isLoading,
                            errorMessage = errorMessage,
                            pulseAlpha = pulseAlpha,
                            onRegenerateCode = onRegenerateCode,
                            onContinueAsGuest = onContinueAsGuest,
                            guestFocus = guestFocus,
                            centered = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "CineStream v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = cs.onSurfaceVariant.copy(alpha = 0.72f),
                modifier = Modifier.testTag("tv_login_version_text"),
            )
        }
    }

    LaunchedEffect(Unit) {
        runCatching { guestFocus.requestFocus() }
    }
}

@Composable
private fun QrCodeFrame(
    qrUrl: String?,
    pairingCode: String?,
    isLoading: Boolean,
    hasError: Boolean,
) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(192.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(2.5.dp, cs.primary.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .padding(10.dp)
            .testTag("tv_pairing_qr_box"),
        contentAlignment = Alignment.Center,
    ) {
        when {
            isLoading || (qrUrl == null && !hasError) -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(
                        color = cs.primary,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(36.dp),
                    )
                    Text(
                        text = "Gerando QR Code...",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF334155),
                    )
                }
            }
            qrUrl != null -> {
                SubcomposeAsyncImage(
                    model = qrUrl,
                    contentDescription = "QR Code para parear conta na TV",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("tv_pairing_qr_image"),
                    loading = {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = cs.primary, strokeWidth = 3.dp)
                        }
                    },
                    error = {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCode2,
                                contentDescription = null,
                                tint = Color(0xFF1E293B),
                                modifier = Modifier.size(56.dp),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Use o código ao lado",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF0F172A),
                                textAlign = TextAlign.Center,
                            )
                            if (!pairingCode.isNullOrBlank()) {
                                Text(
                                    text = pairingCode,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.ExtraBold,
                                    ),
                                    color = cs.primary,
                                )
                            }
                        }
                    },
                )
            }
            else -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = ErrorRed,
                        modifier = Modifier.size(44.dp),
                    )
                    Text(
                        text = "Sem conexão",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF0F172A),
                    )
                }
            }
        }
    }
}

@Composable
private fun PairingInstructionsColumn(
    pairingCode: String?,
    statusMessage: String?,
    isLoading: Boolean,
    errorMessage: String?,
    pulseAlpha: Float,
    onRegenerateCode: () -> Unit,
    onContinueAsGuest: () -> Unit,
    guestFocus: FocusRequester,
    centered: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val hAlign = if (centered) Alignment.CenterHorizontally else Alignment.Start
    val textAlign = if (centered) TextAlign.Center else TextAlign.Start

    Column(
        modifier = modifier,
        horizontalAlignment = hAlign,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Conecte sua conta na TV",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = cs.onSurface,
            textAlign = textAlign,
        )

        Text(
            text = "Abra o aplicativo no seu celular, vá em Configurações -> Conectar TV e digite este código (ou escaneie o QR Code)",
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
            textAlign = textAlign,
        )

        // Large High-Contrast 6-Digit Pairing Code Pill
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(cs.surfaceContainerHigh)
                .border(1.5.dp, cs.primary.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                .padding(horizontal = 24.dp, vertical = 14.dp)
                .testTag("tv_pairing_code_text"),
        ) {
            Text(
                text = pairingCode ?: "--- ---",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 5.sp,
                ),
                color = cs.onSurface,
            )
        }

        // Live Listening Status or Error
        if (!errorMessage.isNullOrBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(ErrorRed.copy(alpha = 0.14f))
                    .border(1.dp, ErrorRed.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = ErrorRed,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurface,
                )
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .alpha(if (isLoading) 0.5f else pulseAlpha)
                        .clip(CircleShape)
                        .background(if (isLoading) AmberWarning else EmeraldActive),
                )
                Text(
                    text = statusMessage ?: "Aguardando confirmação no celular...",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = cs.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = onRegenerateCode,
                enabled = !isLoading,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                    .testTag("tv_pairing_regenerate_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Novo código")
            }
        }

        TextButton(
            onClick = onContinueAsGuest,
            modifier = Modifier
                .focusRequester(guestFocus)
                .heightIn(min = 48.dp)
                .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                .testTag("tv_pairing_guest_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.PersonOutline,
                contentDescription = null,
                tint = cs.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Continuar como Convidado (Modo Guest)",
                color = cs.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            )
        }
    }
}

@Composable
fun TvPairingConfirmDialog(
    pairingCode: String,
    isSignedInWithGoogle: Boolean,
    accountEmail: String?,
    isApproving: Boolean,
    successMessage: String?,
    errorMessage: String?,
    onConfirmApprove: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val isDone = !successMessage.isNullOrBlank()

    Dialog(
        onDismissRequest = { if (!isApproving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = cs.surface,
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .border(1.dp, cs.outlineVariant, RoundedCornerShape(22.dp)),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(if (isDone) EmeraldActive.copy(alpha = 0.16f) else cs.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.Tv,
                        contentDescription = null,
                        tint = if (isDone) EmeraldActive else cs.primary,
                        modifier = Modifier.size(30.dp),
                    )
                }

                Text(
                    text = if (isDone) "TV Conectada!" else "Conectar Smart TV",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = if (isDone) {
                        successMessage!!
                    } else {
                        "Deseja conectar sua Conta Google na TV com o código $pairingCode?"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                if (!isDone) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(cs.surfaceContainerHigh)
                            .border(1.dp, cs.primary.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = pairingCode,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 4.sp,
                            ),
                            color = cs.onSurface,
                        )
                    }

                    Text(
                        text = if (isSignedInWithGoogle) {
                            "Conta ativa: ${accountEmail ?: "Google"}"
                        } else {
                            "Você será solicitado a entrar com sua Conta Google primeiro e a TV será autorizada automaticamente."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSignedInWithGoogle) EmeraldActive else AmberWarning,
                        textAlign = TextAlign.Center,
                    )
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorRed,
                        textAlign = TextAlign.Center,
                    )
                }

                if (isDone) {
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("tv_pair_confirm_close_button"),
                    ) {
                        Text("Concluir", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            enabled = !isApproving,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("tv_pair_confirm_cancel_button"),
                        ) {
                            Text("Cancelar")
                        }
                        Button(
                            onClick = onConfirmApprove,
                            enabled = !isApproving,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .heightIn(min = 48.dp)
                                .testTag("tv_pair_confirm_approve_button"),
                        ) {
                            if (isApproving) {
                                CircularProgressIndicator(
                                    color = cs.onPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Autorizando...")
                            } else {
                                Text(
                                    text = if (isSignedInWithGoogle) "Autorizar TV" else "Entrar e Autorizar",
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConnectTvManualDialog(
    isSignedInWithGoogle: Boolean,
    accountEmail: String?,
    isApproving: Boolean,
    successMessage: String?,
    errorMessage: String?,
    onAuthorizeCode: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var rawInput by remember { mutableStateOf("") }
    val normalizedPreview = remember(rawInput) { TvPairingRepository.normalizePairingCode(rawInput) }
    val isDone = !successMessage.isNullOrBlank()

    Dialog(
        onDismissRequest = { if (!isApproving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = cs.surface,
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .border(1.dp, cs.outlineVariant, RoundedCornerShape(22.dp)),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.Tv,
                            contentDescription = null,
                            tint = if (isDone) EmeraldActive else cs.primary,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = if (isDone) "Smart TV Conectada!" else "Conectar uma Smart TV",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        enabled = !isApproving,
                        modifier = Modifier.testTag("manual_pair_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Fechar",
                            tint = cs.onSurfaceVariant,
                        )
                    }
                }

                if (isDone) {
                    Text(
                        text = successMessage!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = EmeraldActive,
                    )
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("manual_pair_done_button"),
                    ) {
                        Text("Fechar", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Text(
                        text = "Digite o código de 6 dígitos exibido na tela da sua TV (ex: 849-210).",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )

                    OutlinedTextField(
                        value = rawInput,
                        onValueChange = { next ->
                            val clean = next.uppercase().replace(Regex("[^A-Z0-9]"), "").take(6)
                            rawInput = if (clean.length > 3) {
                                "${clean.substring(0, 3)}-${clean.substring(3)}"
                            } else {
                                clean
                            }
                        },
                        singleLine = true,
                        label = { Text("Código da TV") },
                        placeholder = { Text("849-210") },
                        textStyle = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 3.sp,
                        ),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (normalizedPreview != null && !isApproving) {
                                    onAuthorizeCode(normalizedPreview)
                                }
                            },
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = cs.primary,
                            unfocusedBorderColor = cs.outlineVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_pair_code_input"),
                    )

                    Text(
                        text = if (isSignedInWithGoogle) {
                            "Sua conta Google (${accountEmail ?: "conectada"}) será vinculada na TV."
                        } else {
                            "Entraremos com sua Conta Google primeiro e autorizaremos a TV logo em seguida."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSignedInWithGoogle) EmeraldActive else AmberWarning,
                    )

                    if (!errorMessage.isNullOrBlank()) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = ErrorRed,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            enabled = !isApproving,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("manual_pair_cancel_button"),
                        ) {
                            Text("Cancelar")
                        }
                        Button(
                            onClick = { normalizedPreview?.let(onAuthorizeCode) },
                            enabled = normalizedPreview != null && !isApproving,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .heightIn(min = 48.dp)
                                .testTag("manual_pair_submit_button"),
                        ) {
                            if (isApproving) {
                                CircularProgressIndicator(
                                    color = cs.onPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Conectando...")
                            } else {
                                Text("Autorizar TV", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
