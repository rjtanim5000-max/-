package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.L
import com.example.data.AdminRole
import com.example.data.AppConfig
import com.example.data.AuditLog
import com.example.data.HomeBanner
import com.example.data.ImportBatch
import com.example.data.ImportPreviewResult
import com.example.data.ImportedCandidateRecord
import com.example.data.ListingCategory
import com.example.data.ListingStatus
import com.example.data.ListingVersion
import com.example.data.ServiceListing
import com.example.data.SupportReport
import com.example.ui.components.DocumentImportHelper
import com.example.viewmodel.ImportUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    lang: AppLanguage,
    allListings: List<ServiceListing>,
    allBanners: List<HomeBanner>,
    allReports: List<SupportReport>,
    importBatches: List<ImportBatch>,
    auditLogs: List<AuditLog>,
    adminRoles: List<AdminRole>,
    listingVersions: List<ListingVersion>,
    appConfig: AppConfig,
    importState: ImportUiState,
    onBack: () -> Unit,
    onSeedSampleData: () -> Unit,
    onSaveListing: (ServiceListing) -> Unit,
    onDeleteListing: (String) -> Unit,
    onLoadVersions: (String) -> Unit,
    onRollbackVersion: (ServiceListing, ListingVersion) -> Unit,
    onSaveBanner: (HomeBanner) -> Unit,
    onDeleteBanner: (String) -> Unit,
    onSendNotification: (String, String, String, String, String) -> Unit,
    onSaveConfig: (AppConfig) -> Unit,
    onResolveReport: (String) -> Unit,
    onAddAdminRole: (String, String, String, String) -> Unit,
    onAnalyzeImportFile: (String, String, String, android.graphics.Bitmap?) -> Unit,
    onApproveImport: (ImportPreviewResult, List<ImportedCandidateRecord>) -> Unit,
    onRejectImport: (ImportPreviewResult) -> Unit,
    onExportBackupJson: () -> String,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        L.pick(lang, "ড্যাশবোর্ড", "Dashboard"),
        L.pick(lang, "কনটেন্ট", "Content"),
        L.pick(lang, "AI আমদানি", "AI Import"),
        L.pick(lang, "ব্যানার ও নোটিশ", "Banners & Push"),
        L.pick(lang, "প্রতিষ্ঠাতা ও সেটিংস", "Founder & Config"),
        L.pick(lang, "রিপোর্ট ও লগ", "Reports & Logs")
    )

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    L.pick(lang, "প্রাইভেট অ্যাডমিন প্যানেল", "Private Admin Panel"),
                    fontWeight = FontWeight.Bold
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("admin_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = L.pick(lang, "ফিরে যান", "Back"))
                }
            }
        )

        ScrollableTabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title) }
                )
            }
        }

        when (selectedTab) {
            0 -> AdminDashboardTab(
                lang = lang,
                allListings = allListings,
                allBanners = allBanners,
                allReports = allReports,
                importBatches = importBatches,
                auditLogs = auditLogs,
                onSeedSampleData = onSeedSampleData,
                onExportBackupJson = onExportBackupJson,
                onShowMessage = onShowMessage
            )
            1 -> AdminContentTab(
                lang = lang,
                allListings = allListings,
                listingVersions = listingVersions,
                onSaveListing = onSaveListing,
                onDeleteListing = onDeleteListing,
                onLoadVersions = onLoadVersions,
                onRollbackVersion = onRollbackVersion
            )
            2 -> AdminAiImportTab(
                lang = lang,
                importState = importState,
                importBatches = importBatches,
                onAnalyzeFile = onAnalyzeImportFile,
                onApproveImport = onApproveImport,
                onRejectImport = onRejectImport
            )
            3 -> AdminBannersAndNotificationsTab(
                lang = lang,
                banners = allBanners,
                onSaveBanner = onSaveBanner,
                onDeleteBanner = onDeleteBanner,
                onSendNotification = onSendNotification
            )
            4 -> AdminConfigAndFounderTab(
                lang = lang,
                appConfig = appConfig,
                adminRoles = adminRoles,
                onSaveConfig = onSaveConfig,
                onAddAdminRole = onAddAdminRole
            )
            5 -> AdminReportsAndLogsTab(
                lang = lang,
                reports = allReports,
                auditLogs = auditLogs,
                onResolveReport = onResolveReport
            )
        }
    }
}

@Composable
private fun AdminDashboardTab(
    lang: AppLanguage,
    allListings: List<ServiceListing>,
    allBanners: List<HomeBanner>,
    allReports: List<SupportReport>,
    importBatches: List<ImportBatch>,
    auditLogs: List<AuditLog>,
    onSeedSampleData: () -> Unit,
    onExportBackupJson: () -> String,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var backupPreview by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            L.pick(lang, "প্ল্যাটফর্ম পরিসংখ্যান", "Platform Statistics"),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(L.pick(lang, "প্রকাশিত", "Published"), "${allListings.count { it.status == ListingStatus.PUBLISHED.name }}", Modifier.weight(1f))
            StatCard(L.pick(lang, "খসড়া", "Drafts"), "${allListings.count { it.status == ListingStatus.DRAFT.name }}", Modifier.weight(1f))
            StatCard(L.pick(lang, "ব্যানার", "Banners"), "${allBanners.size}", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(L.pick(lang, "খোলা রিপোর্ট", "Open Reports"), "${allReports.count { it.status == "OPEN" }}", Modifier.weight(1f))
            StatCard(L.pick(lang, "AI আমদানি", "AI Imports"), "${importBatches.size}", Modifier.weight(1f))
            StatCard(L.pick(lang, "অডিট লগ", "Audit Logs"), "${auditLogs.size}", Modifier.weight(1f))
        }

        Button(
            onClick = onSeedSampleData,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_seed_sample_button")
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(L.pick(lang, "চিহ্নিত নমুনা ডেটা যোগ করুন (Seed Sample)", "Seed Labeled Sample Records"))
        }

        OutlinedButton(
            onClick = {
                val json = onExportBackupJson()
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("JonosathiBackup", json))
                backupPreview = json
                onShowMessage(L.pick(lang, "JSON ব্যাকআপ ক্লিপবোর্ডে কপি হয়েছে", "JSON backup copied to clipboard"))
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Backup, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(L.pick(lang, "ব্যাকআপ JSON তৈরি ও কপি করুন", "Export & Copy JSON Backup"))
        }

        backupPreview?.let { json ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Text(json.take(1600), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun AdminContentTab(
    lang: AppLanguage,
    allListings: List<ServiceListing>,
    listingVersions: List<ListingVersion>,
    onSaveListing: (ServiceListing) -> Unit,
    onDeleteListing: (String) -> Unit,
    onLoadVersions: (String) -> Unit,
    onRollbackVersion: (ServiceListing, ListingVersion) -> Unit
) {
    var editingListing by remember { mutableStateOf<ServiceListing?>(null) }
    var previewListing by remember { mutableStateOf<ServiceListing?>(null) }
    var versionTarget by remember { mutableStateOf<ServiceListing?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(L.pick(lang, "মোট তালিকা: ${allListings.size}", "Listings: ${allListings.size}"), fontWeight = FontWeight.Bold)
            Button(onClick = { editingListing = ServiceListing() }) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(L.pick(lang, "নতুন যোগ করুন", "Add New"))
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(allListings, key = { it.id }) { item ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${item.category} • ${item.status} (v${item.version})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Row {
                                IconButton(onClick = {
                                    versionTarget = item
                                    onLoadVersions(item.id)
                                }) { Icon(Icons.Default.History, contentDescription = "Versions") }
                                IconButton(onClick = { editingListing = item }) { Icon(Icons.Default.Edit, contentDescription = "Edit") }
                                IconButton(onClick = { onDeleteListing(item.id) }) { Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error) }
                            }
                        }
                        Text(item.displayTitle(lang), fontWeight = FontWeight.Bold)
                        Text(item.district, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    editingListing?.let { current ->
        var category by remember(current) { mutableStateOf(ListingCategory.safeParse(current.category)) }
        var subCategory by remember(current) { mutableStateOf(current.subCategory) }
        var titleBn by remember(current) { mutableStateOf(current.titleBn) }
        var titleEn by remember(current) { mutableStateOf(current.titleEn) }
        var summaryBn by remember(current) { mutableStateOf(current.summaryBn) }
        var district by remember(current) { mutableStateOf(current.district.ifBlank { "ঢাকা" }) }
        var phone by remember(current) { mutableStateOf(current.contactPhone) }
        var address by remember(current) { mutableStateOf(current.address) }
        var details by remember(current) { mutableStateOf(current.eligibilityOrDetails) }
        var priceOrSalary by remember(current) { mutableStateOf(current.priceOrSalary) }
        var status by remember(current) { mutableStateOf(ListingStatus.safeParse(current.status)) }
        var featured by remember(current) { mutableStateOf(current.featured) }
        var sampleRecord by remember(current) { mutableStateOf(current.sampleRecord) }

        AlertDialog(
            onDismissRequest = { editingListing = null },
            title = { Text(if (current.id.isBlank()) L.pick(lang, "নতুন সেবা যোগ", "Create Listing") else L.pick(lang, "সম্পাদনা", "Edit Listing")) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ListingCategory.entries) { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label(lang)) })
                        }
                    }
                    OutlinedTextField(value = subCategory, onValueChange = { subCategory = it }, label = { Text("Sub-category") })
                    OutlinedTextField(value = titleBn, onValueChange = { titleBn = it }, label = { Text("Title (বাংলা) *") })
                    OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text("Title (English)") })
                    OutlinedTextField(value = summaryBn, onValueChange = { summaryBn = it }, label = { Text("Summary (বাংলা) *") }, minLines = 2)
                    OutlinedTextField(value = district, onValueChange = { district = it }, label = { Text("District") })
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") })
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Contact Phone") })
                    OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text("Eligibility / Details") })
                    OutlinedTextField(value = priceOrSalary, onValueChange = { priceOrSalary = it }, label = { Text("Price / Salary") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ListingStatus.entries.forEach { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.name) })
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Featured", modifier = Modifier.weight(1f))
                        Switch(checked = featured, onCheckedChange = { featured = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Sample Label", modifier = Modifier.weight(1f))
                        Switch(checked = sampleRecord, onCheckedChange = { sampleRecord = it })
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = {
                        previewListing = current.copy(
                            category = category.name, subCategory = subCategory, titleBn = titleBn,
                            titleEn = titleEn, summaryBn = summaryBn, district = district,
                            address = address, contactPhone = phone, eligibilityOrDetails = details,
                            priceOrSalary = priceOrSalary, status = status.name, featured = featured, sampleRecord = sampleRecord
                        )
                    }) {
                        Icon(Icons.Default.Preview, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(L.pick(lang, "প্রিভিউ", "Preview"))
                    }
                    Button(
                        onClick = {
                            onSaveListing(
                                current.copy(
                                    category = category.name, subCategory = subCategory, titleBn = titleBn,
                                    titleEn = titleEn, summaryBn = summaryBn, district = district,
                                    address = address, contactPhone = phone, eligibilityOrDetails = details,
                                    priceOrSalary = priceOrSalary, status = status.name, featured = featured, sampleRecord = sampleRecord
                                )
                            )
                            editingListing = null
                        },
                        enabled = titleBn.isNotBlank() && summaryBn.isNotBlank()
                    ) { Text(L.pick(lang, "সংরক্ষণ", "Save")) }
                }
            },
            dismissButton = { TextButton(onClick = { editingListing = null }) { Text(L.pick(lang, "বাতিল", "Cancel")) } }
        )
    }

    previewListing?.let { p ->
        AlertDialog(
            onDismissRequest = { previewListing = null },
            title = { Text(L.pick(lang, "প্রকাশের আগে প্রিভিউ", "Pre-Publish Preview")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${p.category} • ${p.district} • ${p.status}", style = MaterialTheme.typography.labelMedium)
                    Text(p.titleBn, fontWeight = FontWeight.Bold)
                    Text(p.summaryBn)
                    if (p.eligibilityOrDetails.isNotBlank()) Text(p.eligibilityOrDetails, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { previewListing = null }) { Text("OK") } }
        )
    }

    versionTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { versionTarget = null },
            title = { Text(L.pick(lang, "সংস্করণ ইতিহাস ও রোলব্যাক", "Version History & Rollback")) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (listingVersions.isEmpty()) {
                        Text(L.pick(lang, "কোনো সংস্করণ পাওয়া যায়নি।", "No versions recorded yet."))
                    } else {
                        listingVersions.forEach { ver ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("v${ver.version} • ${ver.status}", fontWeight = FontWeight.Bold)
                                        Text(ver.titleBn, style = MaterialTheme.typography.bodySmall)
                                    }
                                    TextButton(onClick = {
                                        onRollbackVersion(target, ver)
                                        versionTarget = null
                                    }) { Text(L.pick(lang, "রোলব্যাক", "Rollback")) }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { versionTarget = null }) { Text(L.pick(lang, "বন্ধ", "Close")) } }
        )
    }
}

@Composable
private fun AdminAiImportTab(
    lang: AppLanguage,
    importState: ImportUiState,
    importBatches: List<ImportBatch>,
    onAnalyzeFile: (String, String, String, android.graphics.Bitmap?) -> Unit,
    onApproveImport: (ImportPreviewResult, List<ImportedCandidateRecord>) -> Unit,
    onRejectImport: (ImportPreviewResult) -> Unit
) {
    val context = LocalContext.current
    val docLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val payload = DocumentImportHelper.readUriForAi(context, uri)
            onAnalyzeFile(payload.fileName, payload.fileType, payload.extractedText, payload.bitmap)
        }
    }
    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val payload = DocumentImportHelper.readUriForAi(context, uri)
            onAnalyzeFile(payload.fileName, payload.fileType, payload.extractedText, payload.bitmap)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            L.pick(lang, "AI স্মার্ট ফাইল আমদানি (CSV, JSON, XLSX, PDF, ছবি)", "AI Smart File Import (CSV, JSON, XLSX, PDF, Image)"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            L.pick(
                lang,
                "ফাইল আপলোড করলে Gemini AI শ্রেণিবিন্যাস, ডুপ্লিকেট ও সন্দেহজনক তথ্য যাচাই করে প্রিভিউ দেখাবে। আপনার অনুমোদন ছাড়া কোনো তথ্য প্রকাশ হবে না।",
                "Gemini classifies, validates, and checks duplicates before previewing. Nothing publishes without your approval."
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    docLauncher.launch(
                        arrayOf(
                            "text/*",
                            "application/json",
                            "application/pdf",
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                        )
                    )
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(L.pick(lang, "ফাইল আপলোড", "Upload File"))
            }
            OutlinedButton(
                onClick = { photoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(L.pick(lang, "ছবি আপলোড", "Upload Image"))
            }
        }

        when (importState) {
            is ImportUiState.Analyzing -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(L.pick(lang, "Gemini AI ফাইল বিশ্লেষণ করছে...", "Gemini AI analyzing file..."))
                }
            }
            is ImportUiState.Error -> {
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp)) {
                    Text(importState.message, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp))
                }
            }
            is ImportUiState.PreviewReady -> {
                val preview = importState.preview
                val selectedFlags = remember(preview) {
                    mutableStateListOf<Boolean>().apply {
                        preview.candidates.forEach { add(!it.isDuplicate && it.warningFlag.isBlank()) }
                    }
                }
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${preview.fileName} (${preview.fileType}) -> ${preview.detectedCategory}", fontWeight = FontWeight.Bold)
                        Text(preview.summaryBn, style = MaterialTheme.typography.bodySmall)
                    }
                }

                preview.candidates.forEachIndexed { idx, rec ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Checkbox(
                                checked = selectedFlags.getOrElse(idx) { false },
                                onCheckedChange = { if (idx < selectedFlags.size) selectedFlags[idx] = it }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${rec.category.label(lang)} • ${rec.district}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Text(rec.titleBn.ifBlank { rec.titleEn }, fontWeight = FontWeight.Bold)
                                Text(rec.summaryBn, style = MaterialTheme.typography.bodySmall)
                                if (rec.isDuplicate) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Duplicate detected", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                                if (rec.warningFlag.isNotBlank()) {
                                    Text("Flag: ${rec.warningFlag}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { onRejectImport(preview) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(L.pick(lang, "বাতিল", "Reject"))
                    }
                    Button(
                        onClick = {
                            val approved = preview.candidates.filterIndexed { index, _ -> selectedFlags.getOrElse(index) { false } }
                            onApproveImport(preview, approved)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(L.pick(lang, "অনুমোদন ও প্রকাশ", "Approve & Publish"))
                    }
                }
            }
            is ImportUiState.Idle -> {}
        }

        if (importBatches.isNotEmpty()) {
            HorizontalDivider()
            Text(L.pick(lang, "পূর্বের আমদানি ইতিহাস", "Import History"), fontWeight = FontWeight.Bold)
            importBatches.take(8).forEach { b ->
                Text("• ${b.fileName} [${b.status}] — ${b.validRows}/${b.totalRows} (${b.detectedCategory})", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun AdminBannersAndNotificationsTab(
    lang: AppLanguage,
    banners: List<HomeBanner>,
    onSaveBanner: (HomeBanner) -> Unit,
    onDeleteBanner: (String) -> Unit,
    onSendNotification: (String, String, String, String, String) -> Unit
) {
    var bTitleBn by remember { mutableStateOf("") }
    var bSubtitleBn by remember { mutableStateOf("") }
    var bTargetCat by remember { mutableStateOf(ListingCategory.JOB) }

    var nTitleBn by remember { mutableStateOf("") }
    var nBodyBn by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(L.pick(lang, "নতুন হোম ব্যানার যোগ করুন", "Add Home Banner"), fontWeight = FontWeight.Bold)
        OutlinedTextField(value = bTitleBn, onValueChange = { bTitleBn = it }, label = { Text("Banner Title (বাংলা)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = bSubtitleBn, onValueChange = { bSubtitleBn = it }, label = { Text("Banner Subtitle") }, modifier = Modifier.fillMaxWidth())
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(ListingCategory.entries) { cat ->
                FilterChip(selected = bTargetCat == cat, onClick = { bTargetCat = cat }, label = { Text(cat.label(lang)) })
            }
        }
        Button(
            onClick = {
                onSaveBanner(HomeBanner(titleBn = bTitleBn, titleEn = bTitleBn, subtitleBn = bSubtitleBn, badgeText = "Featured", targetCategory = bTargetCat.name, active = true, priority = 10L))
                bTitleBn = ""
                bSubtitleBn = ""
            },
            enabled = bTitleBn.isNotBlank() && bSubtitleBn.isNotBlank()
        ) { Text(L.pick(lang, "ব্যানার প্রকাশ করুন", "Publish Banner")) }

        banners.forEach { b ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(b.titleBn, fontWeight = FontWeight.Bold)
                        Text(b.subtitleBn, style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { onDeleteBanner(b.id) }) { Icon(Icons.Default.Delete, contentDescription = "Delete") }
                }
            }
        }

        HorizontalDivider()
        Text(L.pick(lang, "নাগরিক নোটিফিকেশন পাঠান", "Send Citizen Notification"), fontWeight = FontWeight.Bold)
        OutlinedTextField(value = nTitleBn, onValueChange = { nTitleBn = it }, label = { Text("Notification Title (বাংলা)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = nBodyBn, onValueChange = { nBodyBn = it }, label = { Text("Message Body") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        Button(
            onClick = {
                onSendNotification(nTitleBn, nTitleBn, nBodyBn, nBodyBn, "ANNOUNCEMENT")
                nTitleBn = ""
                nBodyBn = ""
            },
            enabled = nTitleBn.isNotBlank() && nBodyBn.isNotBlank()
        ) { Text(L.pick(lang, "নোটিফিকেশন পাঠান", "Send Notification")) }
    }
}

@Composable
private fun AdminConfigAndFounderTab(
    lang: AppLanguage,
    appConfig: AppConfig,
    adminRoles: List<AdminRole>,
    onSaveConfig: (AppConfig) -> Unit,
    onAddAdminRole: (String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    var founderName by remember(appConfig) { mutableStateOf(appConfig.founderName) }
    var founderRoleBn by remember(appConfig) { mutableStateOf(appConfig.founderRoleBn) }
    var founderBioBn by remember(appConfig) { mutableStateOf(appConfig.founderBioBn) }
    var founderBioEn by remember(appConfig) { mutableStateOf(appConfig.founderBioEn) }
    var founderPhotoBase64 by remember(appConfig) { mutableStateOf(appConfig.founderPhotoBase64) }
    var featuredNoticeBn by remember(appConfig) { mutableStateOf(appConfig.featuredNoticeBn) }
    var appVersion by remember(appConfig) { mutableStateOf(appConfig.appVersion) }
    var maintenanceMode by remember(appConfig) { mutableStateOf(appConfig.maintenanceMode) }

    var newAdminUid by remember { mutableStateOf("") }
    var newAdminEmail by remember { mutableStateOf("") }
    var newAdminName by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            DocumentImportHelper.encodeImageToBase64(context, uri)?.let { encoded ->
                founderPhotoBase64 = encoded
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(L.pick(lang, "প্রতিষ্ঠাতার প্রোফাইল ও রিমোট কনফিগ", "Founder Profile & Remote Config"), fontWeight = FontWeight.Bold)
        val bmp = remember(founderPhotoBase64) { DocumentImportHelper.decodeBase64ToBitmap(founderPhotoBase64) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (bmp != null) {
                Image(bitmap = bmp.asImageBitmap(), contentDescription = founderName, contentScale = ContentScale.Crop, modifier = Modifier.size(64.dp).clip(CircleShape))
            }
            OutlinedButton(onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                Icon(Icons.Default.PhotoCamera, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(L.pick(lang, "প্রতিষ্ঠাতার ছবি আপলোড", "Upload Founder Photo"))
            }
        }

        OutlinedTextField(value = founderName, onValueChange = { founderName = it }, label = { Text("Founder Name") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = founderRoleBn, onValueChange = { founderRoleBn = it }, label = { Text("Founder Title (বাংলা)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = founderBioBn, onValueChange = { founderBioBn = it }, label = { Text("Founder Bio (বাংলা)") }, minLines = 3, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = founderBioEn, onValueChange = { founderBioEn = it }, label = { Text("Founder Bio (English)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = featuredNoticeBn, onValueChange = { featuredNoticeBn = it }, label = { Text("Home Notice Banner") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = appVersion, onValueChange = { appVersion = it }, label = { Text("App Version") }, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(L.pick(lang, "রক্ষণাবেক্ষণ মোড (Maintenance)", "Maintenance Mode"), modifier = Modifier.weight(1f))
            Switch(checked = maintenanceMode, onCheckedChange = { maintenanceMode = it })
        }

        Button(
            onClick = {
                onSaveConfig(
                    appConfig.copy(
                        founderName = founderName,
                        founderRoleBn = founderRoleBn,
                        founderBioBn = founderBioBn,
                        founderBioEn = founderBioEn,
                        founderPhotoBase64 = founderPhotoBase64,
                        featuredNoticeBn = featuredNoticeBn,
                        appVersion = appVersion,
                        maintenanceMode = maintenanceMode
                    )
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(L.pick(lang, "কনফিগ সংরক্ষণ করুন", "Save Config")) }

        HorizontalDivider()
        Text(L.pick(lang, "অ্যাডমিন ভূমিকা ব্যবস্থাপনা (${adminRoles.size})", "Admin Role Management"), fontWeight = FontWeight.Bold)
        OutlinedTextField(value = newAdminUid, onValueChange = { newAdminUid = it }, label = { Text("Firebase UID") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = newAdminEmail, onValueChange = { newAdminEmail = it }, label = { Text("Google Email") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = newAdminName, onValueChange = { newAdminName = it }, label = { Text("Display Name") }, modifier = Modifier.fillMaxWidth())
        OutlinedButton(
            onClick = {
                onAddAdminRole(newAdminUid, newAdminEmail, newAdminName, "EDITOR")
                newAdminUid = ""
                newAdminEmail = ""
                newAdminName = ""
            },
            enabled = newAdminUid.isNotBlank() && newAdminEmail.isNotBlank() && newAdminName.isNotBlank()
        ) { Text(L.pick(lang, "Editor অ্যাডমিন যোগ করুন", "Add Editor Admin")) }
    }
}

@Composable
private fun AdminReportsAndLogsTab(
    lang: AppLanguage,
    reports: List<SupportReport>,
    auditLogs: List<AuditLog>,
    onResolveReport: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(L.pick(lang, "ব্যবহারকারীর রিপোর্ট ও সহায়তা (${reports.size})", "Reports & Support (${reports.size})"), fontWeight = FontWeight.Bold)
        }
        items(reports, key = { it.id }) { rep ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${rep.subject} [${rep.status}]", fontWeight = FontWeight.Bold)
                        Text(rep.message, style = MaterialTheme.typography.bodySmall)
                        Text(rep.userEmail, style = MaterialTheme.typography.labelSmall)
                    }
                    if (rep.status == "OPEN") {
                        TextButton(onClick = { onResolveReport(rep.id) }) { Text(L.pick(lang, "সমাধান", "Resolve")) }
                    }
                }
            }
        }
        item {
            HorizontalDivider()
            Spacer(modifier = Modifier.height(4.dp))
            Text(L.pick(lang, "অ্যাডমিন অডিট লগ (${auditLogs.size})", "Immutable Audit Logs (${auditLogs.size})"), fontWeight = FontWeight.Bold)
        }
        items(auditLogs, key = { it.id }) { log ->
            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("${log.action} -> ${log.targetCollection}/${log.targetId}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text(log.details, style = MaterialTheme.typography.bodySmall)
                    Text(log.actorEmail.ifBlank { log.actorUid }, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
