package com.example.data.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val label: String) {
    ADMIN("Admin"),
    AGENT("Agent"),
}

enum class CustomerGender(val label: String) {
    MALE("Male"),
    FEMALE("Female"),
    OTHER("Other"),
}

enum class CustomerStatus(val label: String) {
    VERIFIED("Verified"),
    PENDING("Pending"),
}

enum class SimNetworkType(val label: String) {
    FOUR_G("4G", ),
    FIVE_G("5G"),
    ESIM("eSIM");

    val wireValue: String
        get() = when (this) {
            FOUR_G -> "4G"
            FIVE_G -> "5G"
            ESIM -> "ESIM"
        }

    companion object {
        fun fromWire(raw: String): SimNetworkType = when (raw.uppercase()) {
            "5G" -> FIVE_G
            "ESIM" -> ESIM
            else -> FOUR_G
        }
    }
}

enum class SimStatus(val label: String) {
    AVAILABLE("Available"),
    SOLD("Sold"),
}

enum class AgentStatus(val label: String) {
    ACTIVE("Active"),
    SUSPENDED("Suspended"),
}

enum class TransactionType(val label: String) {
    SIM_SALE("SIM Sale"),
    CUSTOMER_REG("Registration"),
    COMMISSION_PAYOUT("Payout"),
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val agentCode: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val shopLocation: String = "Lilongwe City",
    val role: String = "AGENT",
    val seeded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val roleEnum: UserRole
        get() = UserRole.entries.firstOrNull { it.name == role } ?: UserRole.AGENT
}

@Keep
@IgnoreExtraProperties
data class CustomerRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val nationalId: String = "",
    val dateOfBirth: String = "",
    val gender: String = "MALE",
    val address: String = "",
    val district: String = "Lilongwe",
    val status: String = "VERIFIED",
    val agentCode: String = "",
    val agentName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val genderEnum: CustomerGender
        get() = CustomerGender.entries.firstOrNull { it.name == gender } ?: CustomerGender.OTHER

    val statusEnum: CustomerStatus
        get() = CustomerStatus.entries.firstOrNull { it.name == status } ?: CustomerStatus.PENDING
}

@Keep
@IgnoreExtraProperties
data class SimCard(
    @DocumentId val id: String = "",
    val userId: String = "",
    val serialNumber: String = "",
    val phoneNumber: String = "",
    val networkType: String = "4G",
    val status: String = "AVAILABLE",
    val assignedAgent: String = "",
    val buyerName: String = "",
    val salePriceMwk: Long = 1500L,
    val commissionMwk: Long = 450L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val networkEnum: SimNetworkType
        get() = SimNetworkType.fromWire(networkType)

    val statusEnum: SimStatus
        get() = SimStatus.entries.firstOrNull { it.name == status } ?: SimStatus.AVAILABLE
}

@Keep
@IgnoreExtraProperties
data class AgentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val agentCode: String = "",
    val fullName: String = "",
    val phone: String = "",
    val location: String = "",
    val status: String = "ACTIVE",
    val simQuota: Long = 50L,
    val totalSales: Long = 0L,
    val totalRegistrations: Long = 0L,
    val commissionEarnedMwk: Long = 0L,
    val canRegisterCustomers: Boolean = true,
    val canSellSims: Boolean = true,
    val canExportReports: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val statusEnum: AgentStatus
        get() = AgentStatus.entries.firstOrNull { it.name == status } ?: AgentStatus.ACTIVE
}

@Keep
@IgnoreExtraProperties
data class RetailTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val txType: String = "SIM_SALE",
    val referenceCode: String = "",
    val title: String = "",
    val amountMwk: Long = 0L,
    val commissionMwk: Long = 0L,
    val agentName: String = "",
    val customerName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val typeEnum: TransactionType
        get() = TransactionType.entries.firstOrNull { it.name == txType } ?: TransactionType.SIM_SALE
}
