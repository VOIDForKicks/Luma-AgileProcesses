package com.example.luma_project

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2

data class PieSliceData(
    val label: String,
    val amount: Double,
    val percentage: Float,
    val color: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
    viewModel: FinanceViewModel,
    onNavigateToIncome: () -> Unit = {},
    onNavigateToExpenses: () -> Unit = {},
    onNavigateToAccounts: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onNavigate: (String) -> Unit = {}
) {
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryPurple = MaterialTheme.colorScheme.primary

    var aiInsight by remember(viewModel.geminiAnalysisText) {
        mutableStateOf(viewModel.generateAiSpendingInsights())
    }

    var insightText: String? by remember { mutableStateOf("Loading...") }

    LaunchedEffect(Unit) {
        insightText = AIInsights.genInsights(true)
    }

    val currentMonthName = viewModel.currentMonthNames.getOrElse((viewModel.selectedMonth - 1).coerceIn(0, 11)) { "Jun" }

    val calendarWeeks = remember(viewModel.selectedMonth, viewModel.selectedYear) {
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, viewModel.selectedYear)
        cal.set(Calendar.MONTH, viewModel.selectedMonth - 1)
        cal.set(Calendar.DAY_OF_MONTH, 1)

        val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1

        val daysList = mutableListOf<String>()
        for (i in 0 until firstDayOfWeek) {
            daysList.add("")
        }
        for (day in 1..maxDays) {
            daysList.add(day.toString())
        }
        while (daysList.size % 7 != 0) {
            daysList.add("")
        }
        daysList.chunked(7)
    }

    // Colors palette for categories
    val categoryColors = listOf(
        Color(0xFF4CAF50), // Groceries - Green
        Color(0xFF1E88E5), // Utilities - Blue
        Color(0xFF8E24AA), // Food & Drink - Purple
        Color(0xFFFB8C00), // Travel - Orange
        Color(0xFFD81B60), // Retail - Pink
        Color(0xFF00ACC1), // Entertainment - Teal
        Color(0xFF546E7A)  // General - Slate
    )

    // Dynamic transactions filtering based on calendar selected day
    val selectedDayTxs = remember(viewModel.user.accounts, viewModel.selectedDay) {
        val allTxs = viewModel.user.accounts.flatMap { it.transactions }
        if (viewModel.selectedDay > 0) {
            allTxs.filter { it.day == viewModel.selectedDay }
        } else {
            allTxs
        }
    }

    val selectedDayExpenses = remember(selectedDayTxs) {
        selectedDayTxs.filter { it.isExpense }
    }

    val selectedDayIncomes = remember(selectedDayTxs) {
        selectedDayTxs.filter { !it.isExpense }
    }

    val displayedTotalExpenses = remember(selectedDayExpenses) {
        selectedDayExpenses.sumOf { abs(it.amount) }
    }

    val displayedTotalIncome = remember(selectedDayIncomes) {
        selectedDayIncomes.sumOf { abs(it.amount) }
    }

    // Build slices: Income vs Expenses categories for selected day (or full month)
    val pieSlices = remember(selectedDayExpenses, selectedDayIncomes, displayedTotalExpenses, displayedTotalIncome) {
        val list = mutableListOf<PieSliceData>()

        if (displayedTotalExpenses > 0) {
            val catGroups = selectedDayExpenses.groupBy { it.catagory.ifBlank { "General" } }
                .mapValues { entry -> entry.value.sumOf { abs(it.amount) } }

            catGroups.entries.sortedByDescending { it.value }.forEachIndexed { index, (catName, amt) ->
                val sliceColor = categoryColors[index % categoryColors.size]
                list.add(
                    PieSliceData(
                        label = catName,
                        amount = amt,
                        percentage = (amt / displayedTotalExpenses).toFloat(),
                        color = sliceColor
                    )
                )
            }
        } else if (displayedTotalIncome > 0) {
            list.add(
                PieSliceData(
                    label = "Income",
                    amount = displayedTotalIncome,
                    percentage = 1.0f,
                    color = Color(0xFF2E7D32)
                )
            )
        }
        list
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Insights & Breakdown",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = { AppBottomBar("insights", onNavigate) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Calendar Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, textSecondary.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { viewModel.previousMonth() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                contentDescription = "Previous Month",
                                tint = textPrimary
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = textSecondary.copy(alpha = 0.15f),
                                modifier = Modifier.padding(2.dp)
                            ) {
                                Text(
                                    text = "$currentMonthName ▾",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = textSecondary.copy(alpha = 0.15f),
                                modifier = Modifier.padding(2.dp)
                            ) {
                                Text(
                                    text = "${viewModel.selectedYear} ▾",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        IconButton(onClick = { viewModel.nextMonth() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = "Next Month",
                                tint = textPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa").forEach { day ->
                            Text(text = day, fontSize = 12.sp, color = textSecondary, fontWeight = FontWeight.Medium)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    calendarWeeks.forEach { week ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            week.forEach { dayStr ->
                                if (dayStr.isNotEmpty()) {
                                    val dayNum = dayStr.toInt()
                                    val isSelected = dayNum == viewModel.selectedDay

                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .background(
                                                color = if (isSelected) primaryPurple else Color.Transparent,
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .clickable {
                                                if (viewModel.selectedDay == dayNum) {
                                                    // Toggle off back to full month view
                                                    viewModel.selectDate(0, viewModel.selectedMonth, viewModel.selectedYear)
                                                } else {
                                                    viewModel.selectDate(dayNum, viewModel.selectedMonth, viewModel.selectedYear)
                                                }
                                                aiInsight = viewModel.generateAiSpendingInsights()
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = dayStr,
                                            fontSize = 13.sp,
                                            color = if (isSelected) Color.White else textPrimary,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.size(32.dp))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Interactive Donut Pie Chart Card (Updates for selected day)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, textSecondary.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (viewModel.selectedDay > 0) {
                                "Breakdown for $currentMonthName ${viewModel.selectedDay}"
                            } else {
                                "Spending Breakdown"
                            },
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )

                        if (viewModel.selectedDay > 0) {
                            Surface(
                                onClick = { viewModel.selectDate(0, viewModel.selectedMonth, viewModel.selectedYear) },
                                shape = RoundedCornerShape(20.dp),
                                color = primaryPurple.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "Full Month ✕",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryPurple,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    InteractiveDonutPieChart(
                        slices = pieSlices,
                        totalExpenses = displayedTotalExpenses,
                        emptyMessage = if (viewModel.selectedDay > 0) {
                            "No transactions recorded on $currentMonthName ${viewModel.selectedDay}"
                        } else {
                            "No expenses recorded to chart yet."
                        },
                        onNavigateToExpenses = onNavigateToExpenses
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // AI Overview Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, primaryPurple.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = primaryPurple,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Gemini AI Insights",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = primaryPurple.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "Savings: ${aiInsight.savingsRate.toInt()}%",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryPurple,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (viewModel.isGeminiLoading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = primaryPurple
                            )
                            Text(
                                text = "Asking Gemini AI to analyze your spending...",
                                fontSize = 13.sp,
                                color = textSecondary
                            )
                        }
                    } else {
                        insightText?.let {
                            Text(
                                text = it,
                                fontSize = 14.sp,
                                color = textPrimary,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Income and Expenses Access Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onNavigateToIncome,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(text = "Income", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }

                Button(
                    onClick = onNavigateToExpenses,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(text = "Expenses", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun InteractiveDonutPieChart(
    slices: List<PieSliceData>,
    totalExpenses: Double,
    emptyMessage: String = "No expenses recorded to chart yet.",
    onNavigateToExpenses: () -> Unit
) {
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    var selectedSlice by remember(slices) { mutableStateOf<PieSliceData?>(slices.firstOrNull()) }

    if (slices.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = emptyMessage,
                color = textSecondary,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
        return
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier.size(190.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(slices) {
                        detectTapGestures { tapOffset ->
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val dx = tapOffset.x - center.x
                            val dy = tapOffset.y - center.y
                            var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                            if (angle < 0) angle += 360f

                            var startAngle = 0f
                            slices.forEach { slice ->
                                val sweep = slice.percentage * 360f
                                if (angle >= startAngle && angle < (startAngle + sweep)) {
                                    selectedSlice = slice
                                }
                                startAngle += sweep
                            }
                        }
                    }
            ) {
                val strokeWidth = 26.dp.toPx()
                val diameter = size.minDimension - strokeWidth
                val topLeft = Offset(strokeWidth / 2, strokeWidth / 2)
                val arcSize = Size(diameter, diameter)

                var currentAngle = -90f
                slices.forEach { slice ->
                    val sweepAngle = (slice.percentage * 360f)
                    val isSelected = (selectedSlice == slice)
                    val strokeToUse = if (isSelected) strokeWidth + 6.dp.toPx() else strokeWidth

                    drawArc(
                        color = slice.color,
                        startAngle = currentAngle,
                        sweepAngle = (sweepAngle - 2f).coerceAtLeast(1f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeToUse, cap = StrokeCap.Round)
                    )
                    currentAngle += sweepAngle
                }
            }

            // Center details display
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(24.dp)
                    .clickable { onNavigateToExpenses() }
            ) {
                val activeSlice = selectedSlice ?: slices.firstOrNull()
                Text(
                    text = activeSlice?.label ?: "Total",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = String.format(Locale.US, "€%,.2f", activeSlice?.amount ?: totalExpenses),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = activeSlice?.color ?: MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                if (activeSlice != null) {
                    Text(
                        text = "${(activeSlice.percentage * 100).toInt()}% of total",
                        fontSize = 11.sp,
                        color = textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Interactive Legend Items Grid
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slices.chunked(2).forEach { rowSlices ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    rowSlices.forEach { slice ->
                        val isSelected = selectedSlice == slice
                        Surface(
                            onClick = { selectedSlice = slice },
                            shape = RoundedCornerShape(20.dp),
                            color = if (isSelected) slice.color.copy(alpha = 0.2f) else textSecondary.copy(alpha = 0.1f),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 0.dp,
                                color = if (isSelected) slice.color else Color.Transparent
                            ),
                            modifier = Modifier.padding(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(slice.color, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = slice.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = textPrimary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${(slice.percentage * 100).toInt()}%",
                                    fontSize = 11.sp,
                                    color = textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
