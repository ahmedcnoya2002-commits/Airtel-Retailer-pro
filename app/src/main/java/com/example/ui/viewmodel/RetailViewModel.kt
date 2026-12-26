package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.AgentRecord
import com.example.data.firebase.AgentStatus
import com.example.data.firebase.CustomerGender
import com.example.data.firebase.CustomerRecord
import com.example.data.firebase.CustomerStatus
import com.example.data.firebase.RetailRepository
import com.example.data.firebase.RetailTransaction
import com.example.data.firebase.SimCard
import com.example.data.firebase.SimNetworkType
import com.example.data.firebase.SimStatus
import com.example.data.firebase.TransactionType
import com.example.data.firebase.UserProfile
import com.example.data.firebase.UserRole
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class RetailTab(val label: String) {
    HOME("Home"),
    CUSTOMERS("Customers"),
    SIMS("SIMs"),
    REPORTS("Reports"),
    ADMIN("Admin"),
}

data class CommissionSummary(
    val dailyMwk: Long = 0L,
    val weeklyMwk: Long = 0L,
    val monthlyMwk: Long = 0L,
    val totalMwk: Long = 0L,
    val withdrawnMwk: Long = 0L,
    val availableBalanceMwk: Long = 0L,
)

data class RetailUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val statusBanner: String? = null,
    val darkThemeOverride: Boolean? = null,
    val selectedTab: RetailTab = RetailTab.HOME,
    val profile: UserProfile? = null,
    val isAdmin: Boolean = false,
    val customers: List<CustomerRecord> = emptyList(),
    val filteredCustomers: List<CustomerRecord> = emptyList(),
    val customerSearch: String = "",
    val customerDistrictFilter: String? = null,
    val customerPageSize: Int = 5,
    val sims: List<SimCard> = emptyList(),
    val filteredSims: List<SimCard> = emptyList(),
    val simSearch: String = "",
    val simStatusFilter: SimStatus? = null,
    val simPageSize: Int = 6,
    val agents: List<AgentRecord> = emptyList(),
    val transactions: List<RetailTransaction> = emptyList(),
    val totalCustomers: Int = 0,
    val dailyRegistrations: Int = 0,
    val availableSims: Int = 0,
    val soldSims: Int = 0,
    val totalSalesRevenueMwk: Long = 0L,
    val commissionSummary: CommissionSummary = CommissionSummary(),
    val salesTrendSeries: List<Pair<String, Float>> = emptyList(),
)

private data class RetailFilterState(
    val darkThemeOverride: Boolean? = null,
    val selectedTab: RetailTab = RetailTab.HOME,
    val customerSearch: String = "",
    val customerDistrictFilter: String? = null,
    val customerPageSize: Int = 5,
    val simSearch: String = "",
    val simStatusFilter: SimStatus? = null,
    val simPageSize: Int = 6,
    val statusBanner: String? = null,
    val errorMessage: String? = null,
)

class RetailViewModel(
    private val repository: RetailRepository,
    private val currentUserId: String,
    private val displayName: String,
    private val email: String,
    private val isEmailVerified: Boolean,
) : ViewModel() {

    private val isBootstrapAdmin =
        isEmailVerified && email.equals("ahmedcnoya2002@gmail.com", ignoreCase = true)

    private val filters = MutableStateFlow(RetailFilterState())

    init {
        viewModelScope.launch {
            val result = repository.ensureProfileAndSeedDemoData(
                userId = currentUserId,
                displayName = displayName,
                email = email,
                isBootstrapAdmin = isBootstrapAdmin,
            )
            result.onFailure { err ->
                filters.value = filters.value.copy(
                    errorMessage = err.localizedMessage ?: "Failed to initialize demo workspace."
                )
            }
        }
    }

    private val dataFlow = combine(
        repository.observeProfile(currentUserId),
        repository.observeCustomers(currentUserId),
        repository.observeSims(currentUserId),
        repository.observeAgents(currentUserId),
        repository.observeTransactions(currentUserId),
    ) { profile, customers, sims, agents, txs ->
        DataBundle(profile, customers, sims, agents, txs)
    }.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Error observing retail streams", root)
        filters.value = filters.value.copy(
            errorMessage = root.message ?: "Unable to sync live cloud data."
        )
        emit(DataBundle(null, emptyList(), emptyList(), emptyList(), emptyList()))
    }

    val uiState: StateFlow<RetailUiState> = combine(dataFlow, filters) { bundle, f ->
        val cq = f.customerSearch.trim().lowercase()
        val filteredCusts = bundle.customers.filter { c ->
            val matchDist = f.customerDistrictFilter == null || c.district.equals(f.customerDistrictFilter, ignoreCase = true)
            val matchQ = cq.isEmpty() ||
                c.fullName.lowercase().contains(cq) ||
                c.phone.lowercase().contains(cq) ||
                c.nationalId.lowercase().contains(cq) ||
                c.district.lowercase().contains(cq)
            matchDist && matchQ
        }

        val sq = f.simSearch.trim().lowercase()
        val filteredSims = bundle.sims.filter { s ->
            val matchStatus = f.simStatusFilter == null || s.statusEnum == f.simStatusFilter
            val matchQ = sq.isEmpty() ||
                s.serialNumber.lowercase().contains(sq) ||
                s.phoneNumber.lowercase().contains(sq) ||
                s.assignedAgent.lowercase().contains(sq) ||
                s.buyerName.lowercase().contains(sq)
            matchStatus && matchQ
        }

        val avail = bundle.sims.count { it.statusEnum == SimStatus.AVAILABLE }
        val sold = bundle.sims.count { it.statusEnum == SimStatus.SOLD }
        val totalRev = bundle.sims.filter { it.statusEnum == SimStatus.SOLD }.sumOf { it.salePriceMwk }

        val nowSec = System.currentTimeMillis() / 1000L
        val daySec = 86_400L
        val dailyRegs = bundle.customers.count { (nowSec - (it.createdAt?.seconds ?: nowSec)) <= daySec }

        val dailyComm = bundle.transactions
            .filter { (nowSec - (it.createdAt?.seconds ?: nowSec)) <= daySec }
            .sumOf { it.commissionMwk }
        val weeklyComm = bundle.transactions
            .filter { (nowSec - (it.createdAt?.seconds ?: nowSec)) <= daySec * 7 }
            .sumOf { it.commissionMwk }
        val monthlyComm = bundle.transactions
            .filter { (nowSec - (it.createdAt?.seconds ?: nowSec)) <= daySec * 30 }
            .sumOf { it.commissionMwk }
        val totalComm = bundle.transactions.sumOf { it.commissionMwk }
        val withdrawnMwk = bundle.transactions
            .filter { it.typeEnum == TransactionType.COMMISSION_PAYOUT && it.referenceCode.startsWith("WDR-") }
            .sumOf { it.amountMwk }
        val availableBalance = (totalComm - withdrawnMwk).coerceAtLeast(0L)

        val isAdminUser = isBootstrapAdmin || bundle.profile?.roleEnum == UserRole.ADMIN
        val effectiveTab = if (f.selectedTab == RetailTab.ADMIN && !isAdminUser) RetailTab.HOME else f.selectedTab

        val salesTrend = listOf(
            "Mon" to 12f,
            "Tue" to 19f,
            "Wed" to 15f,
            "Thu" to 24f,
            "Fri" to 29f,
            "Sat" to 34f,
            "Sun" to (22f + sold * 2f).coerceAtMost(48f),
        )

        RetailUiState(
            isLoading = bundle.profile == null && f.errorMessage == null,
            errorMessage = f.errorMessage,
            statusBanner = f.statusBanner,
            darkThemeOverride = f.darkThemeOverride,
            selectedTab = effectiveTab,
            profile = bundle.profile,
            isAdmin = isAdminUser,
            customers = bundle.customers,
            filteredCustomers = filteredCusts,
            customerSearch = f.customerSearch,
            customerDistrictFilter = f.customerDistrictFilter,
            customerPageSize = f.customerPageSize,
            sims = bundle.sims,
            filteredSims = filteredSims,
            simSearch = f.simSearch,
            simStatusFilter = f.simStatusFilter,
            simPageSize = f.simPageSize,
            agents = bundle.agents,
            transactions = bundle.transactions,
            totalCustomers = bundle.customers.size,
            dailyRegistrations = dailyRegs.coerceAtLeast(if (bundle.customers.isNotEmpty()) 1 else 0),
            availableSims = avail,
            soldSims = sold,
            totalSalesRevenueMwk = totalRev,
            commissionSummary = CommissionSummary(
                dailyMwk = dailyComm,
                weeklyMwk = weeklyComm,
                monthlyMwk = monthlyComm,
                totalMwk = totalComm,
                withdrawnMwk = withdrawnMwk,
                availableBalanceMwk = availableBalance,
            ),
            salesTrendSeries = salesTrend,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = RetailUiState(),
    )

    fun selectTab(tab: RetailTab) {
        filters.value = filters.value.copy(selectedTab = tab)
    }

    fun toggleTheme(currentlyDark: Boolean) {
        filters.value = filters.value.copy(darkThemeOverride = !currentlyDark)
    }

    fun clearMessages() {
        filters.value = filters.value.copy(statusBanner = null, errorMessage = null)
    }

    fun updateCustomerSearch(query: String) {
        filters.value = filters.value.copy(customerSearch = query, customerPageSize = 5)
    }

    fun selectCustomerDistrict(district: String?) {
        filters.value = filters.value.copy(customerDistrictFilter = district, customerPageSize = 5)
    }

    fun loadMoreCustomers() {
        filters.value = filters.value.copy(customerPageSize = filters.value.customerPageSize + 5)
    }

    fun updateSimSearch(query: String) {
        filters.value = filters.value.copy(simSearch = query, simPageSize = 6)
    }

    fun selectSimStatus(status: SimStatus?) {
        filters.value = filters.value.copy(simStatusFilter = status, simPageSize = 6)
    }

    fun loadMoreSims() {
        filters.value = filters.value.copy(simPageSize = filters.value.simPageSize + 6)
    }

    fun registerCustomer(
        fullName: String,
        phone: String,
        nationalId: String,
        dateOfBirth: String,
        gender: CustomerGender,
        address: String,
        district: String,
    ) {
        viewModelScope.launch {
            val profile = uiState.value.profile
            val res = repository.registerCustomer(
                fullName = fullName,
                phone = phone,
                nationalId = nationalId,
                dateOfBirth = dateOfBirth,
                gender = gender,
                address = address,
                district = district,
                agentCode = profile?.agentCode ?: "MW-AGT-001",
                agentName = profile?.displayName ?: displayName,
            )
            res.onSuccess {
                filters.value = filters.value.copy(statusBanner = "Customer registered & +MWK 350 commission logged.")
            }.onFailure { err ->
                filters.value = filters.value.copy(errorMessage = err.localizedMessage ?: "Registration failed.")
            }
        }
    }

    fun updateCustomerStatus(customer: CustomerRecord, status: CustomerStatus) {
        viewModelScope.launch {
            repository.updateCustomerStatus(customer, status)
                .onSuccess {
                    filters.value = filters.value.copy(statusBanner = "${customer.fullName} marked ${status.label}.")
                }
                .onFailure { err ->
                    filters.value = filters.value.copy(errorMessage = err.localizedMessage ?: "Failed to update customer.")
                }
        }
    }

    fun deleteCustomer(customerId: String) {
        viewModelScope.launch {
            repository.deleteCustomer(customerId)
                .onSuccess {
                    filters.value = filters.value.copy(statusBanner = "Customer record removed.")
                }
                .onFailure { err ->
                    filters.value = filters.value.copy(errorMessage = err.localizedMessage ?: "Failed to delete customer.")
                }
        }
    }

    fun addSimStock(
        serialNumber: String,
        phoneNumber: String,
        networkType: SimNetworkType,
        assignedAgent: String,
        salePriceMwk: Long,
        commissionMwk: Long,
    ) {
        viewModelScope.launch {
            repository.addSimStock(
                serialNumber = serialNumber,
                phoneNumber = phoneNumber,
                networkType = networkType,
                assignedAgent = assignedAgent,
                salePriceMwk = salePriceMwk,
                commissionMwk = commissionMwk,
            ).onSuccess {
                filters.value = filters.value.copy(statusBanner = "SIM stock added (${networkType.label}).")
            }.onFailure { err ->
                filters.value = filters.value.copy(errorMessage = err.localizedMessage ?: "Failed to add SIM stock.")
            }
        }
    }

    fun registerSimSale(sim: SimCard, buyerName: String) {
        viewModelScope.launch {
            val agentName = uiState.value.profile?.displayName ?: displayName
            repository.registerSimSale(sim, buyerName, agentName)
                .onSuccess {
                    filters.value = filters.value.copy(
                        statusBanner = "SIM sold to $buyerName! +MWK ${sim.commissionMwk} earned."
                    )
                }
                .onFailure { err ->
                    filters.value = filters.value.copy(errorMessage = err.localizedMessage ?: "Failed to record SIM sale.")
                }
        }
    }

    fun withdrawToSim(
        simPhoneNumber: String,
        destinationLabel: String,
        amountMwk: Long,
        onResult: (Result<Unit>) -> Unit = {},
    ) {
        viewModelScope.launch {
            val agentName = uiState.value.profile?.displayName ?: displayName
            val available = uiState.value.commissionSummary.availableBalanceMwk
            val res = repository.recordSimWithdrawal(
                simPhoneNumber = simPhoneNumber,
                destinationLabel = destinationLabel,
                amountMwk = amountMwk,
                agentName = agentName,
                availableBalanceMwk = available,
            )
            res.onSuccess {
                filters.value = filters.value.copy(
                    statusBanner = "Demo withdrawal of MWK $amountMwk to $simPhoneNumber logged."
                )
            }.onFailure { err ->
                filters.value = filters.value.copy(
                    errorMessage = err.localizedMessage ?: "Withdrawal request failed."
                )
            }
            onResult(res)
        }
    }

    fun addAgent(fullName: String, phone: String, location: String, simQuota: Long) {
        viewModelScope.launch {
            repository.addAgent(fullName, phone, location, simQuota)
                .onSuccess {
                    filters.value = filters.value.copy(statusBanner = "Agent $fullName added.")
                }
                .onFailure { err ->
                    filters.value = filters.value.copy(errorMessage = err.localizedMessage ?: "Failed to add agent.")
                }
        }
    }

    fun updateAgent(
        agent: AgentRecord,
        status: AgentStatus,
        canRegisterCustomers: Boolean,
        canSellSims: Boolean,
        canExportReports: Boolean,
    ) {
        viewModelScope.launch {
            repository.updateAgent(
                agent = agent,
                status = status,
                canRegisterCustomers = canRegisterCustomers,
                canSellSims = canSellSims,
                canExportReports = canExportReports,
            ).onSuccess {
                filters.value = filters.value.copy(statusBanner = "Updated permissions for ${agent.fullName}.")
            }.onFailure { err ->
                filters.value = filters.value.copy(errorMessage = err.localizedMessage ?: "Failed to update agent.")
            }
        }
    }

    fun deleteAgent(agentId: String) {
        viewModelScope.launch {
            repository.deleteAgent(agentId)
                .onSuccess {
                    filters.value = filters.value.copy(statusBanner = "Agent removed.")
                }
                .onFailure { err ->
                    filters.value = filters.value.copy(errorMessage = err.localizedMessage ?: "Failed to delete agent.")
                }
        }
    }

    private data class DataBundle(
        val profile: UserProfile?,
        val customers: List<CustomerRecord>,
        val sims: List<SimCard>,
        val agents: List<AgentRecord>,
        val transactions: List<RetailTransaction>,
    )

    companion object {
        private const val TAG = "RetailVM"
    }
}
