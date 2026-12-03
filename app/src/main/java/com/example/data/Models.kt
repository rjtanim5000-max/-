package com.example.data

import androidx.annotation.Keep
import com.example.core.AppLanguage
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ListingCategory(
    val titleBn: String,
    val titleEn: String,
    val subtitleBn: String,
    val subtitleEn: String
) {
    JOB("চাকরি ও ক্যারিয়ার", "Jobs & Career", "সরকারি-বেসরকারি নিয়োগ, সিভি ও প্রস্তুতি", "Govt/Private jobs, CV & Prep"),
    HEALTH("স্বাস্থ্য সেবা", "Health Services", "হাসপাতাল, ডাক্তার, ফার্মেসি ও অ্যাম্বুলেন্স", "Hospitals, Doctors & Ambulance"),
    LOCAL_SERVICE("স্থানীয় সেবা", "Local Services", "ইলেকট্রিশিয়ান, প্লাম্বার, মেকানিক ও টেকনিশিয়ান", "Electricians, Plumbers & Technicians"),
    EDUCATION("শিক্ষা ও পড়াশোনা", "Education", "AI স্টাডি সহায়ক, নোটস ও পরীক্ষার প্রস্তুতি", "AI Study Aid, Notes & Exam Prep"),
    MARKET("বাজার ও কেনাকাটা", "Market & Shopping", "স্থানীয় দোকান, পণ্যের তালিকা ও বাজার দর", "Local Shops, Listings & Prices"),
    LOCATION("মানচিত্র ও স্থান", "Maps & Locations", "কাছাকাছি জরুরি স্থান ও পর্যটন কেন্দ্র", "Nearby Places & Directions");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.BENGALI) titleBn else titleEn
    fun subtitle(lang: AppLanguage): String = if (lang == AppLanguage.BENGALI) subtitleBn else subtitleEn

    companion object {
        fun safeParse(raw: String?): ListingCategory =
            enumValues<ListingCategory>().firstOrNull { it.name == raw } ?: JOB
    }
}

enum class ListingStatus {
    PUBLISHED, DRAFT, ARCHIVED;
    companion object {
        fun safeParse(raw: String?): ListingStatus =
            enumValues<ListingStatus>().firstOrNull { it.name == raw } ?: DRAFT
    }
}

@Keep
@IgnoreExtraProperties
data class ServiceListing(
    @DocumentId val id: String = "",
    val category: String = ListingCategory.JOB.name,
    val subCategory: String = "",
    val titleBn: String = "",
    val titleEn: String = "",
    val summaryBn: String = "",
    val summaryEn: String = "",
    val district: String = "ঢাকা",
    val address: String = "",
    val contactPhone: String = "",
    val eligibilityOrDetails: String = "",
    val priceOrSalary: String = "",
    val mapQuery: String = "",
    val status: String = ListingStatus.PUBLISHED.name,
    val featured: Boolean = false,
    val sampleRecord: Boolean = false,
    val version: Long = 1L,
    val authorUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): ListingCategory = ListingCategory.safeParse(category)
    fun displayTitle(lang: AppLanguage): String =
        if (lang == AppLanguage.BENGALI) titleBn.ifBlank { titleEn } else titleEn.ifBlank { titleBn }
    fun displaySummary(lang: AppLanguage): String =
        if (lang == AppLanguage.BENGALI) summaryBn.ifBlank { summaryEn } else summaryEn.ifBlank { summaryBn }
}

@Keep
@IgnoreExtraProperties
data class ListingVersion(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val version: Long = 1L,
    val titleBn: String = "",
    val titleEn: String = "",
    val summaryBn: String = "",
    val summaryEn: String = "",
    val category: String = ListingCategory.JOB.name,
    val subCategory: String = "",
    val district: String = "",
    val status: String = ListingStatus.DRAFT.name,
    val editorUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HomeBanner(
    @DocumentId val id: String = "",
    val titleBn: String = "",
    val titleEn: String = "",
    val subtitleBn: String = "",
    val badgeText: String = "",
    val targetCategory: String = ListingCategory.JOB.name,
    val active: Boolean = true,
    val priority: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val titleBn: String = "",
    val titleEn: String = "",
    val bodyBn: String = "",
    val bodyEn: String = "",
    val category: String = "GENERAL",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "global",
    val appNameBn: String = "জনসাথী BD",
    val taglineBn: String = "জনগণের প্রয়োজনে, সবসময় পাশে",
    val founderName: String = "MD Ridowan Hossain",
    val founderRoleBn: String = "প্রতিষ্ঠাতা ও প্রধান নির্মাতা, জনসাথী BD",
    val founderBioBn: String = "বাংলাদেশের সাধারণ মানুষের দৈনন্দিন তথ্য ও নাগরিক সেবা সহজ করতে জনসাথী BD তৈরি করা হয়েছে। চাকরি, স্বাস্থ্য, স্থানীয় কারিগর, শিক্ষা, বাজার তথ্য এবং বাংলা AI সহায়তা এক প্ল্যাটফর্মে পৌঁছে দেওয়াই আমাদের লক্ষ্য।",
    val founderBioEn: String = "Jonosathi BD was created by MD Ridowan Hossain to make essential citizen services, jobs, healthcare, local technicians, education, market updates, and Bengali AI guidance accessible across Bangladesh.",
    val founderPhotoBase64: String = "",
    val appVersion: String = "1.0.0",
    val featuredNoticeBn: String = "স্বাগতম জনসাথী BD-তে! সবসময় যাচাইকৃত তথ্য ও নিরাপদ AI সহায়তা পান।",
    val maintenanceMode: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val district: String = "ঢাকা",
    val division: String = "ঢাকা",
    val photoUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FavoriteItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val listingId: String = "",
    val category: String = ListingCategory.JOB.name,
    val titleBn: String = "",
    val titleEn: String = "",
    val subtitle: String = "",
    val district: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserCv(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val email: String = "",
    val district: String = "",
    val education: String = "",
    val experience: String = "",
    val skills: String = "",
    val targetRole: String = "",
    val generatedCv: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val listingId: String = "",
    val subject: String = "",
    val message: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ImportBatch(
    @DocumentId val id: String = "",
    val fileName: String = "",
    val fileType: String = "",
    val detectedCategory: String = "",
    val totalRows: Long = 0L,
    val validRows: Long = 0L,
    val duplicateRows: Long = 0L,
    val flaggedRows: Long = 0L,
    val status: String = "PREVIEW",
    val payloadSummary: String = "",
    val adminUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val targetCollection: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminRole(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val role: String = "EDITOR",
    val displayName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class ImportedCandidateRecord(
    val category: ListingCategory,
    val subCategory: String,
    val titleBn: String,
    val titleEn: String,
    val summaryBn: String,
    val summaryEn: String,
    val district: String,
    val address: String,
    val contactPhone: String,
    val eligibilityOrDetails: String,
    val priceOrSalary: String,
    val mapQuery: String,
    val isDuplicate: Boolean,
    val warningFlag: String
)

data class ImportPreviewResult(
    val fileName: String,
    val fileType: String,
    val detectedCategory: String,
    val summaryBn: String,
    val candidates: List<ImportedCandidateRecord>
)

object SampleSeedData {
    // Clearly labeled sample records for initial admin seeding (never presented as real-world verified records)
    fun buildSampleListings(): List<ServiceListing> = listOf(
        ServiceListing(
            category = ListingCategory.JOB.name,
            subCategory = "সরকারি চাকরি (নমুনা)",
            titleBn = "[নমুনা] উপ-সহকারী প্রকৌশলী (সিভিল) নিয়োগ বিজ্ঞপ্তি",
            titleEn = "[Sample] Sub-Assistant Engineer (Civil) Recruitment",
            summaryBn = "এটি একটি নমুনা নিয়োগ বিজ্ঞপ্তি। অ্যাডমিন প্যানেল থেকে প্রকৃত সরকারি/বেসরকারি বিজ্ঞপ্তি যুক্ত করা যাবে।",
            summaryEn = "Sample recruitment template record. Admins can replace or publish verified job circulars.",
            district = "ঢাকা",
            address = "আগারগাঁও, ঢাকা-১২০৭ (নমুনা)",
            eligibilityOrDetails = "সিভিল ইঞ্জিনিয়ারিং-এ ডিপ্লোমা; বয়স ১৮-৩০ বছর (নমুনা তথ্য)",
            priceOrSalary = "গ্রেড-১০ (নমুনা)",
            status = ListingStatus.PUBLISHED.name,
            featured = true,
            sampleRecord = true
        ),
        ServiceListing(
            category = ListingCategory.HEALTH.name,
            subCategory = "জরুরি স্বাস্থ্য ও অ্যাম্বুলেন্স (নমুনা)",
            titleBn = "[নমুনা] নাগরিক জেনারেল হাসপাতাল ও ২৪/৭ অ্যাম্বুলেন্স সহায়তা",
            titleEn = "[Sample] Citizen General Hospital & 24/7 Ambulance Info",
            summaryBn = "জাতীয় জরুরি সেবা ৯৯৯ ও স্বাস্থ্য বাতায়ন ১৬২৬৩ সরকারি হেল্পলাইন। নিচের ঠিকানাটি একটি নমুনা তালিকা।",
            summaryEn = "National emergency 999 & Health Helpline 16263. Directory card is a labeled sample template.",
            district = "ঢাকা",
            address = "ধানমন্ডি রোড-২, ঢাকা (নমুনা)",
            contactPhone = "16263",
            eligibilityOrDetails = "জরুরি বিভাগ, মেডিসিন, শিশু ও গাইনি সেবা (নমুনা)",
            mapQuery = "Dhaka Medical College Hospital",
            status = ListingStatus.PUBLISHED.name,
            featured = true,
            sampleRecord = true
        ),
        ServiceListing(
            category = ListingCategory.LOCAL_SERVICE.name,
            subCategory = "ইলেকট্রিশিয়ান ও টেকনিশিয়ান (নমুনা)",
            titleBn = "[নমুনা] দক্ষ ইলেকট্রিশিয়ান ও এসি/ফ্রিজ টেকনিশিয়ান হাব",
            titleEn = "[Sample] Certified Electrician & AC Technician Hub",
            summaryBn = "বাসাবাড়ির ওয়্যারিং, আইপিএস সেটআপ, প্লাম্বিং ও মোটর মেরামতের নমুনা স্থানীয় সেবা তালিকা।",
            summaryEn = "Sample local technician directory entry for home wiring, plumbing, and appliance repair.",
            district = "চট্টগ্রাম",
            address = "আগ্রাবাদ, চট্টগ্রাম (নমুনা)",
            priceOrSalary = "ভিজিট ফি আলোচনা সাপেক্ষে (নমুনা)",
            mapQuery = "Agrabad Chattogram",
            status = ListingStatus.PUBLISHED.name,
            featured = false,
            sampleRecord = true
        ),
        ServiceListing(
            category = ListingCategory.EDUCATION.name,
            subCategory = "পরীক্ষার প্রস্তুতি ও নোটস (নমুনা)",
            titleBn = "[নমুনা] বিসিএস, এইচএসসি ও বিশ্ববিদ্যালয় ভর্তি বাংলা-ইংরেজি গাইড",
            titleEn = "[Sample] BCS, HSC & University Admission Study Guide",
            summaryBn = "গুরুত্বপূর্ণ বিষয়ভিত্তিক নোটস, বিগত প্রশ্ন বিশ্লেষণ ও Gemini AI স্টাডি অ্যাসিস্ট্যান্ট।",
            summaryEn = "Sample curated study notes and exam preparation guide integrated with Gemini AI.",
            district = "রাজশাহী",
            eligibilityOrDetails = "এসএসসি, এইচএসসি ও চাকরির পরীক্ষার প্রস্তুতি",
            status = ListingStatus.PUBLISHED.name,
            featured = true,
            sampleRecord = true
        ),
        ServiceListing(
            category = ListingCategory.MARKET.name,
            subCategory = "দৈনিক বাজার দর ও স্থানীয় দোকান (নমুনা)",
            titleBn = "[নমুনা] সাপ্তাহিক নিত্যপ্রয়োজনীয় পণ্যের বাজার দর তালিকা",
            titleEn = "[Sample] Weekly Essential Market Price Bulletin",
            summaryBn = "চাল, ডাল, তেল, শাকসবজি ও ডিমের নমুনা বাজার দর তুলনা তালিকা। অ্যাডমিন প্রতিদিন দর হালনাগাদ করতে পারবেন।",
            summaryEn = "Sample market price reference for rice, lentils, oil, and vegetables.",
            district = "সিলেট",
            priceOrSalary = "নমুনা দর: মিনিকেট চাল ৭০-৭৫ ৳/কেজি",
            status = ListingStatus.PUBLISHED.name,
            featured = false,
            sampleRecord = true
        ),
        ServiceListing(
            category = ListingCategory.LOCATION.name,
            subCategory = "পর্যটন ও নাগরিক স্থান (নমুনা)",
            titleBn = "[নমুনা] জাতীয় সংসদ ভবন, শহীদ মিনার ও কক্সবাজার ভ্রমণ গাইড",
            titleEn = "[Sample] National Landmarks & Tourist Destinations",
            summaryBn = "গুগল ম্যাপের মাধ্যমে সরাসরি দিকনির্দেশনা পেতে নিচের 'ম্যাপে দেখুন' বোতামে ট্যাপ করুন।",
            summaryEn = "Tap View on Map for instant Google Maps directions to nearby landmarks.",
            district = "কক্সবাজার",
            mapQuery = "Cox's Bazar Sea Beach Bangladesh",
            status = ListingStatus.PUBLISHED.name,
            featured = true,
            sampleRecord = true
        )
    )
}
