package com.example.luma_project

import com.example.luma_project.data.FirebaseRepository
import com.google.ai.client.generativeai.GenerativeModel
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.database
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.core.FirestoreClient
import kotlinx.coroutines.tasks.await

class AIInsights {
    companion object {

        // Currently it just takes in three arrays, one for descriptions, one for the data value,
        // and a boolean to determine whether it is credit or debit.
        // We need to properly implement this to take data from the database.
        suspend fun genInsights(isShort: Boolean): String? {
            val firebaseRepo = FirebaseRepository()

            val model = Firebase.ai(backend = GenerativeBackend.googleAI())
                .generativeModel("gemini-3.5-flash-lite")


            var prompt = if (isShort) {
                "For the following ledger information generate a brief 2 or 3 sentence insight including actionable advice:\n"
            } else {
                "For the following ledger information generate a full analysis and give financial tips:\n"
            }
// ...
            val db = FirebaseFirestore.getInstance()

            val uid = FirebaseAuth.getInstance().currentUser?.uid
                ?: return "Not signed in."

            var thisUser = FirebaseAuth.getInstance().currentUser

            val snap = db.collection("users").document(uid).get().await()

            val accounts = snap.get("accounts") as? List<Map<String, Any>> ?: emptyList()

            data class Transac(
                val title: String = "",
                val amount: Double = 0.0,
                val day: Int = 0,
                val month: String = ""
            )

            val transactions = mutableListOf<Transac>()

            for(acc in accounts){
                val raw = acc["transactions"] as? List<Map<String, Any>> ?: emptyList()
                for(i in raw){
                    val t = Transac(
                        title = i["title"] as? String ?: "",
                        amount = (i["amount"] as? Number)?.toDouble() ?: 0.0,
                        day = (i["day"] as? Number)?.toInt() ?: 0,
                        month = i["month"] as? String ?: ""
                    )
                    transactions.add(t)

                }
            }

            prompt += "Date\tDescription\tValue\n"

            for (i in transactions) {
                prompt += "${i.day} ${i.month}\t${i.title}\t${i.amount}\n"
            }

            return model.generateContent(prompt).text
        }

    }

}