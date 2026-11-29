package com.axion.precisioncalc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.axion.precisioncalc.domain.AngleMode
import com.axion.precisioncalc.domain.ScientificEngine
import com.axion.precisioncalc.ui.AppMode
import com.axion.precisioncalc.ui.CalculatorViewModel
import com.axion.precisioncalc.ui.components.rememberAxionHapticTrigger
import com.axion.precisioncalc.ui.screens.CalculatorScreen
import com.axion.precisioncalc.ui.screens.CurrencyConverterScreen
import com.axion.precisioncalc.ui.screens.EverydayMoneyScreen
import com.axion.precisioncalc.ui.screens.StudentHubScreen
import com.axion.precisioncalc.ui.screens.UnitConverterScreen
import com.axion.precisioncalc.ui.theme.AxionCalculatorTheme
import com.axion.precisioncalc.ui.theme.LocalAxionPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val vm: CalculatorViewModel = viewModel()
            val state by vm.uiState.collectAsState()
            val windowSizeClass = calculateWindowSizeClass(this)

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
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showHistorySheet by remember { mutableStateOf(false) }
    val triggerHaptic = rememberAxionHapticTrigger(state.hapticsEnabled)

    // Predictive Back handling for overlays before app exit
    BackHandler(enabled = showHistorySheet || drawerState.isOpen) {
        when {
            showHistorySheet -> showHistorySheet = false
            drawerState.isOpen -> scope.launch { drawerState.close() }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = true,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = palette.surfacePanel,
                drawerContentColor = palette.textPrimary
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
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
                    Spacer(modifier = Modifier.height(8.dp))

                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.nav_scientific)) },
                        icon = { Icon(Icons.Default.Calculate, contentDescription = null) },
                        selected = state.mode == AppMode.CALCULATOR,
                        onClick = {
                            triggerHaptic()
                            vm.setMode(AppMode.CALCULATOR)
                            scope.launch { drawerState.close() }
                        }
                    )
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.nav_student_hub)) },
                        icon = { Icon(Icons.Default.School, contentDescription = null) },
                        selected = state.mode == AppMode.STUDENT_HUB,
                        onClick = {
                            triggerHaptic()
                            showHistorySheet = false
                            vm.setMode(AppMode.STUDENT_HUB)
                            scope.launch { drawerState.close() }
                        }
                    )
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.nav_everyday_money)) },
                        icon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = null) },
                        selected = state.mode == AppMode.EVERYDAY_MONEY,
                        onClick = {
                            triggerHaptic()
                            showHistorySheet = false
                            vm.setMode(AppMode.EVERYDAY_MONEY)
                            scope.launch { drawerState.close() }
                        }
                    )
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.nav_unit_converter)) },
                        icon = { Icon(Icons.Default.Straighten, contentDescription = null) },
                        selected = state.mode == AppMode.UNIT_CONVERTER,
                        onClick = {
                            triggerHaptic()
                            showHistorySheet = false
                            vm.setMode(AppMode.UNIT_CONVERTER)
                            scope.launch { drawerState.close() }
                        }
                    )
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.nav_currency_converter)) },
                        icon = { Icon(Icons.Default.CurrencyExchange, contentDescription = null) },
                        selected = state.mode == AppMode.CURRENCY_CONVERTER,
                        onClick = {
                            triggerHaptic()
                            showHistorySheet = false
                            vm.setMode(AppMode.CURRENCY_CONVERTER)
                            scope.launch { drawerState.close() }
                        }
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp), color = palette.keyBorder)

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
                        scope.launch { drawerState.open() }
                    }) {
                        Icon(
                            Icons.Default.Menu,
                            contentDescription = stringResource(R.string.cd_open_menu),
                            tint = palette.textPrimary
                        )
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
            when (state.mode) {
                AppMode.CALCULATOR -> CalculatorScreen(state, vm, isSplitPane, hingeWidthDp, contentMod)
                AppMode.STUDENT_HUB -> StudentHubScreen(state, vm, isSplitPane, hingeWidthDp, contentMod)
                AppMode.EVERYDAY_MONEY -> EverydayMoneyScreen(state, vm, isSplitPane, hingeWidthDp, contentMod)
                AppMode.UNIT_CONVERTER -> UnitConverterScreen(state, vm, isSplitPane, hingeWidthDp, contentMod)
                AppMode.CURRENCY_CONVERTER -> CurrencyConverterScreen(state, vm, isSplitPane, hingeWidthDp, contentMod)
            }
        }
    }

    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            containerColor = palette.surfacePanel,
            contentColor = palette.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.history_title), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    if (state.history.isNotEmpty()) {
                        TextButton(onClick = { vm.clearHistory() }) {
                            Text(stringResource(R.string.history_clear), color = palette.errorText)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (state.history.isEmpty()) {
                    Text(
                        text = stringResource(R.string.history_empty),
                        color = palette.textMuted,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.height(320.dp)) {
                        items(state.history, key = { it.id }) { entry ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        vm.loadHistoryEntry(entry)
                                        showHistorySheet = false
                                    }
                                    .padding(vertical = 10.dp)
                            ) {
                                Text(
                                    text = "${ScientificEngine.formatExpressionForDisplay(entry.expression)} (${entry.angleMode.name})",
                                    color = palette.textMuted,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "= ${ScientificEngine.formatNumberForDisplay(entry.result)}",
                                    color = palette.accentCyan,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            HorizontalDivider(color = palette.keyBorder.copy(alpha = 0.5f))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
