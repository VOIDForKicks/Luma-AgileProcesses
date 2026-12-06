package com.example.luma_project

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.luma_project.data.Account
import java.util.Locale

private val CardBorder = Color(0xFFCAC4D0)
private val AvatarBackground = Color(0xFFE8DEF8)
private val AvatarText = Color(0xFF4F378B)

@Composable
fun AccountsScreen(
    viewModel: FinanceViewModel? = null,
    netWorth: String = "€0.00",
    accounts: List<Account> = emptyList(),
    onAddAccount: (name: String, type: String, balance: Double) -> Unit = { _, _, _ -> },
    onBackClick: () -> Unit = {},
    onNavigate: (String) -> Unit = {},
) {
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var showTransferDialog by remember { mutableStateOf(false) }
    var selectedAccountToEdit by remember { mutableStateOf<Account?>(null) }

    var accountNameInput by remember { mutableStateOf("") }
    var accountTypeInput by remember { mutableStateOf("Checking") }
    var balanceInput by remember { mutableStateOf("") }

    var editNameInput by remember { mutableStateOf("") }
    var editTypeInput by remember { mutableStateOf("") }
    var editBalanceInput by remember { mutableStateOf("") }

    val displayAccounts = viewModel?.user?.accounts ?: accounts

    var fromAccountIndex by remember { mutableStateOf(0) }
    var toAccountIndex by remember { mutableStateOf(if (displayAccounts.size > 1) 1 else 0) }
    var transferAmountInput by remember { mutableStateOf("") }

    val displayNetWorth = viewModel?.let {
        String.format(Locale.US, "€%,.2f", it.netWorth)
    } ?: netWorth

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = { AppBottomBar("accounts", onNavigate) },
        floatingActionButton = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (displayAccounts.size >= 2) {
                    ExtendedFloatingActionButton(
                        onClick = { showTransferDialog = true },
                        containerColor = Color(0xFF2E7D32),
                        contentColor = Color.White,
                        icon = { Icon(Icons.AutoMirrored.Outlined.CompareArrows, contentDescription = "Transfer") },
                        text = { Text("Transfer", fontWeight = FontWeight.Bold) }
                    )
                }

                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Add Account"
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
        ) {
            Header(
                netWorth = displayNetWorth,
                onBackClick = onBackClick,
                onTransferClick = {
                    if (displayAccounts.size >= 2) {
                        showTransferDialog = true
                    } else {
                        Toast.makeText(context, "Add at least 2 accounts to transfer funds", Toast.LENGTH_SHORT).show()
                    }
                }
            )

            if (displayAccounts.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Text(
                        text = "No accounts found. Tap + to add an account.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        AccountCard(
                            account = account,
                            onEditClick = {
                                selectedAccountToEdit = account
                                editNameInput = account.aName
                                editTypeInput = account.aType
                                editBalanceInput = String.format(Locale.US, "%.2f", account.Balance)
                            }
                        )
                    }
                }
            }
        }

        // Add Account Dialog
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
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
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

        // Edit Account Dialog
        selectedAccountToEdit?.let { targetAcc ->
            AlertDialog(
                onDismissRequest = { selectedAccountToEdit = null },
                title = { Text("Edit Account Balance & Details") },
                text = {
                    Column {
                        OutlinedTextField(
                            value = editNameInput,
                            onValueChange = { editNameInput = it },
                            label = { Text("Account Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = editTypeInput,
                            onValueChange = { editTypeInput = it },
                            label = { Text("Account Type") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = editBalanceInput,
                            onValueChange = { editBalanceInput = it },
                            label = { Text("Account Amount / Balance (€)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val newBalance = editBalanceInput.toDoubleOrNull() ?: targetAcc.Balance
                            if (viewModel != null) {
                                viewModel.updateAccount(
                                    accountID = targetAcc.AccountID,
                                    name = editNameInput.trim(),
                                    type = editTypeInput.trim(),
                                    balance = newBalance
                                )
                            }
                            selectedAccountToEdit = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Save Changes")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { selectedAccountToEdit = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Transfer Money Dialog
        if (showTransferDialog && displayAccounts.size >= 2) {
            val fromAcc = displayAccounts.getOrNull(fromAccountIndex) ?: displayAccounts.first()
            val toAcc = displayAccounts.getOrNull(toAccountIndex) ?: displayAccounts.last()

            AlertDialog(
                onDismissRequest = { showTransferDialog = false },
                title = { Text("Transfer Money Between Accounts") },
                text = {
                    Column {
                        Text("From Account:", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        displayAccounts.forEachIndexed { idx, acc ->
                            Surface(
                                onClick = { fromAccountIndex = idx },
                                shape = RoundedCornerShape(6.dp),
                                color = if (fromAccountIndex == idx) Color(0xFFC62828).copy(alpha = 0.15f) else Color(0xFFF5F5F5),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${acc.aName} (€${String.format(Locale.US, "%.2f", acc.Balance)})",
                                    fontSize = 14.sp,
                                    fontWeight = if (fromAccountIndex == idx) FontWeight.Bold else FontWeight.Normal,
                                    color = if (fromAccountIndex == idx) Color(0xFFC62828) else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text("To Account:", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        displayAccounts.forEachIndexed { idx, acc ->
                            Surface(
                                onClick = { toAccountIndex = idx },
                                shape = RoundedCornerShape(6.dp),
                                color = if (toAccountIndex == idx) Color(0xFF2E7D32).copy(alpha = 0.15f) else Color(0xFFF5F5F5),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${acc.aName} (€${String.format(Locale.US, "%.2f", acc.Balance)})",
                                    fontSize = 14.sp,
                                    fontWeight = if (toAccountIndex == idx) FontWeight.Bold else FontWeight.Normal,
                                    color = if (toAccountIndex == idx) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = transferAmountInput,
                            onValueChange = { transferAmountInput = it },
                            label = { Text("Transfer Amount (€)") },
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
                            val cleanAmtStr = transferAmountInput.replace("€", "").replace(",", ".").trim()
                            val amt = cleanAmtStr.toDoubleOrNull() ?: 0.0
                            if (amt <= 0.0) {
                                Toast.makeText(context, "Enter a valid transfer amount greater than 0", Toast.LENGTH_SHORT).show()
                            } else if (fromAcc.AccountID == toAcc.AccountID) {
                                Toast.makeText(context, "Select two different accounts for transfer", Toast.LENGTH_SHORT).show()
                            } else {
                                if (viewModel != null) {
                                    val success = viewModel.transferMoney(
                                        fromAccountId = fromAcc.AccountID,
                                        toAccountId = toAcc.AccountID,
                                        amount = amt
                                    )
                                    if (success) {
                                        Toast.makeText(
                                            context,
                                            "Transferred €${String.format(Locale.US, "%.2f", amt)} from ${fromAcc.aName} to ${toAcc.aName}!",
                                            Toast.LENGTH_LONG
                                        ).show()
                                        transferAmountInput = ""
                                        showTransferDialog = false
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                    ) {
                        Text("Confirm Transfer")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showTransferDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
private fun Header(
    netWorth: String,
    onBackClick: () -> Unit,
    onTransferClick: () -> Unit = {}
) {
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
                tint = MaterialTheme.colorScheme.onBackground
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
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp),
            )
            Text(
                text = "Accounts",
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                text = netWorth,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = onTransferClick,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, Color(0xFF2E7D32)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF2E7D32))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.CompareArrows,
                        contentDescription = "Transfer Funds",
                        modifier = Modifier.size(18.dp)
                    )
                    Text("Transfer Funds", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AccountCard(
    account: Account,
    onEditClick: () -> Unit
) {
    val formattedBalance = String.format(Locale.US, "€%,.2f", account.Balance)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEditClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, CardBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(AvatarBackground, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = account.aName.firstOrNull()?.uppercase() ?: "",
                        color = AvatarText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }

                Column(modifier = Modifier.padding(start = 16.dp)) {
                    Text(
                        text = account.aName,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = account.aType,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formattedBalance,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }

            IconButton(onClick = onEditClick) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Edit Account",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AccountsScreenPreview() {
    MaterialTheme {
        AccountsScreen()
    }
}
