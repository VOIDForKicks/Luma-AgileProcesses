package com.example.luma_project.data

import android.util.Log
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class FirebaseRepository {
    private val tag = "FirebaseRepository"

    private val rtdbRef by lazy {
        try {
            FirebaseDatabase.getInstance().getReference("users")
        } catch (e: Exception) {
            Log.e(tag, "Realtime Database initialization error: ${e.message}")
            null
        }
    }

    private val firestoreDb by lazy {
        try {
            FirebaseFirestore.getInstance()
        } catch (e: Exception) {
            Log.e(tag, "Firestore initialization error: ${e.message}")
            null
        }
    }

    suspend fun pushUserToRealtimeDatabase(user: User) {
        if (user.UserID.isEmpty()) return
        try {
            rtdbRef?.child(user.UserID)?.setValue(user)?.await()
        } catch (e: Exception) {
            Log.e(tag, "Failed pushing user to Realtime Database: ${e.message}")
        }
    }

    suspend fun pushUserToFirestore(user: User) {
        if (user.UserID.isEmpty()) return
        try {
            firestoreDb?.collection("users")?.document(user.UserID)?.set(user)?.await()
        } catch (e: Exception) {
            Log.e(tag, "Failed pushing user to Firestore: ${e.message}")
        }
    }

    suspend fun fetchUserFromFirestore(userID: String): User? {
        if (userID.isEmpty()) return null
        return try {
            val doc = firestoreDb?.collection("users")?.document(userID)?.get()?.await()
            if (doc != null && doc.exists()) {
                doc.toObject(User::class.java)
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(tag, "Failed fetching user from Firestore: ${e.message}")
            null
        }
    }

    suspend fun fetchUserFromRealtimeDatabase(userID: String): User? {
        if (userID.isEmpty()) return null
        return try {
            val snapshot = rtdbRef?.child(userID)?.get()?.await()
            if (snapshot != null && snapshot.exists()) {
                snapshot.getValue(User::class.java)
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(tag, "Failed fetching user from Realtime Database: ${e.message}")
            null
        }
    }
}
