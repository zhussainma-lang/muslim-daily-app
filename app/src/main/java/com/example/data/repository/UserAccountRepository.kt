package com.example.data.repository

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.domain.model.PaymentOption
import com.example.domain.model.SubscriptionPlan
import com.example.domain.model.SubscriptionStatus
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String? = null,
    val displayName: String? = null,
    val plan: String = SubscriptionPlan.TRIAL.name,
    val paymentOption: String = PaymentOption.UPI.name,
    val subscriptionActive: Boolean = false,
    @ServerTimestamp val trialStartedAt: Timestamp? = null,
    @ServerTimestamp val paidStartedAt: Timestamp? = null,
    val paidUntil: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toSubscriptionStatus(nowMillis: Long = System.currentTimeMillis()): SubscriptionStatus {
        val parsedPlan = when (plan) {
            "MONTHLY_19", SubscriptionPlan.MONTHLY_29.name -> SubscriptionPlan.MONTHLY_29
            "YEARLY_199", SubscriptionPlan.YEARLY_299.name -> SubscriptionPlan.YEARLY_299
            else -> enumValues<SubscriptionPlan>().firstOrNull { it.name == plan } ?: SubscriptionPlan.TRIAL
        }
        val parsedOption = enumValues<PaymentOption>().firstOrNull { it.name == paymentOption }
            ?: PaymentOption.UPI
        val trialMillis = trialStartedAt?.toDate()?.time ?: nowMillis
        val paidStartMs = paidStartedAt?.toDate()?.time ?: 0L
        val paidUntilMs = paidUntil?.toDate()?.time ?: 0L
        return SubscriptionStatus(
            activePlan = parsedPlan,
            trialStartedAtMillis = trialMillis,
            isSubscriptionPaid = subscriptionActive &&
                (parsedPlan == SubscriptionPlan.MONTHLY_29 || parsedPlan == SubscriptionPlan.YEARLY_299),
            selectedPaymentOption = parsedOption,
            isCloudSynced = true,
            paidStartedAtMillis = paidStartMs,
            paidExpiresAtMillis = paidUntilMs,
            referenceNowMillis = nowMillis
        )
    }
}

class UserAccountRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must sign in with Google before accessing account billing.")
        if (expectedUserId != null && uid != expectedUserId) {
            throw IllegalStateException("Signed-in user changed; refusing cross-user operation.")
        }
        return uid
    }

    fun observeAccount(userId: String): Flow<UserAccount?> {
        val docRef = db.collection("users").document(userId)
        return docRef.snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        UserAccount::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else {
                    null
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                }
                throw error
            }
    }

    suspend fun ensureUserAccount(userId: String): Result<UserAccount> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            val user = auth.currentUser
            val safeEmail = user?.email?.takeIf { it.isNotBlank() }?.take(254)
            val safeName = user?.displayName?.takeIf { it.isNotBlank() }?.take(120)

            if (!snapshot.exists()) {
                val createPayload = buildMap<String, Any> {
                    put("userId", uid)
                    safeEmail?.let { put("email", it) }
                    safeName?.let { put("displayName", it) }
                    put("plan", SubscriptionPlan.TRIAL.name)
                    put("paymentOption", PaymentOption.UPI.name)
                    put("subscriptionActive", false)
                    put("trialStartedAt", FieldValue.serverTimestamp())
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(createPayload).await()
                val created = docRef.get().await().toObject(
                    UserAccount::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserAccount(
                    id = uid,
                    userId = uid,
                    email = safeEmail,
                    displayName = safeName,
                    plan = SubscriptionPlan.TRIAL.name,
                    paymentOption = PaymentOption.UPI.name,
                    subscriptionActive = false
                )
                Result.success(created)
            } else {
                val existing = snapshot.toObject(
                    UserAccount::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserAccount(id = uid, userId = uid)
                if ((safeEmail != null && safeEmail != existing.email) ||
                    (safeName != null && safeName != existing.displayName)
                ) {
                    val syncPayload = buildMap<String, Any> {
                        safeEmail?.let { put("email", it) }
                        safeName?.let { put("displayName", it) }
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    docRef.update(syncPayload).await()
                }
                Result.success(existing)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePaymentOption(userId: String, option: PaymentOption): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "paymentOption" to option.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun activatePaidSubscription(
        userId: String,
        plan: SubscriptionPlan,
        paymentOption: PaymentOption,
        currentPaidUntilMillis: Long = 0L
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            require(plan == SubscriptionPlan.MONTHLY_29 || plan == SubscriptionPlan.YEARLY_299) {
                "Only Monthly ₹29 or Yearly ₹299 plans can be activated for billing."
            }
            val nowMs = System.currentTimeMillis()
            val maxCarryOverMs = SubscriptionStatus.RECHARGE_REMINDER_WINDOW_DAYS.toLong() * SubscriptionStatus.DAY_MILLIS
            val baseMillis = currentPaidUntilMillis.coerceIn(nowMs, nowMs + maxCarryOverMs)
            val durationMillis = plan.durationDays.toLong() * SubscriptionStatus.DAY_MILLIS
            val expiresAt = Timestamp(Date(baseMillis + durationMillis))

            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "plan" to plan.name,
                        "paymentOption" to paymentOption.name,
                        "subscriptionActive" to true,
                        "paidStartedAt" to FieldValue.serverTimestamp(),
                        "paidUntil" to expiresAt,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun revertToUnpaidTrial(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "plan" to SubscriptionPlan.TRIAL.name,
                        "subscriptionActive" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
