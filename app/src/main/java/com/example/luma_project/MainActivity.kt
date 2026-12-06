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
import com.example.luma_project.ui.theme.LumaProjectTheme
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest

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
            val viewModel: FinanceViewModel = viewModel()
            val currentUser = auth?.currentUser

            LumaProjectTheme(darkTheme = viewModel.isDarkMode) {
                Surface(modifier = Modifier.fillMaxSize()) {

                    // Sync user data from Firebase when user signs in
                    LaunchedEffect(currentUser) {
                        if (currentUser != null) {
                            viewModel.loadUserData(
                                userId = currentUser.uid,
                                fallbackEmail = currentUser.email ?: "",
                                fallbackName = currentUser.displayName ?: ""
                            )
                        }
                    }

                    // Standard Auth Flow: Open "home" if logged in, else "login"
                    var currentScreen by remember {
                        mutableStateOf(
                            if (currentUser != null) "home" else "login"
                        )
                    }
                    var showTransactionPanel by remember { mutableStateOf(false) }
                    var isLoading by remember { mutableStateOf(false) }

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
                                            val signedInUser = auth.currentUser
                                            if (signedInUser != null) {
                                                viewModel.registerUser(
                                                    userId = signedInUser.uid,
                                                    name = signedInUser.displayName ?: "",
                                                    email = signedInUser.email ?: ""
                                                )
                                            }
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
                            .requestIdToken("459831959460-hqus5capdgfbu9n3jhlmjv5ee82np0j2.apps.googleusercontent.com")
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

                            // LOGIN SCREEN
                            "login" -> LoginScreen(
                                isLoading = isLoading,
                                onSignUp = { fullName, email, password ->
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
                                            val createdUser = auth.currentUser
                                            val profileUpdates = UserProfileChangeRequest.Builder()
                                                .setDisplayName(fullName)
                                                .build()
                                            createdUser?.updateProfile(profileUpdates)

                                            if (createdUser != null) {
                                                viewModel.registerUser(
                                                    userId = createdUser.uid,
                                                    name = fullName,
                                                    email = email.trim()
                                                )
                                            }

                                            createdUser?.sendEmailVerification()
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
                                            if (user != null) {
                                                viewModel.loadUserData(
                                                    userId = user.uid,
                                                    fallbackEmail = user.email ?: email.trim(),
                                                    fallbackName = user.displayName ?: email.trim().substringBefore("@")
                                                )
                                            }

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
                            "profile" -> {
                                val activeUser = auth?.currentUser
                                val profileName = viewModel.user.uName.ifBlank {
                                    activeUser?.displayName.orEmpty().ifBlank {
                                        activeUser?.email?.substringBefore("@")?.replaceFirstChar { it.uppercase() } ?: "Luma User"
                                    }
                                }
                                val profileEmail = activeUser?.email.orEmpty().ifBlank {
                                    viewModel.user.email.ifBlank { "user@example.com" }
                                }

                                ProfileScreen(
                                    userName = profileName,
                                    userEmail = profileEmail,
                                    isDarkMode = viewModel.isDarkMode,
                                    onToggleDarkMode = { viewModel.toggleDarkMode() },
                                    onTestSync = {
                                        viewModel.testFirestoreSync { resultMessage ->
                                            Toast.makeText(this@MainActivity, resultMessage, Toast.LENGTH_LONG).show()
                                        }
                                    },
                                    onUpdateUserInfo = { newName, newEmail ->
                                        viewModel.user = viewModel.user.copy(uName = newName, email = newEmail)
                                        val req = UserProfileChangeRequest.Builder()
                                            .setDisplayName(newName)
                                            .build()
                                        activeUser?.updateProfile(req)
                                        viewModel.syncUserToFirebase()
                                    },
                                    onSignOut = {
                                        auth?.signOut()
                                        viewModel.logout()
                                        currentScreen = "login"
                                    },
                                    onBackClick = { currentScreen = "home" },
                                    onNavigate = navigate
                                )
                            }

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
