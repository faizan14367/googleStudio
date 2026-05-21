package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class BabyName(
    val name: String,
    val meaning: String,
    val gender: String, // "Boy" | "Girl" | "Unisex"
    val religion: String, // "Hindu" | "Sikh" | "Muslim" | "Jain" | "Christian"
    val style: String, // "Modern" | "Traditional"
    val origin: String, // "Sanskrit" | "Hindi" | "Urdu" | "Tamil" | "Gujarati" | "Punjabi" | "Bengali"
    val rashi: String, // zodiac e.g. "Mesha", "Vrishabha", "Mithuna", "Karka", "Simha", "Kanya", "Tula", "Vrishchika", "Dhanu", "Makara", "Kumbha", "Meena"
    val nakshatra: String, // asterism e.g. "Ashwini", "Rohini", "Chitra", "Magha", "Krittika", "Revati"
    val numerology: Int, // 1 to 9
    val pronunciation: String, // pronunciation hint e.g., "ah-RUN"
    val rashiLord: String = "",
    val luckyColor: String = "",
    val luckyElement: String = ""
)

object PredefinedNames {
    val list = listOf(
        BabyName("Aarav", "Peaceful, calm, wisdom", "Boy", "Hindu", "Modern", "Sanskrit", "Mesha", "Ashwini", 9, "AA-ruv", "Mars", "Red", "Fire"),
        BabyName("Ananya", "Matchless, unique, limitless", "Girl", "Hindu", "Modern", "Sanskrit", "Mesha", "Krittika", 1, "uh-NUN-yah", "Mars", "Rose Gold", "Fire"),
        BabyName("Ayansh", "Part of parents, light of sun", "Boy", "Hindu", "Modern", "Hindi", "Mesha", "Ashwini", 3, "aa-YUNSH", "Mars", "Orange", "Fire"),
        BabyName("Anya", "Gracious, favor, limitless", "Girl", "Christian", "Modern", "Hindi", "Mesha", "Krittika", 4, "AHN-yah", "Mars", "Pink", "Fire"),
        BabyName("Arjun", "Bright, shining, honorable warrior", "Boy", "Hindu", "Traditional", "Sanskrit", "Mesha", "Ashwini", 6, "ur-JOON", "Mars", "White", "Fire"),
        BabyName("Advik", "Unique, matchless, creative", "Boy", "Hindu", "Modern", "Sanskrit", "Mesha", "Krittika", 7, "UD-vik", "Mars", "Saffron", "Fire"),
        BabyName("Bhavya", "Grand, splendid, goddess Parvati", "Girl", "Hindu", "Traditional", "Sanskrit", "Vrishabha", "Rohini", 9, "BHU-vyah", "Venus", "Silver", "Earth"),
        BabyName("Chaitanya", "Life, spirit, pure consciousness", "Boy", "Hindu", "Traditional", "Sanskrit", "Mithuna", "Ardra", 5, "chay-TUN-yah", "Mercury", "Yellow", "Air"),
        BabyName("Devansh", "Part of God, divine essence", "Boy", "Hindu", "Modern", "Sanskrit", "Meena", "Revati", 6, "day-VUNSH", "Jupiter", "Golden", "Water"),
        BabyName("Dia", "Divine light, clay lamp", "Girl", "Hindu", "Modern", "Hindi", "Meena", "Revati", 3, "DEE-ah", "Jupiter", "Yellow", "Water"),
        BabyName("Eshaan", "Lord Shiva, light, desire", "Boy", "Hindu", "Modern", "Sanskrit", "Mesha", "Krittika", 9, "ay-SHAAN", "Mars", "Red", "Fire"),
        BabyName("Fateh", "Victory, conqueror", "Boy", "Sikh", "Traditional", "Urdu", "Dhanu", "Mula", 8, "fuh-TEH", "Jupiter", "Blue", "Fire"),
        BabyName("Gaurav", "Honor, pride, prestige", "Boy", "Hindu", "Traditional", "Hindi", "Kumbha", "Shatabhisha", 1, "GOW-ruv", "Saturn", "Grey", "Air"),
        BabyName("Gurpreet", "Love of the guru", "Unisex", "Sikh", "Traditional", "Punjabi", "Kumbha", "Shatabhisha", 6, "goor-PREET", "Saturn", "Blue", "Air"),
        BabyName("Harsh", "Joy, happiness, delight", "Boy", "Hindu", "Traditional", "Sanskrit", "Karka", "Punarvasu", 3, "HURSH", "Moon", "White", "Water"),
        BabyName("Ishaan", "The sun, lord Shiva, direction", "Boy", "Hindu", "Modern", "Sanskrit", "Mesha", "Krittika", 9, "ee-SHAAN", "Mars", "Saffron", "Fire"),
        BabyName("Ira", "Earth, wisdom, goddess Saraswati", "Girl", "Hindu", "Modern", "Sanskrit", "Mesha", "Krittika", 5, "EE-rah", "Mars", "Saffron", "Fire"),
        BabyName("Ishika", "Sacred paintbrush, arrow of God", "Girl", "Hindu", "Modern", "Sanskrit", "Mesha", "Ashwini", 3, "ee-SHEE-kah", "Mars", "Pink", "Fire"),
        BabyName("Jahan", "The world, cosmos", "Boy", "Muslim", "Traditional", "Urdu", "Makara", "Uttarashadha", 7, "juh-HAAN", "Saturn", "Olive Green", "Earth"),
        BabyName("Kabir", "Great, powerful saint, poet", "Boy", "Unisex", "Modern", "Urdu", "Mithuna", "Ardra", 8, "kuh-BEER", "Mercury", "Yellow", "Air"),
        BabyName("Kavya", "Poetry, creative expression", "Girl", "Hindu", "Traditional", "Sanskrit", "Mithuna", "Ardra", 1, "KAA-vyah", "Mercury", "Green", "Air"),
        BabyName("Kiaan", "Grace of God, ancient king", "Boy", "Hindu", "Modern", "Hindi", "Mithuna", "Ardra", 5, "kee-AHN", "Mercury", "Crimson", "Air"),
        BabyName("Kiara", "Bright, clear, dark-haired beauty", "Girl", "Christian", "Modern", "Tamil", "Mithuna", "Ardra", 2, "kee-AH-rah", "Mercury", "Blue", "Air"),
        BabyName("Meera", "Prosperous, devotee of Krishna", "Girl", "Hindu", "Traditional", "Sanskrit", "Simha", "Magha", 1, "MEE-rah", "Sun", "Gold", "Fire"),
        BabyName("Myra", "Swift, sweet-smelling myrrh, beloved", "Girl", "Christian", "Modern", "English", "Simha", "Magha", 4, "MY-rah", "Sun", "Saffron", "Fire"),
        BabyName("Nikhil", "Entire, complete, whole cosmos", "Boy", "Hindu", "Traditional", "Sanskrit", "Vrishabha", "Rohini", 5, "nik-HEEL", "Venus", "White", "Earth"),
        BabyName("Nisha", "Night, dream, moon's reflection", "Girl", "Hindu", "Traditional", "Sanskrit", "Vrishabha", "Rohini", 9, "NEE-shah", "Venus", "Lilac", "Earth"),
        BabyName("Om", "The sacred primordial sound", "Boy", "Hindu", "Traditional", "Sanskrit", "Dhanu", "Mula", 6, "OMM", "Jupiter", "Saffron", "Fire"),
        BabyName("Prisha", "Beloved, God's gift", "Girl", "Hindu", "Modern", "Sanskrit", "Kanya", "Chitra", 8, "PREE-shah", "Mercury", "Lavender", "Earth"),
        BabyName("Rohan", "Ascending, healing, sandalwood", "Boy", "Hindu", "Modern", "Sanskrit", "Tula", "Chitra", 2, "RO-hun", "Venus", "Light Blue", "Air"),
        BabyName("Rhea", "Flowing stream, singer, graceful", "Girl", "Christian", "Modern", "Greek", "Tula", "Chitra", 7, "REE-ah", "Venus", "Aqua", "Air"),
        BabyName("Samaira", "Enchanting, guarded by God, companion", "Girl", "Muslim", "Modern", "Urdu", "Kumbha", "Shatabhisha", 8, "suh-MY-rah", "Saturn", "Violet", "Air"),
        BabyName("Saisha", "With great desire, truth of life", "Girl", "Hindu", "Modern", "Sanskrit", "Kumbha", "Shatabhisha", 2, "shy-SHAA", "Saturn", "Silver", "Air"),
        BabyName("Siddharth", "One who has accomplished a goal", "Boy", "Hindu", "Traditional", "Sanskrit", "Kumbha", "Shatabhisha", 7, "sid-DHAARTH", "Saturn", "White", "Air"),
        BabyName("Tanya", "Of the family, fairy queen", "Girl", "Christian", "Modern", "Hindi", "Tula", "Chitra", 5, "TAAN-yah", "Venus", "Rose", "Air"),
        BabyName("Tushar", "Snow, frost, fine water mist", "Boy", "Hindu", "Traditional", "Sanskrit", "Tula", "Chitra", 4, "too-SHAAR", "Venus", "Cyan", "Air"),
        BabyName("Vihaan", "Dawn, morning sunrise", "Boy", "Hindu", "Modern", "Sanskrit", "Vrishabha", "Rohini", 9, "vee-HAAN", "Venus", "Orange", "Earth"),
        BabyName("Vivaan", "Full of life, ray of sun", "Boy", "Hindu", "Modern", "Sanskrit", "Vrishabha", "Rohini", 3, "vee-VAAN", "Venus", "Peach", "Earth"),
        BabyName("Zoya", "Alive, loving, joyous companion", "Girl", "Muslim", "Modern", "Urdu", "Meena", "Revati", 6, "ZOH-yah", "Jupiter", "Green", "Water"),
        BabyName("Zara", "Princess, flower blossom", "Girl", "Muslim", "Modern", "Urdu", "Meena", "Revati", 2, "ZA-rah", "Jupiter", "Pink", "Water")
    )
}

data class VedicHoroscope(
    val rashi: String,
    val nakshatra: String,
    val rashiLord: String,
    val element: String,
    val planetaryPositions: Map<String, String>,
    val predictions: Map<String, String>, // "daily", "weekly", "yearly", "marriage", "career"
    val luckyLetters: List<String>,
    val luckyNumber: Int,
    val luckyColor: String,
    val description: String,
    val chartGrid: List<List<String>> // 4x4 representation of Kundli nodes
)
