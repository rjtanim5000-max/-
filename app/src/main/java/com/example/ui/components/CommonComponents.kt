package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.L
import com.example.data.ListingCategory
import com.example.data.ServiceListing
import java.io.ByteArrayOutputStream
import java.nio.charset.Charset
import java.util.zip.ZipInputStream

fun categoryIcon(category: ListingCategory): ImageVector = when (category) {
    ListingCategory.JOB -> Icons.Default.Work
    ListingCategory.HEALTH -> Icons.Default.LocalHospital
    ListingCategory.LOCAL_SERVICE -> Icons.Default.Build
    ListingCategory.EDUCATION -> Icons.Default.School
    ListingCategory.MARKET -> Icons.Default.ShoppingBag
    ListingCategory.LOCATION -> Icons.Default.Map
}

fun openGoogleMaps(context: Context, query: String) {
    val encoded = Uri.encode(query.ifBlank { "Bangladesh" })
    val geoUri = Uri.parse("geo:0,0?q=$encoded")
    val intent = Intent(Intent.ACTION_VIEW, geoUri)
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$encoded")
        context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
    }
}

fun dialPhone(context: Context, phone: String) {
    if (phone.isBlank()) return
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phone)}"))
    context.startActivity(intent)
}

@Composable
fun CategoryPill(category: ListingCategory, lang: AppLanguage) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(999.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = categoryIcon(category),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = category.label(lang),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
fun SampleBadge(lang: AppLanguage) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = L.pick(lang, "নমুনা তথ্য", "Sample"),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun ListingCard(
    listing: ServiceListing,
    lang: AppLanguage,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val category = listing.categoryEnum()
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("listing_card_${listing.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryPill(category = category, lang = lang)
                    if (listing.sampleRecord) {
                        SampleBadge(lang = lang)
                    }
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("fav_toggle_${listing.id}")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = L.pick(lang, "সংরক্ষণ করুন", "Save"),
                        tint = if (isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = listing.displayTitle(lang),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = listing.displaySummary(lang),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = listing.district.ifBlank { "বাংলাদেশ" },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (listing.priceOrSalary.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = listing.priceOrSalary,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListingDetailSheet(
    listing: ServiceListing,
    lang: AppLanguage,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onReport: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryPill(category = listing.categoryEnum(), lang = lang)
                if (listing.sampleRecord) SampleBadge(lang)
            }
            Text(
                text = listing.displayTitle(lang),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            if (listing.subCategory.isNotBlank()) {
                Text(
                    text = listing.subCategory,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Text(
                text = listing.displaySummary(lang),
                style = MaterialTheme.typography.bodyLarge
            )

            if (listing.eligibilityOrDetails.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = L.pick(lang, "যোগ্যতা ও বিস্তারিত", "Eligibility & Details"),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = listing.eligibilityOrDetails,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            if (listing.address.isNotBlank() || listing.district.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = listOf(listing.address, listing.district).filter { it.isNotBlank() }.joinToString(", "),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            if (listing.priceOrSalary.isNotBlank()) {
                Text(
                    text = "${L.pick(lang, "বেতন / মূল্য", "Salary / Fee")}: ${listing.priceOrSalary}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (listing.contactPhone.isNotBlank()) {
                    Button(
                        onClick = { dialPhone(context, listing.contactPhone) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(listing.contactPhone)
                    }
                }
                Button(
                    onClick = {
                        val q = listing.mapQuery.ifBlank { "${listing.titleEn} ${listing.address} ${listing.district} Bangladesh" }
                        openGoogleMaps(context, q)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(L.pick(lang, "ম্যাপে দেখুন", "Directions"))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (isFavorite) L.pick(lang, "সংরক্ষিত", "Saved")
                        else L.pick(lang, "সংরক্ষণ করুন", "Save")
                    )
                }
                OutlinedButton(
                    onClick = { onReport(listing.id) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(L.pick(lang, "রিপোর্ট করুন", "Report"))
                }
            }
        }
    }
}

object DocumentImportHelper {
    data class ExtractedFilePayload(
        val fileName: String,
        val fileType: String,
        val extractedText: String,
        val bitmap: Bitmap?
    )

    fun readUriForAi(context: Context, uri: Uri): ExtractedFilePayload {
        val resolver = context.contentResolver
        var fileName = "uploaded_file"
        resolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) {
                fileName = cursor.getString(idx) ?: fileName
            }
        }
        val mime = resolver.getType(uri) ?: ""
        val lower = fileName.lowercase()

        return when {
            mime.startsWith("image/") || lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".webp") -> {
                val bmp = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                val scaled = bmp?.let { scaleBitmapMax(it, 1280) }
                ExtractedFilePayload(fileName, "IMAGE", "Image upload: $fileName", scaled)
            }
            lower.endsWith(".xlsx") -> {
                val xmlText = extractXlsxText(context, uri)
                ExtractedFilePayload(fileName, "XLSX", xmlText.ifBlank { "Empty XLSX" }, null)
            }
            lower.endsWith(".pdf") -> {
                val rawPdfBytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                val asciiStrings = extractReadableStringsFromBinary(rawPdfBytes)
                ExtractedFilePayload(fileName, "PDF", asciiStrings.ifBlank { "PDF file: $fileName (${rawPdfBytes.size} bytes)" }, null)
            }
            lower.endsWith(".json") -> {
                val text = resolver.openInputStream(uri)?.use { it.bufferedReader().readText() }.orEmpty()
                ExtractedFilePayload(fileName, "JSON", text, null)
            }
            lower.endsWith(".csv") -> {
                val text = resolver.openInputStream(uri)?.use { it.bufferedReader().readText() }.orEmpty()
                ExtractedFilePayload(fileName, "CSV", text, null)
            }
            else -> {
                val text = resolver.openInputStream(uri)?.use { it.bufferedReader().readText() }.orEmpty()
                ExtractedFilePayload(fileName, "TEXT", text, null)
            }
        }
    }

    private fun extractXlsxText(context: Context, uri: Uri): String {
        val sb = StringBuilder()
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        if (entry.name.endsWith(".xml") && (entry.name.contains("sharedStrings") || entry.name.contains("sheet"))) {
                            val bytes = zip.readBytes()
                            val xml = String(bytes, Charset.forName("UTF-8"))
                            val stripped = xml.replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ")
                            sb.appendLine(stripped.take(6000))
                        }
                        entry = zip.nextEntry
                    }
                }
            }
        } catch (_: Exception) {
        }
        return sb.toString().take(12000)
    }

    private fun extractReadableStringsFromBinary(bytes: ByteArray): String {
        val text = String(bytes, Charset.forName("UTF-8"))
        val matches = Regex("[\\p{L}\\p{N}\\p{Punct} ]{6,}").findAll(text)
            .map { it.value.trim() }
            .filter { !it.startsWith("%PDF") && !it.contains("endobj") && !it.contains("stream") }
            .take(250)
            .joinToString("\n")
        return matches.take(10000)
    }

    fun scaleBitmapMax(bitmap: Bitmap, maxDim: Int): Bitmap {
        val ratio = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height, 1f)
        if (ratio >= 1f) return bitmap
        val w = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val h = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }

    fun encodeImageToBase64(context: Context, uri: Uri): String? {
        val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return null
        val scaled = scaleBitmapMax(bmp, 400)
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    fun decodeBase64ToBitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }
}
