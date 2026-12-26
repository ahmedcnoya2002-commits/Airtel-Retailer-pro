package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import com.example.R
import com.example.data.firebase.RetailTransaction
import com.example.data.firebase.TransactionType
import com.example.export.ReportExporter
import com.example.ui.components.ExecutiveCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatMwk
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.RetailUiState
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun ReportsScreen(
    uiState: RetailUiState,
    onOpenSalesReport: () -> Unit,
    onOpenWithdrawal: () -> Unit,
    onExportFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    val comm = uiState.commissionSummary

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text(
                    text = "Commissions & Reports",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Export sales, customer, and SIM stock reports to PDF or Excel CSV",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Sales & Registration Report Banner Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFF9E001A), Color(0xFFD90429))
                        )
                    )
                    .clickable(onClick = onOpenSalesReport)
                    .padding(16.dp)
                    .testTag("open_sales_report_card"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BarChart,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sales & Registration Charts",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                        Text(
                            text = "${uiState.customers.size} signups · ${uiState.soldSims} SIMs activated",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.sales_report_open_cta),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFD90429),
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = Color(0xFFD90429),
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }

        // Commission Summary
        item {
            ExecutiveCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(semantic.positiveContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = semantic.positive)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Available Balance", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = formatMwk(comm.availableBalanceMwk),
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
                            color = semantic.positive,
                        )
                        Text(
                            text = "Earned: ${formatMwk(comm.totalMwk)} · Withdrawn: ${formatMwk(comm.withdrawnMwk)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryBox("Daily", formatMwk(comm.dailyMwk), Modifier.weight(1f))
                    SummaryBox("Weekly", formatMwk(comm.weeklyMwk), Modifier.weight(1f))
                    SummaryBox("Monthly", formatMwk(comm.monthlyMwk), Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onOpenWithdrawal,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("reports_withdraw_sim_button"),
                ) {
                    Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Withdraw to SIM (Demo)")
                }
            }
        }

        item {
            SectionHeader(
                title = "Export Reports",
                subtitle = "Generates real PDF or Excel-compatible CSV files",
            )
        }

        // Daily Sales Report
        item {
            ReportExportCard(
                icon = Icons.Rounded.PointOfSale,
                title = "Daily Sales Report",
                subtitle = "${uiState.transactions.size} ledger entries · ${formatMwk(uiState.totalSalesRevenueMwk)} revenue",
                onExportPdf = {
                    val lines = uiState.transactions.map {
                        "${it.referenceCode} | ${it.typeEnum.label} | ${it.title} | Amt: ${formatMwk(it.amountMwk)} | Comm: ${formatMwk(it.commissionMwk)}"
                    }.ifEmpty { listOf("No sales recorded yet.") }
                    ReportExporter.exportAndSharePdf(context, "Daily Sales Report", "Airtel Retailer Pro Summary", lines)
                        .onFailure { onExportFeedback("PDF export failed: ${it.localizedMessage}") }
                },
                onExportCsv = {
                    val rows = uiState.transactions.map {
                        listOf(it.referenceCode, it.typeEnum.label, it.title, it.agentName, it.customerName, it.amountMwk.toString(), it.commissionMwk.toString())
                    }
                    ReportExporter.exportAndShareCsv(
                        context,
                        "Daily Sales Report",
                        listOf("Ref", "Type", "Title", "Agent", "Customer", "Amount_MWK", "Commission_MWK"),
                        rows,
                    ).onFailure { onExportFeedback("CSV export failed: ${it.localizedMessage}") }
                },
            )
        }

        // Customer Registration Report
        item {
            ReportExportCard(
                icon = Icons.Rounded.People,
                title = "Customer Registration Report",
                subtitle = "${uiState.customers.size} registered demo customer profiles",
                onExportPdf = {
                    val lines = uiState.customers.map {
                        "${it.fullName} | ${it.phone} | ID: ${it.nationalId} | ${it.district} | ${it.statusEnum.label}"
                    }.ifEmpty { listOf("No customers registered yet.") }
                    ReportExporter.exportAndSharePdf(context, "Customer Registration Report", "KYC Demo Records", lines)
                        .onFailure { onExportFeedback("PDF export failed: ${it.localizedMessage}") }
                },
                onExportCsv = {
                    val rows = uiState.customers.map {
                        listOf(it.fullName, it.phone, it.nationalId, it.dateOfBirth, it.genderEnum.label, it.address, it.district, it.statusEnum.label, it.agentName)
                    }
                    ReportExporter.exportAndShareCsv(
                        context,
                        "Customer Registration Report",
                        listOf("Full Name", "Phone", "National ID", "DOB", "Gender", "Address", "District", "Status", "Agent"),
                        rows,
                    ).onFailure { onExportFeedback("CSV export failed: ${it.localizedMessage}") }
                },
            )
        }

        // SIM Stock Report
        item {
            ReportExportCard(
                icon = Icons.Rounded.SimCard,
                title = "SIM Stock Report",
                subtitle = "${uiState.availableSims} available · ${uiState.soldSims} sold",
                onExportPdf = {
                    val lines = uiState.sims.map {
                        "${it.serialNumber} | ${it.phoneNumber} | ${it.networkEnum.label} | ${it.statusEnum.label} | ${it.assignedAgent}"
                    }.ifEmpty { listOf("No SIM stock available.") }
                    ReportExporter.exportAndSharePdf(context, "SIM Stock Report", "Inventory Snapshot", lines)
                        .onFailure { onExportFeedback("PDF export failed: ${it.localizedMessage}") }
                },
                onExportCsv = {
                    val rows = uiState.sims.map {
                        listOf(it.serialNumber, it.phoneNumber, it.networkEnum.label, it.statusEnum.label, it.assignedAgent, it.buyerName, it.salePriceMwk.toString(), it.commissionMwk.toString())
                    }
                    ReportExporter.exportAndShareCsv(
                        context,
                        "SIM Stock Report",
                        listOf("Serial", "Phone", "Network", "Status", "Agent", "Buyer", "Price_MWK", "Commission_MWK"),
                        rows,
                    ).onFailure { onExportFeedback("CSV export failed: ${it.localizedMessage}") }
                },
            )
        }

        // Commission History Ledger
        item {
            SectionHeader(
                title = "Commission History",
                subtitle = "Recent earnings and payouts",
            )
        }
        items(uiState.transactions.take(12), key = { it.id }) { tx ->
            TransactionHistoryRow(tx = tx)
        }
    }
}

@Composable
private fun SummaryBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(10.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            value,
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ReportExportCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onExportPdf: () -> Unit,
    onExportCsv: () -> Unit,
) {
    ExecutiveCard(contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onExportPdf,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("export_pdf_${title.lowercase().replace(" ", "_")}"),
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = stringResource(R.string.cd_export_pdf), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("PDF")
            }
            OutlinedButton(
                onClick = onExportCsv,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("export_csv_${title.lowercase().replace(" ", "_")}"),
            ) {
                Icon(Icons.Rounded.TableChart, contentDescription = stringResource(R.string.cd_export_excel), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Excel CSV")
            }
        }
    }
}

@Composable
fun TransactionHistoryRow(tx: RetailTransaction) {
    val semantic = LocalSemanticColors.current
    val dateStr = tx.createdAt?.toDate()?.let {
        SimpleDateFormat("dd MMM, HH:mm", Locale.US).format(it)
    } ?: "Just now"
    val isWithdrawal = tx.typeEnum == TransactionType.COMMISSION_PAYOUT && tx.referenceCode.startsWith("WDR-")
    val (icon, bg, fg) = when {
        isWithdrawal -> Triple(Icons.Rounded.ArrowOutward, semantic.warningContainer, semantic.warning)
        tx.typeEnum == TransactionType.SIM_SALE -> Triple(Icons.Rounded.SimCard, semantic.infoContainer, semantic.info)
        tx.typeEnum == TransactionType.CUSTOMER_REG -> Triple(Icons.Rounded.Description, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
        else -> Triple(Icons.Rounded.AccountBalanceWallet, semantic.positiveContainer, semantic.positive)
    }
    ExecutiveCard(contentPadding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(tx.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${tx.referenceCode} · ${tx.agentName} · $dateStr",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                if (isWithdrawal) {
                    Text(
                        "-${formatMwk(tx.amountMwk)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
                        color = semantic.warning,
                    )
                    Text(
                        "SIM Cash-Out",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        "+${formatMwk(tx.commissionMwk)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
                        color = semantic.positive,
                    )
                    if (tx.amountMwk > 0L) {
                        Text(
                            formatMwk(tx.amountMwk),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
