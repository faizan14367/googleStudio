package com.example

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BabyName
import com.example.data.model.PredefinedNames
import com.example.data.model.VedicHoroscope
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.NamkaranViewModel
import com.example.ui.viewmodel.NamkaranViewModel.AppTab
import java.util.*

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private val viewModel: NamkaranViewModel by viewModels {
        NamkaranViewModel.Factory(application)
    }
    private var tts: TextToSpeech? = null
    private var isTtsReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize Text to Speech for Name Pronunciation
        try {
            tts = TextToSpeech(this, this)
        } catch (e: Exception) {
            e.printStackTrace()
            tts = null
        }

        setContent {
            MyApplicationTheme {
                MainContainer(
                    viewModel = viewModel,
                    onPronounce = { pronounceText(it) },
                    onStartVoiceSearch = { launcher ->
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak a name...")
                        }
                        try {
                            launcher.launch(intent)
                        } catch (e: Exception) {
                            Toast.makeText(this, "Voice search is not supported on this device.", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("en", "IN"))
            if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                isTtsReady = true
            }
        }
    }

    private fun pronounceText(text: String) {
        if (isTtsReady) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "NamkaranTTS")
        } else {
            Toast.makeText(this, "Pronunciation engine is loading...", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        super.onDestroy()
    }
}

@Composable
fun MainContainer(
    viewModel: NamkaranViewModel,
    onPronounce: (String) -> Unit,
    onStartVoiceSearch: (androidx.activity.result.ActivityResultLauncher<Intent>) -> Unit
) {
    val currentTab by viewModel.currentTab.collectAsState()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            SleekBottomBar(
                selectedTab = currentTab,
                onTabSelected = { viewModel.selectTab(it) }
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF7F9FC))
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = {
                    fadeIn() togetherWith fadeOut()
                },
                label = "TabTransition"
            ) { tab ->
                when (tab) {
                    AppTab.Home -> HomeScreen(
                        viewModel = viewModel,
                        onPronounce = onPronounce,
                        onStartVoiceSearch = onStartVoiceSearch
                    )
                    AppTab.Names -> NamesScreen(
                        viewModel = viewModel,
                        onPronounce = onPronounce,
                        onStartVoiceSearch = onStartVoiceSearch
                    )
                    AppTab.VedicAI -> VedicAIScreen(
                        viewModel = viewModel,
                        onPronounce = onPronounce
                    )
                    AppTab.Horoscope -> HoroscopeScreen(
                        viewModel = viewModel
                    )
                    AppTab.Saved -> SavedScreen(
                        viewModel = viewModel,
                        onPronounce = onPronounce
                    )
                }
            }
        }
    }
}

@Composable
fun SleekBottomBar(
    selectedTab: AppTab,
    onTabSelected: (AppTab) -> Unit
) {
    Surface(
        tonalElevation = 8.dp,
        color = Color.White,
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SleekBottomBarItem(
                label = "Home",
                icon = Icons.Default.Home,
                selected = selectedTab == AppTab.Home,
                onClick = { onTabSelected(AppTab.Home) },
                testTag = "home_tab"
            )
            SleekBottomBarItem(
                label = "Names",
                icon = Icons.Default.List,
                selected = selectedTab == AppTab.Names,
                onClick = { onTabSelected(AppTab.Names) },
                testTag = "names_tab"
            )

            // Central Floating Purpled Action Button
            Box(
                modifier = Modifier
                    .offset(y = (-18).dp)
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF6750A4), Color(0xFF4F378B))
                        )
                    )
                    .clickable { onTabSelected(AppTab.VedicAI) }
                    .testTag("center_ai_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "Vedic AI Assistant",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }

            SleekBottomBarItem(
                label = "Horoscope",
                icon = Icons.Default.Info,
                selected = selectedTab == AppTab.Horoscope,
                onClick = { onTabSelected(AppTab.Horoscope) },
                testTag = "horoscope_tab"
            )
            SleekBottomBarItem(
                label = "Saved",
                icon = Icons.Default.Favorite,
                selected = selectedTab == AppTab.Saved,
                onClick = { onTabSelected(AppTab.Saved) },
                testTag = "saved_tab"
            )
        }
    }
}

@Composable
fun RowScope.SleekBottomBarItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val tint = if (selected) Color(0xFF6750A4) else Color(0xFF94A3B8)
    Box(
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = tint
            )
        }
    }
}

// --- HOME SCREEN ---

@Composable
fun HomeScreen(
    viewModel: NamkaranViewModel,
    onPronounce: (String) -> Unit,
    onStartVoiceSearch: (androidx.activity.result.ActivityResultLauncher<Intent>) -> Unit
) {
    var searchInput by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: ""
            if (spokenText.isNotEmpty()) {
                viewModel.onSearchQueryChanged(spokenText)
                viewModel.selectTab(AppTab.Names)
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Namkaran AI",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF6750A4)
                    )
                    Text(
                        text = "VEDIC AI ASSISTANT",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF94A3B8),
                        letterSpacing = 1.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .background(Color.White, RoundedCornerShape(20.dp))
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(text = "EN/HI", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6750A4))
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEADDFF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Profile",
                            tint = Color(0xFF21005D),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White, RoundedCornerShape(20.dp))
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp))
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    OutlinedTextField(
                        value = searchInput,
                        onValueChange = { searchInput = it },
                        placeholder = { Text("Search name or meaning...", color = Color(0xFF94A3B8), fontSize = 14.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_search_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            disabledBorderColor = Color.Transparent
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            if (searchInput.trim().isNotEmpty()) {
                                viewModel.onSearchQueryChanged(searchInput.trim())
                                viewModel.selectTab(AppTab.Names)
                            }
                            focusManager.clearFocus()
                        })
                    )
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { onStartVoiceSearch(voiceLauncher) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Speak Search",
                            tint = Color(0xFF6750A4),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Promo Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF6750A4), Color(0xFF4F378B))
                        )
                    )
                    .clickable { viewModel.selectTab(AppTab.VedicAI) }
                    .padding(20.dp)
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "NEW VEDIC AI FEATURE",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Generate Unique Modern Names",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Combine ancient Sanskrit roots with beautiful modern phonetics.",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.fillMaxWidth(0.8f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.selectTab(AppTab.VedicAI) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD0BCFF)),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Try AI Coining Now",
                            color = Color(0xFF381E72),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item {
            Column {
                Text(
                    text = "Vedic Astrological Shortcuts",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E293B),
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeShortcutCard(
                        title = "Browse By Rashi",
                        description = "Vedic rashi syllables",
                        icon = Icons.Default.Menu,
                        containerColor = Color(0xFFFFD8E4),
                        iconColor = Color(0xFF31111D),
                        onClick = {
                            viewModel.onReligionChanged("All")
                            viewModel.selectTab(AppTab.Names)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    HomeShortcutCard(
                        title = "Numerology Finder",
                        description = "Decode name numbers",
                        icon = Icons.Default.Home,
                        containerColor = Color(0xFFC2E7FF),
                        iconColor = Color(0xFF001D35),
                        onClick = {
                            viewModel.selectTab(AppTab.Names)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF3EDF7))
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "DAILY VEDIC HOROSCOPE PEEK",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF49454F)
                        )
                        Text(
                            text = "Auspicious Stars",
                            fontSize = 10.sp,
                            color = Color(0xFF6750A4),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(Color(0xFFFFE0B2), Color(0xFFFFB74D))
                                    ),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Sun Lord",
                                tint = Color(0xFFE65100),
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Text(
                                    text = "Leo (Simha Rashi)",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1E293B)
                                )
                                Text(
                                    text = "Nakshatra: Magha",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFE65100)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { 0.75f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(CircleShape),
                                color = Color(0xFFFFA726),
                                trackColor = Color(0xFFF1F5F9)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Lucky Letters: M, T • Lucky Color: Gold",
                                fontSize = 11.sp,
                                color = Color(0xFF475569)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp, start = 16.dp, end = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.updateHoroscopeInputs("2026-05-21", "10:00", "Varanasi, India")
                                viewModel.calculateHoroscope()
                                viewModel.selectTab(AppTab.Horoscope)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF1F5F9)),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(text = "Calculate Kundli", color = Color(0xFF1E293B), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                viewModel.updateHoroscopeInputs("2026-05-21", "10:00", "Varanasi, India")
                                viewModel.calculateHoroscope()
                                viewModel.selectTab(AppTab.Horoscope)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF1F5F9)),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(text = "Predictions", color = Color(0xFF1E293B), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// --- NAMES SCREEN ---

@Composable
fun NamesScreen(
    viewModel: NamkaranViewModel,
    onPronounce: (String) -> Unit,
    onStartVoiceSearch: (androidx.activity.result.ActivityResultLauncher<Intent>) -> Unit
) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedGender by viewModel.selectedGender.collectAsState()
    val selectedReligion by viewModel.selectedReligion.collectAsState()
    val selectedOrigin by viewModel.selectedOrigin.collectAsState()
    val startingLetter by viewModel.startingLetter.collectAsState()
    val displayedNames by viewModel.displayedNames.collectAsState()
    val favoriteNames by viewModel.favoriteNames.collectAsState()
    val context = LocalContext.current

    var activeNoteToEdit by remember { mutableStateOf<String?>(null) }
    var currentNoteText by remember { mutableStateOf("") }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: ""
            if (spokenText.isNotEmpty()) {
                viewModel.onSearchQueryChanged(spokenText)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Names Dictionary",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1E293B)
        )
        Text(
            text = "Browse traditional and modern names with Vedic insights",
            fontSize = 12.sp,
            color = Color(0xFF64748B)
        )
        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White, RoundedCornerShape(16.dp))
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = Color(0xFF94A3B8),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.onSearchQueryChanged(it) },
                    placeholder = { Text("Search by name, meaning, rashi...", fontSize = 13.sp, color = Color(0xFF94A3B8)) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("names_search_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    singleLine = true
                )
                IconButton(onClick = { onStartVoiceSearch(voiceLauncher) }) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "Voice Search", tint = Color(0xFF6750A4))
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        FiltersRow(
            genders = listOf("All", "Boy", "Girl", "Unisex"),
            selectedGender = selectedGender,
            onGenderClick = { viewModel.onGenderChanged(it) },
            religions = listOf("All", "Hindu", "Muslim", "Sikh", "Jain", "Christian"),
            selectedReligion = selectedReligion,
            onReligionClick = { viewModel.onReligionChanged(it) },
            origins = listOf("All", "Sanskrit", "Hindi", "Urdu", "Tamil", "Gujarati", "Punjabi"),
            selectedOrigin = selectedOrigin,
            onOriginClick = { viewModel.onOriginChanged(it) }
        )

        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                Text(text = "Starts with:", fontSize = 11.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Bold)
            }
            item {
                FilterChip(
                    selected = startingLetter.isEmpty(),
                    onClick = { viewModel.onStartingLetterChanged("") },
                    label = { Text("Any") }
                )
            }
            items(('A'..'Z').toList()) { char ->
                val charStr = char.toString()
                FilterChip(
                    selected = startingLetter.equals(charStr, ignoreCase = true),
                    onClick = { viewModel.onStartingLetterChanged(charStr) },
                    label = { Text(charStr) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Found ${displayedNames.size} auspicious matching names",
            fontSize = 11.sp,
            color = Color(0xFF64748B),
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(vertical = 4.dp)
        )

        if (activeNoteToEdit != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFEADDFF)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Adding custom notes for baby name: ${activeNoteToEdit}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color(0xFF21005D)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = currentNoteText,
                        onValueChange = { currentNoteText = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White, RoundedCornerShape(8.dp)),
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp),
                        placeholder = { Text("e.g. Grandma's absolute favorite, sounds gentle...") }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TextButton(onClick = { activeNoteToEdit = null }) {
                            Text("Cancel", color = Color.Gray, fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val item = PredefinedNames.list.find { it.name == activeNoteToEdit } ?: displayedNames.find { it.name == activeNoteToEdit }
                                if (item != null) {
                                    viewModel.toggleFavorite(item, currentNoteText)
                                    Toast.makeText(context, "Notes updated!", Toast.LENGTH_SHORT).show()
                                }
                                activeNoteToEdit = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4))
                        ) {
                            Text("Save Note", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (displayedNames.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(imageVector = Icons.Default.List, contentDescription = "Empty", tint = Color.LightGray, modifier = Modifier.size(64.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("No matching names found.", color = Color.Gray, fontWeight = FontWeight.SemiBold)
                        Text("Try broadening your filter criteria or use our Vedic AI Bot to generate brand-new names!", color = Color.Gray, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
            }

            items(displayedNames) { babyName ->
                val isFav = favoriteNames.any { it.name == babyName.name }
                BabyNameListItemCard(
                    babyName = babyName,
                    isFavorite = isFav,
                    onFavoriteToggle = { viewModel.toggleFavorite(babyName) },
                    onPronounce = { onPronounce(babyName.name) },
                    onAddNote = {
                        activeNoteToEdit = babyName.name
                        currentNoteText = ""
                    }
                )
            }
        }
    }
}

@Composable
fun FiltersRow(
    genders: List<String>,
    selectedGender: String,
    onGenderClick: (String) -> Unit,
    religions: List<String>,
    selectedReligion: String,
    onReligionClick: (String) -> Unit,
    origins: List<String>,
    selectedOrigin: String,
    onOriginClick: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Gender filters
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                Text(text = "Gender: ", fontSize = 11.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Bold)
            }
            items(genders) { gender ->
                val selected = selectedGender == gender
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) Color(0xFF6750A4) else Color(0xFFE2E8F0))
                        .border(1.dp, if (selected) Color(0xFF6750A4) else Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                        .clickable { onGenderClick(gender) }
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = gender,
                        color = if (selected) Color.White else Color(0xFF1E293B),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Language/Origin Filters
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                Text(text = "Origin: ", fontSize = 11.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Bold)
            }
            items(origins) { origin ->
                val selected = selectedOrigin == origin
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) Color(0xFF6750A4) else Color(0xFFE2E8F0))
                        .border(1.dp, if (selected) Color(0xFF6750A4) else Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                        .clickable { onOriginClick(origin) }
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = origin,
                        color = if (selected) Color.White else Color(0xFF1E293B),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Religion Filters
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                Text(text = "Beliefs: ", fontSize = 11.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Bold)
            }
            items(religions) { rel ->
                val selected = selectedReligion == rel
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) Color(0xFF6750A4) else Color(0xFFE2E8F0))
                        .border(1.dp, if (selected) Color(0xFF6750A4) else Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                        .clickable { onReligionClick(rel) }
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = rel,
                        color = if (selected) Color.White else Color(0xFF1E293B),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun BabyNameListItemCard(
    babyName: BabyName,
    isFavorite: Boolean,
    onFavoriteToggle: () -> Unit,
    onPronounce: () -> Unit,
    onAddNote: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, Color(0xFFF1F5F9))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = babyName.name,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E293B)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val pillBg = when (babyName.gender) {
                            "Boy" -> Color(0xFFE2F0FD)
                            "Girl" -> Color(0xFFFFEBF0)
                            else -> Color(0xFFEEEEEE)
                        }
                        val pillText = when (babyName.gender) {
                            "Boy" -> Color(0xFF0369A1)
                            "Girl" -> Color(0xFFBE185D)
                            else -> Color(0xFF475569)
                        }
                        Box(
                            modifier = Modifier
                                .background(pillBg, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(text = babyName.gender, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = pillText)
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = babyName.meaning,
                        fontSize = 13.sp,
                        color = Color(0xFF475569)
                    )
                }

                Row {
                    IconButton(onClick = onPronounce) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "Pronounce Name", tint = Color(0xFF6750A4))
                    }
                    IconButton(onClick = onFavoriteToggle) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Save Name",
                            tint = if (isFavorite) Color(0xFF6750A4) else Color(0xFF94A3B8)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Divider(color = Color(0xFFF1F5F9))
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "RASHI / ZODIAC", fontSize = 8.sp, color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
                    Text(text = babyName.rashi, fontSize = 11.sp, color = Color(0xFF1E293B), fontWeight = FontWeight.Bold)
                }
                Column {
                    Text(text = "NAKSHATRA", fontSize = 8.sp, color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
                    Text(text = babyName.nakshatra, fontSize = 11.sp, color = Color(0xFF1E293B), fontWeight = FontWeight.Bold)
                }
                Column {
                    Text(text = "NUMEROLOGY", fontSize = 8.sp, color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
                    Text(text = "Number ${babyName.numerology}", fontSize = 11.sp, color = Color(0xFF1E293B), fontWeight = FontWeight.Bold)
                }
                Column {
                    Text(text = "PRONUNCIATION", fontSize = 8.sp, color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
                    Text(text = babyName.pronunciation, fontSize = 11.sp, color = Color(0xFFE65100), fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = onAddNote,
                    label = { Text("Add Preference Note", fontSize = 10.sp) },
                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = "Note", modifier = Modifier.size(12.dp)) }
                )
                Box(
                    modifier = Modifier
                        .background(Color(0xFFF3EDF7), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Origin: ${babyName.origin} (${babyName.style})",
                        fontSize = 10.sp,
                        color = Color(0xFF21005D),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

// --- VEDIC AI SCREEN ---

@Composable
fun VedicAIScreen(
    viewModel: NamkaranViewModel,
    onPronounce: (String) -> Unit
) {
    var aiFeatureSelectedSubTab by remember { mutableStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {
        ScrollableTabRow(
            selectedTabIndex = aiFeatureSelectedSubTab,
            containerColor = Color.White,
            contentColor = Color(0xFF6750A4),
            edgePadding = 16.dp,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[aiFeatureSelectedSubTab]),
                    color = Color(0xFF6750A4)
                )
            }
        ) {
            Tab(selected = aiFeatureSelectedSubTab == 0, onClick = { aiFeatureSelectedSubTab = 0 }) {
                Text("AI Generator", modifier = Modifier.padding(12.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Tab(selected = aiFeatureSelectedSubTab == 1, onClick = { aiFeatureSelectedSubTab = 1 }) {
                Text("Sibling Compatibility", modifier = Modifier.padding(12.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Tab(selected = aiFeatureSelectedSubTab == 2, onClick = { aiFeatureSelectedSubTab = 2 }) {
                Text("Unique Modern Mints", modifier = Modifier.padding(12.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Tab(selected = aiFeatureSelectedSubTab == 3, onClick = { aiFeatureSelectedSubTab = 3 }) {
                Text("Vedic Chat (Shastri Ji)", modifier = Modifier.padding(12.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp)
        ) {
            when (aiFeatureSelectedSubTab) {
                0 -> SmartGeneratorSubTab(viewModel = viewModel, onPronounce = onPronounce)
                1 -> SiblingCompatibilitySubTab(viewModel = viewModel, onPronounce = onPronounce)
                2 -> CoinedModernMintsSubTab(viewModel = viewModel, onPronounce = onPronounce)
                3 -> ShastriChatSubTab(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun SmartGeneratorSubTab(
    viewModel: NamkaranViewModel,
    onPronounce: (String) -> Unit
) {
    var gender by remember { mutableStateOf("Boy") }
    var style by remember { mutableStateOf("Modern") }
    var origin by remember { mutableStateOf("Sanskrit") }
    var religion by remember { mutableStateOf("Hindu") }
    var meaning by remember { mutableStateOf("") }
    var letter by remember { mutableStateOf("") }

    val isAILoading by viewModel.isAILoading.collectAsState()
    val aiGeneratedNames by viewModel.aiGeneratedNamesList.collectAsState()
    val aiError by viewModel.aiError.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(text = "Parent Preference Generator", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
            Text(text = "Harness Vedic linguists to curate stunning compliant names.", fontSize = 11.sp, color = Color(0xFF64748B))
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFFF1F5F9))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(text = "Gender Preference", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Boy", "Girl", "Unisex").forEach { item ->
                            val active = gender == item
                            Box(
                                modifier = Modifier
                                    .background(if (active) Color(0xFF6750A4) else Color(0xFFF1F5F9), RoundedCornerShape(8.dp))
                                    .clickable { gender = item }
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                Text(item, color = if (active) Color.White else Color(0xFF1E293B), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(text = "Style Theme", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Modern", "Traditional", "All").forEach { item ->
                            val active = style == item
                            Box(
                                modifier = Modifier
                                    .background(if (active) Color(0xFF6750A4) else Color(0xFFF1F5F9), RoundedCornerShape(8.dp))
                                    .clickable { style = item }
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                Text(item, color = if (active) Color.White else Color(0xFF1E293B), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(text = "Language Origin", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Sanskrit", "Hindi", "Urdu", "Tamil", "Gujarati", "Punjabi", "All").forEach { item ->
                            val active = origin == item
                            Box(
                                modifier = Modifier
                                    .background(if (active) Color(0xFF6750A4) else Color(0xFFF1F5F9), RoundedCornerShape(8.dp))
                                    .clickable { origin = item }
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                Text(item, color = if (active) Color.White else Color(0xFF1E293B), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(text = "Belief System", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Hindu", "Muslim", "Sikh", "Christian", "All").forEach { item ->
                            val active = religion == item
                            Box(
                                modifier = Modifier
                                    .background(if (active) Color(0xFF6750A4) else Color(0xFFF1F5F9), RoundedCornerShape(8.dp))
                                    .clickable { religion = item }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(item, color = if (active) Color.White else Color(0xFF1E293B), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(modifier = Modifier.weight(2f)) {
                            Text(text = "Keyword Meaning", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = meaning,
                                onValueChange = { meaning = it },
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFF6750A4)),
                                placeholder = { Text("Light, River, Wisdom...", fontSize = 12.sp) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Starts With", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = letter,
                                onValueChange = { letter = it.take(1) },
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFF6750A4)),
                                placeholder = { Text("A", fontSize = 12.sp) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { viewModel.runAIGenerator(gender, style, origin, religion, meaning, letter) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("run_ai_generator"),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4)),
                        shape = RoundedCornerShape(12.dp),
                        enabled = !isAILoading
                    ) {
                        if (isAILoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Consulting Vedic Elements...")
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Star, contentDescription = "Spark", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Generate Indian Names via AI", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        if (aiError != null) {
            item {
                Text(
                    text = aiError ?: "",
                    color = Color.Red,
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }
        }

        if (aiGeneratedNames.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Vedic AI Recommendations",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFF1E293B)
                    )
                    Text(
                        text = "Highly Auspicious",
                        fontSize = 10.sp,
                        color = Color(0xFFE65100),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            items(aiGeneratedNames) { item ->
                BabyNameListItemCard(
                    babyName = item,
                    isFavorite = false,
                    onFavoriteToggle = { viewModel.toggleFavorite(item) },
                    onPronounce = { onPronounce(item.name) },
                    onAddNote = {}
                )
            }
        }
    }
}

@Composable
fun SiblingCompatibilitySubTab(
    viewModel: NamkaranViewModel,
    onPronounce: (String) -> Unit
) {
    var elderSiblingName by remember { mutableStateOf("") }
    var elderGender by remember { mutableStateOf("Boy") }
    var babyGender by remember { mutableStateOf("Girl") }
    var style by remember { mutableStateOf("Modern") }
    var origin by remember { mutableStateOf("Sanskrit") }

    val isSiblingLoading by viewModel.isSiblingLoading.collectAsState()
    val siblingCandidates by viewModel.siblingNamesList.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(text = "Sibling Name Matchmaker", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
            Text(text = "Ensure harmonious name syllables and phonetic pairing for your children.", fontSize = 11.sp, color = Color(0xFF64748B))
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFFF1F5F9))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(modifier = Modifier.weight(2f)) {
                            Text(text = "Elder Sibling Name", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = elderSiblingName,
                                onValueChange = { elderSiblingName = it },
                                placeholder = { Text("e.g. Aarav / Meera", fontSize = 12.sp) },
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFF6750A4)),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Elder's Gender", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFF1F5F9), RoundedCornerShape(8.dp))
                                    .clickable { elderGender = if (elderGender == "Boy") "Girl" else "Boy" }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(elderGender, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(text = "Newborn Baby Gender", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("Boy", "Girl").forEach { g ->
                            val active = babyGender == g
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(if (active) Color(0xFF6750A4) else Color(0xFFF1F5F9), RoundedCornerShape(8.dp))
                                    .clickable { babyGender = g }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(g, color = if (active) Color.White else Color(0xFF1E293B), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(text = "Root Origin", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Sanskrit", "Hindi", "Urdu", "Punjabi").forEach { item ->
                            val active = origin == item
                            Box(
                                modifier = Modifier
                                    .background(if (active) Color(0xFF6750A4) else Color(0xFFF1F5F9), RoundedCornerShape(8.dp))
                                    .clickable { origin = item }
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(item, color = if (active) Color.White else Color(0xFF1E293B), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { viewModel.getSiblingMatching(elderSiblingName, elderGender, babyGender, style, origin) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F378B)),
                        shape = RoundedCornerShape(12.dp),
                        enabled = elderSiblingName.trim().isNotEmpty() && !isSiblingLoading
                    ) {
                        if (isSiblingLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                        } else {
                            Text("Find Sibling Matches", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (siblingCandidates.isNotEmpty()) {
            item {
                Text(
                    text = "Auspicious Sibling Matches for $elderSiblingName:",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Color(0xFF1E293B),
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            items(siblingCandidates) { item ->
                BabyNameListItemCard(
                    babyName = item,
                    isFavorite = false,
                    onFavoriteToggle = { viewModel.toggleFavorite(item) },
                    onPronounce = { onPronounce(item.name) },
                    onAddNote = {}
                )
            }
        }
    }
}

@Composable
fun CoinedModernMintsSubTab(
    viewModel: NamkaranViewModel,
    onPronounce: (String) -> Unit
) {
    var themeByParent by remember { mutableStateOf("") }
    var desiredSyllableByParent by remember { mutableStateOf("") }

    val isCoinedLoading by viewModel.isCoinedLoading.collectAsState()
    val coinedNamesList by viewModel.coinedNamesList.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(text = "Vedic Modern Name Coiner", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
            Text(text = "Combine ancient linguistic roots with ultra-modern phonetics.", fontSize = 11.sp, color = Color(0xFF64748B))
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFFF1F5F9))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(text = "Core Concept Theme (e.g., Infinite, Dawn, Brave, Pearl, Ocean)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = themeByParent,
                        onValueChange = { themeByParent = it },
                        placeholder = { Text("e.g. Rays of Dawn, Lotus Spirit...", fontSize = 12.sp) },
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFF6750A4)),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(text = "Desired Sound sound constraint (e.g., An, Vi, Sa, Ia)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = desiredSyllableByParent,
                        onValueChange = { desiredSyllableByParent = it },
                        placeholder = { Text("e.g. Av, An, Ya...", fontSize = 12.sp) },
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFF6750A4)),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { viewModel.getUniqueCoined(themeByParent, desiredSyllableByParent) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4)),
                        shape = RoundedCornerShape(12.dp),
                        enabled = themeByParent.trim().isNotEmpty() && !isCoinedLoading
                    ) {
                        if (isCoinedLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                        } else {
                            Text("Mint Coined Sanskrit Names", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (coinedNamesList.isNotEmpty()) {
            item {
                Text(
                    text = "Newly Minted Modern Names:",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Color(0xFF1E293B)
                )
            }

            items(coinedNamesList) { item ->
                BabyNameListItemCard(
                    babyName = item,
                    isFavorite = false,
                    onFavoriteToggle = { viewModel.toggleFavorite(item) },
                    onPronounce = { onPronounce(item.name) },
                    onAddNote = {}
                )
            }
        }
    }
}

@Composable
fun ShastriChatSubTab(viewModel: NamkaranViewModel) {
    val chatMessages by viewModel.chatMessages.collectAsState()
    val isChatLoading by viewModel.isChatLoading.collectAsState()
    var textInput by remember { mutableStateOf("") }
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 12.dp)
    ) {
        Text(text = "Chat with Shastri Ji", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
        Text(text = "Vedic Astrological advisor on sounds, names, and planetary charts.", fontSize = 10.sp, color = Color(0xFF64748B))

        Spacer(modifier = Modifier.height(8.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .background(Color.White, RoundedCornerShape(20.dp))
                .border(1.dp, Color(0xFFF1F5F9), RoundedCornerShape(20.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            chatMessages.forEach { msg ->
                val isUser = msg.second
                Box(
                    modifier = Modifier
                        .fillMaxWidth(),
                    contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                color = if (isUser) Color(0xFFEADDFF) else Color(0xFFF1F5F9),
                                shape = RoundedCornerShape(
                                    topStart = 16.dp,
                                    topEnd = 16.dp,
                                    bottomStart = if (isUser) 16.dp else 0.dp,
                                    bottomEnd = if (isUser) 0.dp else 16.dp
                                )
                            )
                            .padding(12.dp)
                            .widthIn(max = 280.dp)
                    ) {
                        Text(
                            text = msg.first,
                            fontSize = 12.sp,
                            color = if (isUser) Color(0xFF21005D) else Color(0xFF1E293B)
                        )
                    }
                }
            }

            if (isChatLoading) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                    Row(
                        modifier = Modifier
                            .background(Color(0xFFF1F5F9), RoundedCornerShape(12.dp))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color(0xFF6750A4), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Shastri Ji is analyzing stars...", fontSize = 10.sp, color = Color.Gray)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = textInput,
                onValueChange = { textInput = it },
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp),
                modifier = Modifier
                    .weight(1f)
                    .background(Color.White, RoundedCornerShape(12.dp))
                    .testTag("ai_chat_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF6750A4),
                    unfocusedBorderColor = Color(0xFFE2E8F0)
                ),
                shape = RoundedCornerShape(12.dp),
                placeholder = { Text("Ask about meanings, lucky numbers...", fontSize = 12.sp) }
            )

            FloatingActionButton(
                onClick = {
                    if (textInput.trim().isNotEmpty()) {
                        viewModel.sendMessageToShastri(textInput.trim())
                        textInput = ""
                    }
                },
                containerColor = Color(0xFF6750A4),
                contentColor = Color.White,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("send_chat_button")
            ) {
                Icon(imageVector = Icons.AutoMirrored.Filled.Send, contentDescription = "Send", modifier = Modifier.size(18.dp))
            }
        }
    }
}

// --- HOROSCOPE SCREEN ---

@Composable
fun HoroscopeScreen(viewModel: NamkaranViewModel) {
    val birthDate by viewModel.birthDate.collectAsState()
    val birthTime by viewModel.birthTime.collectAsState()
    val birthPlace by viewModel.birthPlace.collectAsState()
    val horoscopeResult by viewModel.scopeResult.collectAsState()
    val isHoroscopeLoading by viewModel.isHoroscopeLoading.collectAsState()

    var activeProphecyTab by remember { mutableStateOf("daily") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(text = "Kundli & Vedic Horoscope", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
            Text(text = "Calculate astro-charts and find optimal name suggestions.", fontSize = 12.sp, color = Color(0xFF64748B))
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color(0xFFF1F5F9))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "Birth Coordinates", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF1E293B))
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Birth Date", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = birthDate,
                                onValueChange = { viewModel.updateHoroscopeInputs(it, birthTime, birthPlace) },
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                shape = RoundedCornerShape(10.dp),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("birth_date_input")
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "Birth Time (24h)", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = birthTime,
                                onValueChange = { viewModel.updateHoroscopeInputs(birthDate, it, birthPlace) },
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                shape = RoundedCornerShape(10.dp),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("birth_time_input")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(text = "Location Place of Birth", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = birthPlace,
                        onValueChange = { viewModel.updateHoroscopeInputs(birthDate, birthTime, it) },
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("birth_place_input")
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { viewModel.calculateHoroscope() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("calculate_horoscope_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4)),
                        shape = RoundedCornerShape(12.dp),
                        enabled = !isHoroscopeLoading
                    ) {
                        if (isHoroscopeLoading) {
                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Calculating Astro placements...")
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Info, contentDescription = "Calculate", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Generate Vedic Astrology Chart", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        if (horoscopeResult == null && !isHoroscopeLoading) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF3EDF7)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(imageVector = Icons.Default.Info, contentDescription = "Chart", tint = Color(0xFF6750A4), modifier = Modifier.size(44.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Awaiting Birth Coordinates",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color(0xFF6750A4)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Tap generate button above to build digital Vedic chart, lunar mansions, and prediction logs instantly.",
                            fontSize = 11.sp,
                            color = Color(0xFF49454F),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        horoscopeResult?.let { info ->
            item {
                Text(
                    text = "Astro Matrix Analysis",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color(0xFF1E293B)
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AstroFactCard(title = "RASHI (SIGN)", value = info.rashi, desc = "Lord: ${info.rashiLord}", modifier = Modifier.weight(1f))
                    AstroFactCard(title = "NAKSHATRA", value = info.nakshatra, desc = "Star mansion", modifier = Modifier.weight(1f))
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AstroFactCard(title = "NUMEROLOGY", value = "Number ${info.luckyNumber}", desc = "Auspicious root", modifier = Modifier.weight(1f))
                    AstroFactCard(title = "LUCKY LETTERS", value = info.luckyLetters.joinToString(", "), desc = "First syllables", modifier = Modifier.weight(1f))
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AstroFactCard(title = "ELEMENT", value = info.element, desc = "Temperament", modifier = Modifier.weight(1f))
                    AstroFactCard(title = "COLOR MATRIX", value = info.luckyColor, desc = "Refractions", modifier = Modifier.weight(1f))
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White, RoundedCornerShape(24.dp))
                        .border(1.dp, Color(0xFFF1F5F9), RoundedCornerShape(24.dp))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Vedic Rasi Kundli (D1 Chart)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFF1E293B)
                    )
                    Text(
                        text = "Calculated Lagna houses in planetary alignment",
                        fontSize = 9.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    Box(
                        modifier = Modifier
                            .size(240.dp)
                            .drawBehind {
                                val strokeWidth = 3.dp.toPx()
                                val colorMain = Color(0xFF6750A4)
                                val width = size.width
                                val height = size.height

                                drawRect(color = colorMain, style = androidx.compose.ui.graphics.drawscope.Stroke(strokeWidth))

                                drawLine(color = colorMain, start = Offset(0f, 0f), end = Offset(width, height), strokeWidth = strokeWidth)
                                drawLine(color = colorMain, start = Offset(width, 0f), end = Offset(0f, height), strokeWidth = strokeWidth)

                                drawLine(color = colorMain, start = Offset(width / 2, 0f), end = Offset(0f, height / 2), strokeWidth = strokeWidth)
                                drawLine(color = colorMain, start = Offset(0f, height / 2), end = Offset(width / 2, height), strokeWidth = strokeWidth)
                                drawLine(color = colorMain, start = Offset(width / 2, height), end = Offset(width, height / 2), strokeWidth = strokeWidth)
                                drawLine(color = colorMain, start = Offset(width, height / 2), end = Offset(width / 2, 0f), strokeWidth = strokeWidth)
                            }
                    ) {
                        KundliHouseNode(text = "Lagna\n1\nJu", x = 120.dp, y = 60.dp)
                        KundliHouseNode(text = "2\nSa\nKumb", x = 50.dp, y = 30.dp)
                        KundliHouseNode(text = "3\nMeen", x = 30.dp, y = 70.dp)
                        KundliHouseNode(text = "4\nMesha\nMa", x = 60.dp, y = 120.dp)
                        KundliHouseNode(text = "5\nVrisha", x = 30.dp, y = 170.dp)
                        KundliHouseNode(text = "6\nMith", x = 50.dp, y = 210.dp)
                        KundliHouseNode(text = "7\nChandra\n${info.rashi}", x = 120.dp, y = 180.dp)
                        KundliHouseNode(text = "8\nKark", x = 190.dp, y = 210.dp)
                        KundliHouseNode(text = "9\nSimh\nSu", x = 210.dp, y = 170.dp)
                        KundliHouseNode(text = "10\nKanya", x = 180.dp, y = 120.dp)
                        KundliHouseNode(text = "11\nTula", x = 210.dp, y = 70.dp)
                        KundliHouseNode(text = "12\nVrish", x = 190.dp, y = 30.dp)
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White, RoundedCornerShape(24.dp))
                        .border(1.dp, Color(0xFFF1F5F9), RoundedCornerShape(24.dp))
                        .padding(16.dp)
                ) {
                    Text(text = "Astrological Forecast Predictions", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF1E293B))
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "Daily" to "daily",
                            "Weekly" to "weekly",
                            "Annual Outlook" to "yearly",
                            "Family & Marriage" to "marriage",
                            "Career Paths" to "career"
                        ).forEach { pair ->
                            val active = activeProphecyTab == pair.second
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) Color(0xFF6750A4) else Color(0xFFF1F5F9))
                                    .clickable { activeProphecyTab = pair.second }
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = pair.first,
                                    color = if (active) Color.White else Color(0xFF475569),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = info.predictions[activeProphecyTab] ?: "Astronomical properties aligning.",
                        fontSize = 13.sp,
                        color = Color(0xFF334155),
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}

// --- SAVED / SHORTLISTED SCREEN ---

@Composable
fun SavedScreen(
    viewModel: NamkaranViewModel,
    onPronounce: (String) -> Unit
) {
    val favoriteNames by viewModel.favoriteNames.collectAsState()
    val noteEditorActiveFor = remember { mutableStateMapOf<String, Boolean>() }
    val activeNoteInput = remember { mutableStateMapOf<String, String>() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(text = "Saved Shortlist", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
            Text(text = "Your curated selection of auspicious names with notes.", fontSize = 12.sp, color = Color(0xFF64748B))
        }

        if (favoriteNames.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 60.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(imageVector = Icons.Default.Favorite, contentDescription = "Saved Empty", tint = Color.LightGray, modifier = Modifier.size(64.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Your shortlist is empty", color = Color(0xFF475569), fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Touch bookmark icon on any name in the dictionary to add to your favorites panel.",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        } else {
            items(favoriteNames) { nameObj ->
                val isEditing = noteEditorActiveFor[nameObj.name] == true
                Card(
                     modifier = Modifier.fillMaxWidth(),
                     colors = CardDefaults.cardColors(containerColor = Color.White),
                     shape = RoundedCornerShape(20.dp),
                     border = BorderStroke(1.dp, Color(0xFFF1F5F9))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = nameObj.name,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1E293B)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .background(Color(0xFFF3EDF7), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(text = nameObj.gender, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6750A4))
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = nameObj.meaning,
                                    fontSize = 12.sp,
                                    color = Color(0xFF475569)
                                )
                            }

                            Row {
                                IconButton(onClick = { onPronounce(nameObj.name) }) {
                                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "Speaker", tint = Color(0xFF6750A4))
                                }
                                IconButton(onClick = { viewModel.toggleFavorite(nameObj) }) {
                                    Icon(imageVector = Icons.Default.Delete, contentDescription = "Remove", tint = Color(0xFFEF4444))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Divider(color = Color(0xFFF1F5F9))
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Rashi: ${nameObj.rashi} • Star: ${nameObj.nakshatra} • Chaldean No: ${nameObj.numerology}", fontSize = 10.sp, color = Color.Gray)
                            Text(text = "Syllable: ${nameObj.pronunciation}", fontSize = 10.sp, color = Color(0xFFE65100), fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (isEditing) {
                            var textInputVal = activeNoteInput[nameObj.name] ?: ""
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = textInputVal,
                                    onValueChange = { activeNoteInput[nameObj.name] = it },
                                    modifier = Modifier.weight(1f),
                                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp),
                                    placeholder = { Text("Enter family preference notes...") }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                IconButton(onClick = {
                                    viewModel.saveNotes(nameObj.name, textInputVal)
                                    noteEditorActiveFor[nameObj.name] = false
                                }) {
                                    Icon(imageVector = Icons.Default.Check, contentDescription = "Save", tint = Color.Green)
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Preferences: Gentle & Traditional",
                                    fontSize = 11.sp,
                                    color = Color(0xFF6750A4),
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(onClick = {
                                    noteEditorActiveFor[nameObj.name] = true
                                    activeNoteInput[nameObj.name] = ""
                                }) {
                                    Text("Change Detail Note", fontSize = 10.sp, color = Color.Gray)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HomeShortcutCard(
    title: String,
    description: String,
    icon: ImageVector,
    containerColor: Color,
    iconColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = iconColor)
            Text(text = description, fontSize = 10.sp, color = iconColor.copy(alpha = 0.8f))
        }
    }
}

@Composable
fun AstroFactCard(
    title: String,
    value: String,
    desc: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFFF1F5F9))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = title, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8))
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6750A4))
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = desc, fontSize = 10.sp, color = Color(0xFF475569))
        }
    }
}

@Composable
fun BoxScope.KundliHouseNode(
    text: String,
    x: androidx.compose.ui.unit.Dp,
    y: androidx.compose.ui.unit.Dp
) {
    Box(
        modifier = Modifier
            .align(Alignment.TopStart)
            .offset(x = x, y = y)
            .size(50.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1E293B),
            textAlign = TextAlign.Center,
            lineHeight = 11.sp
        )
    }
}

