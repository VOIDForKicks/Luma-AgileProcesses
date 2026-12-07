package com.example.luma_project

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.luma_project.data.Transaction
import java.util.Locale
import kotlin.math.abs

data class WeekBarData(
    val label: String,
    val dateRangeText: String,
    val income: Double,
    val expense: Double
)

data class SelectedBarInfo(
    val weekLabel: String,
    val isIncome: Boolean,
    val amount: Double
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: FinanceViewModel,
    onNavigateToIncome: () -> Unit = {},
    onNavigateToExpenses: () -> Unit = {},
    onNavigateToInsights: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onAddClick: () -> Unit = {},
    onNavigate: (String) -> Unit = {},
) {
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    val incomeStr = String.format(Locale.US, "€%,.2f", viewModel.totalIncome)
    val balanceStr = String.format(Locale.US, "€%,.2f", viewModel.netWorth)
    val expenditureStr = String.format(Locale.US, "€%,.2f", viewModel.totalExpenditure)
    val transactions = viewModel.user.accounts.flatMap { it.transactions }
    val aiInsight = viewModel.generateAiSpendingInsights()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Luma",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateToProfile) {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = "Profile",
                            tint = textPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            AppBottomBar("home", onNavigate)
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Add transaction"
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .padding(horizontal = 19.dp)
                .verticalScroll(rememberScrollState())
        ) {

            Spacer(modifier = Modifier.height(25.dp))

            // Income, Balance and Expenditure Summary Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SummaryItem("Income", incomeStr, onClick = onNavigateToIncome)
                SummaryItem("Balance", balanceStr, onClick = {})
                SummaryItem("Expenditure", expenditureStr, onClick = onNavigateToExpenses)
            }

            Spacer(modifier = Modifier.height(38.dp))

            // AI Summary card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp)
                    .clickable { onNavigateToInsights() }
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(7.dp))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(7.dp)
                    )
                    .padding(20.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )

                Spacer(modifier = Modifier.width(16.dp))

                Column {
                    Text(
                        text = aiInsight.summaryTitle,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = aiInsight.summaryText,
                        fontSize = 13.sp,
                        color = textSecondary,
                        lineHeight = 18.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Month so far 4-Week Income vs Expenditure Chart Card
            MonthSoFarChartCard(transactions)

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

// 4-Week Income vs Expenditure Chart Card
@Composable
fun MonthSoFarChartCard(transactions: List<Transaction>) {
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val greenIncome = Color(0xFF2E7D32)
    val redExpense = Color(0xFFC62828)

    var selectedBar by remember { mutableStateOf<SelectedBarInfo?>(null) }

    // Group month into 4 distinct weeks
    val weekRanges = listOf(
        Triple("Week 1", "1-7", 1..7),
        Triple("Week 2", "8-14", 8..14),
        Triple("Week 3", "15-21", 15..21),
        Triple("Week 4", "22-31", 22..31)
    )

    val weeklyData = weekRanges.map { (name, dateRange, range) ->
        val weekTxs = transactions.filter { it.day in range }
        val inc = weekTxs.filter { !it.isExpense }.sumOf { abs(it.amount) }
        val exp = weekTxs.filter { it.isExpense }.sumOf { abs(it.amount) }
        WeekBarData(name, dateRange, inc, exp)
    }

    val maxVal = weeklyData.flatMap { listOf(it.income, it.expense) }
        .maxOrNull()?.coerceAtLeast(100.0) ?: 100.0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(20.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Month so far (4 Weeks)",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Weekly Income vs Expenditure",
                fontSize = 12.sp,
                color = textSecondary,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Banner displaying amount when clicking an appropriate bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = if (selectedBar != null) {
                if (selectedBar!!.isIncome) greenIncome.copy(alpha = 0.12f) else redExpense.copy(alpha = 0.12f)
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.08f)
            }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selectedBar != null) {
                    val info = selectedBar!!
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(if (info.isIncome) greenIncome else redExpense, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${info.weekLabel} • ${if (info.isIncome) "Income" else "Expense"}: ",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = textPrimary
                        )
                        Text(
                            text = String.format(Locale.US, "€%,.2f", info.amount),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (info.isIncome) greenIncome else redExpense
                        )
                    }
                    Text(
                        text = "Clear ✕",
                        fontSize = 12.sp,
                        color = textSecondary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { selectedBar = null }
                    )
                } else {
                    Text(
                        text = "Tap any bar to see exact weekly breakdown",
                        fontSize = 12.sp,
                        color = textSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // 4 Weeks Side-by-Side Dual Bars
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            weeklyData.forEach { week ->
                val incHeightRatio = (week.income / maxVal).toFloat().coerceIn(0.06f, 1f)
                val expHeightRatio = (week.expense / maxVal).toFloat().coerceIn(0.06f, 1f)

                val isIncSelected = selectedBar?.weekLabel == week.label && selectedBar?.isIncome == true
                val isExpSelected = selectedBar?.weekLabel == week.label && selectedBar?.isIncome == false

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.height(100.dp)
                    ) {
                        // Income Bar (Green)
                        Box(
                            modifier = Modifier
                                .width(16.dp)
                                .fillMaxHeight(incHeightRatio)
                                .background(
                                    color = if (isIncSelected) greenIncome else greenIncome.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
                                )
                                .border(
                                    width = if (isIncSelected) 2.dp else 0.dp,
                                    color = if (isIncSelected) textPrimary else Color.Transparent,
                                    shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
                                )
                                .clickable {
                                    selectedBar = SelectedBarInfo(week.label, true, week.income)
                                }
                        )

                        // Expense Bar (Red)
                        Box(
                            modifier = Modifier
                                .width(16.dp)
                                .fillMaxHeight(expHeightRatio)
                                .background(
                                    color = if (isExpSelected) redExpense else redExpense.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
                                )
                                .border(
                                    width = if (isExpSelected) 2.dp else 0.dp,
                                    color = if (isExpSelected) textPrimary else Color.Transparent,
                                    shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
                                )
                                .clickable {
                                    selectedBar = SelectedBarInfo(week.label, false, week.expense)
                                }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = week.label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                    Text(
                        text = "(${week.dateRangeText})",
                        fontSize = 9.sp,
                        color = textSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable {
                    // Quick filter or toggle
                }
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(greenIncome, CircleShape)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "Income", fontSize = 12.sp, color = textSecondary)
            }

            Spacer(modifier = Modifier.width(24.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable {
                    // Quick filter or toggle
                }
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(redExpense, CircleShape)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "Expenditure", fontSize = 12.sp, color = textSecondary)
            }
        }
    }
}

// Summary item
@Composable
fun SummaryItem(title: String, amount: String, onClick: () -> Unit = {}) {
    Column(
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = title,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            text = amount,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}
