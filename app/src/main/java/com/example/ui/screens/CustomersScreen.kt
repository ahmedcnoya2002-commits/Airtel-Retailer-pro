package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PeopleOutline
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.firebase.CustomerRecord
import com.example.data.firebase.CustomerStatus
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ExecutiveCard
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.StatusTag
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.RetailUiState
import java.text.SimpleDateFormat
import java.util.Locale

private val malawiDistricts = listOf("Lilongwe", "Blantyre", "Mzuzu", "Zomba", "Kasungu")

@Composable
fun CustomersScreen(
    uiState: RetailUiState,
    onSearchChange: (String) -> Unit,
    onDistrictFilterChange: (String?) -> Unit,
    onLoadMore: () -> Unit,
    onUpdateStatus: (CustomerRecord, CustomerStatus) -> Unit,
    onDeleteCustomer: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedCustomer by remember { mutableStateOf<CustomerRecord?>(null) }
    val paged = uiState.filteredCustomers.take(uiState.customerPageSize)
    val hasMore = uiState.filteredCustomers.size > paged.size

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text(
                    text = "Customers",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "${uiState.filteredCustomers.size} registered · Showing ${paged.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            OutlinedTextField(
                value = uiState.customerSearch,
                onValueChange = onSearchChange,
                placeholder = { Text("Search name, +265 phone, National ID...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.cd_search)) },
                trailingIcon = {
                    if (uiState.customerSearch.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_clear_search))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("customers_search_input"),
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
                    selected = uiState.customerDistrictFilter == null,
                    onClick = { onDistrictFilterChange(null) },
                    label = { Text("All Districts") },
                )
                malawiDistricts.forEach { dist ->
                    FilterChip(
                        selected = uiState.customerDistrictFilter == dist,
                        onClick = { onDistrictFilterChange(dist) },
                        label = { Text(dist) },
                    )
                }
            }
        }

        if (paged.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.PeopleOutline,
                    title = "No customers found",
                    subtitle = "Tap + Register to add a demo customer profile.",
                )
            }
        } else {
            items(paged, key = { it.id }) { cust ->
                CustomerCard(customer = cust, onClick = { selectedCustomer = cust })
            }
        }

        if (hasMore) {
            item {
                OutlinedButton(
                    onClick = onLoadMore,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("customers_load_more"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("Load More (${uiState.filteredCustomers.size - paged.size} remaining)")
                }
            }
        }
    }

    selectedCustomer?.let { cust ->
        CustomerDetailSheet(
            customer = cust,
            onDismiss = { selectedCustomer = null },
            onUpdateStatus = { status ->
                onUpdateStatus(cust, status)
                selectedCustomer = null
            },
            onDelete = {
                onDeleteCustomer(cust.id)
                selectedCustomer = null
            },
        )
    }
}

@Composable
private fun CustomerCard(
    customer: CustomerRecord,
    onClick: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val regDate = customer.createdAt?.toDate()?.let {
        SimpleDateFormat("dd MMM yyyy", Locale.US).format(it)
    } ?: "Today"

    ExecutiveCard(onClick = onClick, contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            InitialsAvatar(name = customer.fullName, size = 44.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = customer.fullName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = customer.phone,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "ID: ${customer.nationalId} · ${customer.district}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusTag(
                    label = customer.statusEnum.label,
                    backgroundColor = if (customer.statusEnum == CustomerStatus.VERIFIED) semantic.positiveContainer else semantic.warningContainer,
                    contentColor = if (customer.statusEnum == CustomerStatus.VERIFIED) semantic.positive else semantic.warning,
                )
                Text(
                    text = regDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomerDetailSheet(
    customer: CustomerRecord,
    onDismiss: () -> Unit,
    onUpdateStatus: (CustomerStatus) -> Unit,
    onDelete: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = LocalSemanticColors.current
    val regDate = customer.createdAt?.toDate()?.let {
        SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(it)
    } ?: "Pending sync"

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    InitialsAvatar(name = customer.fullName, size = 48.dp)
                    Column {
                        Text(customer.fullName, style = MaterialTheme.typography.titleLarge)
                        Text(customer.phone, style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono), color = MaterialTheme.colorScheme.primary)
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete customer", tint = semantic.critical)
                }
            }
            ExecutiveCard(contentPadding = 14.dp) {
                DetailRow("National ID (Demo)", customer.nationalId)
                DetailRow("Date of Birth", customer.dateOfBirth)
                DetailRow("Gender", customer.genderEnum.label)
                DetailRow("Address", "${customer.address}, ${customer.district}")
                DetailRow("Registered Date", regDate)
                DetailRow("Agent", "${customer.agentName} (${customer.agentCode})")
            }
            Text("Verification Status", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CustomerStatus.entries.forEach { st ->
                    FilterChip(
                        selected = st == customer.statusEnum,
                        onClick = { onUpdateStatus(st) },
                        label = { Text(st.label) },
                    )
                }
            }
            OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Text("Close")
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
