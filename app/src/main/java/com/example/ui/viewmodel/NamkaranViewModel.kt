package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.BabyName
import com.example.data.model.PredefinedNames
import com.example.data.model.VedicHoroscope
import com.example.data.repository.NamkaranRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NamkaranViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = NamkaranRepository(application)

    // Navigation and screen tab state
    enum class AppTab { Home, Names, VedicAI, Horoscope, Saved }
    private val _currentTab = MutableStateFlow(AppTab.Home)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
    }

    // List of favorites (shortlisted names) populated in real-time from Room
    val favoriteNames: StateFlow<List<BabyName>> = repository.favoriteNamesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Name Dictionary Filters & Search state
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedGender = MutableStateFlow("All") // "All" | "Boy" | "Girl" | "Unisex"
    val selectedGender: StateFlow<String> = _selectedGender.asStateFlow()

    private val _selectedReligion = MutableStateFlow("All")
    val selectedReligion: StateFlow<String> = _selectedReligion.asStateFlow()

    private val _selectedStyle = MutableStateFlow("All") // "All" | "Modern" | "Traditional"
    val selectedStyle: StateFlow<String> = _selectedStyle.asStateFlow()

    private val _selectedOrigin = MutableStateFlow("All")
    val selectedOrigin: StateFlow<String> = _selectedOrigin.asStateFlow()

    private val _startingLetter = MutableStateFlow("")
    val startingLetter: StateFlow<String> = _startingLetter.asStateFlow()

    // Combined Name List (local dictionary names)
    private val _displayedNames = MutableStateFlow<List<BabyName>>(PredefinedNames.list)
    val displayedNames: StateFlow<List<BabyName>> = _displayedNames.asStateFlow()

    init {
        updateFilteredNames()
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        updateFilteredNames()
    }

    fun onGenderChanged(gender: String) {
        _selectedGender.value = gender
        updateFilteredNames()
    }

    fun onReligionChanged(religion: String) {
        _selectedReligion.value = religion
        updateFilteredNames()
    }

    fun onStyleChanged(style: String) {
        _selectedStyle.value = style
        updateFilteredNames()
    }

    fun onOriginChanged(origin: String) {
        _selectedOrigin.value = origin
        updateFilteredNames()
    }

    fun onStartingLetterChanged(letter: String) {
        _startingLetter.value = letter
        updateFilteredNames()
    }

    private fun updateFilteredNames() {
        val q = _searchQuery.value.trim().lowercase()
        val g = _selectedGender.value
        val r = _selectedReligion.value
        val s = _selectedStyle.value
        val o = _selectedOrigin.value
        val letter = _startingLetter.value.trim()

        _displayedNames.value = PredefinedNames.list.filter { name ->
            val matchesQuery = q.isEmpty() || 
                    name.name.lowercase().contains(q) || 
                    name.meaning.lowercase().contains(q)
            val matchesGender = g == "All" || name.gender == g
            val matchesReligion = r == "All" || name.religion == r
            val matchesStyle = s == "All" || name.style == s
            val matchesOrigin = o == "All" || name.origin == o
            val matchesLetter = letter.isEmpty() || name.name.startsWith(letter, ignoreCase = true)

            matchesQuery && matchesGender && matchesReligion && matchesStyle && matchesOrigin && matchesLetter
        }
    }

    // Favorite management
    fun toggleFavorite(name: BabyName, notes: String? = null) {
        viewModelScope.launch {
            val isFav = repository.isFavorite(name.name)
            if (isFav) {
                repository.removeFavorite(name.name)
            } else {
                repository.addFavorite(name, notes)
            }
        }
    }

    fun saveNotes(nameStr: String, notes: String) {
        viewModelScope.launch {
            // Find in current preset or DB to insert update notes
            val item = PredefinedNames.list.find { it.name == nameStr }
                ?: favoriteNames.value.find { it.name == nameStr }
            if (item != null) {
                repository.addFavorite(item, notes)
            }
        }
    }

    // AI Generator Options Screen State
    private val _aiGeneratedNamesList = MutableStateFlow<List<BabyName>>(emptyList())
    val aiGeneratedNamesList: StateFlow<List<BabyName>> = _aiGeneratedNamesList.asStateFlow()

    private val _isAILoading = MutableStateFlow(false)
    val isAILoading: StateFlow<Boolean> = _isAILoading.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    fun runAIGenerator(
        gender: String,
        style: String,
        origin: String,
        religion: String,
        meaning: String,
        startingLetter: String
    ) {
        viewModelScope.launch {
            _isAILoading.value = true
            _aiError.value = null
            try {
                val results = repository.generateNamesFromAI(
                    gender = gender,
                    style = style,
                    origin = origin,
                    religion = religion,
                    meaningFilter = meaning,
                    startingLetter = startingLetter
                )
                _aiGeneratedNamesList.value = results
                if (results.isEmpty()) {
                    _aiError.value = "No names matches the specified criteria. Try broadening your preferences."
                }
            } catch (e: Exception) {
                _aiError.value = "Failed to load suggestions: ${e.localizedMessage}"
            } finally {
                _isAILoading.value = false
            }
        }
    }

    // Sibling compatibility sub-module
    private val _siblingNamesList = MutableStateFlow<List<BabyName>>(emptyList())
    val siblingNamesList: StateFlow<List<BabyName>> = _siblingNamesList.asStateFlow()

    private val _isSiblingLoading = MutableStateFlow(false)
    val isSiblingLoading: StateFlow<Boolean> = _isSiblingLoading.asStateFlow()

    fun getSiblingMatching(
        siblingName: String,
        siblingGender: String,
        expectedGender: String,
        style: String,
        origin: String
    ) {
        viewModelScope.launch {
            _isSiblingLoading.value = true
            try {
                val results = repository.getSiblingCompatibleNames(siblingName, siblingGender, expectedGender, style, origin)
                _siblingNamesList.value = results
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isSiblingLoading.value = false
            }
        }
    }

    // Unique coined names options
    private val _coinedNamesList = MutableStateFlow<List<BabyName>>(emptyList())
    val coinedNamesList: StateFlow<List<BabyName>> = _coinedNamesList.asStateFlow()

    private val _isCoinedLoading = MutableStateFlow(false)
    val isCoinedLoading: StateFlow<Boolean> = _isCoinedLoading.asStateFlow()

    fun getUniqueCoined(theme: String, sound: String) {
        viewModelScope.launch {
            _isCoinedLoading.value = true
            try {
                val results = repository.generateUniqueModernNames(theme, sound)
                _coinedNamesList.value = results
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isCoinedLoading.value = false
            }
        }
    }

    // Vedic Chat Subsystem State
    private val _chatMessages = MutableStateFlow<List<Pair<String, Boolean>>>(listOf(
        Pair("Pranam! I am Shastri Ji, your AI Vedic scholar and baby names expert companion. Whether you need insights into name meanings, Rashi alignments, or parent synergy, please ask!", false)
    ))
    val chatMessages: StateFlow<List<Pair<String, Boolean>>> = _chatMessages.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    fun sendMessageToShastri(text: String) {
        if (text.trim().isEmpty()) return
        
        viewModelScope.launch {
            val userMsg = text.trim()
            val updatedChat = _chatMessages.value.toMutableList()
            updatedChat.add(Pair(userMsg, true))
            _chatMessages.value = updatedChat
            _isChatLoading.value = true
            
            try {
                val answer = repository.askVedicAstrologer(userMsg, updatedChat)
                val finalChat = _chatMessages.value.toMutableList()
                finalChat.add(Pair(answer, false))
                _chatMessages.value = finalChat
            } catch (e: Exception) {
                val finalChat = _chatMessages.value.toMutableList()
                finalChat.add(Pair("Forgive me, the communication with celestial elements was interrupted. Please ask once more.", false))
                _chatMessages.value = finalChat
            } finally {
                _isChatLoading.value = false
            }
        }
    }

    fun clearChat() {
        _chatMessages.value = listOf(
            Pair("Pranam! I am Shastri Ji. Ask me about rashi, nakshatra or custom name definitions.", false)
        )
    }

    // Horoscope screen inputs and generated results
    private val _birthDate = MutableStateFlow("2026-05-21")
    val birthDate: StateFlow<String> = _birthDate.asStateFlow()

    private val _birthTime = MutableStateFlow("10:08")
    val birthTime: StateFlow<String> = _birthTime.asStateFlow()

    private val _birthPlace = MutableStateFlow("New Delhi, Delhi, India")
    val birthPlace: StateFlow<String> = _birthPlace.asStateFlow()

    private val _scopeResult = MutableStateFlow<VedicHoroscope?>(null)
    val scopeResult: StateFlow<VedicHoroscope?> = _scopeResult.asStateFlow()

    private val _isHoroscopeLoading = MutableStateFlow(false)
    val isHoroscopeLoading: StateFlow<Boolean> = _isHoroscopeLoading.asStateFlow()

    fun updateHoroscopeInputs(dob: String, tob: String, pob: String) {
        _birthDate.value = dob
        _birthTime.value = tob
        _birthPlace.value = pob
    }

    fun calculateHoroscope() {
        viewModelScope.launch {
            _isHoroscopeLoading.value = true
            try {
                val res = repository.calculateVedicHoroscope(_birthDate.value, _birthTime.value, _birthPlace.value)
                _scopeResult.value = res
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isHoroscopeLoading.value = false
            }
        }
    }

    class Factory(val app: Application) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(NamkaranViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return NamkaranViewModel(app) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
