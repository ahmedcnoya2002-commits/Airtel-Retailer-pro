package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.SimCard
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.firebase.RetailRepository
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CustomerRegistrationScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.MyPerformanceScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.RetailHomeScreen
import com.example.ui.screens.SalesRegistrationReportScreen
import com.example.ui.screens.SimWithdrawalScreen
import com.example.ui.screens.SimsScreen
import com.example.ui.theme.BaPulseTheme
import com.example.ui.viewmodel.RetailTab
import com.example.ui.viewmodel.RetailViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BaPulseTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            val retailViewModel: RetailViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        RetailViewModel(
                            repository = RetailRepository(db),
                            currentUserId = user.uid,
                            displayName = user.displayName ?: "Retail Agent",
                            email = user.email ?: "",
                            isEmailVerified = user.isEmailVerified,
                        )
                    }
                },
            )
            AirtelRetailerScaffold(viewModel = retailViewModel)
        }
    }
}

private data class RetailNavSpec(
    val tab: RetailTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

@Composable
private fun AirtelRetailerScaffold(viewModel: RetailViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val isDark = uiState.darkThemeOverride ?: systemDark
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    var showAddCustomer by remember { mutableStateOf(false) }
    var showAddSim by remember { mutableStateOf(false) }
    var showAddAgent by remember { mutableStateOf(false) }
    var showSalesReport by remember { mutableStateOf(false) }
    var showMyPerformance by remember { mutableStateOf(false) }
    var showSimWithdrawal by remember { mutableStateOf(false) }

    val navItems = remember(uiState.isAdmin) {
        buildList {
            add(RetailNavSpec(RetailTab.HOME, Icons.Rounded.Home, Icons.Outlined.Home))
            add(RetailNavSpec(RetailTab.CUSTOMERS, Icons.Rounded.People, Icons.Outlined.People))
            add(RetailNavSpec(RetailTab.SIMS, Icons.Rounded.SimCard, Icons.Outlined.SimCard))
            add(RetailNavSpec(RetailTab.REPORTS, Icons.Rounded.Assessment, Icons.Outlined.Assessment))
            if (uiState.isAdmin) {
                add(RetailNavSpec(RetailTab.ADMIN, Icons.Rounded.AdminPanelSettings, Icons.Outlined.AdminPanelSettings))
            }
        }
    }

    BackHandler(enabled = uiState.selectedTab != RetailTab.HOME) {
        viewModel.selectTab(RetailTab.HOME)
    }

    LaunchedEffect(uiState.statusBanner, uiState.errorMessage) {
        val msg = uiState.errorMessage ?: uiState.statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessages()
        }
    }

    BaPulseTheme(darkTheme = isDark) {
        if (showAddCustomer) {
            CustomerRegistrationScreen(
                agentName = uiState.profile?.displayName?.ifBlank { "Retail Agent" } ?: "Retail Agent",
                agentCode = uiState.profile?.agentCode ?: "MW-AGT-001",
                onBack = { showAddCustomer = false },
                onSubmit = { name, phone, nid, dob, gender, address, district ->
                    viewModel.registerCustomer(
                        fullName = name,
                        phone = phone,
                        nationalId = nid,
                        dateOfBirth = dob,
                        gender = gender,
                        address = address,
                        district = district,
                    )
                    showAddCustomer = false
                },
            )
            return@BaPulseTheme
        }

        if (showSalesReport) {
            SalesRegistrationReportScreen(
                uiState = uiState,
                onBack = { showSalesReport = false },
                onExportFeedback = { message ->
                    scope.launch { snackbarHostState.showSnackbar(message) }
                },
            )
            return@BaPulseTheme
        }

        if (showMyPerformance) {
            MyPerformanceScreen(
                uiState = uiState,
                onBack = { showMyPerformance = false },
                onRegisterCustomer = {
                    showMyPerformance = false
                    viewModel.selectTab(RetailTab.CUSTOMERS)
                    showAddCustomer = true
                },
                onSellSim = {
                    showMyPerformance = false
                    viewModel.selectSimStatus(com.example.data.firebase.SimStatus.AVAILABLE)
                    viewModel.selectTab(RetailTab.SIMS)
                },
            )
            return@BaPulseTheme
        }

        if (showSimWithdrawal) {
            SimWithdrawalScreen(
                uiState = uiState,
                onBack = { showSimWithdrawal = false },
                onSubmitWithdrawal = viewModel::withdrawToSim,
            )
            return@BaPulseTheme
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            navItems.forEach { item ->
                                val selected = uiState.selectedTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.tab.label,
                                        )
                                    },
                                    label = { Text(item.tab.label) },
                                    modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}"),
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    when (uiState.selectedTab) {
                        RetailTab.CUSTOMERS -> ExtendedFloatingActionButton(
                            onClick = { showAddCustomer = true },
                            icon = { Icon(Icons.Rounded.PersonAdd, contentDescription = null) },
                            text = { Text("Register") },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_register_customer"),
                        )
                        RetailTab.SIMS -> ExtendedFloatingActionButton(
                            onClick = { showAddSim = true },
                            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                            text = { Text("Add SIM") },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_add_sim"),
                        )
                        RetailTab.ADMIN -> if (uiState.isAdmin) {
                            ExtendedFloatingActionButton(
                                onClick = { showAddAgent = true },
                                icon = { Icon(Icons.Rounded.PersonAdd, contentDescription = null) },
                                text = { Text("Add Agent") },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("fab_add_agent"),
                            )
                        }
                        else -> Unit
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets.navigationBars),
                        ) {
                            navItems.forEach { item ->
                                val selected = uiState.selectedTab == item.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.tab.label,
                                        )
                                    },
                                    label = { Text(item.tab.label) },
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        when (uiState.selectedTab) {
                            RetailTab.HOME -> RetailHomeScreen(
                                uiState = uiState,
                                isDarkTheme = isDark,
                                onToggleTheme = { viewModel.toggleTheme(isDark) },
                                onSignOut = {
                                    signOutUser(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                    )
                                },
                                onNavigate = viewModel::selectTab,
                                onFilterSims = viewModel::selectSimStatus,
                                onOpenMyPerformance = { showMyPerformance = true },
                            )
                            RetailTab.CUSTOMERS -> CustomersScreen(
                                uiState = uiState,
                                onSearchChange = viewModel::updateCustomerSearch,
                                onDistrictFilterChange = viewModel::selectCustomerDistrict,
                                onLoadMore = viewModel::loadMoreCustomers,
                                onUpdateStatus = viewModel::updateCustomerStatus,
                                onDeleteCustomer = viewModel::deleteCustomer,
                            )
                            RetailTab.SIMS -> SimsScreen(
                                uiState = uiState,
                                showAddSheet = showAddSim,
                                onDismissAddSheet = { showAddSim = false },
                                onSearchChange = viewModel::updateSimSearch,
                                onStatusFilterChange = viewModel::selectSimStatus,
                                onLoadMore = viewModel::loadMoreSims,
                                onAddSimStock = viewModel::addSimStock,
                                onRegisterSale = viewModel::registerSimSale,
                                onOpenWithdrawal = { showSimWithdrawal = true },
                            )
                            RetailTab.REPORTS -> ReportsScreen(
                                uiState = uiState,
                                onOpenSalesReport = { showSalesReport = true },
                                onOpenWithdrawal = { showSimWithdrawal = true },
                                onExportFeedback = { message ->
                                    scope.launch { snackbarHostState.showSnackbar(message) }
                                },
                            )
                            RetailTab.ADMIN -> AdminScreen(
                                uiState = uiState,
                                showAddAgentSheet = showAddAgent,
                                onDismissAddAgentSheet = { showAddAgent = false },
                                onAddAgent = viewModel::addAgent,
                                onUpdateAgent = viewModel::updateAgent,
                                onDeleteAgent = viewModel::deleteAgent,
                            )
                        }
                    }
                }
            }
        }
    }
}
