package com.example.luma_project

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val auth: FirebaseAuth? = try {
            FirebaseApp.initializeApp(this)
            FirebaseAuth.getInstance()
        } catch (e: Throwable) {
            null
        }

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val viewModel: FinanceViewModel = viewModel()
                    val currentUser = auth?.currentUser

                    // Open directly to "home" so app opens smoothly
                    var currentScreen by remember {
                        mutableStateOf(
                            if (currentUser != null && currentUser.isEmailVerified) "home" else "home"
                        )
                    }
                    var showTransactionPanel by remember { mutableStateOf(false) }
                    var isLoading by remember { mutableStateOf(false) }

                    var verificationEmail by remember {
                        mutableStateOf("")
                    }

                    val navigate: (String) -> Unit = { currentScreen = it }

                    BackHandler(enabled = (currentScreen != "home")) {
                        currentScreen = "home"
                    }

                    Box(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        when (currentScreen) {

                            // LOGIN SCREEN
                            "login" -> LoginScreen(
                                isLoading = isLoading,
                                onSignUp = { email, password ->
                                    if (auth == null) {
                                        Toast.makeText(this@MainActivity, "Firebase unavailable", Toast.LENGTH_SHORT).show()
                                        currentScreen = "home"
                                        return@LoginScreen
                                    }
                                    isLoading = true

                                    auth.createUserWithEmailAndPassword(
                                        email.trim(),
                                        password
                                    ).addOnCompleteListener { task ->
                                        isLoading = false

                                        if (task.isSuccessful) {
                                            val user = auth.currentUser

                                            user?.sendEmailVerification()
                                                ?.addOnCompleteListener { emailTask ->
                                                    if (emailTask.isSuccessful) {
                                                        verificationEmail = email.trim()
                                                        currentScreen = "verifyEmail"
                                                    } else {
                                                        Toast.makeText(
                                                            this@MainActivity,
                                                            emailTask.exception?.message
                                                                ?: "Could not send verification email",
                                                            Toast.LENGTH_LONG
                                                        ).show()
                                                    }
                                                }
                                        } else {
                                            Toast.makeText(
                                                this@MainActivity,
                                                task.exception?.message
                                                    ?: "Registration failed",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                },
                                onLogin = { email, password ->
                                    if (auth == null) {
                                        Toast.makeText(this@MainActivity, "Firebase unavailable", Toast.LENGTH_SHORT).show()
                                        currentScreen = "home"
                                        return@LoginScreen
                                    }
                                    isLoading = true

                                    auth.signInWithEmailAndPassword(
                                        email.trim(),
                                        password
                                    ).addOnCompleteListener { task ->
                                        isLoading = false

                                        if (task.isSuccessful) {
                                            val user = auth.currentUser

                                            user?.reload()
                                                ?.addOnCompleteListener { reloadTask ->
                                                    if (reloadTask.isSuccessful &&
                                                        auth.currentUser?.isEmailVerified == true
                                                    ) {
                                                        currentScreen = "home"
                                                    } else {
                                                        verificationEmail = email.trim()
                                                        currentScreen = "verifyEmail"
                                                    }
                                                }
                                        } else {
                                            Toast.makeText(
                                                this@MainActivity,
                                                task.exception?.message
                                                    ?: "Login failed",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                }
                            )

                            // EMAIL VERIFICATION SCREEN
                            "verifyEmail" -> Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "Verify your email",
                                    style = MaterialTheme.typography.headlineMedium
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Text(
                                    text = "We sent a verification link to $verificationEmail. Please check your inbox and spam folder."
                                )

                                Spacer(modifier = Modifier.height(24.dp))

                                Button(
                                    onClick = {
                                        auth?.currentUser?.reload()
                                            ?.addOnCompleteListener { task ->
                                                if (task.isSuccessful &&
                                                    auth.currentUser?.isEmailVerified == true
                                                ) {
                                                    currentScreen = "home"
                                                } else {
                                                    Toast.makeText(
                                                        this@MainActivity,
                                                        "Your email has not been verified yet.",
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                }
                                            }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("I've verified my email")
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                TextButton(
                                    onClick = {
                                        auth?.currentUser?.sendEmailVerification()
                                            ?.addOnCompleteListener { task ->
                                                val message =
                                                    if (task.isSuccessful) {
                                                        "Verification email sent again."
                                                    } else {
                                                        task.exception?.message
                                                            ?: "Could not resend email."
                                                    }

                                                Toast.makeText(
                                                    this@MainActivity,
                                                    message,
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Resend verification email")
                                }

                                TextButton(
                                    onClick = {
                                        auth?.signOut()
                                        currentScreen = "login"
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Back to login")
                                }
                            }

                            // TRANSACTIONS SCREEN
                            "transactions" -> TransactionsScreen(
                                viewModel = viewModel,
                                onAddClick = { showTransactionPanel = true },
                                onNavigateToInsights = { currentScreen = "insights" },
                                onNavigate = navigate
                            )

                            // INCOME SCREEN
                            "income" -> IncomeScreen(
                                viewModel = viewModel,
                                onBackClick = { currentScreen = "home" },
                                onNavigate = navigate
                            )

                            // EXPENSES SCREEN
                            "expenses" -> ExpensesScreen(
                                viewModel = viewModel,
                                onBackClick = { currentScreen = "home" },
                                onNavigate = navigate
                            )

                            // ADD TRANSACTION SCREEN
                            "addTransaction" -> TransactionsInfoScreen(
                                accounts = viewModel.user.accounts,
                                onSaveTransaction = { accId, title, cat, amt, isExp, day, month, recurring ->
                                    viewModel.addTransaction(accId, title, cat, amt, isExp, day, month, recurring)
                                    currentScreen = "home"
                                },
                                onBackClick = { currentScreen = "home" }
                            )

                            // INSIGHTS SCREEN
                            "insights" -> InsightsScreen(
                                viewModel = viewModel,
                                onNavigateToIncome = { currentScreen = "income" },
                                onNavigateToExpenses = { currentScreen = "expenses" },
                                onNavigateToAccounts = { currentScreen = "accounts" },
                                onBackClick = { currentScreen = "home" },
                                onNavigate = navigate
                            )

                            // ACCOUNTS SCREEN
                            "accounts" -> AccountsScreen(
                                viewModel = viewModel,
                                onBackClick = { currentScreen = "home" },
                                onNavigate = navigate
                            )

                            // PROFILE SCREEN
                            "profile" -> ProfileScreen(
                                userName = viewModel.user.uName,
                                userEmail = auth?.currentUser?.email ?: viewModel.user.email,
                                onBackClick = { currentScreen = "home" },
                                onNavigate = navigate
                            )

                            // HOME SCREEN
                            else -> HomeScreen(
                                viewModel = viewModel,
                                onNavigateToIncome = { currentScreen = "income" },
                                onNavigateToExpenses = { currentScreen = "expenses" },
                                onNavigateToInsights = { currentScreen = "insights" },
                                onNavigateToProfile = { currentScreen = "profile" },
                                onAddClick = { showTransactionPanel = true },
                                onNavigate = navigate
                            )
                        }

                        TransactionsSidePanel(
                            visible = showTransactionPanel,
                            accounts = viewModel.user.accounts,
                            onAddTransaction = { accId, title, cat, amt, isExp, day, month, recurring ->
                                viewModel.addTransaction(accId, title, cat, amt, isExp, day, month, recurring)
                                showTransactionPanel = false
                            },
                            onDismiss = { showTransactionPanel = false }
                        )
                    }
                }
            }
        }
    }
}
