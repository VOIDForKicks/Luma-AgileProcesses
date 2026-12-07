package com.example.luma_project

import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class FinanceViewModelTest {

    private lateinit var viewModel: FinanceViewModel

    @Before
    fun setUp() {
        viewModel = FinanceViewModel(Application())
    }

    /**
     * Test Case 1: Verifies adding accounts dynamically updates user account list and Net Worth.
     */
    @Test
    fun testAddAccountAndUpdateNetWorth() {
        // Initial state should have 0 accounts and 0 net worth
        assertEquals(0, viewModel.user.accounts.size)
        assertEquals(0.0, viewModel.netWorth, 0.01)

        // Add a Checking account with €2,500 initial balance
        viewModel.addAccount(
            name = "Main Checking",
            type = "Checking",
            initialBalance = 2500.0
        )

        // Add a Savings account with €10,000 initial balance
        viewModel.addAccount(
            name = "High-Yield Savings",
            type = "Savings",
            initialBalance = 10000.0
        )

        // Assert accounts were added correctly
        assertEquals(2, viewModel.user.accounts.size)
        assertEquals("Main Checking", viewModel.user.accounts[0].aName)
        assertEquals("High-Yield Savings", viewModel.user.accounts[1].aName)

        // Assert Net Worth equals sum of balances (€12,500.00)
        assertEquals(12500.0, viewModel.netWorth, 0.01)
    }

    /**
     * Test Case 2: Verifies adding Income and Expense transactions correctly calculates Income, Expenditure, and Account Balances.
     */
    @Test
    fun testAddTransactionAndUpdateBalances() {
        // Create an account
        viewModel.addAccount("Checking", "Checking", 1000.0)
        val accId = viewModel.user.accounts.first().AccountID

        // Add Salary Income transaction of €3,000
        viewModel.addTransaction(
            accountID = accId,
            title = "Monthly Salary",
            category = "Employment",
            amount = 3000.0,
            isExpense = false,
            day = 1,
            month = "Oct"
        )

        // Add Grocery Expense transaction of €250
        viewModel.addTransaction(
            accountID = accId,
            title = "Supermarket",
            category = "Groceries",
            amount = 250.0,
            isExpense = true,
            day = 10,
            month = "Oct"
        )

        // Verify Total Income and Total Expenditure calculations
        assertEquals(3000.0, viewModel.totalIncome, 0.01)
        assertEquals(250.0, viewModel.totalExpenditure, 0.01)

        // Verify account balance updated: 1000 initial + 3000 income - 250 expense = 3750
        val updatedAcc = viewModel.user.accounts.first()
        assertEquals(3750.0, updatedAcc.Balance, 0.01)
        assertEquals(2, updatedAcc.transactions.size)
    }

    /**
     * Test Case 3: Verifies the AI Spending Insights engine accurately detects top expense categories and savings rates.
     */
    @Test
    fun testAiSpendingInsightsAnalysis() {
        // Setup account
        viewModel.addAccount("Primary Account", "Checking", 5000.0)
        val accId = viewModel.user.accounts.first().AccountID

        // Add Income of €4,000
        viewModel.addTransaction(accId, "Salary", "Employment", 4000.0, false, 1)

        // Add Expenses in different categories
        viewModel.addTransaction(accId, "Supermarket", "Groceries", 600.0, true, 5)
        viewModel.addTransaction(accId, "Electric Bill", "Utilities", 150.0, true, 12)
        viewModel.addTransaction(accId, "Dining Out", "Food & Drink", 250.0, true, 18)

        // Generate AI Spending Insights
        val insight = viewModel.generateAiSpendingInsights()

        // Verify AI Analysis results
        assertNotNull(insight)
        assertEquals("Healthy Spending Status", insight.summaryTitle)

        // Assert Top Category detected is "Groceries" (€600 spent)
        assertNotNull(insight.topCategory)
        assertEquals("Groceries", insight.topCategory?.categoryName)
        assertEquals(600.0, insight.topCategory?.totalAmount ?: 0.0, 0.01)

        // Savings Rate: (4000 - 1000) / 4000 * 100% = 75%
        assertEquals(75.0, insight.savingsRate, 0.01)

        // Verify AI tips generated
        assertTrue(insight.tips.isNotEmpty())
    }
}
