package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.L
import com.example.core.ThemeMode
import com.example.data.AppConfig
import com.example.data.AppNotification
import com.example.data.FavoriteItem
import com.example.data.ListingCategory
import com.example.data.ServiceListing
import com.example.data.SupportReport
import com.example.data.UserCv
import com.example.data.UserProfile
import com.example.ui.components.DocumentImportHelper
import com.example.ui.components.ListingCard

@Composable
fun SearchScreen(
    lang: AppLanguage,
    allListings: List<ServiceListing>,
    favoriteIds: Set<String>,
    onToggleFavorite: (ServiceListing) -> Unit,
    onSelectListing: (ServiceListing) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ListingCategory?>(null) }
    var selectedDistrict by remember { mutableStateOf("সব জেলা") }
    var sortByTitle by remember { mutableStateOf(false) }

    val filtered = remember(allListings, query, selectedCategory, selectedDistrict, sortByTitle, lang) {
        val base = allListings.filter { item ->
            val matchesCat = selectedCategory == null || item.category == selectedCategory?.name
            val matchesDist = selectedDistrict == "সব জেলা" || item.district.equals(selectedDistrict, ignoreCase = true)
            val q = query.trim().lowercase()
            val matchesQ = q.isEmpty() ||
                item.titleBn.lowercase().contains(q) ||
                item.titleEn.lowercase().contains(q) ||
                item.summaryBn.lowercase().contains(q) ||
                item.subCategory.lowercase().contains(q) ||
                item.district.lowercase().contains(q)
            matchesCat && matchesDist && matchesQ
        }
        if (sortByTitle) base.sortedBy { it.displayTitle(lang) } else base
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = L.pick(lang, "সব সেবায় অনুসন্ধান", "Global Search"),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text(L.pick(lang, "শিরোনাম, জেলা বা বিভাগ লিখুন...", "Type keyword, district or category...")) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_search_input")
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text(L.pick(lang, "সব বিভাগ", "All")) }
                )
            }
            items(ListingCategory.entries) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                    label = { Text(cat.label(lang)) }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = L.pick(lang, "ফলাফল: ${filtered.size} টি", "Results: ${filtered.size}"),
                style = MaterialTheme.typography.labelLarge
            )
            FilterChip(
                selected = sortByTitle,
                onClick = { sortByTitle = !sortByTitle },
                label = { Text(if (sortByTitle) L.pick(lang, "নাম অনুযায়ী", "A-Z") else L.pick(lang, "সাম্প্রতিক", "Newest")) }
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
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
            items(filtered, key = { it.id }) { listing ->
                ListingCard(
                    listing = listing,
                    lang = lang,
                    isFavorite = listing.id in favoriteIds,
                    onToggleFavorite = { onToggleFavorite(listing) },
                    onClick = { onSelectListing(listing) }
                )
            }
        }
    }
}

@Composable
fun ProfileAndMoreScreen(
    lang: AppLanguage,
    themeMode: ThemeMode,
    userEmail: String,
    userProfile: UserProfile?,
    appConfig: AppConfig,
    favorites: List<FavoriteItem>,
    savedCvs: List<UserCv>,
    notifications: List<AppNotification>,
    myReports: List<SupportReport>,
    allListings: List<ServiceListing>,
    isAdmin: Boolean,
    initialSubTab: String?,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onUpdateProfile: (String, String, String, String) -> Unit,
    onSubmitReport: (String, String) -> Unit,
    onOpenListing: (ServiceListing) -> Unit,
    onOpenAdminPanel: () -> Unit,
    onSignOut: () -> Unit
) {
    var activeModal by remember(initialSubTab) { mutableStateOf(initialSubTab) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // User Header Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(54.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = userProfile?.displayName?.ifBlank { "নাগরিক ব্যবহারকারী" } ?: "নাগরিক ব্যবহারকারী",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = userEmail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                    Text(
                        text = "${userProfile?.district ?: "ঢাকা"}, ${userProfile?.division ?: "ঢাকা"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        // Admin Entry — STRICTLY hidden from ordinary users
        if (isAdmin) {
            Button(
                onClick = onOpenAdminPanel,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("profile_open_admin_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.AdminPanelSettings, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(L.pick(lang, "প্রাইভেট অ্যাডমিন প্যানেল খুলুন", "Open Private Admin Panel"))
            }
        }

        // Language & Theme Quick Toggles
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onToggleLanguage,
                modifier = Modifier
                    .weight(1f)
                    .testTag("profile_lang_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (lang == AppLanguage.BENGALI) "বাংলা → EN" else "EN → বাংলা")
            }
            OutlinedButton(
                onClick = onToggleTheme,
                modifier = Modifier
                    .weight(1f)
                    .testTag("profile_theme_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.DarkMode, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(themeMode.name)
            }
        }

        // Menu items
        ProfileMenuRow(Icons.Default.Person, L.pick(lang, "প্রোফাইল সম্পাদনা", "Edit Profile")) { activeModal = "PROFILE" }
        ProfileMenuRow(Icons.Default.Bookmark, L.pick(lang, "সংরক্ষিত আইটেম (${favorites.size})", "Saved Items (${favorites.size})")) { activeModal = "FAVORITES" }
        ProfileMenuRow(Icons.Default.Description, L.pick(lang, "আমার সংরক্ষিত সিভি (${savedCvs.size})", "Saved CVs (${savedCvs.size})")) { activeModal = "CVS" }
        ProfileMenuRow(Icons.Default.Notifications, L.pick(lang, "নোটিফিকেশন (${notifications.size})", "Notifications (${notifications.size})")) { activeModal = "NOTIFICATIONS" }
        ProfileMenuRow(Icons.Default.SupportAgent, L.pick(lang, "যোগাযোগ ও সহায়তা", "Contact & Support")) { activeModal = "SUPPORT" }
        ProfileMenuRow(Icons.Default.Info, L.pick(lang, "আমাদের সম্পর্কে ও প্রতিষ্ঠাতা", "About Us & Founder")) { activeModal = "ABOUT" }
        ProfileMenuRow(Icons.Default.Policy, L.pick(lang, "গোপনীয়তা নীতি ও শর্তাবলী", "Privacy Policy & Terms")) { activeModal = "PRIVACY" }

        Spacer(modifier = Modifier.height(6.dp))
        OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("sign_out_button"),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(L.pick(lang, "লগ আউট করুন", "Sign Out"))
        }
    }

    // Modal dialogs for each sub-section
    when (activeModal) {
        "PROFILE" -> {
            var name by remember { mutableStateOf(userProfile?.displayName ?: "") }
            var phone by remember { mutableStateOf(userProfile?.phone ?: "") }
            var district by remember { mutableStateOf(userProfile?.district ?: "ঢাকা") }
            var division by remember { mutableStateOf(userProfile?.division ?: "ঢাকা") }
            AlertDialog(
                onDismissRequest = { activeModal = null },
                title = { Text(L.pick(lang, "প্রোফাইল হালনাগাদ", "Edit Profile")) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(L.pick(lang, "নাম", "Name")) })
                        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(L.pick(lang, "ফোন নম্বর", "Phone")) })
                        OutlinedTextField(value = district, onValueChange = { district = it }, label = { Text(L.pick(lang, "জেলা", "District")) })
                        OutlinedTextField(value = division, onValueChange = { division = it }, label = { Text(L.pick(lang, "বিভাগ", "Division")) })
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        onUpdateProfile(name, phone, district, division)
                        activeModal = null
                    }) { Text(L.pick(lang, "সংরক্ষণ", "Save")) }
                },
                dismissButton = {
                    TextButton(onClick = { activeModal = null }) { Text(L.pick(lang, "বাতিল", "Cancel")) }
                }
            )
        }
        "FAVORITES" -> {
            AlertDialog(
                onDismissRequest = { activeModal = null },
                title = { Text(L.pick(lang, "সংরক্ষিত তালিকা", "Saved Items")) },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (favorites.isEmpty()) {
                            Text(L.pick(lang, "এখনো কোনো আইটেম সংরক্ষণ করা হয়নি।", "No saved items yet."))
                        } else {
                            favorites.forEach { fav ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            allListings.firstOrNull { it.id == fav.listingId }?.let {
                                                activeModal = null
                                                onOpenListing(it)
                                            }
                                        }
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(L.pick(lang, fav.titleBn, fav.titleEn), fontWeight = FontWeight.Bold)
                                        Text("${fav.category} • ${fav.district}", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { activeModal = null }) { Text(L.pick(lang, "বন্ধ করুন", "Close")) } }
            )
        }
        "CVS" -> {
            AlertDialog(
                onDismissRequest = { activeModal = null },
                title = { Text(L.pick(lang, "সংরক্ষিত সিভি", "Saved CVs")) },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (savedCvs.isEmpty()) {
                            Text(L.pick(lang, "চাকরি ও ক্যারিয়ার -> AI সিভি বিল্ডার থেকে সিভি তৈরি করুন।", "Create a CV from Jobs -> AI CV Builder."))
                        } else {
                            savedCvs.forEach { cv ->
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("${cv.fullName} (${cv.targetRole})", fontWeight = FontWeight.Bold)
                                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                        Text(cv.generatedCv, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { activeModal = null }) { Text(L.pick(lang, "বন্ধ করুন", "Close")) } }
            )
        }
        "NOTIFICATIONS" -> {
            AlertDialog(
                onDismissRequest = { activeModal = null },
                title = { Text(L.pick(lang, "নোটিফিকেশন", "Notifications")) },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (notifications.isEmpty()) {
                            Text(L.pick(lang, "নতুন কোনো নোটিফিকেশন নেই।", "No new notifications."))
                        } else {
                            notifications.forEach { n ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(L.pick(lang, n.titleBn, n.titleEn), fontWeight = FontWeight.Bold)
                                        Text(L.pick(lang, n.bodyBn, n.bodyEn.ifBlank { n.bodyBn }), style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { activeModal = null }) { Text(L.pick(lang, "বন্ধ করুন", "Close")) } }
            )
        }
        "SUPPORT" -> {
            var subject by remember { mutableStateOf("") }
            var msg by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { activeModal = null },
                title = { Text(L.pick(lang, "যোগাযোগ ও সহায়তা", "Contact & Support")) },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text(L.pick(lang, "বিষয়", "Subject")) })
                        OutlinedTextField(value = msg, onValueChange = { msg = it }, label = { Text(L.pick(lang, "বিস্তারিত বার্তা", "Message")) }, minLines = 3)
                        if (myReports.isNotEmpty()) {
                            HorizontalDivider()
                            Text(L.pick(lang, "পূর্বের অনুরোধ:", "Previous Tickets:"), fontWeight = FontWeight.Bold)
                            myReports.take(3).forEach { r ->
                                Text("• ${r.subject} [${r.status}]", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onSubmitReport(subject, msg)
                            activeModal = null
                        },
                        enabled = subject.isNotBlank() && msg.isNotBlank()
                    ) { Text(L.pick(lang, "পাঠান", "Submit")) }
                },
                dismissButton = {
                    TextButton(onClick = { activeModal = null }) { Text(L.pick(lang, "বাতিল", "Cancel")) }
                }
            )
        }
        "ABOUT" -> {
            val founderBitmap = remember(appConfig.founderPhotoBase64) {
                DocumentImportHelper.decodeBase64ToBitmap(appConfig.founderPhotoBase64)
            }
            AlertDialog(
                onDismissRequest = { activeModal = null },
                title = { Text(L.pick(lang, "আমাদের সম্পর্কে ও প্রতিষ্ঠাতা", "About Us & Founder")) },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (founderBitmap != null) {
                            Image(
                                bitmap = founderBitmap.asImageBitmap(),
                                contentDescription = appConfig.founderName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.img_founder_avatar),
                                contentDescription = appConfig.founderName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(CircleShape)
                            )
                        }
                        Text(appConfig.founderName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            appConfig.founderRoleBn.ifBlank { "প্রতিষ্ঠাতা ও নির্মাতা, জনসাথী BD" },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "\"${appConfig.taglineBn}\"",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        Text(
                            text = L.pick(lang, appConfig.founderBioBn, appConfig.founderBioEn.ifBlank { appConfig.founderBioBn }),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "App Version: ${appConfig.appVersion}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = { TextButton(onClick = { activeModal = null }) { Text(L.pick(lang, "বন্ধ করুন", "Close")) } }
            )
        }
        "PRIVACY" -> {
            AlertDialog(
                onDismissRequest = { activeModal = null },
                title = { Text(L.pick(lang, "গোপনীয়তা নীতি ও শর্তাবলী", "Privacy Policy & Terms")) },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            L.pick(
                                lang,
                                "১. জনসাথী BD Google Sign-In ও Firebase নিরাপত্তা নিয়মাবলি ব্যবহার করে আপনার ব্যক্তিগত তথ্য (নাম, জেলা, সংরক্ষিত তালিকা ও সিভি) কেবল আপনার অ্যাকাউন্টেই সীমাবদ্ধ রাখে।\n\n২. Gemini AI-এর সব কল নিরাপদ সার্ভার-সাইড App Check প্রত্যয়নের মাধ্যমে পরিচালিত হয়।\n\n৩. নমুনা (Sample) হিসেবে চিহ্নিত তথ্য কেবল অ্যাপের কাঠামো প্রদর্শনের জন্য; প্রকৃত সরকারি/বেসরকারি সিদ্ধান্তের আগে মূল উৎস যাচাই করুন।",
                                "1. Jonosathi BD uses Google Sign-In and strict Firebase Firestore security rules so your profile, favorites, and CVs remain private to your account.\n\n2. All Gemini AI calls are protected via Firebase AI Logic and App Check.\n\n3. Records labeled Sample are demonstration templates; always verify official circulars before applying."
                            ),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                },
                confirmButton = { TextButton(onClick = { activeModal = null }) { Text(L.pick(lang, "বুঝেছি", "Understood")) } }
            )
        }
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(12.dp))
            Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        }
    }
}
