package com.example.myapplication

import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend

class AIInsights {
    companion object {

        // Currently it just takes in three arrays, one for descriptions, one for the data value,
        // and a boolean to determine whether it is credit or debit.
        // We need to properly implement this to take data from the database.
        suspend fun genInsights(descriptions: Array<String>, dataValues: DoubleArray, isIncome: BooleanArray, isShort: Boolean): String {

            var prompt = ""

            if(isShort) {
                prompt = "For the following ledger information generate a brief 2 or 3 sentence insight:\n"
            }
            else {
                prompt = "For the following ledger information generate a full analysis and give financial tips:\n"
            }

            prompt += "Description\tValue\tisIncome\n"

            for(i in descriptions.indices){
                prompt += descriptions[i] + "\t" + dataValues[i] + "\t" + isIncome[i] + "\n"
            }

            var response = try {
                val model = Firebase.ai(backend = GenerativeBackend.googleAI())
                    .generativeModel("gemini-3.5-flash")
                model.generateContent(prompt).text
                    ?: "No response"
            } catch (e: Exception) {
                "Error: ${e.message}"
            }

            return response
        }

    }

}