package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.OfflineAccountState
import com.example.data.model.OfflineTransaction
import com.example.ui.theme.*
import com.example.ui.viewmodel.OfflineViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflinePaymentScreen(
    viewModel: OfflineViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val successMessage by viewModel.successMessage.collectAsStateWithLifecycle()
    val lastGeneratedToken by viewModel.lastGeneratedToken.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    // Display Toast / Snackbar on messages
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(errorMessage, successMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(
                message = "Error: $it",
                withDismissAction = true,
                duration = SnackbarDuration.Short
            )
            viewModel.clearMessages()
        }
        successMessage?.let {
            snackbarHostState.showSnackbar(
                message = it,
                withDismissAction = true,
                duration = SnackbarDuration.Short
            )
            viewModel.clearMessages()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF2D2A54)) // PayTara Dark Cosmic Blue
                                .padding(4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Tara",
                                tint = Color(0xFFF9A825), // Golden Star
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                "PayTara",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Offline Micro-Payments Wallet",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                fontSize = 11.sp
                            )
                        }
                    }
                },
                actions = {
                    // Sync Button (Online only)
                    val rotation = remember { Animatable(0f) }
                    LaunchedEffect(isSyncing) {
                        if (isSyncing) {
                            rotation.animateTo(
                                targetValue = 360f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(1200, easing = LinearEasing),
                                    repeatMode = RepeatMode.Restart
                                )
                            )
                        } else {
                            rotation.snapTo(0f)
                        }
                    }

                    IconButton(
                        onClick = {
                            if (isOnline) {
                                viewModel.syncLedger()
                            } else {
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        "Cannot sync: Device is currently offline. Go online to sync local ledger."
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .testTag("sync_button")
                            .rotate(rotation.value)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Sync Ledger",
                            tint = if (isOnline) Color(0xFF2D2A54) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        )
                    }

                    // Network Switch Indicator
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isOnline) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
                            )
                            .clickable { viewModel.toggleNetworkState() }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isOnline) Color(0xFF42892E) else ErrorRed)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isOnline) "ONLINE" else "OFFLINE",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (isOnline) Color(0xFF42892E) else ErrorRed
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                modifier = Modifier.navigationBarsPadding()
            ) {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    icon = { Icon(Icons.Default.Dashboard, contentDescription = "Dashboard") },
                    label = { Text("Dashboard", fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF2D2A54),
                        selectedTextColor = Color(0xFF2D2A54),
                        indicatorColor = Color(0xFFF9A825).copy(alpha = 0.2f)
                    )
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    icon = { Icon(Icons.Default.Send, contentDescription = "Send Offline") },
                    label = { Text("Send Pay", fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF2D2A54),
                        selectedTextColor = Color(0xFF2D2A54),
                        indicatorColor = Color(0xFFF9A825).copy(alpha = 0.2f)
                    )
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { currentTab = 2 },
                    icon = { Icon(Icons.Default.QrCodeScanner, contentDescription = "Receive Offline") },
                    label = { Text("Receive", fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF2D2A54),
                        selectedTextColor = Color(0xFF2D2A54),
                        indicatorColor = Color(0xFFF9A825).copy(alpha = 0.2f)
                    )
                )
                NavigationBarItem(
                    selected = currentTab == 3,
                    onClick = { currentTab = 3 },
                    icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Ledger & Disputes") },
                    label = { Text("Ledger", fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF2D2A54),
                        selectedTextColor = Color(0xFF2D2A54),
                        indicatorColor = Color(0xFFF9A825).copy(alpha = 0.2f)
                    )
                )
            }
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            // Status banner showing mode explanation
            NetworkStatusBanner(isOnline = isOnline)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (currentTab) {
                    0 -> DashboardTab(
                        state = accountState,
                        isOnline = isOnline,
                        isSyncing = isSyncing,
                        pendingTransactions = transactions.filter { it.status == "PENDING" },
                        onLoad = { amount, source -> viewModel.loadOfflineBalance(amount, source) },
                        onUnload = { amount, destination -> viewModel.unloadOfflineBalance(amount, destination) },
                        onResetDb = { viewModel.resetMockDatabase() },
                        onToggleEsewa = { viewModel.toggleEsewaLink() },
                        onToggleBank = { bankName -> viewModel.toggleBankLink(bankName) },
                        onSyncLedger = { viewModel.syncLedger() }
                    )
                    1 -> SendTab(
                        state = accountState,
                        lastGeneratedToken = lastGeneratedToken,
                        onSendPay = { rId, rName, amt, mode ->
                            viewModel.makeOfflinePayment(rId, rName, amt, mode)
                        },
                        onClearToken = { viewModel.clearLastGeneratedToken() },
                        context = context
                    )
                    2 -> ReceiveTab(
                        onReceiveToken = { viewModel.receiveOfflinePayment(it) },
                        lastGeneratedToken = lastGeneratedToken,
                        context = context
                    )
                    3 -> LedgerTab(
                        transactions = transactions,
                        onDispute = { id, desc -> viewModel.disputeTransaction(id, desc) }
                    )
                }
            }
        }
    }
}

@Composable
fun NetworkStatusBanner(isOnline: Boolean) {
    val backgroundColor = if (isOnline) Color(0xFFE8F5E9) else Color(0xFFFFF3E0)
    val contentColor = if (isOnline) Color(0xFF42892E) else WarningOrange.copy(alpha = 0.9f)
    val bannerText = if (isOnline) {
        "Connected to PayTara Cloud. Pending transactions will automatically synchronize and settle."
    } else {
        "Offline Mode Active. PayTara secures transactions locally up to NPR 10,000 using tamper-proof cryptographic signatures."
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (isOnline) Icons.Default.CloudQueue else Icons.Default.SignalCellularConnectedNoInternet0Bar,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = bannerText,
            color = contentColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            lineHeight = 14.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun DashboardTab(
    state: OfflineAccountState?,
    isOnline: Boolean,
    isSyncing: Boolean,
    pendingTransactions: List<OfflineTransaction>,
    onLoad: (Double, String) -> Unit,
    onUnload: (Double, String) -> Unit,
    onResetDb: () -> Unit,
    onToggleEsewa: () -> Unit,
    onToggleBank: (String) -> Unit,
    onSyncLedger: () -> Unit
) {
    val safeState = state ?: OfflineAccountState()
    var selectedSource by remember { mutableStateOf("eSewa") }
    var showBankSelectionDialog by remember { mutableStateOf(false) }
    val bankOptions = listOf("Global IME Bank", "Nabil Bank", "Nepal Investment Mega Bank", "Rastriya Banijya Bank")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // App Title & Welcome
        item {
            Column {
                Text(
                    text = "PayTara Offline Wallet",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2D2A54)
                )
                Text(
                    text = "Seamless micro-payments under NPR 10,000 without internet",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Linked Accounts Status Row
        item {
            Column {
                Text(
                    text = "Linked Funding Sources",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // eSewa Link Card
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onToggleEsewa() },
                        colors = CardDefaults.cardColors(
                            containerColor = if (safeState.isEsewaLinked) Color(0xFFE8F5E9) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (safeState.isEsewaLinked) EsewaGreen else MaterialTheme.colorScheme.outlineVariant
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "eSewa",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (safeState.isEsewaLinked) EsewaGreenDark else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (safeState.isEsewaLinked) EsewaGreen else Color.Gray)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (safeState.isEsewaLinked) "NPR ${String.format(Locale.US, "%,.2f", safeState.esewaOnlineBalance)}" else "Not Linked",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (safeState.isEsewaLinked) "Tap to Delink" else "Tap to Link",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }

                    // Bank Link Card
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                if (safeState.isBankLinked) {
                                    onToggleBank(safeState.linkedBankName)
                                } else {
                                    showBankSelectionDialog = true
                                }
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = if (safeState.isBankLinked) Color(0xFFE3F2FD) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (safeState.isBankLinked) AccentBlue else MaterialTheme.colorScheme.outlineVariant
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (safeState.isBankLinked) "Bank" else "M-Banking",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (safeState.isBankLinked) AccentBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (safeState.isBankLinked) AccentBlue else Color.Gray)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (safeState.isBankLinked) "NPR ${String.format(Locale.US, "%,.2f", safeState.bankOnlineBalance)}" else "Not Linked",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (safeState.isBankLinked) safeState.linkedBankName else "Tap to Link Bank",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Current Offline Balance Buffer Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF2D2A54)
                ),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CloudOff,
                                contentDescription = "Offline Wallet Mode",
                                tint = Color(0xFFF9A825),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "OFFLINE SPENDING BUFFER",
                                color = Color.White.copy(alpha = 0.8f),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                letterSpacing = 1.sp
                            )
                        }
                        Text(
                            text = "NPR 10,000 Cap",
                            color = Color(0xFFF9A825),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.15f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "NPR ${String.format(Locale.US, "%,.2f", safeState.availableOfflineSpending)}",
                        color = Color.White,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Buffer Details (Total Loaded vs Spent)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                "LOADED BUFFER",
                                fontSize = 10.sp,
                                color = Color.White.copy(alpha = 0.6f),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "NPR ${String.format(Locale.US, "%,.2f", safeState.offlineBalanceCapped)}",
                                fontSize = 14.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "UNSYNCED LOCAL SPENT",
                                fontSize = 10.sp,
                                color = Color.White.copy(alpha = 0.6f),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "NPR ${String.format(Locale.US, "%,.2f", safeState.offlineSpentAmount)}",
                                fontSize = 14.sp,
                                color = if (safeState.offlineSpentAmount > 0) Color(0xFFFF8A80) else Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Divider(color = Color.White.copy(alpha = 0.15f))
                    Spacer(modifier = Modifier.height(14.dp))

                    // Progress bar representing the pre-loaded offline budget out of max 10000
                    val fraction = (safeState.offlineBalanceCapped / safeState.offlineMaxCap).toFloat().coerceIn(0f, 1f)
                    val spentFraction = if (safeState.offlineBalanceCapped > 0) {
                        (safeState.offlineSpentAmount / safeState.offlineBalanceCapped).toFloat().coerceIn(0f, 1f)
                    } else 0f

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Wallet Allocation (Max NPR 10,000)",
                                fontSize = 10.sp,
                                color = Color.White.copy(alpha = 0.7f)
                            )
                            Text(
                                text = "${(fraction * 100).toInt()}% Allocated",
                                fontSize = 10.sp,
                                color = Color(0xFFF9A825),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White.copy(alpha = 0.2f))
                        ) {
                            // Total loaded offline budget (Golden orange)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction)
                                    .fillMaxHeight()
                                    .background(Color(0xFFF9A825))
                            ) {
                                // Sub-section spent (Coral red)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(spentFraction)
                                        .fillMaxHeight()
                                        .background(Color(0xFFE57373))
                                )
                            }
                        }
                    }
                }
            }
        }

        // Funding & Allocation Controller
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Fund / Withdraw Offline Budget",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Allocate spending limits from your linked accounts. Allocating freezes online funds, protecting them offline.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 15.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Source Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isEsewaLinked = safeState.isEsewaLinked
                        val isBankLinked = safeState.isBankLinked

                        FilterChip(
                            selected = selectedSource == "eSewa",
                            onClick = { if (isEsewaLinked) selectedSource = "eSewa" },
                            label = { Text("eSewa Link", fontSize = 11.sp) },
                            enabled = isEsewaLinked,
                            modifier = Modifier.weight(1f)
                        )

                        FilterChip(
                            selected = selectedSource == "Bank",
                            onClick = { if (isBankLinked) selectedSource = "Bank" },
                            label = { Text(safeState.linkedBankName.substringBefore(" Bank"), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            enabled = isBankLinked,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Quick-load buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val amounts = listOf(500.0, 1000.0, 2000.0, 5000.0)
                        amounts.forEach { amt ->
                            Button(
                                onClick = { onLoad(amt, selectedSource) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .testTag("load_amt_${amt.toInt()}"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (selectedSource == "eSewa") Color(0xFFE8F5E9) else Color(0xFFE3F2FD),
                                    contentColor = if (selectedSource == "eSewa") EsewaGreenDark else AccentBlue
                                ),
                                contentPadding = PaddingValues(0.dp),
                                shape = RoundedCornerShape(8.dp),
                                enabled = isOnline && ((selectedSource == "eSewa" && safeState.isEsewaLinked) || (selectedSource == "Bank" && safeState.isBankLinked))
                            ) {
                                Text("+ NPR ${amt.toInt()}", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Refund Button
                    Button(
                        onClick = { onUnload(safeState.offlineBalanceCapped, selectedSource) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("refund_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.outlineVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(12.dp),
                        enabled = isOnline && safeState.offlineBalanceCapped > 0 && safeState.offlineSpentAmount == 0.0 && ((selectedSource == "eSewa" && safeState.isEsewaLinked) || (selectedSource == "Bank" && safeState.isBankLinked))
                    ) {
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Withdraw All Offline Budget to $selectedSource", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    if (!isOnline) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "⚠️ Connection Offline: Balance allocation requires an active connection.",
                            color = ErrorRed,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else if (selectedSource == "eSewa" && !safeState.isEsewaLinked) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "⚠️ eSewa is currently unlinked. Please link eSewa to load funds.",
                            color = ErrorRed,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else if (selectedSource == "Bank" && !safeState.isBankLinked) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "⚠️ Mobile Banking is currently unlinked. Please link a Bank to load funds.",
                            color = ErrorRed,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Sync Indicator Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSyncing) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
                    else MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ledger Synchronization Status",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isOnline) "Central connection established. Ready to reconcile."
                                       else "Offline mode active. Ledger will auto-sync when online.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        val transition = rememberInfiniteTransition()
                        val rotation by transition.animateFloat(
                            initialValue = 0f,
                            targetValue = 360f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1200, easing = LinearEasing),
                                repeatMode = RepeatMode.Restart
                            )
                        )

                        IconButton(
                            onClick = onSyncLedger,
                            enabled = isOnline && !isSyncing,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (isOnline) Color(0xFFE8F5E9) else Color(0xFFECEFF1))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sync,
                                contentDescription = "Sync Now",
                                tint = if (isOnline) Color(0xFF42892E) else Color.Gray,
                                modifier = Modifier
                                    .size(20.dp)
                                    .rotate(if (isSyncing) rotation else 0f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Sync Status Banner
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isSyncing) Color(0xFFE3F2FD)
                                else if (isOnline) Color(0xFFE8F5E9)
                                else Color(0xFFFFF3E0)
                            )
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isSyncing) Icons.Default.HourglassEmpty
                                         else if (isOnline) Icons.Default.CloudQueue
                                         else Icons.Default.CloudOff,
                            contentDescription = null,
                            tint = if (isSyncing) AccentBlue else if (isOnline) Color(0xFF42892E) else WarningOrange,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isSyncing) "Reconciling cryptographic signatures..."
                                   else if (isOnline) "Ledger is synchronized. Click button above to verify."
                                   else "Awaiting connection to settle ${pendingTransactions.size} pending transaction(s).",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isSyncing) AccentBlue else if (isOnline) Color(0xFF42892E) else WarningOrange
                        )
                    }
                }
            }
        }

        // Pending Offline Transaction History Section Header
        item {
            Text(
                text = "Pending Offline History (${pendingTransactions.size})",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // Pending Offline History List
        if (pendingTransactions.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.OfflinePin,
                            contentDescription = null,
                            tint = Color(0xFF42892E),
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "All Transactions Fully Confirmed",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "There are no local pending offline transfers. Ready for your next payment.",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(pendingTransactions) { tx ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(if (tx.isOutgoing) Color(0xFFFFEBEE) else Color(0xFFE8F5E9)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (tx.isOutgoing) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                                    contentDescription = null,
                                    tint = if (tx.isOutgoing) ErrorRed else Color(0xFF42892E),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (tx.isOutgoing) "To: ${tx.receiverName}" else "From: ${tx.senderName}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = "${tx.mode} • Awaiting Network",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (tx.isOutgoing) "- NPR ${tx.amount}" else "+ NPR ${tx.amount}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (tx.isOutgoing) ErrorRed else Color(0xFF42892E)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(WarningOrange)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Awaiting Sync",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WarningOrange
                                )
                            }
                        }
                    }
                }
            }
        }

        // Space out bottom
        item {
            Spacer(modifier = Modifier.height(20.dp))
        }

        // Demo Reset Button
        item {
            OutlinedButton(
                onClick = onResetDb,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reset_db_button"),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = ErrorRed
                ),
                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f))
            ) {
                Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Reset Demo Wallets & Database", fontSize = 11.sp)
            }
        }
    }

    // Bank Selection Dialog for Linking Bank
    if (showBankSelectionDialog) {
        Dialog(onDismissRequest = { showBankSelectionDialog = false }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(
                        text = "Link Nepal Mobile Banking",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Color(0xFF2D2A54)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Choose a partner mobile banking portal to link with your PayTara offline wallet.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    bankOptions.forEach { bank ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onToggleBank(bank)
                                    showBankSelectionDialog = false
                                }
                                .padding(vertical = 4.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalance,
                                    contentDescription = null,
                                    tint = AccentBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = bank,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SendTab(
    state: OfflineAccountState?,
    lastGeneratedToken: String?,
    onSendPay: (String, String, Double, String) -> Unit,
    onClearToken: () -> Unit,
    context: Context
) {
    var recipientPhone by remember { mutableStateOf("") }
    var recipientName by remember { mutableStateOf("") }
    var sendAmount by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf("Bluetooth") } // "Bluetooth", "NFC", "SMS"
    var showSuccessDialog by remember { mutableStateOf(false) }

    LaunchedEffect(lastGeneratedToken) {
        if (lastGeneratedToken != null) {
            showSuccessDialog = true
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Send Money Offline",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Transfer to another phone via Bluetooth, NFC, or encrypted SMS token.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "1. Recipient Details",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = recipientPhone,
                        onValueChange = { if (it.length <= 10) recipientPhone = it },
                        label = { Text("Recipient Phone Number") },
                        placeholder = { Text("e.g. 98XXXXXXXX") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recipient_phone_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = recipientName,
                        onValueChange = { recipientName = it },
                        label = { Text("Recipient Name") },
                        placeholder = { Text("e.g. Ramesh Shrestha") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recipient_name_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = sendAmount,
                        onValueChange = { sendAmount = it },
                        label = { Text("Amount (NPR)") },
                        placeholder = { Text("e.g. 500") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        leadingIcon = { Icon(Icons.Default.CurrencyExchange, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("send_amount_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "2. Select Offline Medium",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val modes = listOf(
                            Triple("Bluetooth", Icons.Default.Bluetooth, "Direct wireless P2P transfer"),
                            Triple("NFC", Icons.Default.Contactless, "Tap and pay handshake"),
                            Triple("SMS", Icons.Default.Sms, "Offline encrypted SMS string")
                        )

                        modes.forEach { (mode, icon, desc) ->
                            val isSelected = selectedMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) EsewaGreenLight else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .border(
                                        width = 1.5.dp,
                                        color = if (isSelected) EsewaGreenDark else Color.Transparent,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { selectedMode = mode }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = mode,
                                        tint = if (isSelected) EsewaGreenDark else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = mode,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = if (isSelected) EsewaGreenDark else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            val available = state?.availableOfflineSpending ?: 0.0
            val amtVal = sendAmount.toDoubleOrNull() ?: 0.0
            val canPay = recipientPhone.isNotEmpty() && recipientName.isNotEmpty() && amtVal > 0 && amtVal <= available

            Button(
                onClick = {
                    onSendPay(recipientPhone, recipientName, amtVal, selectedMode)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("send_offline_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EsewaGreenDark,
                    disabledContainerColor = MaterialTheme.colorScheme.outlineVariant
                ),
                shape = RoundedCornerShape(12.dp),
                enabled = canPay
            ) {
                Icon(Icons.Default.Send, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Generate Offline $selectedMode Token", fontWeight = FontWeight.Bold)
            }

            if (amtVal > available && available > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "⚠️ Insufficient offline spending budget. Available: NPR $available",
                    color = ErrorRed,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showSuccessDialog && lastGeneratedToken != null) {
        Dialog(onDismissRequest = {
            showSuccessDialog = false
            onClearToken()
        }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Success animated indicator
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(EsewaGreenLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Success",
                            tint = EsewaGreenDark,
                            modifier = Modifier.size(40.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Cryptographic Token Created!",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Because both devices are offline, transmit this securely to the recipient.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    // Represent Token details
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("RECIPIENT", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("AMOUNT", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(recipientName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("NPR $sendAmount", fontWeight = FontWeight.Black, fontSize = 13.sp, color = EsewaGreenDark)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Divider()
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("SIGNED OFFPAY TOKEN CODE", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = lastGeneratedToken,
                                style = androidx.compose.ui.text.TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    lineHeight = 13.sp
                                ),
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.05f))
                                    .padding(8.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("eSewa Offline Token", lastGeneratedToken)
                                clipboard.setPrimaryClip(clip)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Token", fontSize = 12.sp)
                        }

                        Button(
                            onClick = {
                                showSuccessDialog = false
                                onClearToken()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EsewaGreenDark),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Close", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReceiveTab(
    onReceiveToken: (String) -> Unit,
    lastGeneratedToken: String?,
    context: Context
) {
    var pastedToken by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Receive Offline Payment",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Paste the sender's encrypted signed payment token to register it locally in your eSewa Ledger.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Enter Received Cryptographic Token",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = pastedToken,
                        onValueChange = { pastedToken = it },
                        placeholder = { Text("Paste cryptographic eSewa token string here...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .testTag("pasted_token_input"),
                        shape = RoundedCornerShape(12.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clipData = clipboard.primaryClip
                                if (clipData != null && clipData.itemCount > 0) {
                                    val text = clipData.getItemAt(0).text
                                    pastedToken = text?.toString() ?: ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Paste Clipboard", fontSize = 11.sp)
                        }

                        if (lastGeneratedToken != null) {
                            Button(
                                onClick = { pastedToken = lastGeneratedToken },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EsewaGreenLight,
                                    contentColor = EsewaGreenDark
                                ),
                                modifier = Modifier.weight(1.2f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(Icons.Default.FastForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Auto-Fill Created", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    onReceiveToken(pastedToken)
                    pastedToken = ""
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("receive_token_button"),
                colors = ButtonDefaults.buttonColors(containerColor = EsewaGreenDark),
                shape = RoundedCornerShape(12.dp),
                enabled = pastedToken.isNotEmpty()
            ) {
                Icon(Icons.Default.VerifiedUser, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Verify & Claim Token", fontWeight = FontWeight.Bold)
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "How to Receive Offline",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = EsewaGreenDark
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "1. Senders share their offline generated token code over Bluetooth transfer, NFC bump, or standard SMS.\n" +
                        "2. Paste that code above to register it in your offline logs.\n" +
                        "3. Your wallet immediately locks the inbound transaction as Pending Sync. Once your phone connects to internet, this settles with the server and increases your balance securely.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
fun LedgerTab(
    transactions: List<OfflineTransaction>,
    onDispute: (String, String) -> Unit
) {
    var selectedTransactionForDispute by remember { mutableStateOf<OfflineTransaction?>(null) }
    var disputeReason by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Offline Ledger & Disputes",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Verify cryptographic tamper-proof signatures, dispute conflicts, and inspect transactions.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))

        if (transactions.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "No Offline Transactions Found",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Transactions you perform offline will display here.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(transactions) { tx ->
                    TransactionItemCard(
                        tx = tx,
                        onDisputeClick = { selectedTransactionForDispute = tx }
                    )
                }
            }
        }
    }

    if (selectedTransactionForDispute != null) {
        Dialog(onDismissRequest = { selectedTransactionForDispute = null }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp)
                ) {
                    Text(
                        "Dispute Offline Settlement",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "If this transaction has conflicting token parameters or failed to settle, flag it for manual audit.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = disputeReason,
                        onValueChange = { disputeReason = it },
                        label = { Text("Reason for Dispute") },
                        placeholder = { Text("Describe the conflict (e.g. sender double spent, incorrect handshake...)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .testTag("dispute_reason_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                selectedTransactionForDispute = null
                                disputeReason = ""
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel")
                        }

                        Button(
                            onClick = {
                                selectedTransactionForDispute?.let {
                                    onDispute(it.id, disputeReason)
                                }
                                selectedTransactionForDispute = null
                                disputeReason = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                            modifier = Modifier.weight(1.2f),
                            enabled = disputeReason.isNotEmpty()
                        ) {
                            Text("Submit Dispute")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TransactionItemCard(
    tx: OfflineTransaction,
    onDisputeClick: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val formattedDate = remember(tx.timestamp) {
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(tx.timestamp))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (tx.isOutgoing) Color(0xFFFFEBEE) else EsewaGreenLight
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (tx.isOutgoing) Icons.Default.ArrowOutward else Icons.Default.CallReceived,
                            contentDescription = null,
                            tint = if (tx.isOutgoing) ErrorRed else EsewaGreenDark,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = if (tx.isOutgoing) "To: ${tx.receiverName}" else "From: ${tx.senderName}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "ID: ${tx.id} • ${tx.mode}",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (tx.isOutgoing) "- NPR ${tx.amount}" else "+ NPR ${tx.amount}",
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp,
                        color = if (tx.isOutgoing) ErrorRed else EsewaGreenDark
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    // Status Badge
                    val statusColor = when (tx.status) {
                        "SYNCED" -> SyncedTeal
                        "PENDING" -> WarningOrange
                        else -> DisputedRed
                    }
                    val statusText = when (tx.status) {
                        "SYNCED" -> "Synced"
                        "PENDING" -> "Awaiting Sync"
                        else -> "Disputed"
                    }

                    Text(
                        text = statusText,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(statusColor.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    Divider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Timestamp:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formattedDate, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Sender eSewa ID:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(tx.senderId, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Receiver eSewa ID:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(tx.receiverId, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Cryptographic Signature Hash:", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tx.cryptographicSignature,
                        style = androidx.compose.ui.text.TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(6.dp)
                    )

                    if (tx.disputeDetails != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Dispute Audit File: ${tx.disputeDetails}",
                            color = ErrorRed,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(ErrorRed.copy(alpha = 0.08f))
                                .padding(8.dp)
                        )
                    } else if (tx.status != "SYNCED") {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            OutlinedButton(
                                onClick = onDisputeClick,
                                modifier = Modifier
                                    .height(34.dp)
                                    .testTag("dispute_item_${tx.id}"),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.3f)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                            ) {
                                Icon(Icons.Default.PriorityHigh, contentDescription = null, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("File Dispute", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
