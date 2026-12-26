package com.example.data.firebase

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class RetailRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            userDoc(userId).snapshots()
                .map { snap ->
                    snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fe ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeCustomers(userId: String): Flow<List<CustomerRecord>> = flow {
        val path = "users/$userId/customers"
        emitAll(
            userDoc(userId).collection("customers").snapshots()
                .map { snap ->
                    snap.toObjects(CustomerRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSims(userId: String): Flow<List<SimCard>> = flow {
        val path = "users/$userId/sims"
        emitAll(
            userDoc(userId).collection("sims").snapshots()
                .map { snap ->
                    snap.toObjects(SimCard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAgents(userId: String): Flow<List<AgentRecord>> = flow {
        val path = "users/$userId/agents"
        emitAll(
            userDoc(userId).collection("agents").snapshots()
                .map { snap ->
                    snap.toObjects(AgentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.totalSales }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String): Flow<List<RetailTransaction>> = flow {
        val path = "users/$userId/transactions"
        emitAll(
            userDoc(userId).collection("transactions").snapshots()
                .map { snap ->
                    snap.toObjects(RetailTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileAndSeedDemoData(
        userId: String,
        displayName: String,
        email: String,
        isBootstrapAdmin: Boolean,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Session user mismatch" }

            val profileRef = userDoc(uid)
            val snap = profileRef.get().await()
            val safeName = displayName.trim().ifBlank { "Retail Agent" }.take(100)
            val safeEmail = email.trim().ifBlank { "agent@retail-demo.local" }.take(120)
            val role = if (isBootstrapAdmin) "ADMIN" else "AGENT"

            val alreadySeeded = if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "agentCode" to if (isBootstrapAdmin) "MW-ADM-001" else "MW-AGT-${uid.take(4).uppercase()}",
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "shopLocation" to "Lilongwe City Mall",
                    "role" to role,
                    "seeded" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                profileRef.set(payload).await()
                false
            } else {
                snap.getBoolean("seeded") == true
            }

            if (!alreadySeeded) {
                seedDemoWorkspace(uid, safeName)
                profileRef.update(
                    mapOf(
                        "seeded" to true,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun seedDemoWorkspace(uid: String, ownerName: String) {
        val batch = db.batch()
        val uRef = userDoc(uid)

        val demoAgents = listOf(
            mapOf(
                "userId" to uid,
                "agentCode" to "MW-AGT-101",
                "fullName" to "Thandiwe Phiri",
                "phone" to "+265991204101",
                "location" to "Lilongwe City Mall",
                "status" to "ACTIVE",
                "simQuota" to 80L,
                "totalSales" to 42L,
                "totalRegistrations" to 38L,
                "commissionEarnedMwk" to 34200L,
                "canRegisterCustomers" to true,
                "canSellSims" to true,
                "canExportReports" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
            mapOf(
                "userId" to uid,
                "agentCode" to "MW-AGT-102",
                "fullName" to "Kondwani Mwale",
                "phone" to "+265992308202",
                "location" to "Blantyre Ginnery Corner",
                "status" to "ACTIVE",
                "simQuota" to 65L,
                "totalSales" to 35L,
                "totalRegistrations" to 29L,
                "commissionEarnedMwk" to 28500L,
                "canRegisterCustomers" to true,
                "canSellSims" to true,
                "canExportReports" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
            mapOf(
                "userId" to uid,
                "agentCode" to "MW-AGT-103",
                "fullName" to "Mphatso Banda",
                "phone" to "+265993412303",
                "location" to "Mzuzu Central Market",
                "status" to "ACTIVE",
                "simQuota" to 50L,
                "totalSales" to 27L,
                "totalRegistrations" to 24L,
                "commissionEarnedMwk" to 21900L,
                "canRegisterCustomers" to true,
                "canSellSims" to true,
                "canExportReports" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
            mapOf(
                "userId" to uid,
                "agentCode" to "MW-AGT-104",
                "fullName" to "Dalitso Chirwa",
                "phone" to "+265994516404",
                "location" to "Zomba Bus Depot",
                "status" to "SUSPENDED",
                "simQuota" to 40L,
                "totalSales" to 9L,
                "totalRegistrations" to 8L,
                "commissionEarnedMwk" to 7200L,
                "canRegisterCustomers" to false,
                "canSellSims" to false,
                "canExportReports" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )
        demoAgents.forEachIndexed { idx, data ->
            batch.set(uRef.collection("agents").document("agent_demo_${idx + 1}"), data)
        }

        val demoCustomers = listOf(
            Triple("Chisomo Nkhoma", "+265991882101", "MW-DEMO-4481") to listOf("1993-04-14", "FEMALE", "Area 47, Sector 3", "Lilongwe", "VERIFIED", "Thandiwe Phiri"),
            Triple("Yamikani Tembo", "+265992774202", "MW-DEMO-7290") to listOf("1989-11-02", "MALE", "Namiwawa Road", "Blantyre", "VERIFIED", "Kondwani Mwale"),
            Triple("Tamara Gondwe", "+265993665303", "MW-DEMO-3318") to listOf("1997-07-23", "FEMALE", "Katoto Estate", "Mzuzu", "VERIFIED", "Mphatso Banda"),
            Triple("Chikondi Jere", "+265994556404", "MW-DEMO-6102") to listOf("1991-02-19", "MALE", "Area 18A", "Lilongwe", "PENDING", "Thandiwe Phiri"),
            Triple("Agnes Kaunda", "+265995447505", "MW-DEMO-5593") to listOf("1995-09-08", "FEMALE", "Chichiri Trade Fair", "Blantyre", "VERIFIED", "Kondwani Mwale"),
            Triple("Blessings Kachale", "+265996338606", "MW-DEMO-8840") to listOf("1986-12-30", "MALE", "Chikanda Township", "Zomba", "VERIFIED", "Dalitso Chirwa"),
        )
        demoCustomers.forEachIndexed { idx, (triple, meta) ->
            val data = mapOf(
                "userId" to uid,
                "fullName" to triple.first,
                "phone" to triple.second,
                "nationalId" to triple.third,
                "dateOfBirth" to meta[0],
                "gender" to meta[1],
                "address" to meta[2],
                "district" to meta[3],
                "status" to meta[4],
                "agentCode" to "MW-AGT-10${(idx % 3) + 1}",
                "agentName" to meta[5],
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            batch.set(uRef.collection("customers").document("cust_demo_${idx + 1}"), data)
        }

        val demoSims = listOf(
            mapOf("serial" to "8926501004010001", "phone" to "+265997100101", "net" to "4G", "status" to "AVAILABLE", "agent" to "Thandiwe Phiri", "buyer" to "", "price" to 1500L, "comm" to 450L),
            mapOf("serial" to "8926501004010002", "phone" to "+265997100102", "net" to "5G", "status" to "AVAILABLE", "agent" to "Thandiwe Phiri", "buyer" to "", "price" to 2500L, "comm" to 750L),
            mapOf("serial" to "8926501004010003", "phone" to "+265997100103", "net" to "4G", "status" to "AVAILABLE", "agent" to "Kondwani Mwale", "buyer" to "", "price" to 1500L, "comm" to 450L),
            mapOf("serial" to "8926501004010004", "phone" to "+265997100104", "net" to "ESIM", "status" to "AVAILABLE", "agent" to "Mphatso Banda", "buyer" to "", "price" to 3500L, "comm" to 1100L),
            mapOf("serial" to "8926501004010005", "phone" to "+265997100105", "net" to "4G", "status" to "SOLD", "agent" to "Thandiwe Phiri", "buyer" to "Chisomo Nkhoma", "price" to 1500L, "comm" to 450L),
            mapOf("serial" to "8926501004010006", "phone" to "+265997100106", "net" to "5G", "status" to "SOLD", "agent" to "Kondwani Mwale", "buyer" to "Yamikani Tembo", "price" to 2500L, "comm" to 750L),
            mapOf("serial" to "8926501004010007", "phone" to "+265997100107", "net" to "4G", "status" to "SOLD", "agent" to "Mphatso Banda", "buyer" to "Tamara Gondwe", "price" to 1500L, "comm" to 450L),
        )
        demoSims.forEachIndexed { idx, sim ->
            val data = mutableMapOf<String, Any>(
                "userId" to uid,
                "serialNumber" to sim["serial"] as String,
                "phoneNumber" to sim["phone"] as String,
                "networkType" to sim["net"] as String,
                "status" to sim["status"] as String,
                "assignedAgent" to sim["agent"] as String,
                "salePriceMwk" to sim["price"] as Long,
                "commissionMwk" to sim["comm"] as Long,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val buyer = sim["buyer"] as String
            if (buyer.isNotBlank()) data["buyerName"] = buyer
            batch.set(uRef.collection("sims").document("sim_demo_${idx + 1}"), data)
        }

        val demoTxs = listOf(
            mapOf("type" to "SIM_SALE", "ref" to "TX-MW-9001", "title" to "5G SIM Activation", "amt" to 2500L, "comm" to 750L, "agent" to "Kondwani Mwale", "cust" to "Yamikani Tembo"),
            mapOf("type" to "SIM_SALE", "ref" to "TX-MW-9002", "title" to "4G SIM Starter Pack", "amt" to 1500L, "comm" to 450L, "agent" to "Thandiwe Phiri", "cust" to "Chisomo Nkhoma"),
            mapOf("type" to "CUSTOMER_REG", "ref" to "TX-MW-9003", "title" to "KYC Demo Registration", "amt" to 0L, "comm" to 350L, "agent" to "Mphatso Banda", "cust" to "Tamara Gondwe"),
            mapOf("type" to "COMMISSION_PAYOUT", "ref" to "TX-MW-9004", "title" to "Weekly Bonus Payout", "amt" to 12500L, "comm" to 12500L, "agent" to ownerName, "cust" to ""),
        )
        demoTxs.forEachIndexed { idx, tx ->
            val data = mutableMapOf<String, Any>(
                "userId" to uid,
                "txType" to tx["type"] as String,
                "referenceCode" to tx["ref"] as String,
                "title" to tx["title"] as String,
                "amountMwk" to tx["amt"] as Long,
                "commissionMwk" to tx["comm"] as Long,
                "agentName" to tx["agent"] as String,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val cust = tx["cust"] as String
            if (cust.isNotBlank()) data["customerName"] = cust
            batch.set(uRef.collection("transactions").document("tx_demo_${idx + 1}"), data)
        }

        batch.commit().await()
    }

    suspend fun registerCustomer(
        fullName: String,
        phone: String,
        nationalId: String,
        dateOfBirth: String,
        gender: CustomerGender,
        address: String,
        district: String,
        agentCode: String,
        agentName: String,
    ): Result<Unit> {
        var path = "users/unknown/customers"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim().take(100)
            val cleanPhone = phone.trim().take(25)
            val cleanNid = nationalId.trim().take(32)
            require(cleanName.length >= 2) { "Full name must be at least 2 characters." }
            require(cleanPhone.length >= 7) { "Enter a valid phone number." }
            require(cleanNid.length >= 4) { "Enter a valid National ID." }

            val custId = "cust_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val custRef = userDoc(uid).collection("customers").document(custId)
            val txRef = userDoc(uid).collection("transactions").document(txId)
            path = custRef.path

            val batch = db.batch()
            batch.set(
                custRef,
                mapOf(
                    "userId" to uid,
                    "fullName" to cleanName,
                    "phone" to cleanPhone,
                    "nationalId" to cleanNid,
                    "dateOfBirth" to dateOfBirth.trim().ifBlank { "1995-01-01" }.take(20),
                    "gender" to gender.name,
                    "address" to address.trim().ifBlank { district.trim() }.take(200),
                    "district" to district.trim().ifBlank { "Lilongwe" }.take(60),
                    "status" to CustomerStatus.VERIFIED.name,
                    "agentCode" to agentCode.ifBlank { "MW-AGT-001" }.take(32),
                    "agentName" to agentName.ifBlank { "Retail Agent" }.take(100),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "txType" to TransactionType.CUSTOMER_REG.name,
                    "referenceCode" to "REG-${System.currentTimeMillis().toString().takeLast(6)}",
                    "title" to "Customer Registration (Demo)",
                    "amountMwk" to 0L,
                    "commissionMwk" to 350L,
                    "agentName" to agentName.ifBlank { "Retail Agent" }.take(100),
                    "customerName" to cleanName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCustomerStatus(customer: CustomerRecord, newStatus: CustomerStatus): Result<Unit> {
        var path = "users/unknown/customers/${customer.id}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("customers").document(customer.id)
            path = ref.path
            ref.update(
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomer(customerId: String): Result<Unit> {
        var path = "users/unknown/customers/$customerId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("customers").document(customerId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addSimStock(
        serialNumber: String,
        phoneNumber: String,
        networkType: SimNetworkType,
        assignedAgent: String,
        salePriceMwk: Long,
        commissionMwk: Long,
    ): Result<Unit> {
        var path = "users/unknown/sims"
        return try {
            val uid = requireUserId()
            val serial = serialNumber.trim().take(30)
            val phone = phoneNumber.trim().take(25)
            require(serial.length >= 6) { "SIM serial number must be at least 6 characters." }
            require(phone.length >= 7) { "Enter a valid SIM phone number." }

            val simId = "sim_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val ref = userDoc(uid).collection("sims").document(simId)
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "serialNumber" to serial,
                    "phoneNumber" to phone,
                    "networkType" to networkType.wireValue,
                    "status" to SimStatus.AVAILABLE.name,
                    "assignedAgent" to assignedAgent.trim().ifBlank { "Unassigned" }.take(100),
                    "salePriceMwk" to salePriceMwk.coerceIn(0L, 1_000_000L),
                    "commissionMwk" to commissionMwk.coerceIn(0L, 200_000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun registerSimSale(
        sim: SimCard,
        buyerName: String,
        agentName: String,
    ): Result<Unit> {
        var path = "users/unknown/sims/${sim.id}"
        return try {
            val uid = requireUserId()
            val cleanBuyer = buyerName.trim().take(100)
            require(cleanBuyer.length >= 2) { "Enter buyer full name." }
            val simRef = userDoc(uid).collection("sims").document(sim.id)
            val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val txRef = userDoc(uid).collection("transactions").document(txId)
            path = simRef.path

            val batch = db.batch()
            batch.update(
                simRef,
                mapOf(
                    "status" to SimStatus.SOLD.name,
                    "buyerName" to cleanBuyer,
                    "assignedAgent" to agentName.trim().ifBlank { sim.assignedAgent }.take(100),
                    "salePriceMwk" to sim.salePriceMwk,
                    "commissionMwk" to sim.commissionMwk,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "txType" to TransactionType.SIM_SALE.name,
                    "referenceCode" to "SIM-${System.currentTimeMillis().toString().takeLast(6)}",
                    "title" to "${sim.networkEnum.label} SIM Sale (${sim.phoneNumber})",
                    "amountMwk" to sim.salePriceMwk,
                    "commissionMwk" to sim.commissionMwk,
                    "agentName" to agentName.trim().ifBlank { sim.assignedAgent }.take(100),
                    "customerName" to cleanBuyer,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordSimWithdrawal(
        simPhoneNumber: String,
        destinationLabel: String,
        amountMwk: Long,
        agentName: String,
        availableBalanceMwk: Long,
    ): Result<Unit> {
        var path = "users/unknown/transactions"
        return try {
            val uid = requireUserId()
            val cleanPhone = simPhoneNumber.trim().take(25)
            val cleanLabel = destinationLabel.trim().ifBlank { cleanPhone }.take(100)
            val cleanAgent = agentName.trim().ifBlank { "Retail Agent" }.take(100)
            require(cleanPhone.length >= 7) { "Enter a valid destination SIM phone number." }
            require(amountMwk >= 100L) { "Minimum withdrawal amount is MWK 100." }
            require(amountMwk <= availableBalanceMwk) { "Amount exceeds available demo balance." }

            val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val txRef = userDoc(uid).collection("transactions").document(txId)
            path = txRef.path

            txRef.set(
                mapOf(
                    "userId" to uid,
                    "txType" to TransactionType.COMMISSION_PAYOUT.name,
                    "referenceCode" to "WDR-${System.currentTimeMillis().toString().takeLast(6)}",
                    "title" to "SIM Withdrawal ($cleanPhone) [Demo]",
                    "amountMwk" to amountMwk,
                    "commissionMwk" to 0L,
                    "agentName" to cleanAgent,
                    "customerName" to cleanLabel,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addAgent(
        fullName: String,
        phone: String,
        location: String,
        simQuota: Long,
    ): Result<Unit> {
        var path = "users/unknown/agents"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim().take(100)
            require(cleanName.length >= 2) { "Enter agent name." }
            val agentId = "agent_${UUID.randomUUID().toString().replace("-", "").take(14)}"
            val ref = userDoc(uid).collection("agents").document(agentId)
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "agentCode" to "MW-AGT-${(100..999).random()}",
                    "fullName" to cleanName,
                    "phone" to phone.trim().ifBlank { "+265990000000" }.take(25),
                    "location" to location.trim().ifBlank { "Lilongwe" }.take(100),
                    "status" to AgentStatus.ACTIVE.name,
                    "simQuota" to simQuota.coerceIn(0L, 100_000L),
                    "totalSales" to 0L,
                    "totalRegistrations" to 0L,
                    "commissionEarnedMwk" to 0L,
                    "canRegisterCustomers" to true,
                    "canSellSims" to true,
                    "canExportReports" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAgent(
        agent: AgentRecord,
        status: AgentStatus,
        canRegisterCustomers: Boolean,
        canSellSims: Boolean,
        canExportReports: Boolean,
    ): Result<Unit> {
        var path = "users/unknown/agents/${agent.id}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("agents").document(agent.id)
            path = ref.path
            ref.update(
                mapOf(
                    "status" to status.name,
                    "canRegisterCustomers" to canRegisterCustomers,
                    "canSellSims" to canSellSims,
                    "canExportReports" to canExportReports,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAgent(agentId: String): Result<Unit> {
        var path = "users/unknown/agents/$agentId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("agents").document(agentId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
