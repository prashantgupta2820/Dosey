package com.example.data.remote

import android.content.Context
import androidx.annotation.Keep
import com.example.data.local.DoctorAppointmentEntity
import com.example.data.local.MedicineEntity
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
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val largeTextEnabled: Boolean = false,
    val highContrastEnabled: Boolean = false,
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudMedicineRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val memberName: String = "",
    val name: String = "",
    val dosage: String = "",
    val scheduleTimesCsv: String = "",
    val remainingQuantity: Long = 0L,
    val reminderMinutesBefore: Long = 5L,
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudAppointmentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val doctorName: String = "",
    val specialty: String = "",
    val clinicLocation: String = "",
    val appointmentMillis: Long = 0L,
    val completed: Boolean = false,
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
)

class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.let { appCtx ->
                val resId = appCtx.resources.getIdentifier("firestore_database_id", "string", appCtx.packageName)
                if (resId != 0) appCtx.getString(resId) else "ai-studio-android-dosey-d13f5250-16f0-4c15-92e7-650f5bc03b39"
            }
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeCloudMedicines(): Flow<List<CloudMedicineRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/medicines"
        emitAll(
            db.collection("users").document(uid).collection("medicines")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudMedicineRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun syncUserProfile(
        displayName: String,
        email: String?,
        largeTextEnabled: Boolean,
        highContrastEnabled: Boolean
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val safeName = displayName.trim().ifEmpty { "Dosey User" }.take(80)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email?.take(200),
                    "largeTextEnabled" to largeTextEnabled,
                    "highContrastEnabled" to highContrastEnabled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updatePayload = mapOf(
                    "displayName" to safeName,
                    "email" to email?.take(200),
                    "largeTextEnabled" to largeTextEnabled,
                    "highContrastEnabled" to highContrastEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncMedicine(
        medicine: MedicineEntity,
        memberName: String
    ): Result<Unit> {
        var docPath = "users/unauthenticated/medicines"
        return try {
            val uid = requireUserId()
            val docId = "med_${medicine.id}"
            val docRef = db.collection("users").document(uid).collection("medicines").document(docId)
            docPath = docRef.path

            val safeMember = memberName.trim().ifEmpty { "Self" }.take(80)
            val safeName = medicine.name.trim().ifEmpty { "Medicine" }.take(120)
            val safeDosage = medicine.dosage.trim().ifEmpty { "1 dose" }.take(80)
            val safeTimes = medicine.scheduleTimesCsv.trim().ifEmpty { "08:00" }.take(200)
            val safeQty = medicine.remainingQuantity.coerceIn(0, 10000)
            val safeAdvance = medicine.reminderMinutesBefore.coerceIn(1, 120)

            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "memberName" to safeMember,
                    "name" to safeName,
                    "dosage" to safeDosage,
                    "scheduleTimesCsv" to safeTimes,
                    "remainingQuantity" to safeQty,
                    "reminderMinutesBefore" to safeAdvance,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "memberName" to safeMember,
                        "name" to safeName,
                        "dosage" to safeDosage,
                        "scheduleTimesCsv" to safeTimes,
                        "remainingQuantity" to safeQty,
                        "reminderMinutesBefore" to safeAdvance,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudMedicine(medicineId: Long): Result<Unit> {
        var docPath = "users/unauthenticated/medicines"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("medicines").document("med_$medicineId")
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncAppointment(appointment: DoctorAppointmentEntity): Result<Unit> {
        var docPath = "users/unauthenticated/appointments"
        return try {
            val uid = requireUserId()
            val docId = "appt_${appointment.id}"
            val docRef = db.collection("users").document(uid).collection("appointments").document(docId)
            docPath = docRef.path

            val safeDoctor = appointment.doctorName.trim().ifEmpty { "Doctor" }.take(100)
            val safeSpecialty = appointment.specialty.trim().take(100)
            val safeLocation = appointment.clinicLocation.trim().take(200)
            val safeMillis = appointment.appointmentDateTimeMillis.coerceAtLeast(1L)

            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "doctorName" to safeDoctor,
                    "specialty" to safeSpecialty,
                    "clinicLocation" to safeLocation,
                    "appointmentMillis" to safeMillis,
                    "completed" to appointment.isCompleted,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "doctorName" to safeDoctor,
                        "specialty" to safeSpecialty,
                        "clinicLocation" to safeLocation,
                        "appointmentMillis" to safeMillis,
                        "completed" to appointment.isCompleted,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudAppointment(appointmentId: Long): Result<Unit> {
        var docPath = "users/unauthenticated/appointments"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("appointments").document("appt_$appointmentId")
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
