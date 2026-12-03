package com.example.luma_project

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

// ---------- Model ----------

data class Account(val name: String, val balance: String)

// ---------- Colors (taken from the design) ----------

private val CardBackground = Color(0xFFFDF7FF)
private val CardBorder = Color(0xFFCAC4D0)
private val AvatarBackground = Color(0xFFE8DEF8)
private val AvatarText = Color(0xFF4F378B)
private val TextPrimary = Color(0xFF1D1B20)
private val PurpleAccent = Color(0xFF6750A4)

// ---------- Screen ----------

@Composable
fun AccountsScreen(
    viewModel: FinanceViewModel? = null,
    netWorth: String = "€0.00",
    accounts: List<Account> = emptyList(),
    onAddAccount: (name: String, type: String, balance: Double) -> Unit = { _, _, _ -> },
    onBackClick: () -> Unit = {},
    onNavigate: (String) -> Unit = {},
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var accountNameInput by remember { mutableStateOf("") }
    var accountTypeInput by remember { mutableStateOf("Checking") }
    var balanceInput by remember { mutableStateOf("") }

    val displayNetWorth = viewModel?.let {
        String.format(Locale.US, "€%,.2f", it.netWorth)
    } ?: netWorth

    val displayAccounts = viewModel?.let { vm ->
        vm.user.accounts.map { acc ->
            Account(acc.aName, String.format(Locale.US, "€%,.2f", acc.Balance))
        }
    } ?: accounts

    Scaffold(
        containerColor = Color.White,
        bottomBar = { AppBottomBar("accounts", onNavigate) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = PurpleAccent,
                contentColor = Color.White
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Add Account"
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Header(netWorth = displayNetWorth, onBackClick = onBackClick)

            if (displayAccounts.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Text(
                        text = "No accounts found. Tap + to add an account.",
                        color = Color(0xFF888888),
                        modifier = Modifier.padding(top = 32.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(displayAccounts) { account ->
                        AccountCard(account)
                    }
                }
            }
        }

        if (showAddDialog) {
            AlertDialog(
                onDismissRequest = { showAddDialog = false },
                title = { Text("Add New Account") },
                text = {
                    Column {
                        OutlinedTextField(
                            value = accountNameInput,
                            onValueChange = { accountNameInput = it },
                            label = { Text("Account Name") },
                            placeholder = { Text("e.g. Checking, Savings") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = accountTypeInput,
                            onValueChange = { accountTypeInput = it },
                            label = { Text("Account Type") },
                            placeholder = { Text("Checking, Savings, Credit") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = balanceInput,
                            onValueChange = { balanceInput = it },
                            label = { Text("Initial Balance (€)") },
                            placeholder = { Text("0.00") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val balanceVal = balanceInput.toDoubleOrNull() ?: 0.0
                            if (accountNameInput.isNotBlank()) {
                                if (viewModel != null) {
                                    viewModel.addAccount(
                                        name = accountNameInput.trim(),
                                        type = accountTypeInput.ifBlank { "Checking" },
                                        initialBalance = balanceVal
                                    )
                                } else {
                                    onAddAccount(
                                        accountNameInput.trim(),
                                        accountTypeInput.ifBlank { "Checking" },
                                        balanceVal
                                    )
                                }
                                accountNameInput = ""
                                accountTypeInput = "Checking"
                                balanceInput = ""
                                showAddDialog = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PurpleAccent)
                    ) {
                        Text("Add Account")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
private fun Header(netWorth: String, onBackClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        IconButton(
            onClick = onBackClick,
            modifier = Modifier.align(Alignment.TopStart),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Back",
                tint = TextPrimary
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Outlined.AccountBalanceWallet,
                contentDescription = null,
                tint = PurpleAccent,
                modifier = Modifier.size(48.dp),
            )
            Text(
                text = "Accounts",
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp),
            )
            Text(
                text = netWorth,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
            )
        }
    }
}

@Composable
private fun AccountCard(account: Account) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        border = BorderStroke(1.dp, CardBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Avatar with first letter
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(AvatarBackground, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = account.name.firstOrNull()?.uppercase() ?: "",
                    color = AvatarText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                )
            }

            Column(modifier = Modifier.padding(start = 16.dp)) {
                Text(
                    text = account.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary,
                )
                Text(
                    text = account.balance,
                    fontSize = 14.sp,
                    color = TextPrimary,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

// ---------- Preview ----------

@Preview(showBackground = true)
@Composable
private fun AccountsScreenPreview() {
    MaterialTheme {
        AccountsScreen(
            netWorth = "123,456",
            accounts = List(5) { Account("Account Name", "12,345") },
        )
    }
}
