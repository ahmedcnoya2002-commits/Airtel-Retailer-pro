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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.firebase.CustomerStatus
import com.example.data.firebase.SimStatus
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ExecutiveCard
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.InteractiveTrendAreaChart
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.PipelineProgressRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusTag
import com.example.ui.components.formatMwk
import com.example.ui.theme.ChartAmber
import com.example.ui.theme.ChartEmerald
import com.example.ui.theme.ChartSky
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.RetailUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

private const val MONTHLY_COMMISSION_TARGET_MWK = 25_000L
private const val MONTHLY_SIGNUP_TARGET = 10
private const val MONTHLY_SIM_TARGET = 10

private enum class PerfScope(val label: String) {
    MINE("My Activity"),
    OUTLET("All Outlet Data"),
}

private data class RankEntry(
    val id: String,
    val name: String,
    val subtitle: String,
    val sales: Int,
    val commissionMwk: Long,
    val isCurrentUser: Boolean,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyPerformanceScreen(
    uiState: RetailUiState,
    onBack: () -> Unit,
    onRegisterCustomer: () -> Unit,
    onSellSim: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val semantic = LocalSemanticColors.current
    val profile = uiState.profile
    val myName = profile?.displayName?.ifBlank { "Retail Agent" } ?: "Retail Agent"
    val myCode = profile?.agentCode?.ifBlank { "MW-AGT-001" } ?: "MW-AGT-001"
    val myLocation = profile?.shopLocation?.ifBlank { "Lilongwe City Mall" } ?: "Lilongwe City Mall"

    var scopeName by rememberSaveable { mutableStateOf(PerfScope.MINE.name) }
    val selectedScope = remember(scopeName) {
        PerfScope.entries.firstOrNull { it.name == scopeName } ?: PerfScope.MINE
    }

    val myCustomers = remember(uiState.customers, myCode, myName) {
        uiState.customers.filter {
            it.agentCode.equals(myCode, ignoreCase = true) ||
                it.agentName.equals(myName, ignoreCase = true)
        }
    }
    val mySimsSold = remember(uiState.sims, myName) {
        uiState.sims.filter {
            it.statusEnum == SimStatus.SOLD && it.assignedAgent.equals(myName, ignoreCase = true)
        }
    }
    val mySimsAvailable = remember(uiState.sims, myName) {
        uiState.sims.filter {
            it.statusEnum == SimStatus.AVAILABLE && it.assignedAgent.equals(myName, ignoreCase = true)
        }
    }
    val myTransactions = remember(uiState.transactions, myName) {
        uiState.transactions.filter { it.agentName.equals(myName, ignoreCase = true) }
    }

    val scopedCustomers = if (selectedScope == PerfScope.MINE) myCustomers else uiState.customers
    val scopedSimsSold = if (selectedScope == PerfScope.MINE) {
        mySimsSold
    } else {
        uiState.sims.filter { it.statusEnum == SimStatus.SOLD }
    }
    val scopedTransactions = if (selectedScope == PerfScope.MINE) myTransactions else uiState.transactions

    val nowSec = System.currentTimeMillis() / 1000L
    val daySec = 86_400L

    val totalCommission = remember(scopedTransactions) { scopedTransactions.sumOf { it.commissionMwk } }
    val dailyCommission = remember(scopedTransactions) {
        scopedTransactions
            .filter { (nowSec - (it.createdAt?.seconds ?: nowSec)) <= daySec }
            .sumOf { it.commissionMwk }
    }
    val weeklyCommission = remember(scopedTransactions) {
        scopedTransactions
            .filter { (nowSec - (it.createdAt?.seconds ?: nowSec)) <= daySec * 7 }
            .sumOf { it.commissionMwk }
    }
    val monthlyCommission = remember(scopedTransactions) {
        scopedTransactions
            .filter { (nowSec - (it.createdAt?.seconds ?: nowSec)) <= daySec * 30 }
            .sumOf { it.commissionMwk }
    }

    val myTotalCommission = remember(myTransactions) { myTransactions.sumOf { it.commissionMwk } }

    val verifiedCount = remember(scopedCustomers) {
        scopedCustomers.count { it.statusEnum == CustomerStatus.VERIFIED }
    }
    val verifiedRatePct = remember(verifiedCount, scopedCustomers) {
        if (scopedCustomers.isEmpty()) 0 else ((verifiedCount.toFloat() / scopedCustomers.size) * 100).roundToInt()
    }

    val overallTargetPct = remember(monthlyCommission, scopedCustomers.size, scopedSimsSold.size) {
        val commRatio = (monthlyCommission.toFloat() / MONTHLY_COMMISSION_TARGET_MWK).coerceIn(0f, 1f)
        val regRatio = (scopedCustomers.size.toFloat() / MONTHLY_SIGNUP_TARGET).coerceIn(0f, 1f)
        val simRatio = (scopedSimsSold.size.toFloat() / MONTHLY_SIM_TARGET).coerceIn(0f, 1f)
        (((commRatio + regRatio + simRatio) / 3f) * 100f).roundToInt()
    }

    val tierLabel = remember(myTotalCommission, myCustomers.size, mySimsSold.size) {
        val score = myTotalCommission / 1000L + myCustomers.size * 2L + mySimsSold.size * 3L
        when {
            score >= 40L -> "Top Performer"
            score >= 25L -> "Gold Partner"
            score >= 12L -> "Silver Retailer"
            else -> "Rising Star"
        }
    }

    val earningsTrend = remember(scopedTransactions) {
        buildCommissionTrend7Days(scopedTransactions.map { it.createdAt?.toDate() to it.commissionMwk })
    }

    val leaderboard = remember(uiState.agents, myName, myCode, mySimsSold.size, myTotalCommission, myLocation) {
        val teamRows = uiState.agents
            .filterNot { it.agentCode.equals(myCode, ignoreCase = true) || it.fullName.equals(myName, ignoreCase = true) }
            .map { a ->
                RankEntry(
                    id = a.id,
                    name = a.fullName,
                    subtitle = "${a.agentCode} · ${a.location}",
                    sales = a.totalSales.toInt(),
                    commissionMwk = a.commissionEarnedMwk,
                    isCurrentUser = false,
                )
            }
        val selfRow = RankEntry(
            id = "current_user_rank",
            name = myName,
            subtitle = "$myCode · $myLocation",
            sales = mySimsSold.size,
            commissionMwk = myTotalCommission,
            isCurrentUser = true,
        )
        (teamRows + selfRow).sortedByDescending { it.commissionMwk }
    }

    val myRankPosition = remember(leaderboard) {
        (leaderboard.indexOfFirst { it.isCurrentUser }.takeIf { it >= 0 } ?: 0) + 1
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("my_performance_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface,
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("my_perf_back_button"),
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
                            text = stringResource(R.string.my_perf_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.my_perf_subtitle),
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
                // Hero Personal Scorecard Banner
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
                            .padding(18.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.White.copy(alpha = 0.22f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = myName.trim().split(" ").filter { it.isNotBlank() }
                                                .take(2).joinToString("") { it.first().uppercase() }
                                                .ifEmpty { "AG" },
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = Color.White,
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = myName,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "$myCode · $myLocation",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.85f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                StatusTag(
                                    label = tierLabel.uppercase(Locale.US),
                                    backgroundColor = Color.White,
                                    contentColor = Color(0xFFD90429),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                Column {
                                    Text(
                                        text = if (selectedScope == PerfScope.MINE) {
                                            "MY COMMISSION EARNED"
                                        } else {
                                            "OUTLET COMMISSION EARNED"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMono,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = Color.White.copy(alpha = 0.82f),
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = formatMwk(totalCommission),
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontFamily = JetBrainsMono,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 28.sp,
                                        ),
                                        color = Color.White,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.EmojiEvents,
                                            contentDescription = null,
                                            tint = Color(0xFFFFD166),
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = "#$myRankPosition of ${leaderboard.size}",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = JetBrainsMono,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = Color.White,
                                        )
                                    }
                                    Text(
                                        text = "Team Rank",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.82f),
                                    )
                                }
                            }

                            // Overall Target Attainment Bar
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Monthly Goal Progress",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                    )
                                    Text(
                                        text = "$overallTargetPct%",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMono,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = Color.White,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(Color.White.copy(alpha = 0.25f)),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth((overallTargetPct / 100f).coerceIn(0f, 1f))
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(Color.White),
                                    )
                                }
                            }
                        }
                    }
                }

                // Scope Filter Chips
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PerfScope.entries.forEach { scope ->
                            FilterChip(
                                selected = scope == selectedScope,
                                onClick = { scopeName = scope.name },
                                label = { Text(scope.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                                ),
                                modifier = Modifier.testTag("perf_scope_${scope.name.lowercase()}"),
                            )
                        }
                    }
                }

                // 2x2 KPI Grid
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            KpiMetricCard(
                                label = "Customer Signups",
                                value = "${scopedCustomers.size}",
                                delta = "$verifiedRatePct% verified",
                                isPositiveDelta = verifiedRatePct >= 50 || scopedCustomers.isEmpty(),
                                icon = Icons.Rounded.HowToReg,
                                accentColor = MaterialTheme.colorScheme.primary,
                                accentContainer = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                            KpiMetricCard(
                                label = "SIMs Sold",
                                value = "${scopedSimsSold.size}",
                                delta = if (selectedScope == PerfScope.MINE) {
                                    "${mySimsAvailable.size} left"
                                } else {
                                    "${uiState.availableSims} left"
                                },
                                isPositiveDelta = scopedSimsSold.isNotEmpty(),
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
                                label = "Daily Commission",
                                value = formatPerfMwk(dailyCommission),
                                delta = "Today",
                                isPositiveDelta = dailyCommission > 0L,
                                icon = Icons.Rounded.AccountBalanceWallet,
                                accentColor = semantic.positive,
                                accentContainer = semantic.positiveContainer,
                                modifier = Modifier.weight(1f),
                            )
                            KpiMetricCard(
                                label = "Weekly Commission",
                                value = formatPerfMwk(weeklyCommission),
                                delta = "7 days",
                                isPositiveDelta = weeklyCommission > 0L,
                                icon = Icons.AutoMirrored.Rounded.TrendingUp,
                                accentColor = semantic.warning,
                                accentContainer = semantic.warningContainer,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Monthly Targets & Quick Boost Actions
                item {
                    ExecutiveCard {
                        Text(
                            text = "Monthly Targets",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "Progress against demo retailer targets",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            PipelineProgressRow(
                                stageLabel = "Commission (${formatMwk(monthlyCommission)} / ${formatMwk(MONTHLY_COMMISSION_TARGET_MWK)})",
                                count = monthlyCommission.toInt().coerceAtMost(MONTHLY_COMMISSION_TARGET_MWK.toInt()),
                                total = MONTHLY_COMMISSION_TARGET_MWK.toInt(),
                                barColor = ChartEmerald,
                            )
                            PipelineProgressRow(
                                stageLabel = "Customer Registrations (${scopedCustomers.size} / $MONTHLY_SIGNUP_TARGET)",
                                count = scopedCustomers.size.coerceAtMost(MONTHLY_SIGNUP_TARGET),
                                total = MONTHLY_SIGNUP_TARGET,
                                barColor = MaterialTheme.colorScheme.primary,
                            )
                            PipelineProgressRow(
                                stageLabel = "SIM Activations (${scopedSimsSold.size} / $MONTHLY_SIM_TARGET)",
                                count = scopedSimsSold.size.coerceAtMost(MONTHLY_SIM_TARGET),
                                total = MONTHLY_SIM_TARGET,
                                barColor = ChartSky,
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = onRegisterCustomer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("my_perf_register_btn"),
                            ) {
                                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Register", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onSellSim,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("my_perf_sell_sim_btn"),
                            ) {
                                Icon(Icons.Rounded.PointOfSale, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sell SIM", maxLines = 1)
                            }
                        }
                    }
                }

                // Commission Earnings Trend Chart
                item {
                    ExecutiveCard {
                        Text(
                            text = "7-Day Commission Trend",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "Tap any day to inspect MWK earned",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        InteractiveTrendAreaChart(
                            points = earningsTrend,
                            unit = "MWK",
                            accentColor = semantic.positive,
                        )
                    }
                }

                // Team Ranking Comparison
                item {
                    SectionHeader(
                        title = "Team Ranking",
                        subtitle = "Your commission standing vs. outlet agents",
                    )
                }
                items(leaderboard, key = { it.id }) { entry ->
                    val rankPos = leaderboard.indexOf(entry) + 1
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (entry.isCurrentUser) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = if (entry.isCurrentUser) 1.5.dp else 1.dp,
                            color = if (entry.isCurrentUser) MaterialTheme.colorScheme.primary else semantic.cardBorder,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when (rankPos) {
                                            1 -> ChartAmber.copy(alpha = 0.22f)
                                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                        }
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "#$rankPos",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = if (rankPos == 1) ChartAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            InitialsAvatar(name = entry.name, size = 38.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = entry.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (entry.isCurrentUser) {
                                        StatusTag(
                                            label = "YOU",
                                            backgroundColor = MaterialTheme.colorScheme.primary,
                                            contentColor = Color.White,
                                        )
                                    }
                                }
                                Text(
                                    text = entry.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = formatMwk(entry.commissionMwk),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMono,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = semantic.positive,
                                )
                                Text(
                                    text = "${entry.sales} sales",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                // Recent Earnings Feed
                item {
                    SectionHeader(
                        title = if (selectedScope == PerfScope.MINE) "My Recent Earnings" else "Recent Outlet Earnings",
                        subtitle = "Latest commission ledger entries",
                    )
                }
                if (scopedTransactions.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            title = "No personal activity yet",
                            subtitle = "Register a customer or sell a SIM card to earn commission.",
                        )
                    }
                } else {
                    items(scopedTransactions.take(8), key = { it.id }) { tx ->
                        TransactionHistoryRow(tx = tx)
                    }
                }
            }
        }
    }
}

private fun buildCommissionTrend7Days(
    entries: List<Pair<java.util.Date?, Long>>,
): List<Pair<String, Float>> {
    val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val shortFmt = SimpleDateFormat("EEE", Locale.US)
    val todayKey = keyFmt.format(Calendar.getInstance().time)

    val cursor = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -6) }
    val keys = mutableListOf<Pair<String, String>>()
    repeat(7) {
        val d = cursor.time
        keys += keyFmt.format(d) to shortFmt.format(d)
        cursor.add(Calendar.DAY_OF_YEAR, 1)
    }

    val totals = mutableMapOf<String, Long>()
    entries.forEach { (date, amount) ->
        val key = if (date != null) keyFmt.format(date) else todayKey
        totals[key] = (totals[key] ?: 0L) + amount
    }

    return keys.map { (key, label) -> label to (totals[key] ?: 0L).toFloat() }
}

private fun formatPerfMwk(amount: Long): String {
    return when {
        amount >= 1_000_000L -> String.format(Locale.US, "MWK %.1fM", amount / 1_000_000f)
        amount >= 10_000L -> String.format(Locale.US, "MWK %.1fK", amount / 1_000f)
        else -> formatMwk(amount)
    }
}
