package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.firebase.AgentRecord
import com.example.data.firebase.AgentStatus
import com.example.ui.components.ExecutiveCard
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.PipelineProgressRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusTag
import com.example.ui.components.formatMwk
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.RetailUiState

@Composable
fun AdminScreen(
    uiState: RetailUiState,
    showAddAgentSheet: Boolean,
    onDismissAddAgentSheet: () -> Unit,
    onAddAgent: (fullName: String, phone: String, location: String, simQuota: Long) -> Unit,
    onUpdateAgent: (AgentRecord, AgentStatus, Boolean, Boolean, Boolean) -> Unit,
    onDeleteAgent: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalSemanticColors.current
    var selectedAgent by remember { mutableStateOf<AgentRecord?>(null) }
    val activeAgents = uiState.agents.count { it.statusEnum == AgentStatus.ACTIVE }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                Column {
                    Text("Admin Console", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Manage agents, permissions, stock & business analytics",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Business Analytics Overview Card
        item {
            ExecutiveCard {
                Text("Business Analytics", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(12.dp))
                val totalSims = uiState.sims.size.coerceAtLeast(1)
                val totalAgents = uiState.agents.size.coerceAtLeast(1)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PipelineProgressRow("Active Agents", activeAgents, totalAgents, semantic.positive)
                    PipelineProgressRow("SIM Sell-Through Rate", uiState.soldSims, totalSims, MaterialTheme.colorScheme.primary)
                    PipelineProgressRow("Total Transactions Logged", uiState.transactions.size, (uiState.transactions.size + 4).coerceAtLeast(10), semantic.info)
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminQuickStat(Icons.Rounded.People, "${uiState.customers.size}", "Customers", Modifier.weight(1f))
                AdminQuickStat(Icons.Rounded.SimCard, "${uiState.availableSims}", "Stock SIMs", Modifier.weight(1f))
                AdminQuickStat(Icons.Rounded.PointOfSale, "${uiState.transactions.size}", "Tx Ledger", Modifier.weight(1f))
            }
        }

        // Agents Directory & Permissions
        item {
            SectionHeader(
                title = "Agent Management",
                subtitle = "$activeAgents active · Tap an agent to manage permissions",
            )
        }

        items(uiState.agents, key = { it.id }) { agent ->
            AdminAgentCard(agent = agent, onClick = { selectedAgent = agent })
        }

        // Recent System Transactions
        item {
            SectionHeader(
                title = "All Transactions",
                subtitle = "Append-only cloud ledger",
            )
        }
        items(uiState.transactions.take(8), key = { "admin_tx_${it.id}" }) { tx ->
            TransactionHistoryRow(tx = tx)
        }
    }

    selectedAgent?.let { agent ->
        AgentPermissionsSheet(
            agent = agent,
            onDismiss = { selectedAgent = null },
            onSave = { status, canReg, canSell, canExp ->
                onUpdateAgent(agent, status, canReg, canSell, canExp)
                selectedAgent = null
            },
            onDelete = {
                onDeleteAgent(agent.id)
                selectedAgent = null
            },
        )
    }

    if (showAddAgentSheet) {
        AddAgentSheet(
            onDismiss = onDismissAddAgentSheet,
            onCreate = { name, phone, loc, quota ->
                onAddAgent(name, phone, loc, quota)
                onDismissAddAgentSheet()
            },
        )
    }
}

@Composable
private fun AdminQuickStat(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    ExecutiveCard(modifier = modifier, contentPadding = 12.dp) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.height(6.dp))
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AdminAgentCard(agent: AgentRecord, onClick: () -> Unit) {
    val semantic = LocalSemanticColors.current
    val isActive = agent.statusEnum == AgentStatus.ACTIVE

    ExecutiveCard(onClick = onClick, contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            InitialsAvatar(name = agent.fullName, size = 44.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(agent.fullName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${agent.agentCode} · ${agent.location}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Text(
                    "${agent.totalSales} sales · ${agent.totalRegistrations} regs · ${formatMwk(agent.commissionEarnedMwk)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            StatusTag(
                label = agent.statusEnum.label,
                backgroundColor = if (isActive) semantic.positiveContainer else semantic.criticalContainer,
                contentColor = if (isActive) semantic.positive else semantic.critical,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AgentPermissionsSheet(
    agent: AgentRecord,
    onDismiss: () -> Unit,
    onSave: (AgentStatus, Boolean, Boolean, Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var status by remember(agent) { mutableStateOf(agent.statusEnum) }
    var canReg by remember(agent) { mutableStateOf(agent.canRegisterCustomers) }
    var canSell by remember(agent) { mutableStateOf(agent.canSellSims) }
    var canExport by remember(agent) { mutableStateOf(agent.canExportReports) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(agent.fullName, style = MaterialTheme.typography.headlineSmall)
                    Text("${agent.agentCode} · ${agent.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove agent", tint = LocalSemanticColors.current.critical)
                }
            }
            Text("Account Status", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AgentStatus.entries.forEach { st ->
                    FilterChip(selected = st == status, onClick = { status = st }, label = { Text(st.label) })
                }
            }
            Text("Role Permissions", style = MaterialTheme.typography.titleSmall)
            PermissionSwitchRow("Register Customers", canReg) { canReg = it }
            PermissionSwitchRow("Sell SIM Cards", canSell) { canSell = it }
            PermissionSwitchRow("Export PDF & CSV Reports", canExport) { canExport = it }
            Button(
                onClick = { onSave(status, canReg, canSell, canExport) },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_agent_permissions_button"),
            ) {
                Text("Save Permissions")
            }
        }
    }
}

@Composable
private fun PermissionSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddAgentSheet(
    onDismiss: () -> Unit,
    onCreate: (String, String, String, Long) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("+26599") }
    var location by remember { mutableStateOf("Lilongwe Area 3") }
    var quota by remember { mutableStateOf("50") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Add Retail Agent", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Agent Full Name") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Shop / Location") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f))
                OutlinedTextField(value = quota, onValueChange = { quota = it.filter(Char::isDigit) }, label = { Text("SIM Quota") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.width(120.dp))
            }
            Button(
                onClick = { onCreate(name, phone, location, quota.toLongOrNull() ?: 50L) },
                enabled = name.trim().length >= 2,
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Agent")
            }
        }
    }
}
