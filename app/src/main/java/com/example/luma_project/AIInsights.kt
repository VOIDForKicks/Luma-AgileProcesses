package com.example.luma_project

import com.google.ai.client.generativeai.GenerativeModel

class AIInsights {
    companion object {

        // Currently it just takes in three arrays, one for descriptions, one for the data value,
        // and a boolean to determine whether it is credit or debit.
        // We need to properly implement this to take data from the database.
        suspend fun genInsights(descriptions: Array<String>, dataValues: DoubleArray, isIncome: BooleanArray, isShort: Boolean): String {

            var prompt = if (isShort) {
                "For the following ledger information generate a brief 2 or 3 sentence insight:\n"
            } else {
                "For the following ledger information generate a full analysis and give financial tips:\n"
            }

            prompt += "Description\tValue\tisIncome\n"

            for (i in descriptions.indices) {
                prompt += "${descriptions[i]}\t${dataValues[i]}\t${isIncome[i]}\n"
            }

            return try {
                if (BuildConfig.GEMINI_API_KEY.isBlank()) {
                    "API key not set."
                } else {
                    val model = GenerativeModel(
                        modelName = "gemini-1.5-flash",
                        apiKey = BuildConfig.GEMINI_API_KEY
                    )
                    model.generateContent(prompt).text ?: "No response"
                }
            } catch (e: Exception) {
                "Error: ${e.message}"
            }
        }

    }

}