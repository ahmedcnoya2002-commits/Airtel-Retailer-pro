package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.firebase.TransactionType
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ExecutiveCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusTag
import com.example.ui.components.formatMwk
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.RetailUiState
import kotlinx.coroutines.launch

private val quickWithdrawalAmounts = listOf(1000L, 2500L, 5000L)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimWithdrawalScreen(
    uiState: RetailUiState,
    onBack: () -> Unit,
    onSubmitWithdrawal: (
        simPhoneNumber: String,
        destinationLabel: String,
        amountMwk: Long,
        onResult: (Result<Unit>) -> Unit,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val semantic = LocalSemanticColors.current
    val focusManager = LocalFocusManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val comm = uiState.commissionSummary
    val availableBalance = comm.availableBalanceMwk

    val simOptions = remember(uiState.sims) { uiState.sims.take(6) }
    var selectedSimId by rememberSaveable { mutableStateOf(simOptions.firstOrNull()?.id ?: "CUSTOM") }
    var customPhone by rememberSaveable { mutableStateOf("+26599") }
    var recipientLabel by rememberSaveable { mutableStateOf("") }
    var amountText by rememberSaveable { mutableStateOf("") }
    var attemptedSubmit by rememberSaveable { mutableStateOf(false) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }

    val selectedSim = remember(simOptions, selectedSimId) {
        simOptions.firstOrNull { it.id == selectedSimId }
    }

    val destinationPhone by remember(selectedSim, customPhone) {
        derivedStateOf {
            selectedSim?.phoneNumber ?: customPhone.trim()
        }
    }

    val destinationLabel by remember(selectedSim, recipientLabel) {
        derivedStateOf {
            recipientLabel.trim().ifBlank {
                selectedSim?.let { "${it.networkEnum.label} SIM · ${it.serialNumber.takeLast(6)}" }
                    ?: "SIM Cash-Out"
            }
        }
    }

    val parsedAmount by remember(amountText) {
        derivedStateOf { amountText.filter { it.isDigit() }.toLongOrNull() ?: 0L }
    }

    val phoneError by remember(destinationPhone) {
        derivedStateOf {
            val digits = destinationPhone.count { it.isDigit() }
            when {
                destinationPhone.isBlank() -> "Select a SIM card or enter a phone number"
                digits < 7 || destinationPhone.length > 25 -> "Enter a valid Malawi phone number (+265...)"
                else -> null
            }
        }
    }

    val amountError by remember(parsedAmount, availableBalance) {
        derivedStateOf {
            when {
                parsedAmount <= 0L -> "Enter a withdrawal amount in MWK"
                parsedAmount < 100L -> "Minimum withdrawal is MWK 100"
                parsedAmount > availableBalance -> "Exceeds available balance (${formatMwk(availableBalance)})"
                else -> null
            }
        }
    }

    val isFormValid = phoneError == null && amountError == null && !isSubmitting
    val remainingAfter = (availableBalance - parsedAmount).coerceAtLeast(0L)

    val withdrawalHistory = remember(uiState.transactions) {
        uiState.transactions.filter {
            it.typeEnum == TransactionType.COMMISSION_PAYOUT && it.referenceCode.startsWith("WDR-")
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .testTag("sim_withdrawal_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface,
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("withdraw_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.withdraw_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.withdraw_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Available Balance Hero Card
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF8B0016), Color(0xFFD90429))
                                )
                            )
                            .padding(20.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.White.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Text(
                                        text = "AVAILABLE TO WITHDRAW",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMono,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = Color.White.copy(alpha = 0.88f),
                                    )
                                }
                                StatusTag(
                                    label = "DEMO WALLET",
                                    backgroundColor = Color.White.copy(alpha = 0.2f),
                                    contentColor = Color.White,
                                )
                            }

                            Text(
                                text = formatMwk(availableBalance),
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 30.sp,
                                ),
                                color = Color.White,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Earned: ${formatMwk(comm.totalMwk)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                    color = Color.White.copy(alpha = 0.86f),
                                )
                                Text(
                                    text = "Withdrawn: ${formatMwk(comm.withdrawnMwk)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                    color = Color.White.copy(alpha = 0.86f),
                                )
                            }
                        }
                    }
                }

                // Demo disclaimer notice
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = semantic.warningContainer.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, semantic.warning.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = semantic.warning,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.withdraw_demo_notice),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                // Destination SIM Card Picker
                item {
                    ExecutiveCard(contentPadding = 16.dp) {
                        Text(
                            text = "Destination SIM Card",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = "Choose a SIM card from inventory or enter another number",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            simOptions.forEach { sim ->
                                val isSelected = selectedSimId == sim.id
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else semantic.cardBorder,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { selectedSimId = sim.id }
                                        .testTag("withdraw_sim_option_${sim.id}"),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SimCard,
                                            contentDescription = null,
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = sim.phoneNumber,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontFamily = JetBrainsMono,
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = "${sim.networkEnum.label} · Serial …${sim.serialNumber.takeLast(6)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            val isCustom = selectedSim == null
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isCustom) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    width = if (isCustom) 1.5.dp else 1.dp,
                                    color = if (isCustom) MaterialTheme.colorScheme.primary else semantic.cardBorder,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedSimId = "CUSTOM" }
                                    .testTag("withdraw_sim_custom"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Phone,
                                        contentDescription = null,
                                        tint = if (isCustom) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = "Other SIM Phone Number",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (isCustom) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }

                        if (selectedSim == null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = customPhone,
                                onValueChange = { input ->
                                    val filtered = input.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }
                                    if (filtered.length <= 25) customPhone = filtered
                                },
                                label = { Text("SIM Phone Number (+265...)") },
                                leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMono),
                                isError = attemptedSubmit && phoneError != null,
                                supportingText = if (attemptedSubmit && phoneError != null) {
                                    { Text(phoneError.orEmpty()) }
                                } else null,
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("withdraw_custom_phone_input"),
                            )
                        }
                    }
                }

                // Withdrawal Amount Card
                item {
                    ExecutiveCard(contentPadding = 16.dp) {
                        Text(
                            text = "Withdrawal Amount (MWK)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { input ->
                                val digits = input.filter { it.isDigit() }
                                if (digits.length <= 9) amountText = digits
                            },
                            label = { Text("Amount in MWK") },
                            placeholder = { Text("e.g. 2500") },
                            leadingIcon = { Icon(Icons.Rounded.Payments, contentDescription = null) },
                            textStyle = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                            ),
                            isError = attemptedSubmit && amountError != null,
                            supportingText = {
                                if (attemptedSubmit && amountError != null) {
                                    Text(amountError.orEmpty())
                                } else {
                                    Text("Min MWK 100 · Max ${formatMwk(availableBalance)}")
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("withdraw_amount_input"),
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            quickWithdrawalAmounts.forEach { preset ->
                                FilterChip(
                                    selected = parsedAmount == preset,
                                    enabled = preset <= availableBalance,
                                    onClick = { amountText = preset.toString() },
                                    label = { Text(formatMwk(preset)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                                    ),
                                )
                            }
                            FilterChip(
                                selected = parsedAmount == availableBalance && availableBalance > 0L,
                                enabled = availableBalance >= 100L,
                                onClick = { amountText = availableBalance.toString() },
                                label = { Text("Max") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                                ),
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = recipientLabel,
                            onValueChange = { if (it.length <= 100) recipientLabel = it },
                            label = { Text("Note / Recipient Label (Optional)") },
                            placeholder = { Text("e.g. Float top-up or personal SIM") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("withdraw_note_input"),
                        )
                    }
                }

                // Summary & Submit Card
                item {
                    ExecutiveCard(contentPadding = 16.dp) {
                        SummaryLine("Destination SIM", destinationPhone.ifBlank { "—" })
                        SummaryLine("Withdrawal Amount", formatMwk(parsedAmount))
                        SummaryLine("Fee (Demo)", "MWK 0")
                        SummaryLine("Remaining Balance", formatMwk(remainingAfter), highlight = true)
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = {
                                attemptedSubmit = true
                                focusManager.clearFocus()
                                if (isFormValid) {
                                    showConfirmDialog = true
                                }
                            },
                            enabled = !isSubmitting && availableBalance >= 100L,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("withdraw_submit_button"),
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.withdraw_cta),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                    }
                }

                // Recent Withdrawals History
                item {
                    SectionHeader(
                        title = "Withdrawal History",
                        subtitle = "Logged demo SIM cash-out requests",
                    )
                }
                if (withdrawalHistory.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Payments,
                            title = "No withdrawals yet",
                            subtitle = "Submit a demo cash-out above to track SIM withdrawals here.",
                        )
                    }
                } else {
                    items(withdrawalHistory, key = { it.id }) { tx ->
                        TransactionHistoryRow(tx = tx)
                    }
                }
            }
        }
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text("Confirm Demo Withdrawal") },
            text = {
                Text(
                    "Log a demo withdrawal of ${formatMwk(parsedAmount)} to $destinationPhone?\n\n" +
                        "Remaining demo balance: ${formatMwk(remainingAfter)}.\n" +
                        "No real Airtel Money transfer will occur.",
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        isSubmitting = true
                        onSubmitWithdrawal(destinationPhone, destinationLabel, parsedAmount) { result ->
                            isSubmitting = false
                            result.onSuccess {
                                amountText = ""
                                recipientLabel = ""
                                attemptedSubmit = false
                                scope.launch {
                                    snackbarHostState.showSnackbar("Demo withdrawal logged to $destinationPhone.")
                                }
                            }.onFailure { err ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(err.localizedMessage ?: "Withdrawal failed.")
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("withdraw_confirm_button"),
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun SummaryLine(label: String, value: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = JetBrainsMono,
                fontWeight = if (highlight) FontWeight.Bold else FontWeight.SemiBold,
            ),
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}
