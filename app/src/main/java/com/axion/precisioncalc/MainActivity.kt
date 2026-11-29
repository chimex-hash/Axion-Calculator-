package com.axion.precisioncalc

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.axion.precisioncalc.data.HistoryEntry
import com.axion.precisioncalc.domain.AngleMode
import com.axion.precisioncalc.domain.ScientificEngine
import com.axion.precisioncalc.ui.AppMode
import com.axion.precisioncalc.ui.CalculatorViewModel
import com.axion.precisioncalc.ui.components.AnimatedOnboardingOverlay
import com.axion.precisioncalc.ui.components.rememberAxionHapticTrigger
import com.axion.precisioncalc.ui.screens.CalculatorScreen
import com.axion.precisioncalc.widget.WidgetPromptHelper
import com.axion.precisioncalc.ui.screens.CurrencyConverterScreen
import com.axion.precisioncalc.ui.screens.EverydayMoneyScreen
import com.axion.precisioncalc.ui.screens.StudentHubScreen
import com.axion.precisioncalc.ui.screens.UnitConverterScreen
import com.axion.precisioncalc.ui.theme.AxionCalculatorTheme
import com.axion.precisioncalc.ui.theme.LocalAxionPalette
import com.axion.precisioncalc.ui.theme.TabularPreviewStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.startapp.sdk.adsbase.StartAppAd
import com.startapp.sdk.adsbase.StartAppSDK

class MainActivity : ComponentActivity() {

    private var pendingLaunchTarget by mutableStateOf<String?>(null)

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initStartIoSdk()
        enableEdgeToEdge()
        pendingLaunchTarget = extractLaunchTarget(intent)

        setContent {
            val vm: CalculatorViewModel = viewModel()
            val state by vm.uiState.collectAsState()
            val windowSizeClass = calculateWindowSizeClass(this)
            val launchTarget = pendingLaunchTarget

            // Apply widget deep-link target immediately without blocking frame 1
            LaunchedEffect(vm, launchTarget) {
                if (launchTarget != null) {
                    vm.applyLaunchDeepLink(launchTarget)
                    pendingLaunchTarget = null
                }
            }

            // Hydrate persisted theme, history, and preferences asynchronously after frame 1
            LaunchedEffect(vm) {
                vm.startAsyncHydration()
            }

            // Collect foldable posture asynchronously so WindowInfoTracker never delays frame 1
            val foldingFeature by produceState<FoldingFeature?>(initialValue = null, this) {
                val tracker = withContext(Dispatchers.Default) {
                    WindowInfoTracker.getOrCreate(this@MainActivity)
                }
                tracker.windowLayoutInfo(this@MainActivity).collect { layoutInfo ->
                    value = layoutInfo.displayFeatures
                        .filterIsInstance<FoldingFeature>()
                        .firstOrNull()
                }
            }

            val density = LocalDensity.current
            val currentFold = foldingFeature
            val hingeWidthDp = if (currentFold != null &&
                currentFold.orientation == FoldingFeature.Orientation.VERTICAL &&
                currentFold.isSeparating
            ) {
                with(density) { currentFold.bounds.width().toDp() }
            } else {
                0.dp
            }

            val isSplitPane = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact ||
                windowSizeClass.heightSizeClass == WindowHeightSizeClass.Compact ||
                (currentFold != null && currentFold.state == FoldingFeature.State.HALF_OPENED)

            AxionCalculatorTheme(darkTheme = state.isDarkTheme) {
                AxionAppShell(
                    vm = vm,
                    isSplitPane = isSplitPane,
                    hingeWidthDp = hingeWidthDp
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractLaunchTarget(intent)?.let { target ->
            pendingLaunchTarget = target
        }
    }

    private fun extractLaunchTarget(intent: Intent?): String? {
        if (intent == null) return null
        val fromExtra = intent.getStringExtra(EXTRA_WIDGET_TARGET)
        if (!fromExtra.isNullOrBlank()) return fromExtra
        return intent.data?.lastPathSegment?.takeIf { it.isNotBlank() }
    }

    private fun initStartIoSdk() {
        if (!isStartIoInitialized) {
            isStartIoInitialized = true
            try {
                StartAppSDK.init(this, STARTAPP_APP_ID, false)
                StartAppAd.disableSplash()
                StartAppSDK.setTestAdsEnabled(BuildConfig.DEBUG)
            } catch (_: Exception) {
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_DEEP_LINK = "com.axion.precisioncalc.ACTION_WIDGET_DEEP_LINK"
        const val EXTRA_WIDGET_TARGET = "com.axion.precisioncalc.EXTRA_WIDGET_TARGET"
        const val TARGET_CALCULATOR = "calculator"
        const val TARGET_CURRENCY = "currency"
        const val TARGET_EXPENSE_SCRATCHPAD = "expense_scratchpad"
        private const val STARTAPP_APP_ID = "210929690"
        private var isStartIoInitialized = false
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AxionAppShell(
    vm: CalculatorViewModel,
    isSplitPane: Boolean,
    hingeWidthDp: androidx.compose.ui.unit.Dp
) {
    val state by vm.uiState.collectAsState()
    val palette = LocalAxionPalette.current
    val context = LocalContext.current
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showHistorySheet by remember { mutableStateOf(false) }
    val triggerHaptic = rememberAxionHapticTrigger(state.hapticsEnabled)
    val showOnboarding = state.hasHydratedPreferences && !state.onboardingCompleted

    val isDrawerOpening = drawerState.targetValue == DrawerValue.Open
    val menuRotation by animateFloatAsState(
        targetValue = if (isDrawerOpening) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "menuIconRotation"
    )

    // Predictive Back handling for overlays before app exit
    BackHandler(enabled = showOnboarding || showHistorySheet || drawerState.isOpen) {
        when {
            showOnboarding -> vm.completeOnboarding()
            showHistorySheet -> showHistorySheet = false
            drawerState.isOpen -> scope.launch { drawerState.close() }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !showOnboarding,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = palette.surfacePanel,
                drawerContentColor = palette.textPrimary
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StaggeredDrawerItem(visible = isDrawerOpening, index = 0) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = stringResource(R.string.app_name),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = stringResource(R.string.drawer_section_modes),
                                fontSize = 12.sp,
                                color = palette.textMuted
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }

                    val drawerModes = listOf(
                        Triple(AppMode.CALCULATOR, R.string.nav_scientific, Icons.Default.Calculate),
                        Triple(AppMode.STUDENT_HUB, R.string.nav_student_hub, Icons.Default.School),
                        Triple(AppMode.EVERYDAY_MONEY, R.string.nav_everyday_money, Icons.Default.AccountBalanceWallet),
                        Triple(AppMode.UNIT_CONVERTER, R.string.nav_unit_converter, Icons.Default.Straighten),
                        Triple(AppMode.CURRENCY_CONVERTER, R.string.nav_currency_converter, Icons.Default.CurrencyExchange)
                    )

                    drawerModes.forEachIndexed { idx, (mode, labelRes, iconVector) ->
                        StaggeredDrawerItem(visible = isDrawerOpening, index = idx + 1) {
                            AnimatedDrawerModeItem(
                                label = stringResource(labelRes),
                                icon = iconVector,
                                selected = state.mode == mode,
                                onClick = {
                                    triggerHaptic()
                                    if (mode != AppMode.CALCULATOR) {
                                        showHistorySheet = false
                                    }
                                    vm.setMode(mode)
                                    scope.launch { drawerState.close() }
                                }
                            )
                        }
                    }

                    StaggeredDrawerItem(visible = isDrawerOpening, index = 6) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 14.dp),
                                color = palette.keyBorder
                            )

                            Text(
                                text = stringResource(R.string.drawer_section_appearance),
                                fontSize = 12.sp,
                                color = palette.textMuted
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(R.string.setting_dark_mode), color = palette.textPrimary)
                                Switch(checked = state.isDarkTheme, onCheckedChange = { vm.setDarkTheme(it) })
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(R.string.setting_haptics), color = palette.textPrimary)
                                Switch(checked = state.hapticsEnabled, onCheckedChange = { vm.setHapticsEnabled(it) })
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(R.string.setting_default_angle), color = palette.textPrimary)
                                Surface(
                                    onClick = {
                                        val next = if (state.defaultAngleMode == AngleMode.DEG) AngleMode.RAD else AngleMode.DEG
                                        vm.setDefaultAngleMode(next)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = palette.keyOperatorSurface,
                                    border = BorderStroke(1.dp, palette.keyOperatorBorder)
                                ) {
                                    Text(
                                        text = state.defaultAngleMode.name,
                                        color = palette.accentCyan,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    StaggeredDrawerItem(visible = isDrawerOpening, index = 7) {
                        val shareSubject = stringResource(R.string.share_axion_subject)
                        val shareText = stringResource(R.string.share_axion_text)
                        val shareTitle = stringResource(R.string.share_axion)
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 14.dp),
                                color = palette.keyBorder
                            )
                            Surface(
                                onClick = {
                                    triggerHaptic()
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, shareSubject)
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    try {
                                        context.startActivity(Intent.createChooser(sendIntent, shareTitle))
                                    } catch (_: Exception) {
                                    }
                                    scope.launch { drawerState.close() }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = palette.keyDigitSurface,
                                border = BorderStroke(1.dp, palette.keyBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = null,
                                        tint = palette.accentCyan,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Text(
                                        text = shareTitle,
                                        color = palette.textPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    StaggeredDrawerItem(visible = isDrawerOpening, index = 8) {
                        Surface(
                            onClick = {
                                triggerHaptic()
                                WidgetPromptHelper.requestPinWidget(context)
                                scope.launch { drawerState.close() }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = palette.keyDigitSurface,
                            border = BorderStroke(1.dp, palette.keyBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Dashboard,
                                    contentDescription = null,
                                    tint = palette.accentCyan,
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = "Add Home Screen Widget",
                                    color = palette.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            containerColor = palette.background,
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        triggerHaptic()
                        scope.launch {
                            if (drawerState.isOpen) drawerState.close() else drawerState.open()
                        }
                    }) {
                        Crossfade(
                            targetState = isDrawerOpening,
                            animationSpec = tween(durationMillis = 180),
                            label = "menuIconCrossfade"
                        ) { open ->
                            Icon(
                                imageVector = if (open) Icons.Default.Close else Icons.Default.Menu,
                                contentDescription = stringResource(R.string.cd_open_menu),
                                tint = if (open) palette.accentCyan else palette.textPrimary,
                                modifier = Modifier.graphicsLayer {
                                    rotationZ = menuRotation
                                }
                            )
                        }
                    }

                    if (state.mode == AppMode.CALCULATOR) {
                        Surface(
                            onClick = {
                                triggerHaptic()
                                vm.toggleAngleMode()
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = palette.keyOperatorSurface,
                            border = BorderStroke(1.dp, palette.keyOperatorBorder)
                        ) {
                            Text(
                                text = if (state.angleMode == AngleMode.DEG) {
                                    stringResource(R.string.angle_deg)
                                } else {
                                    stringResource(R.string.angle_rad)
                                },
                                color = palette.accentCyan,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                    } else {
                        Text(
                            text = when (state.mode) {
                                AppMode.STUDENT_HUB -> stringResource(R.string.nav_student_hub)
                                AppMode.EVERYDAY_MONEY -> stringResource(R.string.nav_everyday_money)
                                AppMode.UNIT_CONVERTER -> stringResource(R.string.nav_unit_converter)
                                AppMode.CURRENCY_CONVERTER -> stringResource(R.string.nav_currency_converter)
                                AppMode.CALCULATOR -> stringResource(R.string.nav_scientific)
                            },
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp
                        )
                    }

                    if (state.mode == AppMode.CALCULATOR) {
                        IconButton(onClick = {
                            triggerHaptic()
                            showHistorySheet = true
                        }) {
                            Icon(
                                Icons.Default.History,
                                contentDescription = stringResource(R.string.cd_open_history),
                                tint = palette.textSecondary
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(48.dp))
                    }
                }
            }
        ) { innerPadding ->
            val contentMod = Modifier.padding(innerPadding)
            AnimatedContent(
                targetState = state.mode,
                transitionSpec = {
                    (fadeIn(tween(180)) + slideInHorizontally(tween(180)) { it / 20 }) togetherWith
                        (fadeOut(tween(150)) + slideOutHorizontally(tween(150)) { -it / 20 })
                },
                label = "appModeTransition"
            ) { targetMode ->
                when (targetMode) {
                    AppMode.CALCULATOR -> CalculatorScreen(state, vm, isSplitPane, hingeWidthDp, contentMod)
                    AppMode.STUDENT_HUB -> StudentHubScreen(state, vm, isSplitPane, hingeWidthDp, contentMod)
                    AppMode.EVERYDAY_MONEY -> EverydayMoneyScreen(state, vm, isSplitPane, hingeWidthDp, contentMod)
                    AppMode.UNIT_CONVERTER -> UnitConverterScreen(state, vm, isSplitPane, hingeWidthDp, contentMod)
                    AppMode.CURRENCY_CONVERTER -> CurrencyConverterScreen(state, vm, isSplitPane, hingeWidthDp, contentMod)
                }
            }
        }
    }

    AnimatedHistorySheetOverlay(
        visible = showHistorySheet && state.mode == AppMode.CALCULATOR,
        history = state.history,
        hapticsEnabled = state.hapticsEnabled,
        onDismiss = { showHistorySheet = false },
        onSelectEntry = { entry ->
            vm.loadHistoryEntry(entry)
            showHistorySheet = false
        },
        onDeleteEntry = { entryId -> vm.deleteHistoryEntry(entryId) },
        onClearHistory = { vm.clearHistory() }
    )

    AnimatedOnboardingOverlay(
        visible = showOnboarding,
        hapticsEnabled = state.hapticsEnabled,
        onComplete = { vm.completeOnboarding() }
    )
}

@Composable
private fun AnimatedHistorySheetOverlay(
    visible: Boolean,
    history: List<HistoryEntry>,
    hapticsEnabled: Boolean,
    onDismiss: () -> Unit,
    onSelectEntry: (HistoryEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onClearHistory: () -> Unit
) {
    val palette = LocalAxionPalette.current
    val triggerHaptic = rememberAxionHapticTrigger(hapticsEnabled)

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(150))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.58f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(
                    animationSpec = spring(dampingRatio = 0.75f, stiffness = 500f),
                    initialOffsetY = { it }
                ) + fadeIn(tween(180)),
                exit = slideOutVertically(
                    animationSpec = spring(dampingRatio = 0.75f, stiffness = 500f),
                    targetOffsetY = { it }
                ) + fadeOut(tween(150))
            ) {
                Surface(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = palette.surfacePanel,
                    contentColor = palette.textPrimary,
                    border = BorderStroke(1.dp, palette.keyBorder),
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .safeDrawingPadding()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(bottom = 10.dp)
                                .size(width = 36.dp, height = 4.dp)
                                .clip(CircleShape)
                                .background(palette.keyBorder)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.history_title),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (history.isNotEmpty()) {
                                    TextButton(onClick = {
                                        triggerHaptic()
                                        onClearHistory()
                                    }) {
                                        Text(stringResource(R.string.history_clear), color = palette.errorText)
                                    }
                                }
                                IconButton(onClick = {
                                    triggerHaptic()
                                    onDismiss()
                                }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close history",
                                        tint = palette.textSecondary
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        if (history.isEmpty()) {
                            Text(
                                text = stringResource(R.string.history_empty),
                                color = palette.textMuted,
                                modifier = Modifier.padding(vertical = 28.dp)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 360.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 10.dp)
                            ) {
                                itemsIndexed(history, key = { _, item -> item.id }) { index, entry ->
                                    StaggeredHistoryCard(
                                        index = index,
                                        entry = entry,
                                        onSelect = {
                                            triggerHaptic()
                                            onSelectEntry(entry)
                                        },
                                        onDelete = {
                                            triggerHaptic()
                                            onDeleteEntry(entry.id)
                                        },
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun StaggeredHistoryCard(
    index: Int,
    entry: HistoryEntry,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAxionPalette.current
    val startY = with(LocalDensity.current) { 16.dp.toPx() }
    val alpha = remember { Animatable(0f) }
    val translationY = remember { Animatable(startY) }

    LaunchedEffect(Unit) {
        delay(minOf(index, 12) * 30L)
        coroutineScope {
            launch {
                alpha.animateTo(1f, tween(durationMillis = 190))
            }
            launch {
                translationY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 500f)
                )
            }
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
        label = "historyCardScale"
    )
    val glow by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
        label = "historyCardGlow"
    )

    Surface(
        onClick = onSelect,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(16.dp),
        color = palette.keyDigitSurface,
        border = BorderStroke(1.dp, lerp(palette.keyBorder, palette.accentCyan, glow * 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                this.alpha = alpha.value
                this.translationY = translationY.value
                this.scaleX = scale
                this.scaleY = scale
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_history_item),
                    tint = palette.textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "${ScientificEngine.formatExpressionForDisplay(entry.expression)} (${entry.angleMode.name})",
                    color = palette.textMuted,
                    fontSize = 13.sp,
                    textAlign = TextAlign.End
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "= ${ScientificEngine.formatNumberForDisplay(entry.result)}",
                    style = TabularPreviewStyle.copy(
                        color = palette.accentCyan,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.End
                    )
                )
            }
        }
    }
}

@Composable
private fun StaggeredDrawerItem(
    visible: Boolean,
    index: Int,
    content: @Composable () -> Unit
) {
    val startOffsetPx = with(LocalDensity.current) { -36.dp.toPx() }
    val alpha = remember { Animatable(0f) }
    val translationX = remember { Animatable(startOffsetPx) }

    LaunchedEffect(visible) {
        if (visible) {
            delay(index * 35L)
            coroutineScope {
                launch {
                    alpha.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = 0.55f, stiffness = 480f)
                    )
                }
                launch {
                    translationX.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = 0.55f, stiffness = 480f)
                    )
                }
            }
        } else {
            alpha.snapTo(0f)
            translationX.snapTo(startOffsetPx)
        }
    }

    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                this.alpha = alpha.value
                this.translationX = translationX.value
            }
    ) {
        content()
    }
}

@Composable
private fun AnimatedDrawerModeItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalAxionPalette.current
    val containerColor by animateColorAsState(
        targetValue = if (selected) palette.keyOperatorSurface else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "drawerPillContainer"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.accentCyan.copy(alpha = 0.45f) else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "drawerPillBorder"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) palette.accentCyan else palette.textPrimary,
        animationSpec = tween(durationMillis = 180),
        label = "drawerPillContent"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                color = contentColor,
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    }
}
