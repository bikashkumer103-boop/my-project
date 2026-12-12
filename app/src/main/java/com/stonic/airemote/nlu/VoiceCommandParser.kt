package com.stonic.airemote.nlu

import com.stonic.airemote.model.AssistantAction

/**
 * Fast, offline multilingual command parser supporting English, Bengali script, and Banglish.
 * Returns null if the utterance looks like an open-ended conversation that should go to Gemini AI.
 */
object VoiceCommandParser {

    fun parseLocal(rawInput: String): AssistantAction? {
        val text = rawInput.trim()
        if (text.isEmpty()) return null
        val lower = text.lowercase()

        // 1. Flashlight
        if (containsAny(lower, "flashlight", "torch", "লাইট", "টর্চ")) {
            val enable = when {
                containsAny(lower, "off", "stop", "বন্ধ", "নিভাও", "bandho") -> false
                containsAny(lower, "on", "start", "চালু", "জ্বালাও", "chalu", "jalao") -> true
                else -> null
            }
            return AssistantAction.ToggleFlashlight(enable)
        }

        // 2. PC Remote commands
        if (lower.startsWith("pc ") || lower.startsWith("on pc ") || lower.contains("computer ")) {
            val cmd = text
                .replace(Regex("^(on\\s+)?(pc|computer)\\s+", RegexOption.IGNORE_CASE), "")
                .trim()
            if (cmd.isNotEmpty()) return AssistantAction.PcCommand(cmd)
        }

        // 3. To-Do List
        parseTodo(text, lower)?.let { return it }

        // 4. Notes
        parseNote(text, lower)?.let { return it }

        // 5. Alarm & Timer
        parseTimer(lower)?.let { return it }
        parseAlarm(lower)?.let { return it }

        // 6. WhatsApp / SMS
        parseMessage(text, lower)?.let { return it }

        // 7. Phone Call
        parseCall(text, lower)?.let { return it }

        // 8. Play Music / Song
        parsePlayMusic(text, lower)?.let { return it }

        // 9. Open App
        parseOpenApp(text, lower)?.let { return it }

        // 10. Web Search
        parseSearch(text, lower)?.let { return it }

        return null
    }

    private fun parseTodo(text: String, lower: String): AssistantAction.AddTodo? {
        val enPrefixes = listOf("add to-do ", "add todo ", "todo ", "to-do ", "remind me to ", "add task ")
        for (prefix in enPrefixes) {
            if (lower.startsWith(prefix)) {
                val task = text.substring(prefix.length).trim()
                if (task.isNotEmpty()) return AssistantAction.AddTodo(task)
            }
        }
        val bnMatch = Regex(
            "(?:টুডু|টাস্ক|কাজ)\\s*(?:যোগ করো|যোগ কর|লিখো|লেখো|অ্যাড করো|add)\\s*[:\\-]?\\s*(.+)",
            RegexOption.IGNORE_CASE
        ).find(text)
        if (bnMatch != null) {
            val task = bnMatch.groupValues[1].trim()
            if (task.isNotEmpty()) return AssistantAction.AddTodo(task)
        }
        return null
    }

    private fun parseNote(text: String, lower: String): AssistantAction.AddNote? {
        val enPrefixes = listOf("take a note ", "take note ", "add note ", "write note ", "note: ", "note ")
        for (prefix in enPrefixes) {
            if (lower.startsWith(prefix)) {
                val body = text.substring(prefix.length).trim()
                if (body.isNotEmpty()) {
                    val title = body.split(" ").take(4).joinToString(" ")
                    return AssistantAction.AddNote(title = title, content = body)
                }
            }
        }
        val bnMatch = Regex(
            "(?:নোট|ডায়েরি)\\s*(?:লেখো|লিখো|রাখো|করো|সেভ করো)?\\s*[:\\-]?\\s*(.+)",
            RegexOption.IGNORE_CASE
        ).find(text)
        if (bnMatch != null && containsAny(lower, "নোট", "note", "ডায়েরি")) {
            val body = bnMatch.groupValues[1].trim()
            if (body.isNotEmpty()) {
                val title = body.split(" ").take(4).joinToString(" ")
                return AssistantAction.AddNote(title = title, content = body)
            }
        }
        return null
    }

    private fun parseTimer(lower: String): AssistantAction.SetTimer? {
        if (!containsAny(lower, "timer", "টাইমার")) return null
        val minMatch = Regex("(\\d+)\\s*(?:minute|minutes|min|মিনিট)").find(lower)
        if (minMatch != null) {
            val mins = minMatch.groupValues[1].toIntOrNull() ?: return null
            return AssistantAction.SetTimer(seconds = mins * 60)
        }
        val secMatch = Regex("(\\d+)\\s*(?:second|seconds|sec|সেকেন্ড)").find(lower)
        if (secMatch != null) {
            val secs = secMatch.groupValues[1].toIntOrNull() ?: return null
            return AssistantAction.SetTimer(seconds = secs)
        }
        return null
    }

    private fun parseAlarm(lower: String): AssistantAction.SetAlarm? {
        if (!containsAny(lower, "alarm", "অ্যালার্ম")) return null
        val timeMatch = Regex("(\\d{1,2})(?:[:.](\\d{2}))?\\s*(am|pm)?").find(lower) ?: return null
        var hour = timeMatch.groupValues[1].toIntOrNull() ?: return null
        val minute = timeMatch.groupValues[2].toIntOrNull() ?: 0
        val meridiem = timeMatch.groupValues[3]
        if (meridiem == "pm" && hour in 1..11) hour += 12
        if (meridiem == "am" && hour == 12) hour = 0
        if (hour !in 0..23 || minute !in 0..59) return null
        return AssistantAction.SetAlarm(hour = hour, minute = minute)
    }

    private fun parseMessage(text: String, lower: String): AssistantAction? {
        val isWhatsApp = containsAny(lower, "whatsapp", "হোয়াটসঅ্যাপ", "হোয়াটসঅ্যাপ")
        val isSms = containsAny(lower, "sms", "message", "text ", "মেসেজ")
        if (!isWhatsApp && !isSms) return null

        // Pattern: "send whatsapp/message to <person> saying <msg>" or "<person> : <msg>"
        val enRegex = Regex(
            "^(?:send\\s+)?(?:a\\s+)?(?:whatsapp|sms|message|text)(?:\\s+message)?\\s+to\\s+(.+?)\\s+(?:saying|that|:|-)\\s+(.+)$",
            RegexOption.IGNORE_CASE
        )
        enRegex.find(text)?.let { m ->
            val recipient = m.groupValues[1].trim()
            val msg = m.groupValues[2].trim()
            return if (isWhatsApp) AssistantAction.SendWhatsApp(recipient, msg)
            else AssistantAction.SendSms(recipient, msg)
        }

        // Pattern: "message <person> <msg>" with comma or "saying"
        val simpleEn = Regex(
            "^(?:whatsapp|sms|message)\\s+([^,:-]+)[,:-]\\s*(.+)$",
            RegexOption.IGNORE_CASE
        )
        simpleEn.find(text)?.let { m ->
            val recipient = m.groupValues[1].trim()
            val msg = m.groupValues[2].trim()
            return if (isWhatsApp) AssistantAction.SendWhatsApp(recipient, msg)
            else AssistantAction.SendSms(recipient, msg)
        }

        // Banglish / Bengali: "<person> ke message dao <msg>" or "রহিমকে মেসেজ দাও <msg>"
        val bnRegex = Regex(
            "^(.+?)(?:কে|\\s+ke)\\s+(?:হোয়াটসঅ্যাপ|হোয়াটসঅ্যাপ|whatsapp|মেসেজ|message|sms)\\s*(?:দাও|পাঠাও|করো|dao|pathao|koro|thea)?\\s*(.*)$",
            RegexOption.IGNORE_CASE
        )
        bnRegex.find(text)?.let { m ->
            val recipient = m.groupValues[1].trim()
            val msg = m.groupValues[2].trim()
            if (recipient.isNotEmpty()) {
                return if (isWhatsApp) AssistantAction.SendWhatsApp(recipient, msg)
                else AssistantAction.SendSms(recipient, msg)
            }
        }

        // Fallback: "message <person>" without body
        val targetOnly = Regex(
            "^(?:send\\s+)?(?:whatsapp|sms|message)\\s+(?:to\\s+)?(.+)$",
            RegexOption.IGNORE_CASE
        ).find(text)?.groupValues?.get(1)?.trim()

        if (!targetOnly.isNullOrEmpty()) {
            return if (isWhatsApp) AssistantAction.SendWhatsApp(targetOnly, "")
            else AssistantAction.SendSms(targetOnly, "")
        }

        return null
    }

    private fun parseCall(text: String, lower: String): AssistantAction.MakeCall? {
        // English: "call Mom", "dial 017..."
        val enMatch = Regex("^(?:please\\s+)?(?:call|dial|phone|ring)\\s+(.+)$", RegexOption.IGNORE_CASE)
            .find(text)
        if (enMatch != null) {
            val target = enMatch.groupValues[1]
                .replace(Regex("^(?:to|thea|dao|koro)\\s+", RegexOption.IGNORE_CASE), "")
                .trim()
            if (target.isNotEmpty()) return AssistantAction.MakeCall(target)
        }

        // Banglish / Bengali: "Rahim ke call dao", "মা কে কল দাও", "কল দাও রহিমকে"
        val bnTargetFirst = Regex(
            "^(.+?)(?:কে|\\s+ke)\\s+(?:কল|ফোন|call|phone)\\s*(?:দাও|করো|লাগাও|dao|koro|thea)?$",
            RegexOption.IGNORE_CASE
        ).find(text)
        if (bnTargetFirst != null) {
            val target = bnTargetFirst.groupValues[1].trim()
            if (target.isNotEmpty()) return AssistantAction.MakeCall(target)
        }

        val bnVerbFirst = Regex(
            "^(?:কল|ফোন)\\s*(?:দাও|করো|লাগাও)?\\s+(.+)$",
            RegexOption.IGNORE_CASE
        ).find(text)
        if (bnVerbFirst != null) {
            val target = bnVerbFirst.groupValues[1]
                .replace(Regex("(?:কে|\\s+ke)$", RegexOption.IGNORE_CASE), "")
                .trim()
            if (target.isNotEmpty()) return AssistantAction.MakeCall(target)
        }

        if (lower.startsWith("call thea ")) {
            val target = text.substring("call thea ".length).trim()
            if (target.isNotEmpty()) return AssistantAction.MakeCall(target)
        }

        return null
    }

    private fun parsePlayMusic(text: String, lower: String): AssistantAction.PlayMusic? {
        val enMatch = Regex(
            "^(?:please\\s+)?play(?:\\s+some|\\s+the)?(?:\\s+music|\\s+song|\\s+songs)?\\s*(.*)$",
            RegexOption.IGNORE_CASE
        ).find(text)
        if (enMatch != null && (lower.startsWith("play") || lower.startsWith("please play"))) {
            val query = enMatch.groupValues[1].trim()
            return AssistantAction.PlayMusic(query)
        }

        // Bengali / Banglish: "গান চালাও ...", "gaan chalao ...", "ganchana ..."
        val bnRegex = Regex(
            "^(?:গান|মিউজিক|gaan|gan|music|ganchana)\\s*(?:চালাও|শোনাও|বাজাও|chalao|shonao|bajao|play)?\\s*(.*)$",
            RegexOption.IGNORE_CASE
        ).find(text)
        if (bnRegex != null && containsAny(lower, "গান", "মিউজিক", "gaan", "ganchana", "song")) {
            val query = bnRegex.groupValues[1].trim()
            return AssistantAction.PlayMusic(query)
        }

        return null
    }

    private fun parseOpenApp(text: String, lower: String): AssistantAction.OpenApp? {
        val enMatch = Regex("^(?:open|launch|start)\\s+(.+)$", RegexOption.IGNORE_CASE).find(text)
        if (enMatch != null) {
            val app = enMatch.groupValues[1].trim()
            if (app.isNotEmpty()) return AssistantAction.OpenApp(app)
        }
        val bnMatch = Regex("^(.+?)\\s*(?:খোলো|ওপেন করো|চালু করো|kholo|open koro)$", RegexOption.IGNORE_CASE)
            .find(text)
        if (bnMatch != null) {
            val app = bnMatch.groupValues[1].trim()
            if (app.isNotEmpty()) return AssistantAction.OpenApp(app)
        }
        return null
    }

    private fun parseSearch(text: String, lower: String): AssistantAction.SearchWeb? {
        val enMatch = Regex("^(?:search|google|look up)\\s+(?:for\\s+)?(.+)$", RegexOption.IGNORE_CASE)
            .find(text)
        if (enMatch != null) {
            val q = enMatch.groupValues[1].trim()
            if (q.isNotEmpty()) return AssistantAction.SearchWeb(q)
        }
        val bnMatch = Regex("(?:সার্চ করো|খোঁজো|গুগল করো)\\s+(.+)$").find(text)
        if (bnMatch != null) {
            val q = bnMatch.groupValues[1].trim()
            if (q.isNotEmpty()) return AssistantAction.SearchWeb(q)
        }
        return null
    }

    private fun containsAny(haystack: String, vararg needles: String): Boolean =
        needles.any { haystack.contains(it) }
}
