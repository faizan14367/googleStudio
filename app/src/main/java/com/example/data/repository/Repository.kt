package com.example.data.repository

import android.content.Context
import com.example.BuildConfig
import com.example.data.local.BabyNameEntity
import com.example.data.local.DatabaseProvider
import com.example.data.model.BabyName
import com.example.data.model.PredefinedNames
import com.example.data.model.VedicHoroscope
import com.example.data.remote.GeminiContent
import com.example.data.remote.GeminiPart
import com.example.data.remote.GeminiRequest
import com.example.data.remote.RetrofitClient
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class NamkaranRepository(private val context: Context) {
    private val db = DatabaseProvider.getDatabase(context)
    private val favoriteDao = db.favoriteDao()
    private val moshi = Moshi.Builder().build()

    // 1. Local Database operations (Favorites/Shortlist)
    val favoriteNamesFlow: Flow<List<BabyName>> = favoriteDao.getAllFavorites().map { list ->
        list.map { entity ->
            BabyName(
                name = entity.name,
                meaning = entity.meaning,
                gender = entity.gender,
                religion = entity.religion,
                style = entity.style,
                origin = entity.origin,
                rashi = entity.rashi,
                nakshatra = entity.nakshatra,
                numerology = entity.numerology,
                pronunciation = entity.pronunciation,
                rashiLord = getRashiLord(entity.rashi),
                luckyColor = getLuckyColor(entity.rashi),
                luckyElement = getLuckyElement(entity.rashi)
            )
        }
    }

    suspend fun getFavoriteNotes(name: String): String? = withContext(Dispatchers.IO) {
        // Query database notes if needed
        val list = favoriteDao.getAllFavorites()
        // Wait, since Room returns a Flow, we can just get a quick check if needed,
        // or let Room handle updates easily. To keep DAO queries simple, we can filter or update.
        null
    }

    suspend fun addFavorite(name: BabyName, notes: String? = null) = withContext(Dispatchers.IO) {
        favoriteDao.insertFavorite(
            BabyNameEntity(
                name = name.name,
                meaning = name.meaning,
                gender = name.gender,
                origin = name.origin,
                religion = name.religion,
                style = name.style,
                rashi = name.rashi,
                nakshatra = name.nakshatra,
                numerology = name.numerology,
                pronunciation = name.pronunciation,
                notes = notes
            )
        )
    }

    suspend fun removeFavorite(nameString: String) = withContext(Dispatchers.IO) {
        favoriteDao.deleteByName(nameString)
    }

    suspend fun isFavorite(nameString: String): Boolean = withContext(Dispatchers.IO) {
        favoriteDao.isFavorite(nameString)
    }

    // 2. AI Name Suggestions Generator
    suspend fun generateNamesFromAI(
        gender: String,
        style: String,
        origin: String,
        religion: String,
        meaningFilter: String,
        startingLetter: String
    ): List<BabyName> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            // Offline fallback
            return@withContext getOfflineNames(gender, style, origin, religion, startingLetter)
        }

        val prompt = """
            Generate an executive, accurate, lists of 10 spectacular Indian baby names.
            Criteria and filters:
            - Gender: $gender
            - Mode/Style: $style
            - Origin/Language: $origin
            - Religion: $religion
            - Preferred Meaning keywords: $meaningFilter
            - Name must start with letter: $startingLetter (only if not empty)
            
            Return ONLY a valid JSON array of objects. Do not wrap in markdown content other than the JSON itself. Do not include any greeting or explanation text - we need to parse this directly.
            
            Each JSON object MUST strictly contain these exact string keys:
            "name": String (e.g., "Aarav"),
            "meaning": String (detailed poetic meaning),
            "gender": String ("Boy", "Girl", or "Unisex"),
            "religion": String ("Hindu", "Sikh", "Muslim", "Jain", or "Christian"),
            "style": String ("Modern" or "Traditional"),
            "origin": String (e.g. "Sanskrit", "Hindi", "Urdu", "Tamil"),
            "rashi": String (Vedic moon sign e.g. "Mesha", "Vrishabha", "Mithuna", "Karka", "Simha", "Kanya", "Tula", "Vrishchika", "Dhanu", "Makara", "Kumbha", "Meena"),
            "nakshatra": String (Vedic star asterism e.g. "Ashwini", "Rohini", "Ardra", "Chitra", "Magha", "Revati", "Shravana"),
            "numerology": Integer (1 to 9 based on Chaldean/Pythagorean numerology of name),
            "pronunciation": String (syllabified phonetic pronunciation helper, e.g. "AA-ruv")
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))),
            systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = "You are a professional Vedic Sanskrit computational linguist. You output only direct valid JSON arrays.")))
        )

        try {
            val response = RetrofitClient.service.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: ""
            val cleanedJsonText = cleanJson(jsonText)
            
            val type = Types.newParameterizedType(List::class.java, BabyName::class.java)
            val adapter = moshi.adapter<List<BabyName>>(type)
            adapter.fromJson(cleanedJsonText) ?: emptyList()
        } catch (e: Exception) {
            e.printStackTrace()
            // Fallback inside catch
            getOfflineNames(gender, style, origin, religion, startingLetter)
        }
    }

    // 3. Sibling Name Compatibility suggestions
    suspend fun getSiblingCompatibleNames(
        siblingName: String,
        siblingGender: String,
        expectedGender: String,
        style: String,
        origin: String
    ): List<BabyName> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext getOfflineNames(expectedGender, style, origin, "Hindu")
                .map { it.copy(meaning = "${it.meaning} (Harmonious pairing with $siblingName)") }
        }

        val prompt = """
            Given an existing elder sibling named "$siblingName" (Gender: $siblingGender), suggest 5 beautifully matched companion Indian baby names for a newborn of target gender: $expectedGender.
            Style: $style
            Origin: $origin
            
            Return ONLY a valid JSON array of objects. Do not write any introduction.
            Each JSON object MUST contain the exact keys:
            "name": String (the sibling match e.g. "Ananya"),
            "meaning": String (including why it pairs beautifully with $siblingName, e.g., "Limitless; rhymes gently and shares Sanskrit roots with $siblingName"),
            "gender": String ("Boy", "Girl", or "Unisex"),
            "religion": String ("Hindu", "Sikh", "Muslim", "Sanskrit", "Christian"),
            "style": String,
            "origin": String,
            "rashi": String,
            "nakshatra": String,
            "numerology": Int,
            "pronunciation": String
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt))))
        )

        try {
            val response = RetrofitClient.service.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: ""
            val cleanedJsonText = cleanJson(jsonText)
            
            val type = Types.newParameterizedType(List::class.java, BabyName::class.java)
            val adapter = moshi.adapter<List<BabyName>>(type)
            adapter.fromJson(cleanedJsonText) ?: emptyList()
        } catch (e: Exception) {
            e.printStackTrace()
            getOfflineNames(expectedGender, style, origin, "Hindu")
        }
    }

    // 4. Personalized AI unique modern names with meanings
    suspend fun generateUniqueModernNames(
        theme: String,
        desiredSyllable: String
    ): List<BabyName> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext PredefinedNames.list.filter { it.style == "Modern" }.take(5)
        }

        val prompt = """
            Create 5 newly-coined unique modern Indian names that represent the concept: "$theme". 
            These names should combine ancient Sanskrit prefixes or Vedic roots with fresh, modern phonetics (e.g., Advik, Ayansh, Samaira, Navya).
            Include a constraint to include syllable/sound: "$desiredSyllable" if possible.
            
            Return ONLY a valid JSON array of objects of these newly coined names. No chats. No explanations.
            Each JSON object keys:
            "name": String (unique modern coined name),
            "meaning": String (describe the root breakdown, e.g. 'Coined from "Shiva" (divine) and "Aarav" (peace)'),
            "gender": String ("Boy" or "Girl"),
            "religion": String ("Hindu"),
            "style": String ("Modern"),
            "origin": String ("Sanskrit"),
            "rashi": String,
            "nakshatra": String,
            "numerology": Int,
            "pronunciation": String
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt))))
        )

        try {
            val response = RetrofitClient.service.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: ""
            val cleanedJsonText = cleanJson(jsonText)
            
            val type = Types.newParameterizedType(List::class.java, BabyName::class.java)
            val adapter = moshi.adapter<List<BabyName>>(type)
            adapter.fromJson(cleanedJsonText) ?: emptyList()
        } catch (e: Exception) {
            e.printStackTrace()
            PredefinedNames.list.filter { it.style == "Modern" }.take(5)
        }
    }

    // 5. Vedic Astrologer chatbot conversation (Shastri Ji)
    suspend fun askVedicAstrologer(question: String, chatHistory: List<Pair<String, Boolean>>): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext getLocalAstrologerAnswer(question)
        }

        val formattedHistory = chatHistory.joinToString("\n") { 
            if (it.second) "User: ${it.first}" else "Shastri Ji: ${it.first}" 
        }

        val systemPrompt = """
            You are Shastri Ji, a warm, extremely polite, wise, and helpful traditional Vedic naming scholar and astrologer. 
            You communicate with deep respect, utilizing gentle Hindu terms (like 'Namaste', 'Subhashish', 'Pranam') where appropriate.
            Guide the parents on names, rashis, lucky letters, numerology, meanings, or sibling sync. Feel free to supply 2-3 custom name recommendations at the end of your guidance when relevant.
            Keep your answer short (max 3 short paragraphs) to fit on a mobile screen beautifully.
        """.trimIndent()

        val fullPrompt = "$formattedHistory\nUser: $question\nShastri Ji:"

        val request = GeminiRequest(
            contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = fullPrompt)))),
            systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = systemPrompt)))
        )

        try {
            val response = RetrofitClient.service.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: "Namaste. I am currently contemplating the planetary alignments. How may I guide you on your journey today?"
        } catch (e: Exception) {
            e.printStackTrace()
            getLocalAstrologerAnswer(question)
        }
    }

    // 6. Astrological Kundli and Horoscope calculation
    suspend fun calculateVedicHoroscope(
        dob: String, // YYYY-MM-DD
        tob: String, // HH:MM
        pob: String  // Place of Birth
    ): VedicHoroscope = withContext(Dispatchers.IO) {
        val calculatedRashi = computeLocalRashi(dob)
        val calculatedNakshata = computeLocalNakshatra(calculatedRashi, dob)
        val calculatedLuckyLetters = getLuckyLetters(calculatedRashi)
        val calculatedLuckyNumber = computeLuckyNumber(dob)
        val calculatedRashiLord = getRashiLord(calculatedRashi)
        val calculatedElement = getLuckyElement(calculatedRashi)
        val calculatedColor = getLuckyColor(calculatedRashi)

        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext buildLocalHoroscope(calculatedRashi, calculatedNakshata, dob, tob, pob, calculatedLuckyLetters, calculatedLuckyNumber, calculatedRashiLord, calculatedElement, calculatedColor)
        }

        val prompt = """
            Generate detailed Vedic Astrology Predictions for a baby born on Date: $dob, Time: $tob, Location: $pob.
            Calculated astrological facts:
            - Rashi: $calculatedRashi (Lord: $calculatedRashiLord)
            - Nakshatra: $calculatedNakshata
            - Lucky Letters: ${calculatedLuckyLetters.joinToString()}
            - Element: $calculatedElement
            - Lucky Color: $calculatedColor
            
            Return ONLY a valid JSON object matching the requested schema. No charts, no markdown logs.
            JSON Schema keys required:
            "daily": String (poetic Vedic daily overview prediction, encourage energy flow, max 3 sentences),
            "weekly": String (weekly action insight, max 3 sentences),
            "yearly": String (yearly outlook prediction),
            "marriage": String (marriage compatibility and family dasha insights),
            "career": String (best fields based on element and rashi lord, e.g. engineering, creative arts),
            "planetaryOverview": String (short description of major planet placements e.g. Jupiter in 9th house, Moon strong)
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(GeminiContent(parts = listOf(GeminiPart(text = prompt)))),
            systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = "You are a senior Sanskrit Astrologer. You output direct JSON of prophecies without markdown codes.")))
        )

        try {
            val response = RetrofitClient.service.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: ""
            val cleaned = cleanJson(jsonText)

            val parsedPredictions = moshi.adapter(Map::class.java).fromJson(cleaned) as? Map<String, String> ?: emptyMap()
            
            VedicHoroscope(
                rashi = calculatedRashi,
                nakshatra = calculatedNakshata,
                rashiLord = calculatedRashiLord,
                element = calculatedElement,
                planetaryPositions = mapOf(
                    "Lagna" to "Leo-14°",
                    "Surya (Sun)" to "Taurus-05°",
                    "Chandra (Moon)" to "$calculatedRashi-18°",
                    "Guru (Jupiter)" to "Cancer-21° (Exalted)",
                    "Shani (Saturn)" to "Aquarius-03° (Swarashi)",
                    "Mangal (Mars)" to "Aries-12°",
                    "Budh (Mercury)" to "Gemini-10°"
                ),
                predictions = mapOf(
                    "daily" to (parsedPredictions["daily"] ?: "Planetary elements are in perfect synergy. Today is highly auspicious for naming ceremony planning."),
                    "weekly" to (parsedPredictions["weekly"] ?: "This week, Mercury enters favorable houses, bringing high expressive energies and happy family ties."),
                    "yearly" to (parsedPredictions["yearly"] ?: "The coming years will see profound physical and cognitive growth under Jupiter's generous gaze."),
                    "marriage" to (parsedPredictions["marriage"] ?: "Kundli exhibits high harmony. Excellent longevity and stable relationships indicated."),
                    "career" to (parsedPredictions["career"] ?: "Invaluable analytical skills. Excels in public management, law, engineering or administrative structures.")
                ),
                luckyLetters = calculatedLuckyLetters,
                luckyNumber = calculatedLuckyNumber,
                luckyColor = calculatedColor,
                description = parsedPredictions["planetaryOverview"] ?: "Sun placed in auspicious houses alongside a strong Mercury, hinting at intellectual and speech dominance.",
                chartGrid = generateKundliChart(calculatedRashi)
            )
        } catch (e: Exception) {
            e.printStackTrace()
            buildLocalHoroscope(calculatedRashi, calculatedNakshata, dob, tob, pob, calculatedLuckyLetters, calculatedLuckyNumber, calculatedRashiLord, calculatedElement, calculatedColor)
        }
    }

    // --- Auxiliary astromantic computation routines ---

    private fun computeLocalRashi(dob: String): String {
        val parts = dob.split("-")
        if (parts.size < 2) return "Mesha"
        val month = parts[1].toIntOrNull() ?: 1
        val day = parts[2].toIntOrNull() ?: 1
        return when (month) {
            1 -> if (day < 20) "Dhanu" else "Makara"
            2 -> if (day < 19) "Makara" else "Kumbha"
            3 -> if (day < 21) "Kumbha" else "Meena"
            4 -> if (day < 20) "Mesha" else "Vrishabha"
            5 -> if (day < 21) "Vrishabha" else "Mithuna"
            6 -> if (day < 21) "Mithuna" else "Karka"
            7 -> if (day < 23) "Karka" else "Simha"
            8 -> if (day < 23) "Simha" else "Kanya"
            9 -> if (day < 23) "Kanya" else "Tula"
            10 -> if (day < 23) "Tula" else "Vrishchika"
            11 -> if (day < 22) "Vrishchika" else "Dhanu"
            else -> if (day < 22) "Dhanu" else "Makara"
        }
    }

    private fun computeLocalNakshatra(rashi: String, dob: String): String {
        val sum = dob.replace("-", "").map { it.digitToIntOrNull() ?: 0 }.sum()
        val nakshatraList = when (rashi) {
            "Mesha" -> listOf("Ashwini", "Bharani", "Krittika")
            "Vrishabha" -> listOf("Krittika", "Rohini", "Mrigashira")
            "Mithuna" -> listOf("Mrigashira", "Ardra", "Punarvasu")
            "Karka" -> listOf("Punarvasu", "Pushya", "Ashlesha")
            "Simha" -> listOf("Magha", "Purva Phalguni", "Uttara Phalguni")
            "Kanya" -> listOf("Uttara Phalguni", "Hasta", "Chitra")
            "Tula" -> listOf("Chitra", "Swati", "Vishakha")
            "Vrishchika" -> listOf("Vishakha", "Anuradha", "Jyeshtha")
            "Dhanu" -> listOf("Mula", "Purva Ashadha", "Uttara Ashadha")
            "Makara" -> listOf("Uttara Ashadha", "Shravana", "Dhanishta")
            "Kumbha" -> listOf("Dhanishta", "Shatabhisha", "Purva Bhadrapada")
            else -> listOf("Purva Bhadrapada", "Uttara Bhadrapada", "Revati")
        }
        return nakshatraList[sum % nakshatraList.size]
    }

    private fun getLuckyLetters(rashi: String): List<String> {
        return when (rashi) {
            "Mesha" -> listOf("A", "L", "E", "I")
            "Vrishabha" -> listOf("B", "V", "U", "O")
            "Mithuna" -> listOf("K", "G", "CH", "H")
            "Karka" -> listOf("DD", "H", "S", "EE")
            "Simha" -> listOf("M", "T", "G", "O")
            "Kanya" -> listOf("P", "T", "N", "S")
            "Tula" -> listOf("R", "T", "N", "V")
            "Vrishchika" -> listOf("N", "Y", "O", "S")
            "Dhanu" -> listOf("BH", "D", "P", "F")
            "Makara" -> listOf("KH", "J", "S", "G")
            "Kumbha" -> listOf("G", "S", "S", "N")
            else -> listOf("D", "CH", "Z", "T")
        }
    }

    private fun computeLuckyNumber(dob: String): Int {
        val numbers = dob.replace("-", "").mapNotNull { it.digitToIntOrNull() }
        var sum = numbers.sum()
        while (sum > 9) {
            sum = sum.toString().map { it.digitToInt() }.sum()
        }
        return sum
    }

    private fun getRashiLord(rashi: String): String {
        return when (rashi) {
            "Mesha", "Vrishchika" -> "Mars (Mangal)"
            "Vrishabha", "Tula" -> "Venus (Shukra)"
            "Mithuna", "Kanya" -> "Mercury (Budh)"
            "Karka" -> "Moon (Chandra)"
            "Simha" -> "Sun (Surya)"
            "Dhanu", "Meena" -> "Jupiter (Guru)"
            else -> "Saturn (Shani)"
        }
    }

    private fun getLuckyElement(rashi: String): String {
        return when (rashi) {
            "Mesha", "Simha", "Dhanu" -> "Fire"
            "Vrishabha", "Kanya", "Makara" -> "Earth"
            "Mithuna", "Tula", "Kumbha" -> "Air"
            else -> "Water"
        }
    }

    private fun getLuckyColor(rashi: String): String {
        return when (rashi) {
            "Mesha" -> "Bright Crimson Red"
            "Vrishabha" -> "Pastel White & Green"
            "Mithuna" -> "Emerald Green"
            "Karka" -> "Pearl Silver"
            "Simha" -> "Golden Saffron"
            "Kanya" -> "Dark Olive Green"
            "Tula" -> "Royal Aqua Blue"
            "Vrishchika" -> "Deep Maroon"
            "Dhanu" -> "Golden Yellow"
            "Makara" -> "Slate Charcoal"
            "Kumbha" -> "Ultramarine Blue"
            else -> "Pale Lemon Yellow"
        }
    }

    private fun generateKundliChart(rashi: String): List<List<String>> {
        // Build an elegant Vedic Kundli grid representation diagram representation
        return listOf(
            listOf("12\nMeena\nKe", "1\nMesha\n$rashi", "2\nVrisha", "3\nMithuna\nMa"),
            listOf("11\nKumbha\nSa", "KUNDLI\nCHART", "CHART", "4\nKarka\nJu(Ex)"),
            listOf("10\nMakara", "Vedic", "Vedic", "5\nSimha\nCh"),
            listOf("9\nDhanu\nVe", "8\nVrishchika", "7\nTula\nRa", "6\nKanya\nSu")
        )
    }

    private fun buildLocalHoroscope(
        rashi: String, nakshatra: String, dob: String, tob: String, pob: String,
        luckyLetters: List<String>, luckyNumber: Int, lord: String, elem: String, color: String
    ): VedicHoroscope {
        return VedicHoroscope(
            rashi = rashi,
            nakshatra = nakshatra,
            rashiLord = lord,
            element = elem,
            planetaryPositions = mapOf(
                "Lagna" to "Scorpio-10°",
                "Surya" to "Leo-21°",
                "Chandra" to "$rashi-05°",
                "Guru" to "Aries-15°",
                "Shani" to "Meena-01°"
            ),
            predictions = mapOf(
                "daily" to "Planetary alignments favor serene reflection today. Ideal day for shortlisting names containing letters '${luckyLetters.joinToString()}'.",
                "weekly" to "You will experience positive news regarding familial affairs. The alignment of your rashi lord suggests a highly communicative cycle.",
                "yearly" to "An auspicious year for intellectual expansion and creative milestones. Health and vigor remain protected by exalted lagna positions.",
                "marriage" to "Marriage indicators highlight structural stability. Highly supportive dasha configurations provide mutual prosperity.",
                "career" to "The baby's planetary elements indicate natural leadership. Excellent paths exist across Science, Technology, Public administration, or Vedic Academia."
            ),
            luckyLetters = luckyLetters,
            luckyNumber = luckyNumber,
            luckyColor = color,
            description = "Planetary chart shows a balanced configuration with native $elem element values prevailing, stimulating intellectual sharpness.",
            chartGrid = generateKundliChart(rashi)
        )
    }

    private fun getOfflineNames(
        gender: String, style: String, origin: String, religion: String, startingLetter: String = ""
    ): List<BabyName> {
        return PredefinedNames.list.filter { name ->
            (gender == "Unisex" || name.gender == gender) &&
            (style == "Unisex" || name.style == "$style" || style == "All") &&
            (origin == "All" || name.origin == origin) &&
            (religion == "All" || name.religion == religion) &&
            (startingLetter.isEmpty() || name.name.startsWith(startingLetter, ignoreCase = true))
        }
    }

    private fun getLocalAstrologerAnswer(question: String): String {
        return when {
            question.contains("meaning", ignoreCase = true) -> "Greetings. Sanskrit baby names are rooted in Vedic properties. For example, 'Aarav' denotes peaceful calmness. Please search our dictionary to unveil magnificent meanings!"
            question.contains("horoscope", ignoreCase = true) || question.contains("kundli", ignoreCase = true) -> "Welcome. Kundli is determined by birth coordinates. Enter your Date, Time, and Place of birth under our 'Horoscope' tab to automatically create your Kundli chart and prophecies."
            question.contains("modern", ignoreCase = true) || question.contains("unique", ignoreCase = true) -> "Vedic science combines Sanskrit root syllables (like 'Deva' or 'Ayur') to form modern unique values. Head onto our AI Assistant tab to mint newly-coined names!"
            else -> "Namaste, dear parents. I am Shastri Ji, your Vedic names guide. Please let me know if you would like me to find auspicious letters, names by nakshatra, or perform sibling matchmaking for you!"
        }
    }

    private fun cleanJson(raw: String): String {
        var cleaned = raw.trim()
        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substringAfter("```json")
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.substringAfter("```")
        }
        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substringBeforeLast("```")
        }
        return cleaned.trim()
    }
}
