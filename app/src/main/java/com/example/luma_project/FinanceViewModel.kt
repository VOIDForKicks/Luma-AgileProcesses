package com.example.luma_project

import android.app.Application
import android.content.Context
import androidx.core.content.edit
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.ai.client.generativeai.GenerativeModel
import com.example.luma_project.data.Account
import com.example.luma_project.data.FirebaseRepository
import com.example.luma_project.data.Recurring
import com.example.luma_project.data.Transaction
import com.example.luma_project.data.User
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Date
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

data class CategorySpending(
    val categoryName: String,
    val totalAmount: Double,
    val percentageOfTotal: Float
)

data class AiSpendingInsight(
    val summaryTitle: String,
    val summaryText: String,
    val savingsRate: Double,
    val topCategory: CategorySpending?,
    val categoryBreakdown: List<CategorySpending>,
    val tips: List<String>
)

class FinanceViewModel(application: Application = Application()) : AndroidViewModel(application) {
    private val prefs = try {
        application.getSharedPreferences("luma_app_prefs", Context.MODE_PRIVATE)
    } catch (e: Throwable) {
        null
    }

    private val today = Calendar.getInstance()
    val currentMonthNames = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    var selectedYear by mutableStateOf(today.get(Calendar.YEAR))
    var selectedMonth by mutableStateOf(today.get(Calendar.MONTH) + 1) // 1-based (1 = Jan, 12 = Dec)
    var selectedDay by mutableStateOf(0) // Default: no day selected (shows full month breakdown)

    var isGeminiLoading by mutableStateOf(false)
    var geminiAnalysisText by mutableStateOf<String?>(null)

    var isDarkMode by mutableStateOf(prefs?.getBoolean("dark_mode_enabled", false) ?: false)
        private set

    fun toggleDarkMode() {
        isDarkMode = !isDarkMode
        try {
            prefs?.edit { putBoolean("dark_mode_enabled", isDarkMode) }
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    private val firebaseRepo = FirebaseRepository()
    var isSyncingData by mutableStateOf(false)

    private val generativeModel by lazy {
        GenerativeModel(
            modelName = "gemini-1.5-flash",
            apiKey = BuildConfig.GEMINI_API_KEY
        )
    }

    private val currentAuthUid: String?
        get() = try {
            FirebaseAuth.getInstance().currentUser?.uid
        } catch (e: Throwable) {
            null
        }

    private val currentAuthDisplayName: String?
        get() = try {
            FirebaseAuth.getInstance().currentUser?.displayName
        } catch (e: Throwable) {
            null
        }

    private val currentAuthEmail: String?
        get() = try {
            FirebaseAuth.getInstance().currentUser?.email
        } catch (e: Throwable) {
            null
        }

    private val defaultMainAccount = Account(
        AccountID = "acc_main_default",
        UserID = currentAuthUid ?: "user_01",
        aType = "Checking",
        aName = "Main Account",
        Balance = 0.0,
        Income = 0.0,
        Expenditure = 0.0,
        transactions = emptyList()
    )

    var user by mutableStateOf(
        User(
            UserID = currentAuthUid ?: "",
            uName = currentAuthDisplayName ?: "Luma User",
            password = "",
            email = currentAuthEmail ?: "",
            phoneNumber = "",
            accounts = emptyList()
        )
    )

    fun testFirestoreSync(onResult: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val authUser = FirebaseAuth.getInstance().currentUser
            if (authUser == null) {
                withContext(Dispatchers.Main) {
                    onResult("Please log in or sign up first to test database sync.")
                }
                return@launch
            }

            val activeUid = authUser.uid
            val targetUser = user.copy(UserID = activeUid)
            withContext(Dispatchers.Main) {
                user = targetUser
            }

            val pushed = firebaseRepo.pushUserToFirestore(targetUser)
            val testRes = firebaseRepo.testFirestoreConnection()
            withContext(Dispatchers.Main) {
                if (pushed) {
                    onResult("SUCCESS: Saved user $activeUid to Firestore collection 'users'!")
                } else {
                    onResult(testRes)
                }
            }
        }
    }

    fun registerUser(userId: String, name: String, email: String) {
        val activeUid = userId.ifBlank { FirebaseAuth.getInstance().currentUser?.uid ?: "" }
        if (activeUid.isBlank()) return

        val defaultName = name.ifBlank {
            if (email.contains("@")) email.substringBefore("@").replaceFirstChar { it.uppercase() } else "Luma User"
        }
        val newUser = User(
            UserID = activeUid,
            uName = defaultName,
            email = email,
            password = "",
            phoneNumber = "",
            accounts = listOf(defaultMainAccount.copy(UserID = activeUid))
        )
        user = newUser
        syncUserToFirebase(newUser)
    }

    fun loadUserData(userId: String, fallbackEmail: String = "", fallbackName: String = "") {
        val activeUid = userId.ifBlank { FirebaseAuth.getInstance().currentUser?.uid ?: "" }
        if (activeUid.isBlank()) return

        isSyncingData = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val cloudUser = firebaseRepo.fetchUserFromFirestore(activeUid)

                withContext(Dispatchers.Main) {
                    if (cloudUser != null && cloudUser.accounts.isNotEmpty()) {
                        val resolvedName = cloudUser.uName.ifBlank {
                            fallbackName.ifBlank {
                                if (fallbackEmail.contains("@")) fallbackEmail.substringBefore("@").replaceFirstChar { it.uppercase() } else "Luma User"
                            }
                        }
                        val resolvedEmail = cloudUser.email.ifBlank { fallbackEmail }
                        user = cloudUser.copy(
                            UserID = activeUid,
                            uName = resolvedName,
                            email = resolvedEmail
                        )
                    } else {
                        val defaultName = fallbackName.ifBlank {
                            if (fallbackEmail.contains("@")) fallbackEmail.substringBefore("@").replaceFirstChar { it.uppercase() } else "Luma User"
                        }
                        val newUser = User(
                            UserID = activeUid,
                            uName = defaultName,
                            email = fallbackEmail,
                            password = "",
                            phoneNumber = "",
                            accounts = cloudUser?.accounts?.ifEmpty { listOf(defaultMainAccount.copy(UserID = activeUid)) } ?: listOf(defaultMainAccount.copy(UserID = activeUid))
                        )
                        user = newUser
                        viewModelScope.launch(Dispatchers.IO) {
                            firebaseRepo.pushUserToFirestore(newUser)
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                withContext(Dispatchers.Main) {
                    isSyncingData = false
                }
            }
        }
    }

    fun syncUserToFirebase(updatedUser: User = user) {
        val activeUid = updatedUser.UserID.ifBlank { currentAuthUid ?: "" }
        if (activeUid.isBlank()) return

        val targetUser = updatedUser.copy(UserID = activeUid)
        user = targetUser

        isSyncingData = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                firebaseRepo.pushUserToFirestore(targetUser)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                withContext(Dispatchers.Main) {
                    isSyncingData = false
                }
            }
        }
    }

    fun logout() {
        user = User(
            UserID = "",
            uName = "Luma User",
            password = "",
            email = "",
            phoneNumber = "",
            accounts = emptyList()
        )
    }

    fun addAccount(name: String, type: String, initialBalance: Double, jointUserEmail: String = "") {
        val activeUid = user.UserID.ifBlank { currentAuthUid ?: "" }
        val newAccount = Account(
            AccountID = UUID.randomUUID().toString(),
            UserID = activeUid,
            aType = type,
            aName = name,
            Balance = initialBalance,
            Income = 0.0,
            Expenditure = 0.0,
            jointUserEmail = jointUserEmail,
            transactions = emptyList()
        )
        user = user.copy(UserID = activeUid, accounts = user.accounts + newAccount)
        syncUserToFirebase(user)
    }

    fun updateAccount(accountID: String, name: String, type: String, balance: Double) {
        val activeUid = user.UserID.ifBlank { FirebaseAuth.getInstance().currentUser?.uid ?: "" }
        val updatedAccounts = user.accounts.map { acc ->
            if (acc.AccountID == accountID) {
                acc.copy(
                    aName = name.ifBlank { acc.aName },
                    aType = type.ifBlank { acc.aType },
                    Balance = balance
                )
            } else {
                acc
            }
        }
        user = user.copy(UserID = activeUid, accounts = updatedAccounts)
        syncUserToFirebase(user)
    }

    fun transferMoney(fromAccountId: String, toAccountId: String, amount: Double): Boolean {
        if (fromAccountId == toAccountId || amount <= 0.0) return false
        val activeUid = user.UserID.ifBlank { FirebaseAuth.getInstance().currentUser?.uid ?: "" }

        val fromAcc = user.accounts.find { it.AccountID == fromAccountId } ?: return false
        val toAcc = user.accounts.find { it.AccountID == toAccountId } ?: return false

        val currentDay = today.get(Calendar.DAY_OF_MONTH)
        val currentMonthStr = currentMonthNames[today.get(Calendar.MONTH)]

        val expenseTx = Transaction(
            transactionID = UUID.randomUUID().toString(),
            userID = activeUid,
            title = "Transfer to ${toAcc.aName}",
            amount = -amount,
            catagory = "Transfer",
            isExpense = true,
            accountID = fromAccountId,
            day = currentDay,
            month = currentMonthStr
        )

        val incomeTx = Transaction(
            transactionID = UUID.randomUUID().toString(),
            userID = activeUid,
            title = "Transfer from ${fromAcc.aName}",
            amount = amount,
            catagory = "Transfer",
            isExpense = false,
            accountID = toAccountId,
            day = currentDay,
            month = currentMonthStr
        )

        val updatedAccounts = user.accounts.map { acc ->
            when (acc.AccountID) {
                fromAccountId -> {
                    acc.copy(
                        Balance = acc.Balance - amount,
                        Expenditure = acc.Expenditure + amount,
                        transactions = acc.transactions + expenseTx
                    )
                }
                toAccountId -> {
                    acc.copy(
                        Balance = acc.Balance + amount,
                        Income = acc.Income + amount,
                        transactions = acc.transactions + incomeTx
                    )
                }
                else -> acc
            }
        }

        user = user.copy(UserID = activeUid, accounts = updatedAccounts)
        syncUserToFirebase(user)
        return true
    }

    fun addTransaction(
        accountID: String,
        title: String,
        category: String,
        amount: Double,
        isExpense: Boolean,
        day: Int,
        month: String = currentMonthNames[today.get(Calendar.MONTH)],
        recurring: Recurring? = null
    ) {
        val activeUid = user.UserID.ifBlank { currentAuthUid ?: "" }
        var currentAccounts = user.accounts
        if (currentAccounts.isEmpty()) {
            currentAccounts = listOf(defaultMainAccount.copy(UserID = activeUid))
        }

        val targetAccId = accountID.ifEmpty { currentAccounts.first().AccountID }

        val finalAmount = if (isExpense) -abs(amount) else abs(amount)
        val absAmount = abs(amount)

        val newTx = Transaction(
            transactionID = UUID.randomUUID().toString(),
            userID = activeUid,
            title = title,
            amount = finalAmount,
            catagory = category,
            isExpense = isExpense,
            accountID = targetAccId,
            recurringID = recurring?.recurringID ?: "",
            day = day,
            month = month,
            recurring = recurring
        )

        val updatedAccounts = currentAccounts.map { acc ->
            if (acc.AccountID == targetAccId) {
                val newTransactions = acc.transactions + newTx
                val multiplier = if (recurring != null && recurring.isRecurring) {
                    calculateRecurringMultiplier(recurring.startDate, recurring.frequency)
                } else {
                    1
                }

                val effectiveAmount = finalAmount * multiplier
                val effectiveAbsAmount = absAmount * multiplier

                val newIncome = if (!isExpense) acc.Income + effectiveAbsAmount else acc.Income
                val newExpenditure = if (isExpense) acc.Expenditure + effectiveAbsAmount else acc.Expenditure
                val newBalance = acc.Balance + effectiveAmount

                acc.copy(
                    transactions = newTransactions,
                    Income = newIncome,
                    Expenditure = newExpenditure,
                    Balance = newBalance
                )
            } else {
                acc
            }
        }
        user = user.copy(UserID = activeUid, accounts = updatedAccounts)
        syncUserToFirebase(user)
    }

    fun updateTransaction(
        accountID: String,
        transactionID: String,
        newTitle: String,
        newCategory: String,
        newAmount: Double,
        newIsExpense: Boolean,
        newDay: Int,
        newMonth: String
    ) {
        val activeUid = user.UserID.ifBlank { FirebaseAuth.getInstance().currentUser?.uid ?: "" }
        val updatedAccounts = user.accounts.map { acc ->
            if (acc.AccountID == accountID) {
                val oldTx = acc.transactions.find { it.transactionID == transactionID }
                if (oldTx != null) {
                    val oldEffectiveAmount = oldTx.amount
                    val oldAbsAmount = abs(oldTx.amount)
                    val oldBalanceAdjustment = -oldEffectiveAmount
                    val oldIncomeAdjustment = if (!oldTx.isExpense) -oldAbsAmount else 0.0
                    val oldExpAdjustment = if (oldTx.isExpense) -oldAbsAmount else 0.0

                    val finalAmount = if (newIsExpense) -abs(newAmount) else abs(newAmount)
                    val absAmount = abs(newAmount)

                    val newBalance = acc.Balance + oldBalanceAdjustment + finalAmount
                    val newIncome = acc.Income + oldIncomeAdjustment + if (!newIsExpense) absAmount else 0.0
                    val newExpenditure = acc.Expenditure + oldExpAdjustment + if (newIsExpense) absAmount else 0.0

                    val updatedTxList = acc.transactions.map { tx ->
                        if (tx.transactionID == transactionID) {
                            tx.copy(
                                title = newTitle.ifBlank { tx.title },
                                catagory = newCategory.ifBlank { tx.catagory },
                                amount = finalAmount,
                                isExpense = newIsExpense,
                                day = newDay,
                                month = newMonth
                            )
                        } else {
                            tx
                        }
                    }

                    acc.copy(
                        Balance = newBalance,
                        Income = newIncome,
                        Expenditure = newExpenditure,
                        transactions = updatedTxList
                    )
                } else {
                    acc
                }
            } else {
                acc
            }
        }
        user = user.copy(UserID = activeUid, accounts = updatedAccounts)
        syncUserToFirebase(user)
    }

    fun deleteTransaction(accountID: String, transactionID: String) {
        val activeUid = user.UserID.ifBlank { FirebaseAuth.getInstance().currentUser?.uid ?: "" }
        val updatedAccounts = user.accounts.map { acc ->
            if (acc.AccountID == accountID) {
                val txToRemove = acc.transactions.find { it.transactionID == transactionID }
                if (txToRemove != null) {
                    val effectiveAmount = txToRemove.amount
                    val absAmount = abs(txToRemove.amount)
                    val newBalance = acc.Balance - effectiveAmount
                    val newIncome = if (!txToRemove.isExpense) acc.Income - absAmount else acc.Income
                    val newExpenditure = if (txToRemove.isExpense) acc.Expenditure - absAmount else acc.Expenditure
                    val filteredTransactions = acc.transactions.filter { it.transactionID != transactionID }

                    acc.copy(
                        Balance = newBalance,
                        Income = newIncome,
                        Expenditure = newExpenditure,
                        transactions = filteredTransactions
                    )
                } else {
                    acc
                }
            } else {
                acc
            }
        }
        user = user.copy(UserID = activeUid, accounts = updatedAccounts)
        syncUserToFirebase(user)
    }

    private fun calculateRecurringMultiplier(startDate: Date?, frequency: String, currentDate: Calendar = Calendar.getInstance()): Int {
        if (startDate == null) return 1
        val startCal = Calendar.getInstance().apply { time = startDate }
        val diffMillis = currentDate.timeInMillis - startCal.timeInMillis
        if (diffMillis <= 0) return 1

        val daysDiff = (diffMillis / (1000 * 60 * 60 * 24)).toInt()
        return when (frequency.lowercase()) {
            "daily" -> (daysDiff + 1).coerceAtLeast(1)
            "weekly" -> (daysDiff / 7 + 1).coerceAtLeast(1)
            "monthly" -> {
                val monthsDiff = (currentDate.get(Calendar.YEAR) - startCal.get(Calendar.YEAR)) * 12 +
                        (currentDate.get(Calendar.MONTH) - startCal.get(Calendar.MONTH))
                (monthsDiff + 1).coerceAtLeast(1)
            }
            "yearly" -> {
                val yearsDiff = currentDate.get(Calendar.YEAR) - startCal.get(Calendar.YEAR)
                (yearsDiff + 1).coerceAtLeast(1)
            }
            else -> 1
        }
    }

    fun selectDate(day: Int, month: Int, year: Int) {
        selectedDay = day
        selectedMonth = month
        selectedYear = year
    }

    fun previousMonth() {
        if (selectedMonth > 1) {
            selectedMonth -= 1
        } else {
            selectedMonth = 12
            selectedYear -= 1
        }
    }

    fun nextMonth() {
        if (selectedMonth < 12) {
            selectedMonth += 1
        } else {
            selectedMonth = 1
            selectedYear += 1
        }
    }

    val totalIncome: Double
        get() = user.accounts.sumOf { acc ->
            acc.transactions.sumOf { tx ->
                val multiplier = if (tx.recurring != null && tx.recurring?.isRecurring == true) {
                    calculateRecurringMultiplier(tx.recurring?.startDate, tx.recurring?.frequency ?: "Monthly")
                } else {
                    1
                }
                if (!tx.isExpense) abs(tx.amount) * multiplier else 0.0
            }
        }

    val totalExpenditure: Double
        get() = user.accounts.sumOf { acc ->
            acc.transactions.sumOf { tx ->
                val multiplier = if (tx.recurring != null && tx.recurring?.isRecurring == true) {
                    calculateRecurringMultiplier(tx.recurring?.startDate, tx.recurring?.frequency ?: "Monthly")
                } else {
                    1
                }
                if (tx.isExpense) abs(tx.amount) * multiplier else 0.0
            }
        }

    val netWorth: Double
        get() = user.accounts.sumOf { acc ->
            acc.Balance + acc.transactions.sumOf { tx ->
                val multiplier = if (tx.recurring != null && tx.recurring?.isRecurring == true) {
                    calculateRecurringMultiplier(tx.recurring?.startDate, tx.recurring?.frequency ?: "Monthly")
                } else {
                    1
                }
                if (multiplier > 1) tx.amount * (multiplier - 1) else 0.0
            }
        }

    val allTransactions: List<Triple<Transaction, Account, Int>>
        get() = user.accounts.flatMap { acc ->
            acc.transactions.map { tx ->
                Triple(tx, acc, tx.day)
            }
        }

    val filteredTransactions: List<Triple<Transaction, Account, Int>>
        get() = allTransactions.filter { (_, _, day) ->
            selectedDay == 0 || day == selectedDay
        }

    fun analyzeSpendingWithGemini() {
        if (BuildConfig.GEMINI_API_KEY.isBlank()) {
            return
        }

        isGeminiLoading = true
        viewModelScope.launch {
            try {
                val income = String.format(Locale.US, "%.2f", totalIncome)
                val expenses = String.format(Locale.US, "%.2f", totalExpenditure)
                val txSummary = allTransactions.take(10).joinToString { (tx, _, _) ->
                    "${tx.title} (${tx.catagory}): €${abs(tx.amount)}"
                }

                val prompt = """
                    You are Luma, an expert personal finance AI assistant.
                    Analyze the user's spending data for this month:
                    - Total Monthly Income: €$income
                    - Total Monthly Expenditure: €$expenses
                    - Recent Transactions: $txSummary
                    
                    Provide a concise 2-sentence spending insight and 1 practical tip for managing their budget. Keep it friendly and concise under 50 words.
                """.trimIndent()

                val response = generativeModel.generateContent(prompt)
                geminiAnalysisText = response.text?.ifBlank { null }
            } catch (e: Exception) {
                geminiAnalysisText = null
            } finally {
                isGeminiLoading = false
            }
        }
    }

    /**
     * AI Spending Insights Analyzer Engine
     */
    fun generateAiSpendingInsights(): AiSpendingInsight {
        val allExpenses = user.accounts.flatMap { acc ->
            acc.transactions.filter { it.isExpense }
        }

        val totalExp = totalExpenditure
        val totalInc = totalIncome

        if (allExpenses.isEmpty()) {
            return AiSpendingInsight(
                summaryTitle = "No Spending Detected Yet",
                summaryText = geminiAnalysisText ?: "Start adding transactions to get real-time AI spending insights and category breakdowns.",
                savingsRate = if (totalInc > 0) 100.0 else 0.0,
                topCategory = null,
                categoryBreakdown = emptyList(),
                tips = listOf(
                    "Add your recurring monthly expenses to track cashflow.",
                    "Set up checking and savings accounts to organize your funds."
                )
            )
        }

        // Group expenses by category
        val categoryMap = allExpenses.groupBy { it.catagory.ifBlank { "General" } }
            .mapValues { entry -> entry.value.sumOf { abs(it.amount) } }

        val breakdownList = categoryMap.map { (cat, amt) ->
            val fraction = if (totalExp > 0) (amt / totalExp).toFloat() else 0f
            CategorySpending(cat, amt, fraction)
        }.sortedByDescending { it.totalAmount }

        val topCategory = breakdownList.firstOrNull()
        val netBalance = totalInc - totalExp

        val savingsRate = if (totalInc > 0) {
            ((totalInc - totalExp) / totalInc * 100.0).coerceIn(-100.0, 100.0)
        } else {
            0.0
        }

        val summaryTitle: String
        val summaryText: String
        val tips = mutableListOf<String>()

        if (netBalance >= 0) {
            summaryTitle = "Healthy Spending Status"
            summaryText = geminiAnalysisText ?: if (topCategory != null) {
                "You're in positive cashflow! Your largest expense area is ${topCategory.categoryName} (€${String.format(Locale.US, "%.2f", topCategory.totalAmount)})."
            } else {
                "You have a positive cashflow balance this month."
            }
        } else {
            summaryTitle = "Budget Alert: High Expenses"
            summaryText = geminiAnalysisText ?: "Expenses exceed income by €${String.format(Locale.US, "%.2f", abs(netBalance))}. Primary driver: ${topCategory?.categoryName ?: "General"}"
        }

        if (topCategory != null && topCategory.percentageOfTotal > 0.35f) {
            tips.add("High concentration: ${topCategory.categoryName} accounts for ${(topCategory.percentageOfTotal * 100).toInt()}% of total spending.")
        }
        if (savingsRate > 20.0) {
            tips.add("Strong savings rate of ${savingsRate.toInt()}%! Consider putting surplus into investments or high-yield savings.")
        } else if (savingsRate < 5.0) {
            tips.add("Low savings rate. Aim to trim spending in non-essential categories to reach at least 15% savings.")
        }
        if (tips.size < 2) {
            tips.add("Review recurring transactions regularly to eliminate unused subscriptions.")
        }

        return AiSpendingInsight(
            summaryTitle = summaryTitle,
            summaryText = summaryText,
            savingsRate = savingsRate,
            topCategory = topCategory,
            categoryBreakdown = breakdownList,
            tips = tips
        )
    }
}
