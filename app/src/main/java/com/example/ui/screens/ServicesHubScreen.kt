package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.L
import com.example.data.ListingCategory
import com.example.data.ServiceListing
import com.example.data.UserCv
import com.example.ui.components.ListingCard
import com.example.ui.components.dialPhone
import com.example.ui.components.openGoogleMaps
import com.example.viewmodel.AiTaskState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServicesHubScreen(
    category: ListingCategory,
    lang: AppLanguage,
    allListings: List<ServiceListing>,
    favoriteIds: Set<String>,
    savedCvs: List<UserCv>,
    aiToolState: AiTaskState,
    defaultName: String,
    defaultEmail: String,
    defaultDistrict: String,
    onBack: () -> Unit,
    onToggleFavorite: (ServiceListing) -> Unit,
    onSelectListing: (ServiceListing) -> Unit,
    onGenerateCv: (String, String, String, String, String, String, String, String) -> Unit,
    onGenerateInterviewPrep: (String, String) -> Unit,
    onGenerateStudyHelp: (String, String) -> Unit,
    onResetAiTool: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedDistrict by remember { mutableStateOf("সব জেলা") }
    var activeTab by remember(category) { mutableIntStateOf(0) }

    val categoryListings = remember(allListings, category, selectedDistrict) {
        allListings.filter { it.category == category.name }
            .filter { selectedDistrict == "সব জেলা" || it.district.equals(selectedDistrict, ignoreCase = true) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(category.label(lang), fontWeight = FontWeight.Bold)
                    Text(
                        category.subtitle(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("hub_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = L.pick(lang, "ফিরে যান", "Back")
                    )
                }
            }
        )

        val tabs: List<String> = when (category) {
            ListingCategory.JOB -> listOf(
                L.pick(lang, "চাকরির তালিকা", "Listings"),
                L.pick(lang, "AI সিভি বিল্ডার", "AI CV Builder"),
                L.pick(lang, "ইন্টারভিউ প্রস্তুতি", "Interview Prep")
            )
            ListingCategory.HEALTH -> listOf(
                L.pick(lang, "স্বাস্থ্য তালিকা", "Directory"),
                L.pick(lang, "জরুরি সেবা ও শিক্ষা", "Emergency & Guide")
            )
            ListingCategory.EDUCATION -> listOf(
                L.pick(lang, "নোটস ও রিসোর্স", "Notes & Resources"),
                L.pick(lang, "AI স্টাডি সহায়ক", "AI Study Aid")
            )
            ListingCategory.LOCATION -> listOf(
                L.pick(lang, "স্থান ও পর্যটন", "Places & Spots"),
                L.pick(lang, "কাছাকাছি গুগল ম্যাপ", "Nearby Maps")
            )
            else -> emptyList()
        }

        if (tabs.isNotEmpty()) {
            TabRow(selectedTabIndex = activeTab) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = activeTab == idx,
                        onClick = {
                            activeTab = idx
                            onResetAiTool()
                        },
                        text = { Text(label, maxLines = 1) }
                    )
                }
            }
        }

        when {
            category == ListingCategory.JOB && activeTab == 1 -> {
                CvBuilderView(
                    lang = lang,
                    defaultName = defaultName,
                    defaultEmail = defaultEmail,
                    defaultDistrict = defaultDistrict,
                    savedCvs = savedCvs,
                    aiToolState = aiToolState,
                    onGenerateCv = onGenerateCv
                )
            }
            category == ListingCategory.JOB && activeTab == 2 -> {
                InterviewPrepView(
                    lang = lang,
                    aiToolState = aiToolState,
                    onGeneratePrep = onGenerateInterviewPrep
                )
            }
            category == ListingCategory.HEALTH && activeTab == 1 -> {
                HealthEmergencyGuideView(lang = lang)
            }
            category == ListingCategory.EDUCATION && activeTab == 1 -> {
                EducationAiView(
                    lang = lang,
                    aiToolState = aiToolState,
                    onGenerateStudyHelp = onGenerateStudyHelp
                )
            }
            category == ListingCategory.LOCATION && activeTab == 1 -> {
                NearbyGoogleMapsView(lang = lang)
            }
            else -> {
                // Standard District-Filtered Listings Browser
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(L.bangladeshDistricts) { (bn, en) ->
                        FilterChip(
                            selected = selectedDistrict == bn,
                            onClick = { selectedDistrict = bn },
                            label = { Text(L.pick(lang, bn, en)) }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (categoryListings.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Text(
                                    text = L.pick(
                                        lang,
                                        "এই বিভাগে ও জেলায় কোনো প্রকাশিত তথ্য পাওয়া যায়নি।",
                                        "No published listings found for this category and district."
                                    ),
                                    modifier = Modifier.padding(18.dp),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    } else {
                        items(categoryListings, key = { it.id }) { item ->
                            ListingCard(
                                listing = item,
                                lang = lang,
                                isFavorite = item.id in favoriteIds,
                                onToggleFavorite = { onToggleFavorite(item) },
                                onClick = { onSelectListing(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CvBuilderView(
    lang: AppLanguage,
    defaultName: String,
    defaultEmail: String,
    defaultDistrict: String,
    savedCvs: List<UserCv>,
    aiToolState: AiTaskState,
    onGenerateCv: (String, String, String, String, String, String, String, String) -> Unit
) {
    var fullName by remember { mutableStateOf(defaultName) }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf(defaultEmail) }
    var district by remember { mutableStateOf(defaultDistrict) }
    var targetRole by remember { mutableStateOf("") }
    var education by remember { mutableStateOf("") }
    var experience by remember { mutableStateOf("") }
    var skills by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = L.pick(lang, "Gemini AI দিয়ে স্মার্ট সিভি তৈরি করুন", "Build a Smart CV with Gemini AI"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text(L.pick(lang, "পূর্ণ নাম *", "Full Name *")) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = targetRole, onValueChange = { targetRole = it }, label = { Text(L.pick(lang, "কাঙ্ক্ষিত পদ *", "Target Job Role *")) }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(L.pick(lang, "ফোন", "Phone")) }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = district, onValueChange = { district = it }, label = { Text(L.pick(lang, "জেলা", "District")) }, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(value = education, onValueChange = { education = it }, label = { Text(L.pick(lang, "শিক্ষাগত যোগ্যতা", "Education")) }, minLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = experience, onValueChange = { experience = it }, label = { Text(L.pick(lang, "কাজের অভিজ্ঞতা (যদি থাকে)", "Experience")) }, minLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = skills, onValueChange = { skills = it }, label = { Text(L.pick(lang, "দক্ষতা (Skills)", "Skills")) }, modifier = Modifier.fillMaxWidth())

        Button(
            onClick = { onGenerateCv(fullName, phone, email, district, education, experience, skills, targetRole) },
            enabled = fullName.isNotBlank() && targetRole.isNotBlank() && aiToolState !is AiTaskState.Loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(L.pick(lang, "AI সিভি তৈরি ও সংরক্ষণ করুন", "Generate & Save CV"))
        }

        when (aiToolState) {
            is AiTaskState.Loading -> CircularProgressIndicator()
            is AiTaskState.Success -> {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Text(aiToolState.text, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                }
            }
            is AiTaskState.Error -> Text(aiToolState.message, color = MaterialTheme.colorScheme.error)
            else -> {}
        }

        if (savedCvs.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = L.pick(lang, "সংরক্ষিত সিভি (${savedCvs.size})", "Saved CVs (${savedCvs.size})"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            savedCvs.forEach { cv ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${cv.fullName} — ${cv.targetRole}", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(cv.generatedCv, style = MaterialTheme.typography.bodySmall, maxLines = 6)
                    }
                }
            }
        }
    }
}

@Composable
private fun InterviewPrepView(
    lang: AppLanguage,
    aiToolState: AiTaskState,
    onGeneratePrep: (String, String) -> Unit
) {
    var jobTitle by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = L.pick(lang, "Gemini AI ভাইভা ও ইন্টারভিউ প্রস্তুতি", "Gemini AI Interview Preparation"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        OutlinedTextField(
            value = jobTitle,
            onValueChange = { jobTitle = it },
            label = { Text(L.pick(lang, "পদের নাম (যেমন: ব্যাংক অফিসার, প্রাইমারি শিক্ষক)", "Job Title")) },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = details,
            onValueChange = { details = it },
            label = { Text(L.pick(lang, "যোগ্যতা বা বিষয়বস্তু", "Eligibility or Subjects")) },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = { onGeneratePrep(jobTitle, details) },
            enabled = jobTitle.isNotBlank() && aiToolState !is AiTaskState.Loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Work, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(L.pick(lang, "প্রশ্নোত্তর ও গাইড তৈরি করুন", "Generate Interview Guide"))
        }

        when (aiToolState) {
            is AiTaskState.Loading -> CircularProgressIndicator()
            is AiTaskState.Success -> {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Text(aiToolState.text, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                }
            }
            is AiTaskState.Error -> Text(aiToolState.message, color = MaterialTheme.colorScheme.error)
            else -> {}
        }
    }
}

@Composable
private fun HealthEmergencyGuideView(lang: AppLanguage) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = L.pick(lang, "বাংলাদেশের জাতীয় জরুরি স্বাস্থ্য হেল্পলাইন", "Bangladesh National Emergency Helplines"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        listOf(
            Triple("999", L.pick(lang, "জাতীয় জরুরি সেবা (পুলিশ, ফায়ার, অ্যাম্বুলেন্স)", "National Emergency (Police, Fire, Ambulance)"), true),
            Triple("16263", L.pick(lang, "স্বাস্থ্য বাতায়ন (২৪/৭ সরকারি ডাক্তার পরামর্শ)", "Shastho Batayon (24/7 Govt Health Helpline)"), false),
            Triple("109", L.pick(lang, "নারী ও শিশু নির্যাতন প্রতিরোধ হেল্পলাইন", "Women & Children Helpline"), false)
        ).forEach { (num, desc, urgent) ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (urgent) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(num, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(desc, style = MaterialTheme.typography.bodySmall)
                    }
                    Button(
                        onClick = { dialPhone(context, num) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(L.pick(lang, "কল", "Call"))
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocalHospital, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(L.pick(lang, "স্বাস্থ্য সচেতনতা টিপস", "Health Awareness Tips"), fontWeight = FontWeight.Bold)
                }
                Text(
                    L.pick(
                        lang,
                        "• ডেঙ্গু প্রতিরোধে ঘরের আশেপাশে জমা পানি পরিষ্কার রাখুন এবং মশারি ব্যবহার করুন।\n• বিশুদ্ধ পানি পান করুন ও নিয়মিত হাত ধোয়ার অভ্যাস গড়ুন।\n• যেকোনো গুরুতর লক্ষণে দ্রুত নিকটস্থ সরকারি হাসপাতাল বা ১৬২৬৩-তে যোগাযোগ করুন।",
                        "• Clear stagnant water around home to prevent dengue and use mosquito nets.\n• Drink safe water and wash hands regularly.\n• Contact your nearest govt hospital or 16263 immediately for serious symptoms."
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
private fun EducationAiView(
    lang: AppLanguage,
    aiToolState: AiTaskState,
    onGenerateStudyHelp: (String, String) -> Unit
) {
    var topic by remember { mutableStateOf("") }
    var level by remember { mutableStateOf("HSC / বিসিএস") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = L.pick(lang, "Gemini AI স্টাডি ও পরীক্ষার প্রস্তুতি", "Gemini AI Study & Exam Assistant"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        OutlinedTextField(
            value = topic,
            onValueChange = { topic = it },
            label = { Text(L.pick(lang, "বিষয় বা অধ্যায় (যেমন: বাংলাদেশের সংবিধান, সালোকসংশ্লেষণ)", "Topic or Chapter")) },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = level,
            onValueChange = { level = it },
            label = { Text(L.pick(lang, "শ্রেণি / পরীক্ষা (SSC, HSC, BCS, Admission)", "Level / Exam")) },
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = { onGenerateStudyHelp(topic, level) },
            enabled = topic.isNotBlank() && aiToolState !is AiTaskState.Loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.School, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(L.pick(lang, "নোটস ও MCQ অনুশীলন তৈরি করুন", "Generate Notes & Practice Quiz"))
        }

        when (aiToolState) {
            is AiTaskState.Loading -> CircularProgressIndicator()
            is AiTaskState.Success -> {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Text(aiToolState.text, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                }
            }
            is AiTaskState.Error -> Text(aiToolState.message, color = MaterialTheme.colorScheme.error)
            else -> {}
        }
    }
}

@Composable
private fun NearbyGoogleMapsView(lang: AppLanguage) {
    val context = LocalContext.current
    var customPlace by remember { mutableStateOf("") }

    val quickPlaces = listOf(
        L.pick(lang, "কাছাকাছি হাসপাতাল", "Nearby Hospitals") to "hospital near me",
        L.pick(lang, "কাছাকাছি ফার্মেসি", "Nearby Pharmacy") to "pharmacy near me",
        L.pick(lang, "স্কুল ও কলেজ", "Schools & Colleges") to "school college near me",
        L.pick(lang, "কাছাকাছি বাজার", "Local Markets") to "bazar market near me",
        L.pick(lang, "পুলিশ স্টেশন / থানা", "Police Station") to "police station near me",
        L.pick(lang, "পর্যটন কেন্দ্র বাংলাদেশ", "Tourist Places Bangladesh") to "tourist attractions in Bangladesh"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = L.pick(lang, "Google Maps-এ কাছাকাছি স্থান খুঁজুন", "Explore Nearby Places on Google Maps"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = customPlace,
                onValueChange = { customPlace = it },
                label = { Text(L.pick(lang, "যেকোনো স্থান বা ঠিকানা লিখুন", "Enter place or address")) },
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = { openGoogleMaps(context, customPlace) },
                enabled = customPlace.isNotBlank()
            ) {
                Icon(Icons.Default.Map, contentDescription = null)
            }
        }

        quickPlaces.forEach { (label, query) ->
            OutlinedButton(
                onClick = { openGoogleMaps(context, query) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(label, modifier = Modifier.weight(1f))
            }
        }
    }
}
