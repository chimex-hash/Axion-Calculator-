package com.axion.precisioncalc.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axion.precisioncalc.domain.CourseEntry
import com.axion.precisioncalc.domain.GpaScale
import com.axion.precisioncalc.domain.StudentHubEngine
import com.axion.precisioncalc.ui.CalculatorUiState
import com.axion.precisioncalc.ui.CalculatorViewModel
import com.axion.precisioncalc.ui.components.rememberAxionHapticTrigger
import com.axion.precisioncalc.ui.theme.LocalAxionPalette
import com.axion.precisioncalc.ui.theme.TabularPreviewStyle
import java.util.Locale

private enum class StudentHubTab {
    CGPA, SOLVERS
}

private enum class SolverSubTab {
    QUADRATIC, STATISTICS
}

@Composable
fun StudentHubScreen(
    state: CalculatorUiState,
    viewModel: CalculatorViewModel,
    isSplitPane: Boolean,
    hingeWidthDp: Dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalAxionPalette.current
    val triggerHaptic = rememberAxionHapticTrigger(state.hapticsEnabled)
    var activeTab by rememberSaveable { mutableStateOf(StudentHubTab.CGPA) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(horizontal = if (isSplitPane) 16.dp else 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Tab Switcher: CGPA Calculator vs Step Solvers
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.surfacePanel,
            border = BorderStroke(1.dp, palette.keyBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HubTabButton(
                    label = "CGPA Calculator",
                    selected = activeTab == StudentHubTab.CGPA,
                    onClick = {
                        triggerHaptic()
                        activeTab = StudentHubTab.CGPA
                    },
                    icon = {
                        Icon(
                            Icons.Default.School,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
                HubTabButton(
                    label = "Step Solvers",
                    selected = activeTab == StudentHubTab.SOLVERS,
                    onClick = {
                        triggerHaptic()
                        activeTab = StudentHubTab.SOLVERS
                    },
                    icon = {
                        Icon(
                            Icons.Default.Functions,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    (fadeIn(tween(180)) + slideInHorizontally(tween(180)) { it / 24 }) togetherWith
                        (fadeOut(tween(150)) + slideOutHorizontally(tween(150)) { -it / 24 })
                },
                label = "studentHubTabTransition"
            ) { targetTab ->
                when (targetTab) {
                    StudentHubTab.CGPA -> CgpaCalculatorSection(
                        state = state,
                        viewModel = viewModel,
                        isSplitPane = isSplitPane,
                        hingeWidthDp = hingeWidthDp
                    )
                    StudentHubTab.SOLVERS -> StepSolversSection(
                        hapticsEnabled = state.hapticsEnabled,
                        isSplitPane = isSplitPane,
                        hingeWidthDp = hingeWidthDp
                    )
                }
            }
        }
    }
}

@Composable
private fun HubTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAxionPalette.current
    val containerColor by animateColorAsState(
        targetValue = if (selected) palette.keyOperatorSurface else palette.surfacePanel,
        animationSpec = tween(durationMillis = 180),
        label = "hubTabContainer"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) palette.accentCyan else palette.textSecondary,
        animationSpec = tween(durationMillis = 180),
        label = "hubTabContent"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.accentCyan else palette.surfacePanel,
        animationSpec = tween(durationMillis = 180),
        label = "hubTabBorder"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.padding(end = 6.dp)) { icon() }
            Text(
                text = label,
                color = contentColor,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CgpaCalculatorSection(
    state: CalculatorUiState,
    viewModel: CalculatorViewModel,
    isSplitPane: Boolean,
    hingeWidthDp: Dp
) {
    val palette = LocalAxionPalette.current
    val triggerHaptic = rememberAxionHapticTrigger(state.hapticsEnabled)
    val summary = state.gpaSummary
    val availableGrades = remember(state.gpaScale) {
        StudentHubEngine.gradesForScale(state.gpaScale)
    }

    val animatedGpa by animateFloatAsState(
        targetValue = summary.gpa.toFloat(),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
        label = "cgpaScore"
    )
    val animatedGpaText = String.format(Locale.US, "%.2f", animatedGpa)

    val summaryPanel: @Composable (Modifier) -> Unit = { mod ->
        Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.surfacePanel,
                border = BorderStroke(1.dp, palette.keyBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "CUMULATIVE GPA",
                                color = palette.textMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = "$animatedGpaText / ${if (state.gpaScale == GpaScale.FIVE_POINT) "5.00" else "4.00"}",
                                style = TabularPreviewStyle.copy(
                                    fontSize = 32.sp,
                                    color = palette.accentCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        ScaleToggleRow(
                            selectedScale = state.gpaScale,
                            onSelect = {
                                triggerHaptic()
                                viewModel.setGpaScale(it)
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatBadgeCard(
                            label = "Total Units",
                            value = summary.formattedUnits,
                            modifier = Modifier.weight(1f)
                        )
                        StatBadgeCard(
                            label = "Quality Points",
                            value = summary.formattedQualityPoints,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (state.gpaScale == GpaScale.FIVE_POINT) {
                            "Scale: A=5  B=4  C=3  D=2  E=1  F=0"
                        } else {
                            "Scale: A=4  B=3  C=2  D=1  F=0"
                        },
                        color = palette.textMuted,
                        fontSize = 11.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = {
                        triggerHaptic()
                        viewModel.addCourse()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = palette.keyOperatorSurface,
                    border = BorderStroke(1.dp, palette.accentCyan),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 11.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Add course",
                            tint = palette.accentCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Add Course",
                            color = palette.accentCyan,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (state.gpaCourses.isNotEmpty()) {
                    Surface(
                        onClick = {
                            triggerHaptic()
                            viewModel.clearCourses()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = palette.keyDigitSurface,
                        border = BorderStroke(1.dp, palette.keyBorder)
                    ) {
                        Text(
                            text = "Clear",
                            color = palette.errorText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
                        )
                    }
                }
            }
        }
    }

    val coursesPanel: @Composable (Modifier) -> Unit = { mod ->
        LazyColumn(
            modifier = mod,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            if (state.gpaCourses.isEmpty()) {
                item(key = "empty_courses") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.surfacePanel,
                        border = BorderStroke(1.dp, palette.keyBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                    ) {
                        Text(
                            text = "No courses added yet. Tap \"Add Course\" to begin calculating your GPA.",
                            color = palette.textMuted,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
            } else {
                items(state.gpaCourses, key = { it.id }) { course ->
                    CourseRowCard(
                        course = course,
                        availableGrades = availableGrades,
                        scale = state.gpaScale,
                        onUpdate = { code, units, grade ->
                            viewModel.updateCourse(course.id, code, units, grade)
                        },
                        onDelete = { viewModel.deleteCourse(course.id) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }

    if (isSplitPane) {
        Row(modifier = Modifier.fillMaxSize()) {
            summaryPanel(
                Modifier
                    .weight(0.42f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
            )
            Spacer(modifier = Modifier.width(maxOf(hingeWidthDp, 14.dp)))
            coursesPanel(
                Modifier
                    .weight(0.58f)
                    .fillMaxHeight()
            )
        }
    } else {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            summaryPanel(Modifier.fillMaxWidth())
            coursesPanel(Modifier.weight(1f).fillMaxWidth())
        }
    }
}

@Composable
private fun ScaleToggleRow(
    selectedScale: GpaScale,
    onSelect: (GpaScale) -> Unit
) {
    val palette = LocalAxionPalette.current
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(GpaScale.FIVE_POINT to "5.0", GpaScale.FOUR_POINT to "4.0").forEach { (scale, label) ->
            val active = scale == selectedScale
            Surface(
                onClick = { onSelect(scale) },
                shape = RoundedCornerShape(10.dp),
                color = if (active) palette.accentCyan.copy(alpha = 0.16f) else palette.keyDigitSurface,
                border = BorderStroke(1.dp, if (active) palette.accentCyan else palette.keyBorder)
            ) {
                Text(
                    text = label,
                    color = if (active) palette.accentCyan else palette.textSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun StatBadgeCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalAxionPalette.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.keyDigitSurface,
        border = BorderStroke(1.dp, palette.keyBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(text = label, color = palette.textMuted, fontSize = 11.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = TabularPreviewStyle.copy(
                    fontSize = 18.sp,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
private fun CourseRowCard(
    course: CourseEntry,
    availableGrades: List<String>,
    scale: GpaScale,
    onUpdate: (String, String, String) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAxionPalette.current
    val unitsNum = course.units.toDoubleOrNull() ?: 0.0
    val qp = unitsNum * StudentHubEngine.gradePoints(course.grade, scale)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.accentCyan,
        unfocusedBorderColor = palette.keyBorder,
        focusedTextColor = palette.textPrimary,
        unfocusedTextColor = palette.textPrimary,
        focusedLabelColor = palette.accentCyan,
        unfocusedLabelColor = palette.textMuted,
        cursorColor = palette.accentCyan
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.surfacePanel,
        border = BorderStroke(1.dp, palette.keyBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = course.code,
                    onValueChange = { onUpdate(it, course.units, course.grade) },
                    label = { Text("Course", fontSize = 11.sp) },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.4f)
                )
                OutlinedTextField(
                    value = course.units,
                    onValueChange = { onUpdate(course.code, it, course.grade) },
                    label = { Text("Units", fontSize = 11.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(0.8f)
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = "Delete course",
                        tint = palette.errorText
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    for (g in availableGrades) {
                        val selected = course.grade.equals(g, ignoreCase = true)
                        Surface(
                            onClick = { onUpdate(course.code, course.units, g) },
                            shape = RoundedCornerShape(9.dp),
                            color = if (selected) palette.accentCyan.copy(alpha = 0.18f) else palette.keyDigitSurface,
                            border = BorderStroke(1.dp, if (selected) palette.accentCyan else palette.keyBorder)
                        ) {
                            Text(
                                text = g,
                                color = if (selected) palette.accentCyan else palette.textSecondary,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "${StudentHubEngine.formatCompact(qp)} pts",
                    color = palette.textMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun StepSolversSection(
    hapticsEnabled: Boolean,
    isSplitPane: Boolean,
    hingeWidthDp: Dp
) {
    val palette = LocalAxionPalette.current
    val triggerHaptic = rememberAxionHapticTrigger(hapticsEnabled)
    var subTab by rememberSaveable { mutableStateOf(SolverSubTab.QUADRATIC) }

    var aInput by rememberSaveable { mutableStateOf("1") }
    var bInput by rememberSaveable { mutableStateOf("-5") }
    var cInput by rememberSaveable { mutableStateOf("6") }
    var statsInput by rememberSaveable { mutableStateOf("12, 15, 18, 22, 23") }

    val quadSolution = remember(aInput, bInput, cInput) {
        StudentHubEngine.solveQuadratic(aInput, bInput, cInput)
    }
    val statsSolution = remember(statsInput) {
        StudentHubEngine.solveStatistics(statsInput)
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.accentCyan,
        unfocusedBorderColor = palette.keyBorder,
        focusedTextColor = palette.textPrimary,
        unfocusedTextColor = palette.textPrimary,
        focusedLabelColor = palette.accentCyan,
        unfocusedLabelColor = palette.textMuted,
        cursorColor = palette.accentCyan
    )

    val inputPanel: @Composable (Modifier) -> Unit = { mod ->
        Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    SolverSubTab.QUADRATIC to "Quadratic (ax²+bx+c)",
                    SolverSubTab.STATISTICS to "Quick Statistics"
                ).forEach { (tab, title) ->
                    val selected = subTab == tab
                    Surface(
                        onClick = {
                            triggerHaptic()
                            subTab = tab
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) palette.accentCyan.copy(alpha = 0.16f) else palette.keyDigitSurface,
                        border = BorderStroke(1.dp, if (selected) palette.accentCyan else palette.keyBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = title,
                            color = if (selected) palette.accentCyan else palette.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.surfacePanel,
                border = BorderStroke(1.dp, palette.keyBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (subTab == SolverSubTab.QUADRATIC) {
                        Text(
                            text = "Solve ax² + bx + c = 0",
                            color = palette.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = aInput,
                                onValueChange = { aInput = it },
                                label = { Text("a") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                                colors = fieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = bInput,
                                onValueChange = { bInput = it },
                                label = { Text("b") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                                colors = fieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = cInput,
                                onValueChange = { cInput = it },
                                label = { Text("c") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                                colors = fieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                onClick = {
                                    triggerHaptic()
                                    aInput = "1"; bInput = "-5"; cInput = "6"
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = palette.keyDigitSurface,
                                border = BorderStroke(1.dp, palette.keyBorder)
                            ) {
                                Text("Real Roots", color = palette.textSecondary, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                            Surface(
                                onClick = {
                                    triggerHaptic()
                                    aInput = "1"; bInput = "2"; cInput = "5"
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = palette.keyDigitSurface,
                                border = BorderStroke(1.dp, palette.keyBorder)
                            ) {
                                Text("Complex", color = palette.textSecondary, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                    } else {
                        Text(
                            text = "Enter comma-separated numbers",
                            color = palette.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        OutlinedTextField(
                            value = statsInput,
                            onValueChange = { statsInput = it },
                            placeholder = { Text("e.g. 12, 15, 18, 22, 23") },
                            minLines = 2,
                            maxLines = 4,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    val outputPanel: @Composable (Modifier) -> Unit = { mod ->
        Column(
            modifier = mod.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (subTab == SolverSubTab.QUADRATIC) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surfacePanel,
                    border = BorderStroke(1.dp, palette.keyBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!quadSolution.isValid) {
                            Text(
                                text = quadSolution.errorMessage ?: "Invalid input",
                                color = palette.errorText,
                                fontSize = 14.sp
                            )
                        } else {
                            Text(
                                text = quadSolution.natureLabel,
                                color = palette.textMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = quadSolution.discriminantLabel,
                                color = palette.textSecondary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = quadSolution.rootsHeadline,
                                style = TabularPreviewStyle.copy(
                                    fontSize = 22.sp,
                                    color = palette.accentCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "STEP-BY-STEP SOLUTION",
                                color = palette.textMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            for (step in quadSolution.steps) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.keyDigitSurface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = step,
                                        color = palette.textPrimary,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surfacePanel,
                    border = BorderStroke(1.dp, palette.keyBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!statsSolution.isValid) {
                            Text(
                                text = statsSolution.errorMessage ?: "Invalid input",
                                color = palette.errorText,
                                fontSize = 14.sp
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatBadgeCard("Count (n)", statsSolution.count.toString(), Modifier.weight(1f))
                                StatBadgeCard("Sum (Σx)", statsSolution.sum, Modifier.weight(1f))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatBadgeCard("Mean (x̄)", statsSolution.mean, Modifier.weight(1f))
                                StatBadgeCard("Median", statsSolution.median, Modifier.weight(1f))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatBadgeCard("Pop. Std Dev (σ)", statsSolution.populationStdDev, Modifier.weight(1f))
                                StatBadgeCard("Sample SD (s)", if (statsSolution.count > 1) statsSolution.sampleStdDev else "N/A", Modifier.weight(1f))
                            }

                            Text(
                                text = "STEP-BY-STEP BREAKDOWN",
                                color = palette.textMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            for (step in statsSolution.steps) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.keyDigitSurface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = step,
                                        color = palette.textPrimary,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (isSplitPane) {
        Row(modifier = Modifier.fillMaxSize()) {
            inputPanel(
                Modifier
                    .weight(0.42f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
            )
            Spacer(modifier = Modifier.width(maxOf(hingeWidthDp, 14.dp)))
            outputPanel(
                Modifier
                    .weight(0.58f)
                    .fillMaxHeight()
            )
        }
    } else {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            inputPanel(Modifier.fillMaxWidth())
            outputPanel(Modifier.weight(1f).fillMaxWidth())
        }
    }
}
