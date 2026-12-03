package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiAiService
import com.example.core.AppLanguage
import com.example.data.AdminRole
import com.example.data.AppConfig
import com.example.data.AppNotification
import com.example.data.AuditLog
import com.example.data.FavoriteItem
import com.example.data.HomeBanner
import com.example.data.ImportBatch
import com.example.data.ImportPreviewResult
import com.example.data.ImportedCandidateRecord
import com.example.data.JonosathiRepository
import com.example.data.ListingVersion
import com.example.data.ServiceListing
import com.example.data.SupportReport
import com.example.data.UiState
import com.example.data.UserCv
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String
)

sealed interface AiTaskState {
    data object Idle : AiTaskState
    data object Loading : AiTaskState
    data class Streaming(val text: String) : AiTaskState
    data class Success(val text: String) : AiTaskState
    data class Error(val message: String) : AiTaskState
}

sealed interface ImportUiState {
    data object Idle : ImportUiState
    data object Analyzing : ImportUiState
    data class PreviewReady(val preview: ImportPreviewResult) : ImportUiState
    data class Error(val message: String) : ImportUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: JonosathiRepository,
    private val aiService: GeminiAiService,
    private val currentUserId: String,
    private val currentUserEmail: String?,
    private val currentUserName: String?,
    private val currentUserPhoto: String?,
    private val emailVerified: Boolean
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private fun <T> Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading, label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("MainViewModel", "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = initial
            )

    val publishedListings: StateFlow<UiState<List<ServiceListing>>> =
        repository.observePublishedListings().toUiStateFlow(label = "listings")

    val activeBanners: StateFlow<UiState<List<HomeBanner>>> =
        repository.observeActiveBanners().toUiStateFlow(label = "banners")

    val activeNotifications: StateFlow<UiState<List<AppNotification>>> =
        repository.observeActiveNotifications().toUiStateFlow(label = "notifications")

    val appConfig: StateFlow<AppConfig> =
        repository.observeAppConfig()
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w("MainViewModel", "Error observing appConfig", error)
                emit(AppConfig())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppConfig())

    val userProfile: StateFlow<UserProfile?> =
        repository.observeUserProfile(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(null)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val favorites: StateFlow<List<FavoriteItem>> =
        repository.observeFavorites(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val userCvs: StateFlow<List<UserCv>> =
        repository.observeUserCvs(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myReports: StateFlow<List<SupportReport>> =
        repository.observeMyReports(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Admin-only streams (gated behind _isAdmin so ordinary users NEVER trigger admin list queries)
    val adminAllListings: StateFlow<List<ServiceListing>> = _isAdmin
        .flatMapLatest { admin ->
            if (admin) repository.observeAllListingsAdmin().catch { if (it is CancellationException) throw it; emit(emptyList()) }
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminAllBanners: StateFlow<List<HomeBanner>> = _isAdmin
        .flatMapLatest { admin ->
            if (admin) repository.observeAllBannersAdmin().catch { if (it is CancellationException) throw it; emit(emptyList()) }
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminAllReports: StateFlow<List<SupportReport>> = _isAdmin
        .flatMapLatest { admin ->
            if (admin) repository.observeAllReportsAdmin().catch { if (it is CancellationException) throw it; emit(emptyList()) }
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminImportBatches: StateFlow<List<ImportBatch>> = _isAdmin
        .flatMapLatest { admin ->
            if (admin) repository.observeImportBatchesAdmin().catch { if (it is CancellationException) throw it; emit(emptyList()) }
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminAuditLogs: StateFlow<List<AuditLog>> = _isAdmin
        .flatMapLatest { admin ->
            if (admin) repository.observeAuditLogsAdmin().catch { if (it is CancellationException) throw it; emit(emptyList()) }
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminRoles: StateFlow<List<AdminRole>> = _isAdmin
        .flatMapLatest { admin ->
            if (admin) repository.observeAdminsList().catch { if (it is CancellationException) throw it; emit(emptyList()) }
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _selectedListingVersions = MutableStateFlow<List<ListingVersion>>(emptyList())
    val selectedListingVersions: StateFlow<List<ListingVersion>> = _selectedListingVersions.asStateFlow()

    // AI Assistant Chat & Tools
    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _aiChatState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
    val aiChatState: StateFlow<AiTaskState> = _aiChatState.asStateFlow()

    private val _aiToolState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
    val aiToolState: StateFlow<AiTaskState> = _aiToolState.asStateFlow()

    private val _importState = MutableStateFlow<ImportUiState>(ImportUiState.Idle)
    val importState: StateFlow<ImportUiState> = _importState.asStateFlow()

    init {
        viewModelScope.launch {
            val admin = repository.checkIsAdmin(currentUserId, currentUserEmail, emailVerified)
            _isAdmin.value = admin
            // Ensure user profile doc exists on first sign-in
            repository.saveUserProfile(
                displayName = currentUserName ?: "নাগরিক",
                email = currentUserEmail ?: "",
                phone = "",
                district = "ঢাকা",
                division = "ঢাকা",
                photoUrl = currentUserPhoto ?: ""
            )
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun showStatus(msg: String) {
        _statusMessage.value = msg
    }

    fun toggleFavorite(listing: ServiceListing, isFav: Boolean) {
        viewModelScope.launch {
            val res = repository.toggleFavorite(listing, isFav)
            res.onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to update favorite" }
        }
    }

    fun updateProfile(name: String, phone: String, district: String, division: String) {
        viewModelScope.launch {
            val res = repository.saveUserProfile(
                displayName = name,
                email = currentUserEmail ?: "",
                phone = phone,
                district = district,
                division = division,
                photoUrl = currentUserPhoto ?: ""
            )
            _statusMessage.value = if (res.isSuccess) "প্রোফাইল সংরক্ষিত হয়েছে" else (res.exceptionOrNull()?.localizedMessage ?: "Error saving profile")
        }
    }

    fun submitSupportReport(subject: String, message: String, listingId: String = "") {
        viewModelScope.launch {
            val res = repository.submitReport(subject, message, listingId)
            _statusMessage.value = if (res.isSuccess) "আপনার বার্তা/রিপোর্ট সফলভাবে জমা হয়েছে" else (res.exceptionOrNull()?.localizedMessage ?: "Error submitting report")
        }
    }

    // --- Gemini AI Assistant & Productivity ---
    fun sendAiMessage(prompt: String, lang: AppLanguage) {
        if (prompt.isBlank()) return
        val userMsg = ChatMessage(id = "u_${System.currentTimeMillis()}", isUser = true, text = prompt.trim())
        _chatMessages.value = _chatMessages.value + userMsg
        val listings = (publishedListings.value as? UiState.Success)?.data.orEmpty()
        val contextSummary = listings.take(12).joinToString("\n") {
            "- [${it.category}] ${it.displayTitle(lang)} (${it.district})"
        }.ifBlank { "No published directory items yet." }

        viewModelScope.launch {
            _aiChatState.value = AiTaskState.Loading
            try {
                var latest = ""
                aiService.streamAssistantReply(prompt.trim(), contextSummary, lang).collect { partial ->
                    latest = partial
                    _aiChatState.value = AiTaskState.Streaming(partial)
                }
                if (latest.isNotBlank()) {
                    _chatMessages.value = _chatMessages.value + ChatMessage(
                        id = "m_${System.currentTimeMillis()}",
                        isUser = false,
                        text = latest
                    )
                    _aiChatState.value = AiTaskState.Success(latest)
                } else {
                    _aiChatState.value = AiTaskState.Error("Gemini কোনো উত্তর দেয়নি।")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MainViewModel", "AI chat error", e)
                _aiChatState.value = AiTaskState.Error(e.localizedMessage ?: "AI সংযোগে সমস্যা হয়েছে।")
            }
        }
    }

    fun generateAndSaveCv(
        fullName: String,
        phone: String,
        email: String,
        district: String,
        education: String,
        experience: String,
        skills: String,
        targetRole: String,
        lang: AppLanguage
    ) {
        viewModelScope.launch {
            _aiToolState.value = AiTaskState.Loading
            val res = aiService.generateCv(fullName, targetRole, district, education, experience, skills, lang)
            res.onSuccess { cvText ->
                repository.saveUserCv(fullName, phone, email, district, education, experience, skills, targetRole, cvText)
                _aiToolState.value = AiTaskState.Success(cvText)
                _statusMessage.value = "AI সিভি তৈরি ও সংরক্ষণ সম্পন্ন হয়েছে"
            }.onFailure { err ->
                _aiToolState.value = AiTaskState.Error(err.localizedMessage ?: "CV generation failed")
            }
        }
    }

    fun generateInterviewPrep(jobTitle: String, eligibility: String, lang: AppLanguage) {
        viewModelScope.launch {
            _aiToolState.value = AiTaskState.Loading
            val res = aiService.generateInterviewPrep(jobTitle, eligibility, lang)
            _aiToolState.value = res.fold(
                onSuccess = { AiTaskState.Success(it) },
                onFailure = { AiTaskState.Error(it.localizedMessage ?: "Interview prep failed") }
            )
        }
    }

    fun generateStudyHelp(topic: String, level: String, lang: AppLanguage) {
        viewModelScope.launch {
            _aiToolState.value = AiTaskState.Loading
            val res = aiService.generateStudyHelp(topic, level, lang)
            _aiToolState.value = res.fold(
                onSuccess = { AiTaskState.Success(it) },
                onFailure = { AiTaskState.Error(it.localizedMessage ?: "Study assistant failed") }
            )
        }
    }

    fun summarizeDocument(rawText: String, bitmap: Bitmap?, lang: AppLanguage) {
        viewModelScope.launch {
            _aiToolState.value = AiTaskState.Loading
            val res = aiService.summarizeDocument(rawText, bitmap, lang)
            _aiToolState.value = res.fold(
                onSuccess = { AiTaskState.Success(it) },
                onFailure = { AiTaskState.Error(it.localizedMessage ?: "Summarization failed") }
            )
        }
    }

    fun resetAiToolState() {
        _aiToolState.value = AiTaskState.Idle
    }

    // --- Admin Actions ---
    fun loadListingVersions(listingId: String) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            repository.observeListingVersionsAdmin(listingId)
                .catch { if (it is CancellationException) throw it; emit(emptyList()) }
                .collect { _selectedListingVersions.value = it }
        }
    }

    fun saveListingAdmin(listing: ServiceListing) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            val res = repository.saveListingAdmin(listing)
            _statusMessage.value = if (res.isSuccess) "তালিকা সংরক্ষিত ও প্রকাশিত হয়েছে" else (res.exceptionOrNull()?.localizedMessage ?: "Failed to save listing")
        }
    }

    fun rollbackListingVersion(listing: ServiceListing, version: ListingVersion) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            val res = repository.rollbackListingVersionAdmin(listing, version)
            _statusMessage.value = if (res.isSuccess) "v${version.version} এ রোলব্যাক সম্পন্ন হয়েছে" else (res.exceptionOrNull()?.localizedMessage ?: "Rollback failed")
        }
    }

    fun deleteListingAdmin(listingId: String) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            val res = repository.deleteListingAdmin(listingId)
            _statusMessage.value = if (res.isSuccess) "তালিকা মুছে ফেলা হয়েছে" else (res.exceptionOrNull()?.localizedMessage ?: "Delete failed")
        }
    }

    fun saveBannerAdmin(banner: HomeBanner) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            val res = repository.saveBannerAdmin(banner)
            _statusMessage.value = if (res.isSuccess) "ব্যানার হালনাগাদ হয়েছে" else (res.exceptionOrNull()?.localizedMessage ?: "Banner failed")
        }
    }

    fun deleteBannerAdmin(bannerId: String) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            val res = repository.deleteBannerAdmin(bannerId)
            _statusMessage.value = if (res.isSuccess) "ব্যানার মুছে ফেলা হয়েছে" else (res.exceptionOrNull()?.localizedMessage ?: "Failed")
        }
    }

    fun sendNotificationAdmin(titleBn: String, titleEn: String, bodyBn: String, bodyEn: String, category: String) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            val res = repository.sendNotificationAdmin(titleBn, titleEn, bodyBn, bodyEn, category)
            _statusMessage.value = if (res.isSuccess) "নোটিফিকেশন পাঠানো হয়েছে" else (res.exceptionOrNull()?.localizedMessage ?: "Failed")
        }
    }

    fun saveAppConfigAdmin(config: AppConfig) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            val res = repository.saveAppConfigAdmin(config)
            _statusMessage.value = if (res.isSuccess) "সেটিংস ও প্রতিষ্ঠাতার প্রোফাইল সংরক্ষিত হয়েছে" else (res.exceptionOrNull()?.localizedMessage ?: "Failed")
        }
    }

    fun resolveReportAdmin(reportId: String) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            val res = repository.resolveReportAdmin(reportId, "RESOLVED")
            _statusMessage.value = if (res.isSuccess) "রিপোর্ট সমাধান করা হয়েছে" else (res.exceptionOrNull()?.localizedMessage ?: "Failed")
        }
    }

    fun addAdminRole(uid: String, email: String, name: String, role: String) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            val res = repository.addAdminRole(uid, email, name, role)
            _statusMessage.value = if (res.isSuccess) "নতুন অ্যাডমিন যুক্ত হয়েছে" else (res.exceptionOrNull()?.localizedMessage ?: "Failed")
        }
    }

    fun seedSampleDataAdmin() {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            val res = repository.seedSampleDataAdmin()
            _statusMessage.value = res.fold(
                onSuccess = { "$it টি নমুনা তথ্য ডাটাবেজে যোগ হয়েছে" },
                onFailure = { it.localizedMessage ?: "Seed failed" }
            )
        }
    }

    fun analyzeFileForImport(fileName: String, fileType: String, rawText: String, bitmap: Bitmap?) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            _importState.value = ImportUiState.Analyzing
            val existingTitles = adminAllListings.value.map { it.titleBn.ifBlank { it.titleEn } }
            val res = aiService.analyzeImportFile(fileName, fileType, rawText, existingTitles, bitmap)
            _importState.value = res.fold(
                onSuccess = { ImportUiState.PreviewReady(it) },
                onFailure = { ImportUiState.Error(it.localizedMessage ?: "AI ফাইল বিশ্লেষণ ব্যর্থ হয়েছে") }
            )
        }
    }

    fun approveImportBatch(preview: ImportPreviewResult, approvedRecords: List<ImportedCandidateRecord>) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            val res = repository.recordImportDecisionAdmin(preview, approvedRecords, "PUBLISHED")
            _importState.value = ImportUiState.Idle
            _statusMessage.value = res.fold(
                onSuccess = { "$it টি যাচাইকৃত রেকর্ড নিরাপদে প্রকাশিত হয়েছে" },
                onFailure = { it.localizedMessage ?: "Publish failed" }
            )
        }
    }

    fun rejectImportBatch(preview: ImportPreviewResult) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            repository.recordImportDecisionAdmin(preview, emptyList(), "REJECTED")
            _importState.value = ImportUiState.Idle
            _statusMessage.value = "আমদানি বাতিল ও লগ সংরক্ষিত হয়েছে"
        }
    }

    fun exportBackupJson(): String =
        repository.buildBackupJson(adminAllListings.value, adminAllBanners.value, appConfig.value)
}
