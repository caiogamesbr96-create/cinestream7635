package com.example

import android.app.Activity
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.DEFAULT_GITHUB_RELEASES_LATEST_URL
import com.example.data.model.DetailUiState
import com.example.data.model.HomeFilter
import com.example.data.model.MetaItem
import com.example.ui.components.AddonManagerDialog
import com.example.ui.components.AdvancedFilterBar
import com.example.ui.components.CatalogCarouselSection
import com.example.ui.components.MediaDetailScreen
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.SettingsDialog
import com.example.ui.components.TopHeader
import com.example.ui.components.VideoPlayerOverlay
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AmberWarning
import android.app.PictureInPictureParams
import android.content.res.Configuration
import android.os.Build
import android.util.Rational
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.IconButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import kotlinx.coroutines.delay
import com.example.data.firebase.GoogleAuthHelper
import com.example.data.model.AuthSessionMode
import com.example.data.model.ContinueWatchingEntry
import com.example.data.model.GitHubUpdateState
import com.example.ui.components.ContinueWatchingRow
import com.example.ui.components.DownloadsScreen
import com.example.ui.components.DarkSearchField
import com.example.ui.components.FavoritesRow
import com.example.ui.components.FirebaseConfigNoticeDialog
import com.example.ui.components.GitHubUpdateAvailableDialog
import com.example.ui.components.GuestCautionDialog
import com.example.ui.components.GuestWarningBanner
import com.example.ui.components.ParentalPinDialog
import com.example.ui.components.ProfilePickerScreen
import com.example.ui.components.RotatingHeroBanner
import android.content.Intent
import com.example.ui.components.ConnectTvManualDialog
import com.example.ui.components.TrailerPlayerDialog
import com.example.ui.components.TvCinemaScreensaver
import com.example.ui.components.TvPairingConfirmDialog
import com.example.ui.components.TvQrPairingLoginScreen
import com.example.ui.components.TvSidebarNavigation
import com.example.ui.components.TvTopStatusBar
import com.example.ui.components.WelcomeAuthScreen
import com.example.ui.theme.CineStreamTheme
import com.example.ui.util.LocalIsTvLiteMode
import com.example.ui.util.LocalIsTvMode
import com.example.ui.util.LocalTvDefaultFocusGroup
import com.example.ui.util.LocalTvLayerKey
import com.example.ui.util.LocalTvSpatialNavigator
import com.example.ui.util.LocalTvUiZoom
import com.example.ui.util.TvFocusGroup
import com.example.ui.util.TvSpatialNavigator
import com.example.ui.util.detectIsAndroidTv
import com.example.ui.util.findActivity
import com.example.ui.util.resolveIsTvLiteMode
import com.example.ui.util.resolveIsTvMode
import com.example.ui.util.tvFocusHighlight
import com.example.ui.util.tvFocusTrap
import com.example.ui.viewmodel.CineStreamUiState
import com.example.ui.viewmodel.CineStreamViewModel
import com.google.firebase.Firebase
import com.google.firebase.app

class MainActivity : ComponentActivity() {
    private var isVideoPlayingForPip by mutableStateOf(false)
    private var isInPipMode by mutableStateOf(false)
    private var pendingPairCodeFromIntent by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingPairCodeFromIntent = extractPairingCode(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
        )
        setContent {
            CineStreamApp(
                isInPipMode = isInPipMode,
                incomingPairCode = pendingPairCodeFromIntent,
                onIncomingPairCodeConsumed = { pendingPairCodeFromIntent = null },
                onVideoPlayingChanged = { playing -> isVideoPlayingForPip = playing },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractPairingCode(intent)?.let { code ->
            pendingPairCodeFromIntent = code
        }
    }

    private fun extractPairingCode(intent: Intent?): String? {
        val data = intent?.data ?: return null
        return data.getQueryParameter("code")
            ?: data.getQueryParameter("pair")
            ?: data.toString().takeIf { it.contains("code=", ignoreCase = true) || it.contains("pair=", ignoreCase = true) }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (isVideoPlayingForPip && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            runCatching { enterPictureInPictureMode(params) }
        }
    }

    override fun dispatchKeyEvent(event: AndroidKeyEvent): Boolean {
        if (event.keyCode == AndroidKeyEvent.KEYCODE_NUMPAD_ENTER) {
            val mapped = AndroidKeyEvent(
                event.downTime,
                event.eventTime,
                event.action,
                AndroidKeyEvent.KEYCODE_ENTER,
                event.repeatCount,
                event.metaState,
                event.deviceId,
                event.scanCode,
                event.flags,
                event.source,
            )
            return super.dispatchKeyEvent(mapped)
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode = isInPictureInPictureMode
    }
}

@Composable
fun CineStreamApp(
    isInPipMode: Boolean = false,
    incomingPairCode: String? = null,
    onIncomingPairCodeConsumed: () -> Unit = {},
    onVideoPlayingChanged: (Boolean) -> Unit = {},
    viewModel: CineStreamViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val p2pState by viewModel.p2pBufferState.collectAsStateWithLifecycle()
    val view = LocalView.current
    val context = LocalContext.current

    LaunchedEffect(incomingPairCode) {
        if (!incomingPairCode.isNullOrBlank()) {
            viewModel.onPairingDeepLinkReceived(incomingPairCode)
            onIncomingPairCodeConsumed()
        }
    }

    SideEffect {
        val window = view.context.findActivity()?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            val useDarkIcons = !state.themePreferences.isDarkMode
            controller.isAppearanceLightStatusBars = useDarkIcons
            controller.isAppearanceLightNavigationBars = useDarkIcons
        }
    }

    val isHardwareTv = remember(context) { detectIsAndroidTv(context) }
    val isTvMode = resolveIsTvMode(state.advancedSettings.interfaceMode, isHardwareTv)
    val isTvLiteMode = resolveIsTvLiteMode(state.advancedSettings, isTvMode)
    val tvSpatialNavigator = remember { TvSpatialNavigator() }
    val tvZoom = state.advancedSettings.tvUiZoom
    val baseDensity = LocalDensity.current
    val effectiveDensity = remember(baseDensity, isTvMode, tvZoom) {
        if (isTvMode) {
            Density(
                density = baseDensity.density * tvZoom.scale,
                fontScale = baseDensity.fontScale * 0.96f,
            )
        } else {
            baseDensity
        }
    }

    LaunchedEffect(isTvLiteMode) {
        viewModel.setLiteModeActive(isTvLiteMode)
    }

    CineStreamTheme(
        themePrefs = state.themePreferences,
        language = state.language,
    ) {
        CompositionLocalProvider(
            LocalIsTvMode provides isTvMode,
            LocalIsTvLiteMode provides isTvLiteMode,
            LocalTvSpatialNavigator provides tvSpatialNavigator,
            LocalTvUiZoom provides tvZoom,
            LocalDensity provides effectiveDensity,
        ) {
        val cs = MaterialTheme.colorScheme

        // Deep-link confirmation dialog (works on phone regardless of current auth state)
        state.pendingPairCodeFromLink?.let { pairCode ->
            TvPairingConfirmDialog(
                pairingCode = pairCode,
                isSignedInWithGoogle = state.authMode == AuthSessionMode.GOOGLE,
                accountEmail = state.accountEmail,
                isApproving = state.isApprovingPair,
                successMessage = state.pairApprovalMessage,
                errorMessage = state.pairApprovalError,
                onConfirmApprove = { viewModel.confirmApprovePairing(context, pairCode) },
                onDismiss = viewModel::dismissPairingConfirmModal,
            )
        }

        // Manual "Conectar uma Smart TV" dialog from Phone Settings
        if (state.showManualPairTvDialog) {
            ConnectTvManualDialog(
                isSignedInWithGoogle = state.authMode == AuthSessionMode.GOOGLE,
                accountEmail = state.accountEmail,
                isApproving = state.isApprovingPair,
                successMessage = state.pairApprovalMessage,
                errorMessage = state.pairApprovalError,
                onAuthorizeCode = { code -> viewModel.confirmApprovePairing(context, code) },
                onDismiss = viewModel::dismissManualConnectTvDialog,
            )
        }

        // 1. Mandatory Welcome / Login Gate before showing any catalog
        if (state.authMode == AuthSessionMode.UNDECIDED && !isInPipMode) {
            if (isTvMode) {
                LaunchedEffect(Unit) {
                    viewModel.startTvPairingSession()
                }
                DisposableEffect(Unit) {
                    onDispose {
                        viewModel.cancelTvPairingSession(deleteRemote = false)
                    }
                }
                TvQrPairingLoginScreen(
                    pairingCode = state.tvPairingCode,
                    statusMessage = state.tvPairingStatusMessage,
                    isLoading = state.isTvPairingLoading,
                    errorMessage = state.tvPairingError,
                    onRegenerateCode = viewModel::startTvPairingSession,
                    onContinueAsGuest = {
                        viewModel.cancelTvPairingSession(deleteRemote = true)
                        viewModel.requestGuestCautionModal()
                    },
                )
            } else {
                WelcomeAuthScreen(
                    isLoading = state.isAuthLoading,
                    errorMessage = state.authErrorMessage,
                    onGoogleSignIn = { viewModel.startGoogleSignIn(context) },
                    onContinueAsGuest = viewModel::requestGuestCautionModal,
                )
            }
            if (state.showGuestCautionModal) {
                GuestCautionDialog(
                    onBackToGoogle = {
                        viewModel.dismissGuestCautionModal()
                        if (isTvMode) {
                            viewModel.startTvPairingSession()
                        } else {
                            viewModel.startGoogleSignIn(context)
                        }
                    },
                    onConfirmGuest = viewModel::confirmEnterGuestMode,
                    onDismiss = viewModel::dismissGuestCautionModal,
                )
            }
            if (state.showFirebaseNoticeDialog) {
                val projId = remember { runCatching { Firebase.app.options.projectId }.getOrNull() ?: "não configurado" }
                FirebaseConfigNoticeDialog(
                    projectId = projId,
                    isConfigured = GoogleAuthHelper.isFirebaseGoogleAuthConfigured(context),
                    onRetryGoogleSignIn = {
                        viewModel.dismissFirebaseNoticeDialog()
                        viewModel.startGoogleSignIn(context)
                    },
                    onContinueGuest = {
                        viewModel.dismissFirebaseNoticeDialog()
                        viewModel.requestGuestCautionModal()
                    },
                    onDismiss = viewModel::dismissFirebaseNoticeDialog,
                )
            }
            return@CompositionLocalProvider
        }

        // 2. Netflix-style Profile Picker ("Quem está assistindo?")
        if (state.isProfilePickerVisible && !isInPipMode) {
            ProfilePickerScreen(
                profiles = state.profiles,
                activeProfileId = state.activeProfileId,
                isGuestMode = state.authMode == AuthSessionMode.GUEST,
                accountLabel = state.accountEmail,
                onSelectProfile = viewModel::selectProfile,
                onCreateProfile = viewModel::createProfile,
                onUpdateProfile = viewModel::updateProfile,
                onDeleteProfile = viewModel::deleteProfile,
                onSwitchAccount = { viewModel.signOutOrSwitchAccount(context) },
            )
            return@CompositionLocalProvider
        }

        var lastTvInteractionTick by remember { mutableIntStateOf(0) }
        var isTvScreensaverVisible by remember { mutableStateOf(false) }

        LaunchedEffect(
            isTvMode,
            isTvLiteMode,
            lastTvInteractionTick,
            state.activePlayerStream,
            state.authMode,
            state.isProfilePickerVisible,
            isInPipMode,
            state.trailerToPlay,
        ) {
            val screensaverEligible = isTvMode &&
                !isTvLiteMode &&
                state.authMode != AuthSessionMode.UNDECIDED &&
                !state.isProfilePickerVisible &&
                state.activePlayerStream == null &&
                state.trailerToPlay == null &&
                !isInPipMode
            if (!screensaverEligible) {
                isTvScreensaverVisible = false
                return@LaunchedEffect
            }
            if (!isTvScreensaverVisible) {
                delay(180_000L)
                isTvScreensaverVisible = true
            }
        }

        val isBlockingModalAboveDetail =
            (state.activePlayerStream != null && !state.isPlayerMinimized) ||
                state.isAddonManagerOpen ||
                state.isSettingsOpen ||
                state.pendingPinForAddons ||
                state.trailerToPlay != null ||
                state.showGitHubUpdateModal ||
                state.showFirebaseNoticeDialog ||
                state.pendingPairCodeFromLink != null ||
                state.showManualPairTvDialog
        val isDetailOpen = state.detailState !is DetailUiState.Idle
        val activeSpatialLayer: String? = when {
            isBlockingModalAboveDetail || isTvScreensaverVisible -> null
            isDetailOpen -> "detail"
            else -> "main"
        }
        val focusManager = LocalFocusManager.current
        val homeFeedListState = rememberLazyListState()
        val activity = remember(context) { context.findActivity() }
        val isSearchFocusedByText = state.isSearchActive && isTvMode && activeSpatialLayer == "main"

        LaunchedEffect(
            isTvMode,
            activeSpatialLayer,
            state.activeFilter,
            state.catalogSections.size,
            state.searchQuery.length >= 2,
        ) {
            if (isTvMode && activeSpatialLayer != null) {
                delay(100L)
                tvSpatialNavigator.ensureInitialFocus(activeSpatialLayer)
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(cs.background)
                .onPreviewKeyEvent { keyEvent ->
                    val native = keyEvent.nativeKeyEvent
                    if (isTvMode) {
                        lastTvInteractionTick++
                    }
                    if (!isTvMode || activeSpatialLayer == null || native.action != AndroidKeyEvent.ACTION_DOWN) {
                        return@onPreviewKeyEvent false
                    }
                    val isEditingSearchText = isSearchFocusedByText &&
                        activity?.window?.currentFocus is android.widget.EditText
                    if (isEditingSearchText) {
                        return@onPreviewKeyEvent false
                    }
                    when (native.keyCode) {
                        AndroidKeyEvent.KEYCODE_DPAD_UP -> {
                            tvSpatialNavigator.moveSpatial(FocusDirection.Up, activeSpatialLayer) ||
                                focusManager.moveFocus(FocusDirection.Up)
                        }
                        AndroidKeyEvent.KEYCODE_DPAD_DOWN -> {
                            tvSpatialNavigator.moveSpatial(FocusDirection.Down, activeSpatialLayer) ||
                                focusManager.moveFocus(FocusDirection.Down)
                        }
                        AndroidKeyEvent.KEYCODE_DPAD_LEFT -> {
                            tvSpatialNavigator.moveSpatial(FocusDirection.Left, activeSpatialLayer) ||
                                focusManager.moveFocus(FocusDirection.Left)
                        }
                        AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> {
                            tvSpatialNavigator.moveSpatial(FocusDirection.Right, activeSpatialLayer) ||
                                focusManager.moveFocus(FocusDirection.Right)
                        }
                        AndroidKeyEvent.KEYCODE_DPAD_CENTER,
                        AndroidKeyEvent.KEYCODE_ENTER,
                        AndroidKeyEvent.KEYCODE_NUMPAD_ENTER -> {
                            tvSpatialNavigator.triggerFocusedOk()
                        }
                        else -> false
                    }
                }
                .onKeyEvent { keyEvent ->
                    val native = keyEvent.nativeKeyEvent
                    if (native.action != AndroidKeyEvent.ACTION_DOWN || !isTvMode) {
                        return@onKeyEvent false
                    }
                    val isEditingText = activity?.window?.currentFocus is android.widget.EditText
                    if (isEditingText) return@onKeyEvent false
                    when (native.keyCode) {
                        AndroidKeyEvent.KEYCODE_SPACE -> {
                            if (activeSpatialLayer != null) {
                                tvSpatialNavigator.triggerFocusedOk()
                            } else {
                                false
                            }
                        }
                        AndroidKeyEvent.KEYCODE_ESCAPE,
                        AndroidKeyEvent.KEYCODE_DEL -> {
                            (activity as? ComponentActivity)?.onBackPressedDispatcher?.onBackPressed()
                            true
                        }
                        else -> false
                    }
                }
                .pointerInput(isTvMode) {
                    if (!isTvMode) return@pointerInput
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent(PointerEventPass.Initial)
                            lastTvInteractionTick++
                        }
                    }
                },
        ) {
            val isWideLayout = maxWidth >= 700.dp
            val cardWidth = when {
                isTvMode -> 130.dp
                isWideLayout -> 160.dp
                else -> 134.dp
            }
            val tvHeroHeight = if (isTvMode) (maxHeight * 0.34f).coerceIn(190.dp, 280.dp) else null
            val gridColumns = when {
                isTvMode && maxWidth >= 1040.dp -> 8
                isTvMode && maxWidth >= 900.dp -> 7
                isTvMode -> 6
                maxWidth >= 1000.dp -> 6
                maxWidth >= 760.dp -> 5
                maxWidth >= 560.dp -> 4
                else -> 3
            }
            val showSearchView = state.searchQuery.trim().length >= 2

            val mainFeedContent: @Composable ColumnScope.() -> Unit = {
                if (state.authMode == AuthSessionMode.GUEST) {
                    GuestWarningBanner(
                        onConnectGoogle = { viewModel.startGoogleSignIn(context) },
                        modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
                    )
                }

                if (!isTvMode) {
                    TopHeader(
                        activeFilter = state.activeFilter,
                        searchQuery = state.searchQuery,
                        isSearchActive = state.isSearchActive,
                        isFiltersPanelOpen = state.isFiltersPanelOpen,
                        activeFilterCount = state.advancedFilters.activeCount,
                        activeAddonCount = state.activeAddonCount,
                        activeDownloadCount = state.activeDownloadsCount,
                        activeProfile = state.activeProfile,
                        onOpenProfiles = viewModel::openProfilePicker,
                        onSelectFilter = viewModel::setFilter,
                        onToggleSearch = viewModel::toggleSearchActive,
                        onToggleFiltersPanel = viewModel::toggleFiltersPanel,
                        onSurpriseMe = viewModel::pickSurpriseTitle,
                        onSearchQueryChange = viewModel::onSearchQueryChange,
                        onClearSearch = viewModel::clearSearch,
                        onOpenAddons = viewModel::openAddonManager,
                        onOpenSettings = viewModel::openSettings,
                        isWideLayout = isWideLayout,
                        modifier = if (state.authMode == AuthSessionMode.GUEST) {
                            Modifier
                        } else {
                            Modifier.windowInsetsPadding(WindowInsets.statusBars)
                        },
                    )
                } else if (state.isSearchActive || state.searchQuery.isNotEmpty()) {
                    DarkSearchField(
                        query = state.searchQuery,
                        onQueryChange = viewModel::onSearchQueryChange,
                        onClear = viewModel::clearSearch,
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                    )
                }

                AdvancedFilterBar(
                    isExpanded = state.isFiltersPanelOpen,
                    filters = state.advancedFilters,
                    onUpdateFilters = viewModel::updateAdvancedFilters,
                    onClearFilters = viewModel::clearAdvancedFilters,
                )

                state.addonWarningMessage?.takeIf { it.isNotBlank() }?.let { warnMsg ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(AmberWarning.copy(alpha = 0.14f))
                            .border(1.dp, AmberWarning.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = AmberWarning,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = warnMsg,
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onBackground,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = viewModel::dismissAddonWarning,
                            modifier = Modifier
                                .tvFocusHighlight(shape = CircleShape)
                                .testTag("dismiss_addon_warning_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dispensar aviso",
                                tint = cs.onBackground,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    if (showSearchView) {
                        SearchResultsView(
                            state = state,
                            columns = gridColumns,
                            onItemClick = viewModel::openMediaDetail,
                        )
                    } else if (state.activeFilter == HomeFilter.DOWNLOADS) {
                        DownloadsScreen(
                            downloads = state.downloads,
                            storageBreakdown = state.storageBreakdown,
                            onPlayOffline = viewModel::playDownloadedItem,
                            onPauseDownload = viewModel::pauseDownload,
                            onResumeDownload = viewModel::resumeDownload,
                            onDeleteDownload = viewModel::deleteDownload,
                        )
                    } else {
                        HomeCatalogFeed(
                            state = state,
                            listState = homeFeedListState,
                            cardWidth = cardWidth,
                            heroBannerHeight = tvHeroHeight,
                            gridColumns = gridColumns,
                            onItemClick = viewModel::openMediaDetail,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onResumeContinue = viewModel::resumeFromContinueWatching,
                            onRemoveContinue = viewModel::removeContinueWatching,
                            onRetrySection = viewModel::retryCatalogSection,
                            onLoadMoreSection = viewModel::loadMoreCatalogSection,
                            onReloadCatalogs = viewModel::reloadAllCatalogs,
                            onOpenAddons = viewModel::openAddonManager,
                        )
                    }
                }
            }

            val hasFullOverlay = state.detailState !is DetailUiState.Idle ||
                state.isAddonManagerOpen ||
                state.isSettingsOpen ||
                state.pendingPinForAddons ||
                state.trailerToPlay != null ||
                (state.activePlayerStream != null && !state.isPlayerMinimized) ||
                state.showGitHubUpdateModal ||
                state.showFirebaseNoticeDialog ||
                state.pendingPairCodeFromLink != null ||
                state.showManualPairTvDialog
            val isDetailBlockedByUpperLayer =
                (state.activePlayerStream != null && !state.isPlayerMinimized) ||
                    state.isAddonManagerOpen ||
                    state.isSettingsOpen ||
                    state.pendingPinForAddons ||
                    state.trailerToPlay != null ||
                    state.showGitHubUpdateModal ||
                    state.showFirebaseNoticeDialog ||
                    state.pendingPairCodeFromLink != null ||
                    state.showManualPairTvDialog

            val isFullscreenPlayerOpen = state.activePlayerStream != null && !state.isPlayerMinimized
            val shouldUnmountFeedInLiteMode = isTvLiteMode && (isFullscreenPlayerOpen || isDetailOpen)

            if (!shouldUnmountFeedInLiteMode) {
                if (isTvMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(cs.background)
                            .tvFocusTrap(isBlocked = hasFullOverlay),
                    ) {
                        TvSidebarNavigation(
                            activeFilter = state.activeFilter,
                            isSearchActive = state.isSearchActive,
                            isFiltersPanelOpen = state.isFiltersPanelOpen,
                            activeFilterCount = state.advancedFilters.activeCount,
                            activeAddonCount = state.activeAddonCount,
                            activeDownloadCount = state.activeDownloadsCount,
                            activeProfile = state.activeProfile,
                            onOpenProfiles = viewModel::openProfilePicker,
                            onSelectFilter = viewModel::setFilter,
                            onToggleSearch = viewModel::toggleSearchActive,
                            onToggleFiltersPanel = viewModel::toggleFiltersPanel,
                            onSurpriseMe = viewModel::pickSurpriseTitle,
                            onOpenAddons = viewModel::openAddonManager,
                            onOpenSettings = viewModel::openSettings,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .background(cs.background),
                        ) {
                            mainFeedContent()
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(cs.background)
                            .tvFocusTrap(isBlocked = hasFullOverlay),
                    ) {
                        mainFeedContent()
                    }
                }
            }

            if (isTvMode && !hasFullOverlay && !isTvScreensaverVisible && !isInPipMode) {
                TvTopStatusBar(
                    isCloudSynced = state.isCloudSynced,
                    isSyncingCloud = state.isSyncingCloud,
                    isGuestMode = state.authMode == AuthSessionMode.GUEST,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(top = 12.dp, end = 24.dp),
                )
            }

            // Media details / dedicated sources overlay (no AnimatedVisibility overhead in Lite Mode; unmounted when fullscreen player is active in Lite Mode)
            val showDetailNow = state.detailState !is DetailUiState.Idle &&
                !(isTvLiteMode && isFullscreenPlayerOpen)
            val renderDetailOverlay: @Composable () -> Unit = {
                val activeMeta = when (val ds = state.detailState) {
                    is DetailUiState.Success -> ds.meta
                    is DetailUiState.Loading -> ds.preview
                    is DetailUiState.Error -> ds.preview
                    DetailUiState.Idle -> null
                }
                CompositionLocalProvider(
                    LocalTvLayerKey provides "detail",
                    LocalTvDefaultFocusGroup provides TvFocusGroup.MODAL,
                ) {
                    MediaDetailScreen(
                        detailState = state.detailState,
                        isShowingSourcesScreen = state.isShowingSourcesScreen,
                        selectedSeason = state.selectedSeason,
                        selectedEpisodeId = state.selectedEpisodeId,
                        streamsState = state.streamsState,
                        subtitlesState = state.subtitlesState,
                        selectedSubtitle = state.selectedSubtitle,
                        isFavorite = activeMeta?.let { state.isFavorite(it) } ?: false,
                        downloads = state.downloads,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onWatchTrailer = viewModel::openTrailer,
                        onSelectSeason = viewModel::selectSeason,
                        onSelectEpisode = viewModel::selectEpisode,
                        onOpenMovieSources = viewModel::openSourcesForMovie,
                        onBackFromSources = viewModel::backFromSources,
                        onSelectSubtitle = viewModel::selectSubtitle,
                        onPlayStream = viewModel::playStream,
                        onDownloadStream = viewModel::downloadStream,
                        onRetryStreams = viewModel::retryStreams,
                        onOpenAddons = viewModel::openAddonManager,
                        onClose = viewModel::closeMediaDetail,
                        modifier = Modifier.tvFocusTrap(isBlocked = isDetailBlockedByUpperLayer),
                    )
                }
            }
            if (isTvLiteMode) {
                if (showDetailNow) {
                    renderDetailOverlay()
                }
            } else {
                AnimatedVisibility(
                    visible = showDetailNow,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it / 12 }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 12 }),
                ) {
                    renderDetailOverlay()
                }
            }

            // Parental PIN prompt before Addons Manager when locked
            if (state.pendingPinForAddons) {
                ParentalPinDialog(
                    errorMessage = state.parentalPinError,
                    onConfirmPin = viewModel::verifyParentalPin,
                    onDismiss = viewModel::dismissParentalPinPrompt,
                )
            }

            // Addon manager modal dialog
            if (state.isAddonManagerOpen) {
                AddonManagerDialog(
                    addons = state.addons,
                    installState = state.addonInstallState,
                    isCinemetaInstalled = state.isCinemetaInstalled,
                    connectionTests = state.addonConnectionTests,
                    onTestAddonConnection = viewModel::testAddonConnection,
                    onInstallAddon = viewModel::installAddon,
                    onReplaceAddonUrl = viewModel::replaceAddonManifestUrl,
                    onToggleEnabled = viewModel::toggleAddonEnabled,
                    onRemoveAddon = viewModel::removeAddon,
                    onRestoreCinemeta = viewModel::restoreDefaultCinemeta,
                    onClearFeedback = viewModel::clearAddonInstallFeedback,
                    onDismiss = viewModel::closeAddonManager,
                )
            }

            // Personalization & Advanced Settings modal dialog
            if (state.isSettingsOpen) {
                SettingsDialog(
                    themePrefs = state.themePreferences,
                    language = state.language,
                    useCorsProxy = state.useCorsProxy,
                    corsProxyPrefix = state.corsProxyPrefix,
                    isGuestMode = state.authMode == AuthSessionMode.GUEST,
                    isPairedTvMode = state.authMode == AuthSessionMode.PAIRED_TV,
                    accountEmail = state.accountEmail,
                    activeProfileName = state.activeProfile?.name ?: "Principal",
                    isSyncingCloud = state.isSyncingCloud,
                    isCloudSynced = state.isCloudSynced,
                    cloudSyncMessage = state.cloudSyncMessage,
                    advancedSettings = state.advancedSettings,
                    isHardwareTv = isHardwareTv,
                    storageBreakdown = state.storageBreakdown,
                    cacheClearMessage = state.cacheClearMessage,
                    backupStatusMessage = state.backupStatusMessage,
                    githubRepoSlug = state.githubRepoSlug,
                    githubUpdateState = state.githubUpdateState,
                    onConnectGoogle = {
                        viewModel.closeSettings()
                        viewModel.startGoogleSignIn(context)
                    },
                    onOpenConnectTv = viewModel::openManualConnectTvDialog,
                    onSyncNow = viewModel::syncCloudNow,
                    onSwitchProfile = viewModel::openProfilePicker,
                    onSignOutOrSwitchAccount = { viewModel.signOutOrSwitchAccount(context) },
                    onUpdateTheme = viewModel::updateTheme,
                    onSelectLanguage = viewModel::setLanguage,
                    onUpdateCorsProxy = viewModel::setCorsProxySettings,
                    onUpdateAdvancedSettings = viewModel::updateAdvancedSettings,
                    onClearTemporaryCache = viewModel::clearTemporaryCache,
                    onExportBackupJson = viewModel::exportBackupJson,
                    onImportBackupJson = viewModel::importBackupJson,
                    onGitHubUrlChanged = viewModel::updateGitHubUpdateUrl,
                    onCheckGitHubUpdates = viewModel::checkGitHubUpdates,
                    onOpenGitHubUpdateModal = viewModel::openGitHubUpdateModal,
                    onDismiss = viewModel::closeSettings,
                )
            }

            val availableUpdate = state.githubUpdateState as? GitHubUpdateState.UpdateAvailable
            if (state.showGitHubUpdateModal && availableUpdate != null) {
                GitHubUpdateAvailableDialog(
                    update = availableUpdate,
                    onDismiss = viewModel::dismissGitHubUpdateModal,
                )
            }

            if (state.showFirebaseNoticeDialog) {
                val projId = remember { runCatching { Firebase.app.options.projectId }.getOrNull() ?: "não configurado" }
                FirebaseConfigNoticeDialog(
                    projectId = projId,
                    isConfigured = GoogleAuthHelper.isFirebaseGoogleAuthConfigured(context),
                    onRetryGoogleSignIn = {
                        viewModel.dismissFirebaseNoticeDialog()
                        viewModel.startGoogleSignIn(context)
                    },
                    onContinueGuest = viewModel::dismissFirebaseNoticeDialog,
                    onDismiss = viewModel::dismissFirebaseNoticeDialog,
                )
            }

            // Official YouTube Trailer modal
            state.trailerToPlay?.let { trailerData ->
                TrailerPlayerDialog(
                    mediaTitle = trailerData.mediaTitle,
                    trailer = trailerData.trailer,
                    onDismiss = viewModel::closeTrailer,
                )
            }

            // Integrated HLS / MP4 / P2P video player overlay (supports Mini-Player & native PiP)
            val activeStream = state.activePlayerStream
            if (activeStream != null) {
                val nextEp = remember(state.detailState, state.selectedEpisodeId) {
                    viewModel.findNextEpisode()
                }
                VideoPlayerOverlay(
                    stream = activeStream,
                    mediaTitle = state.activePlayerTitle,
                    subtitleTrack = state.activePlayerSubtitle,
                    streamsState = state.streamsState,
                    subtitlesState = state.subtitlesState,
                    advancedSettings = state.advancedSettings,
                    p2pState = if (activeStream.isP2pPlayable) p2pState else null,
                    onRetryP2p = if (activeStream.isP2pPlayable) viewModel::retryP2pStream else null,
                    nextEpisode = nextEp,
                    onNextEpisode = if (nextEp != null) viewModel::goToNextEpisode else null,
                    initialSeekMs = state.activePlayerInitialSeekMs,
                    isMinimized = state.isPlayerMinimized,
                    suppressMiniPlayer = state.isAddonManagerOpen ||
                        state.isSettingsOpen ||
                        state.pendingPinForAddons ||
                        state.trailerToPlay != null ||
                        state.showFirebaseNoticeDialog,
                    isInPipMode = isInPipMode,
                    onToggleMinimize = viewModel::togglePlayerMinimized,
                    onSwitchStream = viewModel::switchStreamInPlayer,
                    onSwitchSubtitle = viewModel::switchSubtitleInPlayer,
                    onStepSubtitleSize = viewModel::stepSubtitleSizeFromPlayer,
                    onDownloadStream = { chosen ->
                        val targetMeta = state.activePlayerMeta ?: when (val ds = state.detailState) {
                            is DetailUiState.Success -> ds.meta
                            is DetailUiState.Loading -> ds.preview
                            is DetailUiState.Error -> ds.preview
                            DetailUiState.Idle -> null
                        }
                        if (targetMeta != null) {
                            viewModel.downloadStream(targetMeta, state.activePlayerEpisode, chosen)
                        }
                    },
                    onProgressUpdate = viewModel::recordPlaybackProgress,
                    onPlayingStateChanged = onVideoPlayingChanged,
                    onClose = viewModel::closePlayer,
                )
            }

            if (isTvMode && isTvScreensaverVisible && !isInPipMode) {
                val screensaverItems = remember(state.heroItems, state.catalogSections) {
                    (state.heroItems + state.catalogSections.flatMap { it.items })
                        .distinctBy { "${it.type}:${it.id}" }
                        .take(12)
                }
                TvCinemaScreensaver(
                    items = screensaverItems,
                    onDismiss = {
                        isTvScreensaverVisible = false
                        lastTvInteractionTick++
                    },
                )
            }
        }
        }
    }
}

@Composable
private fun HomeCatalogFeed(
    state: CineStreamUiState,
    listState: LazyListState = rememberLazyListState(),
    cardWidth: Dp,
    heroBannerHeight: Dp? = null,
    gridColumns: Int,
    onItemClick: (MetaItem) -> Unit,
    onToggleFavorite: (MetaItem) -> Unit,
    onResumeContinue: (ContinueWatchingEntry) -> Unit,
    onRemoveContinue: (String) -> Unit,
    onRetrySection: (String) -> Unit,
    onLoadMoreSection: (String) -> Unit,
    onReloadCatalogs: () -> Unit,
    onOpenAddons: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme
    val isFanMadeMode = state.activeFilter == HomeFilter.FAN_MADE
    val defaultNames = state.defaultAddonNames

    val isAnimesMode = state.activeFilter == HomeFilter.ANIMES
    val effectiveFilters = remember(state.advancedFilters, isAnimesMode) {
        if (isAnimesMode && state.advancedFilters.typeFilter == com.example.data.model.TypeFilterOption.ANIME) {
            state.advancedFilters.copy(typeFilter = com.example.data.model.TypeFilterOption.ALL)
        } else {
            state.advancedFilters
        }
    }
    val hasEffectiveFilters = effectiveFilters.hasActiveFilters()
    // Apply client-side advanced filters/sorting without mutating raw paginated items
    val displaySections = remember(state.catalogSections, effectiveFilters, defaultNames, isFanMadeMode) {
        if (!effectiveFilters.hasActiveFilters() || isFanMadeMode) {
            state.catalogSections.map { sec ->
                if (isFanMadeMode && effectiveFilters.sortBy != com.example.data.model.SortOption.DEFAULT) {
                    sec.copy(
                        items = effectiveFilters.copy(fanMadeOnly = false).applyTo(sec.items, defaultNames)
                    )
                } else {
                    sec
                }
            }
        } else {
            state.catalogSections.map { sec ->
                if (sec.isLoading) {
                    sec
                } else {
                    sec.copy(items = effectiveFilters.applyTo(sec.items, defaultNames))
                }
            }
        }
    }

    if (state.hasLoadedInitialAddons && displaySections.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cs.surfaceVariant, RoundedCornerShape(18.dp))
                    .border(1.dp, cs.outlineVariant, RoundedCornerShape(18.dp))
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = if (isFanMadeMode) Icons.Rounded.AutoAwesome else Icons.Rounded.Extension,
                    contentDescription = null,
                    tint = if (isFanMadeMode) AmberWarning else cs.primary,
                    modifier = Modifier.size(44.dp),
                )
                Text(
                    text = if (isFanMadeMode) strings.fanMadeSectionTitle else strings.homeNoCatalogsTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = cs.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (isFanMadeMode) strings.fanMadeEmptyHint else strings.homeNoCatalogsSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onReloadCatalogs,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .tvFocusHighlight(shape = RoundedCornerShape(10.dp), focusedScale = 1.04f)
                        .testTag("reload_catalogs_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "Recarregar Catálogos", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onOpenAddons,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .tvFocusHighlight(shape = RoundedCornerShape(10.dp), focusedScale = 1.04f)
                        .testTag("empty_state_open_addons"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Extension,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = strings.myAddons)
                }
            }
        }
        return
    }

    val primaryGridSection = remember(state.activeFilter, displaySections) {
        if (state.activeFilter == HomeFilter.MOVIES ||
            state.activeFilter == HomeFilter.SERIES ||
            state.activeFilter == HomeFilter.ANIMES
        ) {
            displaySections.firstOrNull { !it.isLoading && it.items.isNotEmpty() }
        } else {
            null
        }
    }
    val gridRows = remember(primaryGridSection?.items, gridColumns) {
        primaryGridSection?.items?.chunked(gridColumns).orEmpty()
    }

    val shouldLoadMoreGrid by remember(
        primaryGridSection?.key,
        primaryGridSection?.hasMore,
        primaryGridSection?.isLoadingMore,
        gridRows.size,
    ) {
        derivedStateOf {
            val sec = primaryGridSection ?: return@derivedStateOf false
            if (!sec.hasMore || sec.isLoadingMore) return@derivedStateOf false
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 3
        }
    }

    LaunchedEffect(shouldLoadMoreGrid, primaryGridSection?.key) {
        val sec = primaryGridSection
        if (shouldLoadMoreGrid && sec != null) {
            onLoadMoreSection(sec.key)
        }
    }

    val heroItems = remember(state.heroItems, state.featuredItem) {
        state.heroItems.ifEmpty { listOfNotNull(state.featuredItem) }
    }

    val context = LocalContext.current
    val availableUpdate = state.githubUpdateState as? GitHubUpdateState.UpdateAvailable

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
    ) {
        if (availableUpdate != null) {
            item(key = "home_github_update_banner") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(cs.primaryContainer.copy(alpha = 0.85f))
                        .border(1.dp, cs.primary.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                        .padding(14.dp)
                        .testTag("home_update_banner"),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Nova atualização disponível: v${availableUpdate.latestVersion.removePrefix("v").removePrefix("V")}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = cs.onPrimaryContainer,
                            )
                            if (availableUpdate.releaseNotes.isNotBlank()) {
                                Text(
                                    text = availableUpdate.releaseNotes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onPrimaryContainer.copy(alpha = 0.9f),
                                )
                            }
                        }
                    }
                    Button(
                        onClick = {
                            val targetUrl = availableUpdate.releaseUrl.ifBlank { DEFAULT_GITHUB_RELEASES_LATEST_URL }
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.primary,
                            contentColor = cs.onPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(10.dp), focusedScale = 1.03f)
                            .testTag("home_update_now_button"),
                    ) {
                        Text(text = "Atualizar Agora", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (isFanMadeMode) {
            item(key = "fan_made_banner") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(AmberWarning.copy(alpha = 0.14f))
                        .border(1.dp, AmberWarning.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = AmberWarning,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.fanMadeSectionTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onBackground,
                        )
                        Text(
                            text = strings.fanMadeSearchBanner,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (heroItems.isNotEmpty() && !isFanMadeMode && !hasEffectiveFilters) {
            item(key = "hero_spotlight_rotating") {
                RotatingHeroBanner(
                    items = heroItems,
                    isFavorite = state::isFavorite,
                    onOpenDetail = onItemClick,
                    onToggleFavorite = onToggleFavorite,
                    bannerHeight = heroBannerHeight,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
        }

        if (state.activeContinueWatching.isNotEmpty() && !isFanMadeMode && !isAnimesMode && !hasEffectiveFilters) {
            item(key = "continue_watching_row") {
                ContinueWatchingRow(
                    entries = state.activeContinueWatching,
                    onResume = onResumeContinue,
                    onRemove = onRemoveContinue,
                    cardWidth = cardWidth + 8.dp,
                )
            }
        }

        if (state.activeFavorites.isNotEmpty() && !isFanMadeMode && !isAnimesMode && !hasEffectiveFilters) {
            item(key = "favorites_row") {
                FavoritesRow(
                    favorites = state.activeFavorites,
                    onItemClick = onItemClick,
                    cardWidth = cardWidth,
                )
            }
        }

        val allCatalogsEmptyAndIdle = displaySections.isNotEmpty() &&
            displaySections.all { !it.isLoading && it.items.isEmpty() }
        if (allCatalogsEmptyAndIdle && !state.advancedFilters.hasActiveFilters()) {
            item(key = "reload_all_catalogs_banner") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(cs.surfaceVariant)
                        .border(1.dp, cs.outlineVariant, RoundedCornerShape(14.dp))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Nenhum título carregado no momento. Verifique sua conexão e tente novamente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Button(
                        onClick = onReloadCatalogs,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.primary,
                            contentColor = cs.onPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .tvFocusHighlight(shape = RoundedCornerShape(10.dp), focusedScale = 1.04f)
                            .testTag("reload_all_catalogs_banner_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Recarregar Catálogos", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        items(
            items = displaySections,
            key = { it.key },
            contentType = { "carousel_section" },
        ) { section ->
            CatalogCarouselSection(
                section = section,
                onItemClick = onItemClick,
                onRetry = { onRetrySection(section.key) },
                onLoadMore = { onLoadMoreSection(section.key) },
                cardWidth = cardWidth,
            )
        }

        if (primaryGridSection != null) {
            item(key = "grid_divider_${primaryGridSection.key}") {
                HorizontalDivider(
                    color = cs.outlineVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                )
            }

            item(key = "grid_header_${primaryGridSection.key}") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = strings.allCatalogTitle(primaryGridSection.displayTitle),
                        style = MaterialTheme.typography.titleLarge,
                        color = cs.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(cs.surfaceVariant)
                            .border(1.dp, cs.outlineVariant, CircleShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = strings.itemsCount(primaryGridSection.items.size),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
            }

            items(
                items = gridRows.withIndex().toList(),
                key = { (rowIndex, _) -> "grid_row_${primaryGridSection.key}_$rowIndex" },
                contentType = { "grid_row" },
            ) { (_, rowItems) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowItems.forEach { item ->
                        MediaPosterCard(
                            item = item,
                            onClick = { onItemClick(item) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(gridColumns - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            if (primaryGridSection.hasMore || primaryGridSection.isLoadingMore) {
                item(key = "grid_load_more_${primaryGridSection.key}") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        OutlinedButton(
                            onClick = { onLoadMoreSection(primaryGridSection.key) },
                            enabled = !primaryGridSection.isLoadingMore,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = cs.surfaceVariant,
                                contentColor = cs.onSurface,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("grid_load_more_button"),
                        ) {
                            if (primaryGridSection.isLoadingMore) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = cs.primary,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.loadingMore,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = cs.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.loadMore,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "home_footer_version") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                HorizontalDivider(
                    color = cs.outlineVariant.copy(alpha = 0.5f),
                    modifier = Modifier.padding(bottom = 10.dp),
                )
                Text(
                    text = "CineStream v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = cs.onSurfaceVariant.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("home_footer_version_text"),
                )
            }
        }
    }
}

@Composable
private fun SearchResultsView(
    state: CineStreamUiState,
    columns: Int,
    onItemClick: (MetaItem) -> Unit,
) {
    val strings = LocalAppStrings.current
    val cs = MaterialTheme.colorScheme
    val defaultNames = state.defaultAddonNames
    val filteredResults = remember(state.searchResults, state.advancedFilters, defaultNames) {
        state.advancedFilters.applyTo(state.searchResults, defaultNames)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = strings.searchResultsTitle(state.searchQuery.trim()),
                style = MaterialTheme.typography.titleLarge,
                color = cs.onBackground,
                modifier = Modifier.weight(1f),
            )
            if (filteredResults.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(cs.surfaceVariant)
                        .border(1.dp, cs.outlineVariant, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = strings.itemsCount(filteredResults.size),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurfaceVariant,
                    )
                }
            }
        }

        when {
            state.isSearching -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(color = cs.primary)
                        Text(
                            text = strings.searchSearching,
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
            }
            state.searchError != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = state.searchError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            filteredResults.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SearchOff,
                            contentDescription = null,
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(44.dp),
                        )
                        Text(
                            text = if (state.searchResults.isNotEmpty() && state.advancedFilters.hasActiveFilters()) {
                                strings.noMatchingFilterResults
                            } else {
                                strings.searchNoResults(state.searchQuery.trim())
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = cs.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(
                        items = filteredResults,
                        key = { "search:${it.type}:${it.id}" },
                        contentType = { "search_poster" },
                    ) { item ->
                        MediaPosterCard(
                            item = item,
                            onClick = { onItemClick(item) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}
