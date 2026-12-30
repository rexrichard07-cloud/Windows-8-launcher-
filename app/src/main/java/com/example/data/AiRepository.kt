package com.example.data

import kotlinx.coroutines.delay

/**
 * Single abstraction for all Cortana assistant responses.
 * Currently backed by [PlaceholderCortanaRepository] because Firebase setup was declined.
 * Enabling Firebase AI Logic allows swapping this implementation directly to Gemini (`Firebase.ai`)
 * without changing any Cortana UI code.
 */
interface AiRepository {
    val requiresFirebaseSetup: Boolean
    suspend fun ask(prompt: String, history: List<Pair<String, String>> = emptyList()): Result<String>
}

class PlaceholderCortanaRepository : AiRepository {
    override val requiresFirebaseSetup: Boolean = true

    override suspend fun ask(prompt: String, history: List<Pair<String, String>>): Result<String> {
        delay(450)
        val q = prompt.trim()
        val lower = q.lowercase()
        val sample = when {
            lower.contains("text") || lower.contains("message") || lower.contains("sms") ->
                "Here is a sample draft:\n\"Hey, just checking in — let me know when you're free to catch up!\""
            lower.contains("plan") || lower.contains("day") || lower.contains("schedule") ->
                "Sample daily outline:\n1. Morning: prioritize your top task.\n2. Midday: review messages and calendar.\n3. Afternoon: focus block and wrap-up."
            lower.contains("convert") || lower.contains("unit") ->
                "Sample tip: You can open the Calculator hub's Converter tab for instant offline length, weight, temperature, and speed conversions."
            lower.contains("weather") ->
                "Live weather lookup isn't connected yet. Once Firebase AI Logic is enabled, I can assist with real-time answers."
            lower.contains("hello") || lower.contains("hi") || lower.contains("hey") ->
                "Hi! I'm Cortana in preview mode. Ask me anything to see how our conversation looks — enable Firebase to connect live Gemini AI."
            else ->
                "You asked: \"$q\"\n\nThis is a sample placeholder reply while Firebase is disabled. Enable Firebase AI Logic in AI Studio to connect Cortana to live Gemini responses."
        }
        return Result.success("[Sample response · Firebase required for live Gemini]\n\n$sample")
    }
}
