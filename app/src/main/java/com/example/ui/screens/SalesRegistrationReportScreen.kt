package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.firebase.CustomerStatus
import com.example.data.firebase.SimNetworkType
import com.example.data.firebase.SimStatus
import com.example.data.firebase.TransactionType
import com.example.export.ReportExporter
import com.example.ui.components.DonutSegment
import com.example.ui.components.ExecutiveCard
import com.example.ui.components.GroupedBarComparisonChart
import com.example.ui.components.GroupedBarPoint
import com.example.ui.components.InteractiveTrendAreaChart
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.PipelineProgressRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusDonutChart
import com.example.ui.components.StatusTag
import com.example.ui.components.formatMwk
import com.example.ui.theme.ChartAmber
import com.example.ui.theme.ChartCrimson
import com.example.ui.theme.ChartEmerald
import com.example.ui.theme.ChartIndigo
import com.example.ui.theme.ChartSky
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.RetailUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private enum class ReportRange(val days: Int, val label: String) {
    DAYS_7(7, "7 Days"),
    DAYS_14(14, "14 Days"),
    DAYS_30(30, "30 Days"),
}

private data class DailyBucketMetrics(
    val dayKey: String,
    val shortLabel: String,
    val fullLabel: String,
    val signups: Int,
    val activations: Int,
    val revenueMwk: Long,
    val commissionMwk: Long,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesRegistrationReportScreen(
    uiState: RetailUiState,
    onBack: () -> Unit,
    onExportFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    fun notify(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
        onExportFeedback(msg)
    }
    var rangeName by rememberSaveable { mutableStateOf(ReportRange.DAYS_7.name) }
    val selectedRange = remember(rangeName) {
        ReportRange.entries.firstOrNull { it.name == rangeName } ?: ReportRange.DAYS_7
    }

    val dailyBuckets = remember(uiState.customers, uiState.transactions, selectedRange) {
        buildDailyBuckets(uiState = uiState, days = selectedRange.days)
    }

    val periodSignups = remember(dailyBuckets) { dailyBuckets.sumOf { it.signups } }
    val periodActivations = remember(dailyBuckets) { dailyBuckets.sumOf { it.activations } }
    val periodRevenueMwk = remember(dailyBuckets) { dailyBuckets.sumOf { it.revenueMwk } }
    val periodCommissionMwk = remember(dailyBuckets) { dailyBuckets.sumOf { it.commissionMwk } }

    val verifiedCount = remember(uiState.customers) {
        uiState.customers.count { it.statusEnum == CustomerStatus.VERIFIED }
    }
    val verifiedPct = remember(verifiedCount, uiState.customers) {
        if (uiState.customers.isEmpty()) 0 else ((verifiedCount.toFloat() / uiState.customers.size) * 100).roundToInt()
    }
    val sellThroughPct = remember(uiState.soldSims, uiState.sims) {
        if (uiState.sims.isEmpty()) 0 else ((uiState.soldSims.toFloat() / uiState.sims.size) * 100).roundToInt()
    }

    val groupedPoints = remember(dailyBuckets) {
        dailyBuckets.map { bucket ->
            GroupedBarPoint(
                label = bucket.shortLabel,
                fullLabel = bucket.fullLabel,
                primaryValue = bucket.signups,
                secondaryValue = bucket.activations,
            )
        }
    }

    val trendSeries = remember(dailyBuckets, selectedRange) {
        buildCompactTrendPoints(dailyBuckets, maxPoints = 7)
    }

    val networkCounts = remember(uiState.sims) {
        SimNetworkType.entries.map { type ->
            val soldForType = uiState.sims.count { it.networkEnum == type && it.statusEnum == SimStatus.SOLD }
            val totalForType = uiState.sims.count { it.networkEnum == type }
            Triple(type, soldForType, totalForType)
        }
    }

    val districtBreakdown = remember(uiState.customers) {
        uiState.customers
            .groupingBy { it.district.ifBlank { "Other" } }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(5)
    }

    val activeDaysCount = remember(dailyBuckets) {
        dailyBuckets.count { it.signups > 0 || it.activations > 0 }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("sales_registration_report_screen"),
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
                        modifier = Modifier.testTag("sales_report_back_button"),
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
                            text = stringResource(R.string.sales_report_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.sales_report_subtitle),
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
                    .widthIn(max = 680.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Period Filter Chips
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ReportRange.entries.forEach { range ->
                            FilterChip(
                                selected = range == selectedRange,
                                onClick = { rangeName = range.name },
                                label = { Text(range.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                                ),
                                modifier = Modifier.testTag("report_range_${range.days}d"),
                            )
                        }
                    }
                }

                // Hero Period Summary Banner
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xFF8B0016), Color(0xFFD90429))
                                )
                            )
                            .padding(18.dp),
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
                                            .background(Color.White.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.BarChart,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Text(
                                        text = "LAST ${selectedRange.days} DAYS PERFORMANCE",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMono,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = Color.White.copy(alpha = 0.9f),
                                    )
                                }
                                StatusTag(
                                    label = "DEMO DATA",
                                    backgroundColor = Color.White.copy(alpha = 0.2f),
                                    contentColor = Color.White,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "$periodSignups",
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontFamily = JetBrainsMono,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 30.sp,
                                        ),
                                        color = Color.White,
                                    )
                                    Text(
                                        text = "Customer Signups",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.End,
                                ) {
                                    Text(
                                        text = "$periodActivations",
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontFamily = JetBrainsMono,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 30.sp,
                                        ),
                                        color = Color.White,
                                    )
                                    Text(
                                        text = "SIM Activations",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                    )
                                }
                            }
                        }
                    }
                }

                // 2x2 Metrics Grid
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            KpiMetricCard(
                                label = "Verified KYC Rate",
                                value = "$verifiedPct%",
                                delta = "$verifiedCount/${uiState.customers.size}",
                                isPositiveDelta = verifiedPct >= 50,
                                icon = Icons.Rounded.HowToReg,
                                accentColor = MaterialTheme.colorScheme.primary,
                                accentContainer = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                            KpiMetricCard(
                                label = "SIM Sell-Through",
                                value = "$sellThroughPct%",
                                delta = "${uiState.soldSims} sold",
                                isPositiveDelta = sellThroughPct > 0,
                                icon = Icons.Rounded.SimCard,
                                accentColor = semantic.info,
                                accentContainer = semantic.infoContainer,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            KpiMetricCard(
                                label = "Period Revenue",
                                value = formatCompactMwk(periodRevenueMwk),
                                delta = "${selectedRange.days}d",
                                isPositiveDelta = periodRevenueMwk > 0,
                                icon = Icons.Rounded.PointOfSale,
                                accentColor = semantic.positive,
                                accentContainer = semantic.positiveContainer,
                                modifier = Modifier.weight(1f),
                            )
                            KpiMetricCard(
                                label = "Period Commission",
                                value = formatCompactMwk(periodCommissionMwk),
                                delta = "Earned",
                                isPositiveDelta = periodCommissionMwk > 0,
                                icon = Icons.Rounded.AccountBalanceWallet,
                                accentColor = semantic.warning,
                                accentContainer = semantic.warningContainer,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                if (activeDaysCount <= 1 && (periodSignups > 0 || periodActivations > 0)) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = semantic.infoContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, semantic.info.copy(alpha = 0.2f)),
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
                                    tint = semantic.info,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "All current records were timestamped today. New daily activity will populate historical bars automatically.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                // Chart 1: Grouped Bar Comparison (Daily Signups vs SIM Activations)
                item {
                    ExecutiveCard {
                        Text(
                            text = "Daily Signups vs. SIM Activations",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "Tap any day bar to inspect exact counts",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        GroupedBarComparisonChart(
                            points = groupedPoints,
                            primaryLabel = "Customer Signups",
                            secondaryLabel = "SIM Activations",
                            primaryColor = MaterialTheme.colorScheme.primary,
                            secondaryColor = semantic.positive,
                        )
                    }
                }

                // Chart 2: Customer Signup Trend Area Chart
                item {
                    ExecutiveCard {
                        Text(
                            text = "Customer Registration Trend",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = if (selectedRange == ReportRange.DAYS_7) {
                                "Daily subscriber registrations (last 7 days)"
                            } else {
                                "Grouped registration intervals (${selectedRange.label})"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        InteractiveTrendAreaChart(
                            points = trendSeries,
                            unit = "signups",
                            accentColor = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                // Chart 3: SIM Activation Donut + Network Mix
                item {
                    ExecutiveCard {
                        Text(
                            text = "SIM Activation Metrics",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "Inventory sell-through & network type breakdown",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        StatusDonutChart(
                            segments = listOf(
                                DonutSegment("Activated / Sold", uiState.soldSims, semantic.positive),
                                DonutSegment("Available Stock", uiState.availableSims, semantic.info),
                            ),
                            centerValue = "$sellThroughPct%",
                            centerLabel = "ACTIVATED",
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "By Network Type",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        val netTotal = uiState.sims.size.coerceAtLeast(1)
                        val netColors = listOf(ChartCrimson, ChartIndigo, ChartSky)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            networkCounts.forEachIndexed { idx, (type, sold, total) ->
                                PipelineProgressRow(
                                    stageLabel = "${type.label} ($sold sold / $total stock)",
                                    count = total,
                                    total = netTotal,
                                    barColor = netColors[idx % netColors.size],
                                )
                            }
                        }
                    }
                }

                // Top Districts Breakdown
                if (districtBreakdown.isNotEmpty()) {
                    item {
                        ExecutiveCard {
                            Text(
                                text = "Signups by District",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = "Regional distribution across Malawi outlets",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            val barPalette = listOf(ChartCrimson, ChartEmerald, ChartSky, ChartIndigo, ChartAmber)
                            val totalCusts = uiState.customers.size.coerceAtLeast(1)
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                districtBreakdown.forEachIndexed { idx, (district, count) ->
                                    PipelineProgressRow(
                                        stageLabel = district,
                                        count = count,
                                        total = totalCusts,
                                        barColor = barPalette[idx % barPalette.size],
                                    )
                                }
                            }
                        }
                    }
                }

                // Export Actions for this report window
                item {
                    SectionHeader(
                        title = "Export This Report",
                        subtitle = "${selectedRange.label} sales & registration breakdown",
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ExecutiveCard(contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = {
                                    val lines = buildList {
                                        add("Window: Last ${selectedRange.days} days | Signups: $periodSignups | SIM Activations: $periodActivations")
                                        add("Revenue: ${formatMwk(periodRevenueMwk)} | Commission: ${formatMwk(periodCommissionMwk)}")
                                        add("----------------------------------------")
                                        dailyBuckets.forEach { b ->
                                            add("${b.fullLabel} | Signups: ${b.signups} | Activations: ${b.activations} | Rev: ${formatMwk(b.revenueMwk)}")
                                        }
                                    }
                                    ReportExporter.exportAndSharePdf(
                                        context = context,
                                        title = "Sales & Registration Report (${selectedRange.label})",
                                        subtitle = "Airtel Retailer Pro Demo Analytics",
                                        lines = lines,
                                    ).onSuccess {
                                        notify("PDF report ready to share.")
                                    }.onFailure {
                                        notify("PDF export failed: ${it.localizedMessage}")
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("sales_report_export_pdf"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PictureAsPdf,
                                    contentDescription = stringResource(R.string.cd_export_pdf),
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export PDF")
                            }
                            OutlinedButton(
                                onClick = {
                                    val rows = dailyBuckets.map { b ->
                                        listOf(
                                            b.dayKey,
                                            b.signups.toString(),
                                            b.activations.toString(),
                                            b.revenueMwk.toString(),
                                            b.commissionMwk.toString(),
                                        )
                                    }
                                    ReportExporter.exportAndShareCsv(
                                        context = context,
                                        title = "Sales & Registration Report (${selectedRange.label})",
                                        headers = listOf("Date", "Customer_Signups", "SIM_Activations", "Revenue_MWK", "Commission_MWK"),
                                        rows = rows,
                                    ).onSuccess {
                                        notify("Excel CSV report ready to share.")
                                    }.onFailure {
                                        notify("CSV export failed: ${it.localizedMessage}")
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("sales_report_export_csv"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TableChart,
                                    contentDescription = stringResource(R.string.cd_export_excel),
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Excel CSV")
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun buildDailyBuckets(uiState: RetailUiState, days: Int): List<DailyBucketMetrics> {
    val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val shortFmt = if (days <= 7) {
        SimpleDateFormat("EEE", Locale.US)
    } else {
        SimpleDateFormat("d", Locale.US)
    }
    val fullFmt = SimpleDateFormat("dd MMM yyyy", Locale.US)
    val now = Calendar.getInstance()
    val todayKey = keyFmt.format(now.time)

    val dayKeys = mutableListOf<Triple<String, String, String>>()
    val cursor = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, -(days - 1))
    }
    repeat(days) {
        val date = cursor.time
        dayKeys += Triple(keyFmt.format(date), shortFmt.format(date), fullFmt.format(date))
        cursor.add(Calendar.DAY_OF_YEAR, 1)
    }

    val signupsByDay = mutableMapOf<String, Int>()
    uiState.customers.forEach { customer ->
        val date = customer.createdAt?.toDate()
        val key = if (date != null) keyFmt.format(date) else todayKey
        signupsByDay[key] = (signupsByDay[key] ?: 0) + 1
    }

    val activationsByDay = mutableMapOf<String, Int>()
    val revenueByDay = mutableMapOf<String, Long>()
    val commissionByDay = mutableMapOf<String, Long>()
    uiState.transactions.forEach { tx ->
        val date = tx.createdAt?.toDate()
        val key = if (date != null) keyFmt.format(date) else todayKey
        if (tx.typeEnum == TransactionType.SIM_SALE) {
            activationsByDay[key] = (activationsByDay[key] ?: 0) + 1
            revenueByDay[key] = (revenueByDay[key] ?: 0L) + tx.amountMwk
        }
        commissionByDay[key] = (commissionByDay[key] ?: 0L) + tx.commissionMwk
    }

    return dayKeys.map { (key, shortLabel, fullLabel) ->
        DailyBucketMetrics(
            dayKey = key,
            shortLabel = shortLabel,
            fullLabel = if (key == todayKey) "Today · $fullLabel" else fullLabel,
            signups = signupsByDay[key] ?: 0,
            activations = activationsByDay[key] ?: 0,
            revenueMwk = revenueByDay[key] ?: 0L,
            commissionMwk = commissionByDay[key] ?: 0L,
        )
    }
}

private fun buildCompactTrendPoints(
    buckets: List<DailyBucketMetrics>,
    maxPoints: Int,
): List<Pair<String, Float>> {
    if (buckets.size <= maxPoints) {
        return buckets.map { it.shortLabel to it.signups.toFloat() }
    }
    val chunkSize = (buckets.size + maxPoints - 1) / maxPoints
    return buckets.chunked(chunkSize).map { chunk ->
        val firstDay = chunk.first().dayKey.takeLast(2)
        val lastDay = chunk.last().dayKey.takeLast(2)
        val label = if (firstDay == lastDay) firstDay else "$firstDay-$lastDay"
        label to chunk.sumOf { it.signups }.toFloat()
    }
}

private fun formatCompactMwk(amount: Long): String {
    return when {
        amount >= 1_000_000L -> String.format(Locale.US, "MWK %.1fM", amount / 1_000_000f)
        amount >= 10_000L -> String.format(Locale.US, "MWK %.1fK", amount / 1_000f)
        else -> formatMwk(amount)
    }
}
