package com.example.luma_project

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val PurpleAccent = Color(0xFF6750A4)
private val AvatarBg = Color(0xFFE8DEF8)
private val AvatarIconTint = Color(0xFF4F378B)
private val CardBg = Color(0xFFFDF7FF)
private val BorderColor = Color(0xFFCAC4D0)
private val TextPrimary = Color(0xFF1D1B20)
private val TextGrey = Color(0xFF888888)
private val RedSignOut = Color(0xFFC62828)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    userName: String = "Luma User",
    userEmail: String = "user@example.com",
    isDarkMode: Boolean = false,
    onToggleDarkMode: () -> Unit = {},
    onTestSync: (() -> Unit)? = null,
    onUpdateUserInfo: (String, String) -> Unit = { _, _ -> },
    onSignOut: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onNavigate: (String) -> Unit = {}
) {
    val context = LocalContext.current

    var showAccountDetailsDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var showSecurityDialog by remember { mutableStateOf(false) }
    var showPreferencesDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showSignOutConfirmDialog by remember { mutableStateOf(false) }

    var nameInput by remember(userName) { mutableStateOf(userName) }
    var emailInput by remember(userEmail) { mutableStateOf(userEmail) }
    var notificationsEnabled by remember { mutableStateOf(true) }
    var securityBiometricsEnabled by remember { mutableStateOf(true) }
    var selectedCurrency by remember { mutableStateOf("EUR (€)") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Profile & Settings",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        bottomBar = {
            AppBottomBar("home", onNavigate)
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(20.dp))

            // User Avatar Card
            Box(
                modifier = Modifier
                    .size(90.dp)
                    .background(AvatarBg, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Person,
                    contentDescription = "Avatar",
                    tint = AvatarIconTint,
                    modifier = Modifier.size(50.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = userName,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = userEmail,
                fontSize = 14.sp,
                color = TextGrey
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Settings Options List
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (onTestSync != null) {
                    ProfileOptionCard(
                        icon = Icons.Outlined.CloudSync,
                        title = "Test Firebase Sync",
                        subtitle = "Write test document & verify Firestore connection",
                        onClick = onTestSync
                    )
                }

                ProfileOptionCard(
                    icon = Icons.Outlined.DarkMode,
                    title = "Dark Theme",
                    subtitle = if (isDarkMode) "Dark mode enabled" else "Light mode active",
                    trailing = {
                        Switch(
                            checked = isDarkMode,
                            onCheckedChange = { onToggleDarkMode() },
                            colors = SwitchDefaults.colors(checkedThumbColor = PurpleAccent)
                        )
                    },
                    onClick = onToggleDarkMode
                )

                ProfileOptionCard(
                    icon = Icons.Outlined.Person,
                    title = "Account Details",
                    subtitle = "Edit name, email and contact info",
                    onClick = { showAccountDetailsDialog = true }
                )

                ProfileOptionCard(
                    icon = Icons.Outlined.Notifications,
                    title = "Notifications",
                    subtitle = if (notificationsEnabled) "Transaction alerts active" else "Alerts disabled",
                    onClick = { showNotificationsDialog = true }
                )

                ProfileOptionCard(
                    icon = Icons.Outlined.Lock,
                    title = "Security & Privacy",
                    subtitle = "Biometrics & passcode protection",
                    onClick = { showSecurityDialog = true }
                )

                ProfileOptionCard(
                    icon = Icons.Outlined.Person,
                    title = "Preferences",
                    subtitle = "Currency: $selectedCurrency",
                    onClick = { showPreferencesDialog = true }
                )

                ProfileOptionCard(
                    icon = Icons.AutoMirrored.Outlined.HelpOutline,
                    title = "Help & Support",
                    subtitle = "FAQs and support assistance",
                    onClick = { showHelpDialog = true }
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Sign Out Button
            OutlinedButton(
                onClick = { showSignOutConfirmDialog = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = RedSignOut),
                border = BorderStroke(1.5.dp, RedSignOut),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ExitToApp,
                        contentDescription = "Sign Out",
                        tint = RedSignOut
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Sign Out",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = RedSignOut
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }

        // 1. Account Details Dialog
        if (showAccountDetailsDialog) {
            AlertDialog(
                onDismissRequest = { showAccountDetailsDialog = false },
                title = { Text("Account Details") },
                text = {
                    Column {
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text("User Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = emailInput,
                            onValueChange = { emailInput = it },
                            label = { Text("Email Address") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (nameInput.isNotBlank()) {
                                onUpdateUserInfo(nameInput.trim(), emailInput.trim())
                                Toast.makeText(context, "Account details updated!", Toast.LENGTH_SHORT).show()
                                showAccountDetailsDialog = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PurpleAccent)
                    ) {
                        Text("Save Changes")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAccountDetailsDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // 2. Notifications Dialog
        if (showNotificationsDialog) {
            AlertDialog(
                onDismissRequest = { showNotificationsDialog = false },
                title = { Text("Notification Preferences") },
                text = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Transaction Alerts", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("Receive instant alerts on expense additions", fontSize = 12.sp, color = TextGrey)
                        }
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = { notificationsEnabled = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = PurpleAccent)
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        Toast.makeText(context, "Notification settings saved", Toast.LENGTH_SHORT).show()
                        showNotificationsDialog = false
                    }) {
                        Text("Done")
                    }
                }
            )
        }

        // 3. Security & Privacy Dialog
        if (showSecurityDialog) {
            AlertDialog(
                onDismissRequest = { showSecurityDialog = false },
                title = { Text("Security & Privacy") },
                text = {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Biometric / PIN Auth", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Switch(
                                checked = securityBiometricsEnabled,
                                onCheckedChange = { securityBiometricsEnabled = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = PurpleAccent)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Your data is processed safely and encrypted locally.", fontSize = 13.sp, color = TextGrey)
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showSecurityDialog = false }) {
                        Text("OK")
                    }
                }
            )
        }

        // 4. Preferences Dialog (Currency & Dark Mode)
        if (showPreferencesDialog) {
            AlertDialog(
                onDismissRequest = { showPreferencesDialog = false },
                title = { Text("App Preferences") },
                text = {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Dark Mode Theme", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Switch(
                                checked = isDarkMode,
                                onCheckedChange = { onToggleDarkMode() },
                                colors = SwitchDefaults.colors(checkedThumbColor = PurpleAccent)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Select Currency Symbol:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        listOf("EUR (€)", "USD ($)", "GBP (£)").forEach { cur ->
                            TextButton(
                                onClick = {
                                    selectedCurrency = cur
                                    Toast.makeText(context, "Currency set to $cur", Toast.LENGTH_SHORT).show()
                                    showPreferencesDialog = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(text = cur, fontSize = 16.sp, fontWeight = if (selectedCurrency == cur) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showPreferencesDialog = false }) {
                        Text("Close")
                    }
                }
            )
        }

        // 5. Help & Support Dialog
        if (showHelpDialog) {
            AlertDialog(
                onDismissRequest = { showHelpDialog = false },
                title = { Text("Help & Support") },
                text = {
                    Column {
                        Text("Luma Personal Finance Manager v1.0", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("• Tap + to add new transactions or accounts.", fontSize = 13.sp, color = TextPrimary)
                        Text("• Tap Insights to get Gemini AI spending breakdowns.", fontSize = 13.sp, color = TextPrimary)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Need support? Contact support@lumaapp.com", fontSize = 12.sp, color = TextGrey)
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showHelpDialog = false }) {
                        Text("Got it")
                    }
                }
            )
        }

        // 6. Sign Out Confirmation Dialog
        if (showSignOutConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showSignOutConfirmDialog = false },
                title = { Text("Sign Out") },
                text = { Text("Are you sure you want to sign out of your account?") },
                confirmButton = {
                    Button(
                        onClick = {
                            showSignOutConfirmDialog = false
                            onSignOut()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RedSignOut)
                    ) {
                        Text("Sign Out")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showSignOutConfirmDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
private fun ProfileOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(AvatarBg, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = PurpleAccent,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = TextGrey,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            if (trailing != null) {
                trailing()
            } else {
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = TextGrey,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileScreenPreview() {
    MaterialTheme {
        ProfileScreen()
    }
}
