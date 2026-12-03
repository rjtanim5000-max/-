package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.core.AppLanguage
import com.example.data.ImportPreviewResult
import com.example.data.ImportedCandidateRecord
import com.example.data.ListingCategory
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiAiService"

class GeminiAiService {
    private val generalModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash"
        )
    }

    private val importSchema = Schema.obj(
        properties = mapOf(
            "detectedCategory" to Schema.enumeration(
                values = listOf("JOB", "HEALTH", "LOCAL_SERVICE", "EDUCATION", "MARKET", "LOCATION"),
                description = "Primary category matching the uploaded records"
            ),
            "summaryBn" to Schema.string(description = "Brief Bengali summary of what was extracted and any warnings"),
            "records" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "category" to Schema.enumeration(
                            values = listOf("JOB", "HEALTH", "LOCAL_SERVICE", "EDUCATION", "MARKET", "LOCATION")
                        ),
                        "subCategory" to Schema.string(),
                        "titleBn" to Schema.string(description = "Clear Bengali title"),
                        "titleEn" to Schema.string(description = "Clear English title"),
                        "summaryBn" to Schema.string(description = "Concise Bengali description"),
                        "summaryEn" to Schema.string(description = "Concise English description"),
                        "district" to Schema.string(description = "Bangladesh district name in Bengali e.g. ঢাকা"),
                        "address" to Schema.string(),
                        "contactPhone" to Schema.string(),
                        "eligibilityOrDetails" to Schema.string(),
                        "priceOrSalary" to Schema.string(),
                        "mapQuery" to Schema.string(),
                        "isDuplicate" to Schema.boolean(description = "True if matches existing titles provided"),
                        "warningFlag" to Schema.string(description = "Empty string if valid; otherwise describe missing/suspicious/ambiguous info")
                    ),
                    optionalProperties = listOf(
                        "summaryEn", "address", "contactPhone", "eligibilityOrDetails", "priceOrSalary", "mapQuery", "warningFlag"
                    )
                ),
                description = "Structured records extracted from file"
            )
        )
    )

    private val importModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = importSchema
            }
        )
    }

    fun streamAssistantReply(
        userPrompt: String,
        appContextSummary: String,
        lang: AppLanguage
    ): Flow<String> = flow {
        val langInstruction = if (lang == AppLanguage.BENGALI) {
            "Answer in clear, warm, natural Bengali (বাংলা) suitable for everyday Bangladeshi citizens."
        } else {
            "Answer in clear, helpful English tailored for citizens of Bangladesh."
        }
        val systemPrompt = """
            You are Jonosathi AI (জনসাথী AI), the official helpful citizen assistant inside the Jonosathi BD Android app (created by MD Ridowan Hossain; tagline: "জনগণের প্রয়োজনে, সবসময় পাশে").
            $langInstruction
            Help the user navigate Jonosathi BD categories (Jobs & Career, Health Services, Local Services, Education, Market & Shopping, Maps & Locations), answer everyday questions safely and responsibly, and NEVER invent fake phone numbers, fake hospital addresses, or unverified government circulars. For medical emergencies, remind them of Bangladesh 999 or 16263.
            Published app directory context:
            $appContextSummary
            
            User question: $userPrompt
        """.trimIndent()

        val sb = StringBuilder()
        withTimeout(60_000L) {
            generalModel.generateContentStream(systemPrompt).collect { chunk ->
                val text = chunk.text.orEmpty()
                if (text.isNotEmpty()) {
                    sb.append(text)
                    emit(sb.toString())
                }
            }
        }
        if (sb.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }
    }

    suspend fun generateCv(
        fullName: String,
        targetRole: String,
        district: String,
        education: String,
        experience: String,
        skills: String,
        lang: AppLanguage
    ): Result<String> {
        return try {
            val langLabel = if (lang == AppLanguage.BENGALI) "Bengali (with standard professional English headings where helpful)" else "English"
            val prompt = """
                Create a clean, ATS-friendly, well-structured professional CV in $langLabel for a candidate in Bangladesh.
                Name: $fullName
                Target Role: $targetRole
                District: $district
                Education: $education
                Experience: $experience
                Skills: $skills
                Format cleanly with sections: Career Objective, Education, Experience, Skills, and Declaration. Keep it realistic and avoid inventing fake employers or dates.
            """.trimIndent()
            val response = withTimeout(60_000L) {
                generalModel.generateContent(prompt)
            }
            val text = response.text?.trim()
            if (text.isNullOrBlank()) Result.failure(IllegalStateException("Empty CV response"))
            else Result.success(text)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "CV generation timed out", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "CV generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateInterviewPrep(
        jobTitle: String,
        eligibility: String,
        lang: AppLanguage
    ): Result<String> {
        return try {
            val language = if (lang == AppLanguage.BENGALI) "Bengali (বাংলা)" else "English"
            val prompt = """
                Provide practical job interview preparation in $language for a Bangladeshi applicant applying to:
                Position: $jobTitle
                Eligibility/Details: $eligibility
                Include: 5 likely viva/interview questions with strong sample answer tips, 3 common mistakes to avoid, and quick document checklist.
            """.trimIndent()
            val response = withTimeout(60_000L) {
                generalModel.generateContent(prompt)
            }
            val text = response.text?.trim()
            if (text.isNullOrBlank()) Result.failure(IllegalStateException("Empty interview prep response"))
            else Result.success(text)
        } catch (e: TimeoutCancellationException) {
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Interview prep failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateStudyHelp(
        topic: String,
        level: String,
        lang: AppLanguage
    ): Result<String> {
        return try {
            val language = if (lang == AppLanguage.BENGALI) "Bengali (বাংলা)" else "English"
            val prompt = """
                You are an encouraging Bangladeshi educator inside Jonosathi BD.
                Explain the topic "$topic" for academic level "$level" in clear $language.
                Include:
                1. Simple core concept explanation
                2. Key bullet points to memorize for exams
                3. 3 short practice MCQ/short questions with answers at the end.
            """.trimIndent()
            val response = withTimeout(60_000L) {
                generalModel.generateContent(prompt)
            }
            val text = response.text?.trim()
            if (text.isNullOrBlank()) Result.failure(IllegalStateException("Empty study response"))
            else Result.success(text)
        } catch (e: TimeoutCancellationException) {
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Study help failed", e)
            Result.failure(e)
        }
    }

    suspend fun summarizeDocument(
        rawText: String,
        bitmap: Bitmap?,
        lang: AppLanguage
    ): Result<String> {
        return try {
            val language = if (lang == AppLanguage.BENGALI) "Bengali (বাংলা)" else "English"
            val response = withTimeout(60_000L) {
                if (bitmap != null) {
                    generalModel.generateContent(
                        content {
                            text("Read and summarize this uploaded document/notice in clear $language with key action items, eligibility/dates if visible, and safety notes. Do not invent illegible text.")
                            image(bitmap)
                            if (rawText.isNotBlank()) text("Additional context: ${rawText.take(4000)}")
                        }
                    )
                } else {
                    generalModel.generateContent(
                        "Summarize the following document in clear $language with key points, dates/deadlines, and action items:\n\n${rawText.take(12000)}"
                    )
                }
            }
            val text = response.text?.trim()
            if (text.isNullOrBlank()) Result.failure(IllegalStateException("Empty summary response"))
            else Result.success(text)
        } catch (e: TimeoutCancellationException) {
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Document summary failed", e)
            Result.failure(e)
        }
    }

    suspend fun analyzeImportFile(
        fileName: String,
        fileType: String,
        rawText: String,
        existingTitles: List<String>,
        imageBitmap: Bitmap? = null
    ): Result<ImportPreviewResult> {
        return try {
            val existingListStr = existingTitles.take(40).joinToString(" | ")
            val instruction = """
                Analyze this uploaded file for the Jonosathi BD admin import pipeline.
                File Name: $fileName
                File Type: $fileType
                Existing published titles (for duplicate detection): [$existingListStr]
                
                Rules:
                1. Classify into JOB, HEALTH, LOCAL_SERVICE, EDUCATION, MARKET, or LOCATION.
                2. Extract each record cleanly with Bengali and English titles & summaries.
                3. Check required fields and mark warningFlag if any critical info is missing, suspicious, unverified, or ambiguous.
                4. Mark isDuplicate = true if a record matches an existing title above.
                5. Never invent fake contact numbers or addresses not present in the source.
            """.trimIndent()

            val response = withTimeout(60_000L) {
                if (imageBitmap != null) {
                    importModel.generateContent(
                        content {
                            text(instruction)
                            image(imageBitmap)
                            if (rawText.isNotBlank()) text("Extracted text:\n${rawText.take(8000)}")
                        }
                    )
                } else {
                    importModel.generateContent("$instruction\n\nFile Content:\n${rawText.take(14000)}")
                }
            }

            val jsonStr = response.text ?: throw IllegalStateException("Empty JSON from Gemini import analyzer")
            val root = JSONObject(jsonStr)
            val detectedCategory = root.optString("detectedCategory", "JOB")
            val summaryBn = root.optString("summaryBn", "ফাইল বিশ্লেষণ সম্পন্ন হয়েছে।")
            val arr = root.optJSONArray("records") ?: org.json.JSONArray()

            val candidates = (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val cat = ListingCategory.safeParse(obj.optString("category", detectedCategory))
                ImportedCandidateRecord(
                    category = cat,
                    subCategory = obj.optString("subCategory", cat.titleBn),
                    titleBn = obj.optString("titleBn", ""),
                    titleEn = obj.optString("titleEn", ""),
                    summaryBn = obj.optString("summaryBn", ""),
                    summaryEn = obj.optString("summaryEn", ""),
                    district = obj.optString("district", "ঢাকা"),
                    address = obj.optString("address", ""),
                    contactPhone = obj.optString("contactPhone", ""),
                    eligibilityOrDetails = obj.optString("eligibilityOrDetails", ""),
                    priceOrSalary = obj.optString("priceOrSalary", ""),
                    mapQuery = obj.optString("mapQuery", ""),
                    isDuplicate = obj.optBoolean("isDuplicate", false),
                    warningFlag = obj.optString("warningFlag", "")
                )
            }

            Result.success(
                ImportPreviewResult(
                    fileName = fileName,
                    fileType = fileType,
                    detectedCategory = detectedCategory,
                    summaryBn = summaryBn,
                    candidates = candidates
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Import analysis timed out", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Import analysis failed", e)
            Result.failure(e)
        }
    }
}
