package com.example.ui.components

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.data.model.MetaItem
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ObsidianBlack
import com.example.ui.util.LocalIsTvLiteMode
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class TvNetworkKind {
    WIFI,
    ETHERNET,
    OTHER_ONLINE,
    OFFLINE,
}

private fun readCurrentTvNetwork(connectivityManager: ConnectivityManager?): TvNetworkKind {
    if (connectivityManager == null) return TvNetworkKind.OFFLINE
    val network = connectivityManager.activeNetwork ?: return TvNetworkKind.OFFLINE
    val caps = connectivityManager.getNetworkCapabilities(network) ?: return TvNetworkKind.OFFLINE
    val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    if (!hasInternet) return TvNetworkKind.OFFLINE
    return when {
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> TvNetworkKind.ETHERNET
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> TvNetworkKind.WIFI
        else -> TvNetworkKind.OTHER_ONLINE
    }
}

@Composable
fun TvTopStatusBar(
    isCloudSynced: Boolean,
    isSyncingCloud: Boolean,
    isGuestMode: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var currentTimeText by remember { mutableStateOf("") }
    var networkKind by remember { mutableStateOf(TvNetworkKind.WIFI) }

    LaunchedEffect(Unit) {
        val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            currentTimeText = formatter.format(Date())
            delay(15_000L)
        }
    }

    DisposableEffect(context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        networkKind = readCurrentTvNetwork(cm)
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                networkKind = readCurrentTvNetwork(cm)
            }

            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                networkKind = readCurrentTvNetwork(cm)
            }

            override fun onLost(network: Network) {
                networkKind = readCurrentTvNetwork(cm)
            }
        }
        val registered = runCatching {
            cm?.registerDefaultNetworkCallback(callback)
            cm != null
        }.getOrDefault(false)

        onDispose {
            if (registered) {
                runCatching { cm?.unregisterNetworkCallback(callback) }
            }
        }
    }

    val (netIcon, netLabel, netTint) = remember(networkKind) {
        when (networkKind) {
            TvNetworkKind.WIFI -> Triple(Icons.Rounded.Wifi, "Wi-Fi", EmeraldActive)
            TvNetworkKind.ETHERNET -> Triple(Icons.Rounded.Lan, "Cabo", EmeraldActive)
            TvNetworkKind.OTHER_ONLINE -> Triple(Icons.Rounded.Public, "Online", EmeraldActive)
            TvNetworkKind.OFFLINE -> Triple(Icons.Rounded.WifiOff, "Offline", ErrorRed)
        }
    }

    val cloudLabel = when {
        isSyncingCloud -> "🟡 Sinc..."
        isCloudSynced && !isGuestMode -> "🟢 Nuvem"
        else -> "Local"
    }
    val cloudColor = when {
        isSyncingCloud -> Color(0xFFFBBF24)
        isCloudSynced && !isGuestMode -> EmeraldActive
        else -> cs.onSurfaceVariant
    }

    val isLiteMode = LocalIsTvLiteMode.current
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(if (isLiteMode) Color(0xFF0F172A) else ObsidianBlack.copy(alpha = 0.78f))
            .border(1.dp, if (isLiteMode) Color(0xFF1E293B) else Color.White.copy(alpha = 0.16f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("tv_top_status_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        StatusNetChip(icon = netIcon, label = netLabel, tint = netTint)

        Box(
            modifier = Modifier
                .size(3.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.35f))
        )

        Text(
            text = cloudLabel,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = cloudColor,
            maxLines = 1,
        )

        Box(
            modifier = Modifier
                .size(3.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.35f))
        )

        Text(
            text = currentTimeText,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = Color.White,
            maxLines = 1,
        )
    }
}

@Composable
private fun StatusNetChip(
    icon: ImageVector,
    label: String,
    tint: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = Color.White.copy(alpha = 0.90f),
            maxLines = 1,
        )
    }
}

@Composable
fun TvCinemaScreensaver(
    items: List<MetaItem>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val slides = remember(items) {
        items
            .filter { !(it.background ?: it.poster).isNullOrBlank() }
            .distinctBy { "${it.type}:${it.id}" }
            .take(12)
    }
    var currentIndex by remember { mutableIntStateOf(0) }
    var clockText by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme

    BackHandler { onDismiss() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    LaunchedEffect(slides.size) {
        if (slides.size <= 1) return@LaunchedEffect
        while (true) {
            delay(8_000L)
            currentIndex = (currentIndex + 1) % slides.size
        }
    }

    LaunchedEffect(Unit) {
        val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            clockText = formatter.format(Date())
            delay(15_000L)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    onDismiss()
                    true
                } else {
                    false
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .testTag("tv_cinema_screensaver"),
    ) {
        val currentSlide = slides.getOrNull(currentIndex)
        if (currentSlide != null) {
            Crossfade(
                targetState = currentSlide,
                label = "tv_screensaver_crossfade",
                modifier = Modifier.fillMaxSize(),
            ) { slide ->
                val backdropUrl = slide.background ?: slide.poster
                val req = remember(backdropUrl, context) {
                    ImageRequest.Builder(context)
                        .data(backdropUrl)
                        .size(1280, 720)
                        .precision(Precision.INEXACT)
                        .crossfade(true)
                        .build()
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = req,
                        contentDescription = slide.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Black.copy(alpha = 0.45f),
                                    0.45f to Color.Transparent,
                                    0.78f to Color.Black.copy(alpha = 0.80f),
                                    1.0f to Color.Black.copy(alpha = 0.94f),
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to Color.Black.copy(alpha = 0.78f),
                                    0.65f to Color.Transparent,
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .navigationBarsPadding()
                            .widthIn(max = 640.dp)
                            .padding(horizontal = 42.dp, vertical = 34.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(cs.primary)
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    text = "MODO CINEMA",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onPrimary,
                                )
                            }
                            slide.displayRating?.let { rating ->
                                RatingPill(rating = rating, compact = false)
                            }
                            slide.displayYear?.let { year ->
                                Text(
                                    text = year,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White.copy(alpha = 0.90f),
                                )
                            }
                        }

                        Text(
                            text = slide.name,
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )

                        if (slide.genres.isNotEmpty()) {
                            Text(
                                text = slide.genres.take(4).joinToString(" • "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.76f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.radialGradient(listOf(cs.surfaceVariant, Color.Black))),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "CineStream",
                    style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = cs.primary,
                )
            }
        }

        // Top-right large ambient clock
        Text(
            text = clockText,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = Color.White.copy(alpha = 0.88f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 24.dp, end = 36.dp),
        )

        // Bottom-right subtle dismiss hint
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 36.dp, bottom = 30.dp)
                .clip(CircleShape)
                .background(ObsidianBlack.copy(alpha = 0.65f))
                .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                .padding(horizontal = 14.dp, vertical = 7.dp),
        ) {
            Text(
                text = "Pressione qualquer tecla para voltar",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.84f),
            )
        }
    }
}
