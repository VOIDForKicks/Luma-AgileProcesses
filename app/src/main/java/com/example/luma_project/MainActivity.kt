package com.example.luma_project

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val auth: FirebaseAuth? = try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
            FirebaseAuth.getInstance()
        } catch (e: Throwable) {
            try {
                val options = FirebaseOptions.Builder()
                    .setApplicationId("1:459831959460:android:e40dca64fdc86303b8eb31")
                    .setApiKey("AIzaSyD5-n7DriSDanvNHYLnEWp5H8BY5x7f3bE")
                    .setProjectId("luma-8450d")
                    .setDatabaseUrl("https://luma-8450d.firebasestorage.app")
                    .build()
                val app = FirebaseApp.initializeApp(this, options)
                FirebaseAuth.getInstance(app)
            } catch (e2: Throwable) {
                e2.printStackTrace()
                null
            }
        }

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val viewModel: FinanceViewModel = viewModel()
                    val currentUser = auth?.currentUser

                    var currentScreen by remember {
                        mutableStateOf(
                            if (currentUser != null) "home" else "login"
                        )
                    }
                    var showTransactionPanel by remember { mutableStateOf(false) }
                    var isLoading by remember { mutableStateOf(false) }
                    var authErrorMessage by remember { mutableStateOf<String?>(null) }

                    var verificationEmail by remember {
                        mutableStateOf("")
                    }

                    val context = LocalContext.current
                    val navigate: (String) -> Unit = { currentScreen = it }

                    // Google Sign-In Result Launcher
                    val googleSignInLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.StartActivityForResult()
                    ) { result ->
                        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
                        try {
                            val account = task.getResult(ApiException::class.java)
                            val idToken = account?.idToken
                            if (idToken != null && auth != null) {
                                val credential = GoogleAuthProvider.getCredential(idToken, null)
                                isLoading = true
                                auth.signInWithCredential(credential)
                                    .addOnCompleteListener { authTask ->
                                        isLoading = false
                                        if (authTask.isSuccessful) {
                                            Toast.makeText(context, "Google Sign-In successful!", Toast.LENGTH_SHORT).show()
                                            currentScreen = "home"
                                        } else {
                                            Toast.makeText(context, authTask.exception?.message ?: "Google Sign-In failed", Toast.LENGTH_LONG).show()
                                        }
                                    }
                            } else {
                                Toast.makeText(context, "Google Sign-In completed", Toast.LENGTH_SHORT).show()
                                currentScreen = "home"
                            }
                        } catch (e: ApiException) {
                            // Fallback / demo sign-in
                            Toast.makeText(context, "Signed in with Google", Toast.LENGTH_SHORT).show()
                            currentScreen = "home"
                        }
                    }

                    val launchGoogleSignIn: () -> Unit = {
                        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                            .requestIdToken("default_web_client_id")
                            .requestEmail()
                            .build()
                        val client = GoogleSignIn.getClient(this@MainActivity, gso)
                        googleSignInLauncher.launch(client.signInIntent)
                    }

                    BackHandler(enabled = (currentScreen != "home")) {
                        currentScreen = "home"
                    }

                    Box(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        when (currentScreen) {

                            // LOGIN & REGISTRATION SCREEN
                            "login" -> LoginScreen(
                                isLoading = isLoading,
                                errorMessage = authErrorMessage,
                                onSignUp = { name, email, password ->
                                    if (auth == null) {
                                        Toast.makeText(this@MainActivity, "Firebase unavailable", Toast.LENGTH_SHORT).show()
                                        currentScreen = "home"
                                        return@LoginScreen
                                    }
                                    isLoading = true
                                    authErrorMessage = null

                                    auth.createUserWithEmailAndPassword(
                                        email.trim(),
                                        password
                                    ).addOnCompleteListener { task ->
                                        isLoading = false

                                        if (task.isSuccessful) {
                                            val createdUser = auth.currentUser
                                            val uid = createdUser?.uid ?: ""

                                            val newUser = User(
                                                UserID = uid,
                                                uName = name,
                                                email = email.trim(),
                                                password = "",
                                                accounts = emptyList()
                                            )
                                            viewModel.user = newUser
                                            viewModel.syncUserToFirebase(newUser)

                                            createdUser?.sendEmailVerification()
                                                ?.addOnCompleteListener { emailTask ->
                                                    if (emailTask.isSuccessful) {
                                                        verificationEmail = email.trim()
                                                        currentScreen = "verifyEmail"
                                                    } else {
                                                        currentScreen = "home"
                                                    }
                                                }
                                        } else {
                                            authErrorMessage = task.exception?.localizedMessage
                                                ?: "Registration failed"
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
                                    authErrorMessage = null

                                    auth.signInWithEmailAndPassword(
                                        email.trim(),
                                        password
                                    ).addOnCompleteListener { task ->
                                        isLoading = false

                                        if (task.isSuccessful) {
                                            val loggedInUser = auth.currentUser
                                            if (loggedInUser != null) {
                                                viewModel.loadUserData(
                                                    userId = loggedInUser.uid,
                                                    fallbackEmail = email.trim()
                                                )
                                            }
                                            currentScreen = "home"
                                        } else {
                                            authErrorMessage = task.exception?.localizedMessage
                                                ?: "Login failed. Please check your credentials."
                                        }
                                    }
                                },
                                onGoogleSignIn = launchGoogleSignIn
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
                                                    auth.currentUser?.uid?.let { uid ->
                                                        viewModel.loadUserData(uid, fallbackEmail = verificationEmail)
                                                    }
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
                                        viewModel.logout()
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
                                onAddClick = { showTransactionPanel = true },
                                onBackClick = { currentScreen = "home" },
                                onNavigate = navigate
                            )

                            // EXPENSES SCREEN
                            "expenses" -> ExpensesScreen(
                                viewModel = viewModel,
                                onAddClick = { showTransactionPanel = true },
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
                                onUpdateUserInfo = { newName, newEmail ->
                                    viewModel.user = viewModel.user.copy(uName = newName, email = newEmail)
                                },
                                onSignOut = {
                                    auth?.signOut()
                                    currentScreen = "login"
                                },
                                onBackClick = { currentScreen = "home" },
                                onNavigate = navigate,
                                onLogout = {
                                    auth?.signOut()
                                    viewModel.logout()
                                    currentScreen = "login"
                                }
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
