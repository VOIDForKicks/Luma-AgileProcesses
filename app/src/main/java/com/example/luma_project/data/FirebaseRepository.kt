package com.example.luma_project.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Date

class FirebaseRepository {
    private val tag = "FirebaseRepository"

    private val rtdbRef by lazy {
        try {
            FirebaseDatabase.getInstance().getReference("users")
        } catch (e: Exception) {
            Log.e(tag, "Realtime Database initialization error", e)
            null
        }
    }

    private val firestoreDb by lazy {
        try {
            FirebaseFirestore.getInstance()
        } catch (e: Exception) {
            Log.e(tag, "Firestore initialization error", e)
            null
        }
    }

    suspend fun testFirestoreConnection(): String = withContext(Dispatchers.IO) {
        val authUser = FirebaseAuth.getInstance().currentUser
        val uid = authUser?.uid ?: "connection_test"

        return@withContext try {
            val testData = mapOf(
                "userID" to uid,
                "uName" to (authUser?.displayName ?: "Test User"),
                "email" to (authUser?.email ?: "test@example.com"),
                "timestamp" to System.currentTimeMillis(),
                "message" to "Luma Firestore test connection"
            )
            val result = withTimeoutOrNull(10000) {
                firestoreDb?.collection("users")?.document(uid)?.set(testData)?.await()
                true
            }
            if (result == true) {
                Log.d(tag, "Firestore test connection successful!")
                "SUCCESS: Document created in collection 'users' for UID: $uid"
            } else {
                "ERROR: Connection timed out. Make sure 'users' collection exists in Firebase Console."
            }
        } catch (e: Exception) {
            Log.e(tag, "Firestore test connection error: ${e.message}", e)
            "ERROR: Firestore write failed: ${e.localizedMessage}"
        }
    }

    suspend fun pushUserToFirestore(user: User): Boolean = withContext(Dispatchers.IO) {
        val authUser = FirebaseAuth.getInstance().currentUser
        val uid = user.UserID.ifBlank { authUser?.uid ?: "" }
        if (uid.isBlank()) {
            Log.w(tag, "pushUserToFirestore skipped: UserID is blank")
            return@withContext false
        }

        return@withContext try {
            val userMap = userToMap(user.copy(UserID = uid))
            val db = firestoreDb ?: return@withContext false

            val result = withTimeoutOrNull(10000) {
                // 1. Root User Document
                val userDocRef = db.collection("users").document(uid)
                userDocRef.set(userMap, SetOptions.merge()).await()

                // 2. Sub-Collection /users/{uid}/accounts
                user.accounts.forEach { acc ->
                    val accMap = accountToMap(acc)
                    val accDocRef = userDocRef.collection("accounts").document(acc.AccountID)
                    accDocRef.set(accMap, SetOptions.merge()).await()

                    // 3. Sub-Collection /users/{uid}/accounts/{accId}/transactions
                    acc.transactions.forEach { tx ->
                        val txMap = transactionToMap(tx)
                        accDocRef.collection("transactions").document(tx.transactionID).set(txMap, SetOptions.merge()).await()
                    }
                }
                true
            }
            if (result == true) {
                Log.d(tag, "Successfully saved user $uid and sub-collections to Firestore!")
                true
            } else {
                Log.w(tag, "Firestore write timed out for $uid")
                false
            }
        } catch (e: Exception) {
            Log.e(tag, "Failed pushing user $uid to Firestore: ${e.message}", e)
            false
        }
    }

    suspend fun pushUserToRealtimeDatabase(user: User): Boolean = withContext(Dispatchers.IO) {
        val authUser = FirebaseAuth.getInstance().currentUser
        val uid = user.UserID.ifBlank { authUser?.uid ?: "" }
        if (uid.isBlank()) {
            Log.w(tag, "pushUserToRealtimeDatabase skipped: UserID is blank")
            return@withContext false
        }

        return@withContext try {
            val userMap = userToMap(user.copy(UserID = uid))
            val result = withTimeoutOrNull(10000) {
                rtdbRef?.child(uid)?.setValue(userMap)?.await()
                true
            }
            if (result == true) {
                Log.d(tag, "Successfully saved user $uid to Realtime Database!")
                true
            } else {
                Log.w(tag, "Realtime Database write timed out for $uid")
                false
            }
        } catch (e: Exception) {
            Log.e(tag, "Failed pushing user $uid to Realtime Database: ${e.message}", e)
            false
        }
    }

    suspend fun fetchUserFromFirestore(userID: String): User? = withContext(Dispatchers.IO) {
        val uid = userID.ifBlank { FirebaseAuth.getInstance().currentUser?.uid ?: "" }
        if (uid.isBlank()) return@withContext null

        return@withContext try {
            val db = firestoreDb ?: return@withContext null
            val userDoc = withTimeoutOrNull(8000) {
                db.collection("users").document(uid).get().await()
            }
            if (userDoc != null && userDoc.exists()) {
                val data = userDoc.data
                if (data != null) mapToUser(data) else userDoc.toObject(User::class.java)
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(tag, "Failed fetching user from Firestore: ${e.message}", e)
            null
        }
    }

    suspend fun fetchUserFromRealtimeDatabase(userID: String): User? = withContext(Dispatchers.IO) {
        val uid = userID.ifBlank { FirebaseAuth.getInstance().currentUser?.uid ?: "" }
        if (uid.isBlank()) return@withContext null

        return@withContext try {
            val snapshot = withTimeoutOrNull(8000) {
                rtdbRef?.child(uid)?.get()?.await()
            }
            if (snapshot != null && snapshot.exists()) {
                snapshot.getValue(User::class.java)
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(tag, "Failed fetching user from Realtime Database: ${e.message}", e)
            null
        }
    }

    private fun accountToMap(acc: Account): Map<String, Any?> {
        return mapOf(
            "accountID" to acc.AccountID,
            "userID" to acc.UserID,
            "aType" to acc.aType,
            "aName" to acc.aName,
            "balance" to acc.Balance,
            "income" to acc.Income,
            "expenditure" to acc.Expenditure,
            "jointUserEmail" to acc.jointUserEmail
        )
    }

    private fun transactionToMap(tx: Transaction): Map<String, Any?> {
        return mapOf(
            "transactionID" to tx.transactionID,
            "userID" to tx.userID,
            "title" to tx.title,
            "amount" to tx.amount,
            "catagory" to tx.catagory,
            "isExpense" to tx.isExpense,
            "accountID" to tx.accountID,
            "recurringID" to tx.recurringID,
            "day" to tx.day,
            "month" to tx.month,
            "recurring" to tx.recurring?.let { rec ->
                mapOf(
                    "recurringID" to rec.recurringID,
                    "isRecurring" to rec.isRecurring,
                    "startDate" to rec.startDate?.time,
                    "frequency" to rec.frequency
                )
            }
        )
    }

    private fun userToMap(user: User): Map<String, Any?> {
        return mapOf(
            "userID" to user.UserID,
            "uName" to user.uName,
            "email" to user.email,
            "password" to user.password,
            "phoneNumber" to user.phoneNumber,
            "accounts" to user.accounts.map { acc ->
                mapOf(
                    "accountID" to acc.AccountID,
                    "userID" to acc.UserID,
                    "aType" to acc.aType,
                    "aName" to acc.aName,
                    "balance" to acc.Balance,
                    "income" to acc.Income,
                    "expenditure" to acc.Expenditure,
                    "jointUserEmail" to acc.jointUserEmail,
                    "transactions" to acc.transactions.map { tx -> transactionToMap(tx) }
                )
            }
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun mapToUser(map: Map<String, Any?>): User {
        val accountsList = (map["accounts"] as? List<Map<String, Any?>>)?.map { accMap ->
            val txList = (accMap["transactions"] as? List<Map<String, Any?>>)?.map { txMap ->
                val recMap = txMap["recurring"] as? Map<String, Any?>
                val recurring = if (recMap != null) {
                    val startMillis = (recMap["startDate"] as? Long) ?: System.currentTimeMillis()
                    Recurring(
                        recurringID = (recMap["recurringID"] as? String).orEmpty(),
                        isRecurring = (recMap["isRecurring"] as? Boolean) ?: false,
                        startDate = Date(startMillis),
                        frequency = (recMap["frequency"] as? String).orEmpty()
                    )
                } else null

                Transaction(
                    transactionID = (txMap["transactionID"] as? String).orEmpty(),
                    userID = (txMap["userID"] as? String).orEmpty(),
                    title = (txMap["title"] as? String).orEmpty(),
                    amount = (txMap["amount"] as? Number)?.toDouble() ?: 0.0,
                    catagory = (txMap["catagory"] as? String).orEmpty(),
                    isExpense = (txMap["isExpense"] as? Boolean) ?: false,
                    accountID = (txMap["accountID"] as? String).orEmpty(),
                    recurringID = (txMap["recurringID"] as? String).orEmpty(),
                    day = (txMap["day"] as? Number)?.toInt() ?: 1,
                    month = (txMap["month"] as? String) ?: "Oct",
                    recurring = recurring
                )
            }.orEmpty()

            Account(
                AccountID = (accMap["accountID"] as? String).orEmpty(),
                UserID = (accMap["userID"] as? String).orEmpty(),
                aType = (accMap["aType"] as? String).orEmpty(),
                aName = (accMap["aName"] as? String).orEmpty(),
                Balance = (accMap["balance"] as? Number)?.toDouble() ?: 0.0,
                Income = (accMap["income"] as? Number)?.toDouble() ?: 0.0,
                Expenditure = (accMap["expenditure"] as? Number)?.toDouble() ?: 0.0,
                jointUserEmail = (accMap["jointUserEmail"] as? String).orEmpty(),
                transactions = txList
            )
        }.orEmpty()

        return User(
            UserID = (map["userID"] as? String).orEmpty(),
            uName = (map["uName"] as? String).orEmpty(),
            password = (map["password"] as? String).orEmpty(),
            email = (map["email"] as? String).orEmpty(),
            phoneNumber = (map["phoneNumber"] as? String).orEmpty(),
            accounts = accountsList
        )
    }
}
