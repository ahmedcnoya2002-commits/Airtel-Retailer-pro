package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.firebase.SimCard
import com.example.data.firebase.SimNetworkType
import com.example.data.firebase.SimStatus
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ExecutiveCard
import com.example.ui.components.StatusTag
import com.example.ui.components.formatMwk
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.RetailUiState

@Composable
fun SimsScreen(
    uiState: RetailUiState,
    showAddSheet: Boolean,
    onDismissAddSheet: () -> Unit,
    onSearchChange: (String) -> Unit,
    onStatusFilterChange: (SimStatus?) -> Unit,
    onLoadMore: () -> Unit,
    onAddSimStock: (
        serialNumber: String,
        phoneNumber: String,
        networkType: SimNetworkType,
        assignedAgent: String,
        salePriceMwk: Long,
        commissionMwk: Long,
    ) -> Unit,
    onRegisterSale: (SimCard, String) -> Unit,
    onOpenWithdrawal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var sellTarget by remember { mutableStateOf<SimCard?>(null) }
    val paged = uiState.filteredSims.take(uiState.simPageSize)
    val hasMore = uiState.filteredSims.size > paged.size

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SIM Inventory",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${uiState.availableSims} available · ${uiState.soldSims} sold",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = onOpenWithdrawal,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("sims_withdraw_button"),
                ) {
                    Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Withdraw")
                }
            }
        }

        item {
            OutlinedTextField(
                value = uiState.simSearch,
                onValueChange = onSearchChange,
                placeholder = { Text("Search serial (ICCID), phone, agent...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.cd_search)) },
                trailingIcon = {
                    if (uiState.simSearch.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_clear_search))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sims_search_input"),
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = uiState.simStatusFilter == null,
                    onClick = { onStatusFilterChange(null) },
                    label = { Text("All (${uiState.sims.size})") },
                )
                FilterChip(
                    selected = uiState.simStatusFilter == SimStatus.AVAILABLE,
                    onClick = { onStatusFilterChange(SimStatus.AVAILABLE) },
                    label = { Text("Available (${uiState.availableSims})") },
                )
                FilterChip(
                    selected = uiState.simStatusFilter == SimStatus.SOLD,
                    onClick = { onStatusFilterChange(SimStatus.SOLD) },
                    label = { Text("Sold (${uiState.soldSims})") },
                )
            }
        }

        if (paged.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.SimCard,
                    title = "No SIM cards found",
                    subtitle = "Tap + Add SIM to log stock into inventory.",
                )
            }
        } else {
            items(paged, key = { it.id }) { sim ->
                SimStockCard(
                    sim = sim,
                    onSellClick = { sellTarget = sim },
                )
            }
        }

        if (hasMore) {
            item {
                OutlinedButton(
                    onClick = onLoadMore,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("Load More (${uiState.filteredSims.size - paged.size} remaining)")
                }
            }
        }
    }

    sellTarget?.let { sim ->
        RegisterSimSaleSheet(
            sim = sim,
            onDismiss = { sellTarget = null },
            onConfirmSale = { buyerName ->
                onRegisterSale(sim, buyerName)
                sellTarget = null
            },
        )
    }

    if (showAddSheet) {
        AddSimStockSheet(
            defaultAgent = uiState.profile?.displayName ?: "Retail Agent",
            onDismiss = onDismissAddSheet,
            onSubmit = { serial, phone, net, agent, price, comm ->
                onAddSimStock(serial, phone, net, agent, price, comm)
                onDismissAddSheet()
            },
        )
    }
}

@Composable
private fun SimStockCard(
    sim: SimCard,
    onSellClick: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val isAvailable = sim.statusEnum == SimStatus.AVAILABLE

    ExecutiveCard(contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isAvailable) semantic.infoContainer else semantic.positiveContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.SimCard,
                    contentDescription = null,
                    tint = if (isAvailable) semantic.info else semantic.positive,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = sim.phoneNumber,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    StatusTag(
                        label = sim.networkEnum.label,
                        backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    text = "SN: ${sim.serialNumber}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (isAvailable) {
                        "Agent: ${sim.assignedAgent} · ${formatMwk(sim.salePriceMwk)}"
                    } else {
                        "Sold to ${sim.buyerName.ifBlank { "Customer" }} · Comm: ${formatMwk(sim.commissionMwk)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isAvailable) {
                Button(
                    onClick = onSellClick,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp).testTag("sell_sim_${sim.id}"),
                ) {
                    Text("Sell", style = MaterialTheme.typography.labelLarge)
                }
            } else {
                StatusTag(
                    label = "SOLD",
                    backgroundColor = semantic.positiveContainer,
                    contentColor = semantic.positive,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RegisterSimSaleSheet(
    sim: SimCard,
    onDismiss: () -> Unit,
    onConfirmSale: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var buyerName by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Register SIM Sale", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "${sim.networkEnum.label} · ${sim.phoneNumber} · SN ${sim.serialNumber}",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ExecutiveCard(contentPadding = 12.dp) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Sale Price", style = MaterialTheme.typography.bodySmall)
                    Text(formatMwk(sim.salePriceMwk), style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold))
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Agent Commission", style = MaterialTheme.typography.bodySmall)
                    Text(formatMwk(sim.commissionMwk), style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold), color = LocalSemanticColors.current.positive)
                }
            }
            OutlinedTextField(
                value = buyerName,
                onValueChange = { buyerName = it },
                label = { Text("Customer / Buyer Full Name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("sim_buyer_input"),
            )
            Button(
                onClick = { onConfirmSale(buyerName) },
                enabled = buyerName.trim().length >= 2,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("confirm_sim_sale_button"),
            ) {
                Icon(Icons.Rounded.PointOfSale, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Confirm Sale")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddSimStockSheet(
    defaultAgent: String,
    onDismiss: () -> Unit,
    onSubmit: (String, String, SimNetworkType, String, Long, Long) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var serial by remember { mutableStateOf("892650100409") }
    var phone by remember { mutableStateOf("+26599") }
    var agent by remember { mutableStateOf(defaultAgent) }
    var network by remember { mutableStateOf(SimNetworkType.FOUR_G) }
    var price by remember { mutableStateOf("1500") }
    var comm by remember { mutableStateOf("450") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Add SIM Stock", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = serial,
                onValueChange = { serial = it },
                label = { Text("SIM Serial Number (ICCID)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("sim_serial_input"),
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("SIM Phone Number (+265...)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("sim_phone_input"),
            )
            Text("Network Type", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SimNetworkType.entries.forEach { nt ->
                    FilterChip(
                        selected = nt == network,
                        onClick = {
                            network = nt
                            when (nt) {
                                SimNetworkType.FOUR_G -> { price = "1500"; comm = "450" }
                                SimNetworkType.FIVE_G -> { price = "2500"; comm = "750" }
                                SimNetworkType.ESIM -> { price = "3500"; comm = "1100" }
                            }
                        },
                        label = { Text(nt.label) },
                    )
                }
            }
            OutlinedTextField(
                value = agent,
                onValueChange = { agent = it },
                label = { Text("Assigned Agent") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it.filter(Char::isDigit) },
                    label = { Text("Price (MWK)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = comm,
                    onValueChange = { comm = it.filter(Char::isDigit) },
                    label = { Text("Comm (MWK)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
            }
            Button(
                onClick = {
                    onSubmit(
                        serial,
                        phone,
                        network,
                        agent,
                        price.toLongOrNull() ?: 1500L,
                        comm.toLongOrNull() ?: 450L,
                    )
                },
                enabled = serial.trim().length >= 6 && phone.trim().length >= 7,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sim_stock_submit_button"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add to Stock")
            }
        }
    }
}
