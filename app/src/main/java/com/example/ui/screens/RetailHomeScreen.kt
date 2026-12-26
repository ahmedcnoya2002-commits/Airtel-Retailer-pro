package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.firebase.AgentRecord
import com.example.data.firebase.SimStatus
import com.example.ui.components.DonutSegment
import com.example.ui.components.ExecutiveCard
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.InteractiveTrendAreaChart
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusDonutChart
import com.example.ui.components.StatusTag
import com.example.ui.components.formatMwk
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.RetailTab
import com.example.ui.viewmodel.RetailUiState

@Composable
fun RetailHomeScreen(
    uiState: RetailUiState,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onSignOut: () -> Unit,
    onNavigate: (RetailTab) -> Unit,
    onFilterSims: (SimStatus) -> Unit,
    onOpenMyPerformance: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalSemanticColors.current
    val profile = uiState.profile
    val roleLabel = if (uiState.isAdmin) "ADMIN" else "AGENT"

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header with Agent/Admin role pill, theme toggle, sign out
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenMyPerformance)
                        .padding(vertical = 2.dp)
                        .testTag("header_my_performance"),
                ) {
                    val logoPreview = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.airtel_retailer_icon)
                    } else null
                    AsyncImage(
                        model = R.drawable.airtel_retailer_icon,
                        contentDescription = stringResource(R.string.cd_brand_logo),
                        placeholder = logoPreview,
                        error = logoPreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = profile?.displayName?.ifBlank { "Retail Agent" } ?: "Retailer Pro",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            StatusTag(
                                label = roleLabel,
                                backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Text(
                            text = "${profile?.agentCode ?: "MW-DEMO"} · ${profile?.shopLocation ?: "Lilongwe"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleTheme, modifier = Modifier.testTag("theme_toggle_button")) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Toggle theme",
                        )
                    }
                    IconButton(onClick = onSignOut, modifier = Modifier.testTag("sign_out_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = stringResource(R.string.cd_sign_out),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        // Red & white Telecom Retail Hero Banner
        item {
            RetailHeroCard(
                totalSalesRevenueMwk = uiState.totalSalesRevenueMwk,
                monthlyCommissionMwk = uiState.commissionSummary.monthlyMwk,
                soldSims = uiState.soldSims,
                availableSims = uiState.availableSims,
                onTapSell = {
                    onFilterSims(SimStatus.AVAILABLE)
                    onNavigate(RetailTab.SIMS)
                },
            )
        }

        // 2x2 KPI Summary Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = "Retail KPI Summary",
                    subtitle = "Live Malawi retailer metrics (demo data)",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    KpiMetricCard(
                        label = "Registered Customers",
                        value = uiState.totalCustomers.toString(),
                        delta = "+${uiState.dailyRegistrations} today",
                        isPositiveDelta = true,
                        icon = Icons.Rounded.People,
                        accentColor = MaterialTheme.colorScheme.primary,
                        accentContainer = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_customers"),
                        onClick = { onNavigate(RetailTab.CUSTOMERS) },
                    )
                    KpiMetricCard(
                        label = "SIMs Available",
                        value = uiState.availableSims.toString(),
                        delta = if (uiState.availableSims > 2) "In Stock" else "Low",
                        isPositiveDelta = uiState.availableSims > 2,
                        icon = Icons.Rounded.SimCard,
                        accentColor = semantic.info,
                        accentContainer = semantic.infoContainer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_sims_available"),
                        onClick = {
                            onFilterSims(SimStatus.AVAILABLE)
                            onNavigate(RetailTab.SIMS)
                        },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    KpiMetricCard(
                        label = "SIM Cards Sold",
                        value = uiState.soldSims.toString(),
                        delta = "+18%",
                        isPositiveDelta = true,
                        icon = Icons.Rounded.PointOfSale,
                        accentColor = semantic.positive,
                        accentContainer = semantic.positiveContainer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_sims_sold"),
                        onClick = {
                            onFilterSims(SimStatus.SOLD)
                            onNavigate(RetailTab.SIMS)
                        },
                    )
                    KpiMetricCard(
                        label = "Daily Registrations",
                        value = uiState.dailyRegistrations.toString(),
                        delta = "Active",
                        isPositiveDelta = true,
                        icon = Icons.Rounded.HowToReg,
                        accentColor = semantic.warning,
                        accentContainer = semantic.warningContainer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kpi_daily_regs"),
                        onClick = { onNavigate(RetailTab.CUSTOMERS) },
                    )
                }
            }
        }

        // Commission Summary Card
        item {
            ExecutiveCard(onClick = { onNavigate(RetailTab.REPORTS) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(semantic.positiveContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = semantic.positive,
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Commission Summary", style = MaterialTheme.typography.titleMedium)
                            Text("Daily, weekly & monthly earnings", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                        contentDescription = null,
                        tint = semantic.positive,
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CommissionTile("Daily", formatMwk(uiState.commissionSummary.dailyMwk), Modifier.weight(1f))
                    CommissionTile("Weekly", formatMwk(uiState.commissionSummary.weeklyMwk), Modifier.weight(1f))
                    CommissionTile("Monthly", formatMwk(uiState.commissionSummary.monthlyMwk), Modifier.weight(1f))
                }
            }
        }

        // My Performance Shortcut Card
        item {
            ExecutiveCard(
                onClick = onOpenMyPerformance,
                contentPadding = 14.dp,
                modifier = Modifier.testTag("home_my_performance_card"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.my_perf_open_cta),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Personal goals, team rank & commission trend",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "View",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
        }

        // Sales Trend Chart
        item {
            ExecutiveCard {
                Text("Weekly SIM Activations", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Tap any day to inspect activity",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                InteractiveTrendAreaChart(
                    points = uiState.salesTrendSeries,
                    unit = "SIMs",
                    accentColor = MaterialTheme.colorScheme.primary,
                )
            }
        }

        // SIM Stock Donut
        item {
            ExecutiveCard {
                Text("SIM Stock Distribution", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(12.dp))
                StatusDonutChart(
                    segments = listOf(
                        DonutSegment("Available", uiState.availableSims, semantic.info),
                        DonutSegment("Sold", uiState.soldSims, semantic.positive),
                    ),
                    centerValue = "${uiState.sims.size}",
                    centerLabel = "TOTAL",
                )
            }
        }

        // Agent Performance Leaderboard
        if (uiState.agents.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Agent Performance",
                    subtitle = "Top performing Malawi retail outlets",
                    actionLabel = if (uiState.isAdmin) "Manage" else null,
                    onActionClick = if (uiState.isAdmin) ({ onNavigate(RetailTab.ADMIN) }) else null,
                )
            }
            items(uiState.agents.take(4), key = { it.id }) { agent ->
                AgentPerformanceRow(agent = agent)
            }
        }

        item {
            Text(
                text = "Independent demonstration platform · Sample data only · Not affiliated with Airtel Malawi.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun RetailHeroCard(
    totalSalesRevenueMwk: Long,
    monthlyCommissionMwk: Long,
    soldSims: Int,
    availableSims: Int,
    onTapSell: () -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(166.dp)
            .clip(shape)
            .clickable(onClick = onTapSell),
    ) {
        val bannerPreview = if (LocalInspectionMode.current) {
            painterResource(R.drawable.img_telecom_banner)
        } else null
        AsyncImage(
            model = R.drawable.img_telecom_banner,
            contentDescription = stringResource(R.string.cd_brand_logo),
            placeholder = bannerPreview,
            error = bannerPreview,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xE6780014), Color(0x999E001A), Color(0x33D90429))
                    )
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.2f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "AIRTEL RETAILER PRO · DEMO",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color.White,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "SELL SIM",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color(0xFFD90429),
                    )
                }
            }
            Column {
                Text(
                    text = formatMwk(totalSalesRevenueMwk),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = JetBrainsMono,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = Color.White,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$soldSims sold · $availableSims available · Comm: ${formatMwk(monthlyCommissionMwk)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f),
                )
            }
        }
    }
}

@Composable
private fun CommissionTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(10.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AgentPerformanceRow(agent: AgentRecord) {
    val semantic = LocalSemanticColors.current
    ExecutiveCard(contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            InitialsAvatar(name = agent.fullName, size = 42.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = agent.fullName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${agent.agentCode} · ${agent.location}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${agent.totalSales} sales",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = semantic.positive,
                )
                Text(
                    text = formatMwk(agent.commissionEarnedMwk),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
