package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.L
import com.example.ui.components.DocumentImportHelper
import com.example.viewmodel.AiTaskState
import com.example.viewmodel.ChatMessage

@Composable
fun AiAssistantScreen(
    lang: AppLanguage,
    messages: List<ChatMessage>,
    chatState: AiTaskState,
    toolState: AiTaskState,
    onSendMessage: (String) -> Unit,
    onSummarizeDocument: (String, Bitmap?) -> Unit,
    onResetTool: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_ai_assistant_banner),
                contentDescription = "Jonosathi Gemini AI Banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x9908224A))
                    .padding(16.dp),
                contentAlignment = Alignment.BottomStart
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFF4ADE80)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = L.pick(lang, "জনসাথী AI সহায়ক (Gemini)", "Jonosathi AI Assistant (Gemini)"),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = L.pick(lang, "বাংলায় যেকোনো প্রশ্ন বা ডকুমেন্ট সারসংক্ষেপ করুন", "Ask anything in Bengali or summarize documents"),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
            }
        }

        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(L.pick(lang, "AI চ্যাট", "AI Chat")) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(L.pick(lang, "ডকুমেন্ট সারসংক্ষেপ", "Summarize Doc")) }
            )
        }

        if (selectedTab == 0) {
            AiChatTab(
                lang = lang,
                messages = messages,
                chatState = chatState,
                onSendMessage = onSendMessage
            )
        } else {
            AiSummarizerTab(
                lang = lang,
                toolState = toolState,
                onSummarizeDocument = onSummarizeDocument,
                onResetTool = onResetTool
            )
        }
    }
}

@Composable
private fun AiChatTab(
    lang: AppLanguage,
    messages: List<ChatMessage>,
    chatState: AiTaskState,
    onSendMessage: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }
    val suggestions = if (lang == AppLanguage.BENGALI) {
        listOf(
            "সরকারি চাকরির ভাইভা প্রস্তুতি কীভাবে নেব?",
            "ভালো বাংলা-ইংরেজি সিভি লেখার নিয়ম কী?",
            "ডেঙ্গু জ্বরের প্রাথমিক সতর্কতা কী কী?",
            "জরুরি প্রয়োজনে বাংলাদেশের হেল্পলাইন নম্বরগুলো কী?"
        )
    } else {
        listOf(
            "How do I prepare for a Bangladesh govt job interview?",
            "Tips for writing an ATS-friendly CV?",
            "Emergency helpline numbers in Bangladesh?",
            "How to use Jonosathi BD services?"
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(suggestions) { tip ->
                AssistChip(
                    onClick = { onSendMessage(tip) },
                    label = { Text(tip, maxLines = 1) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Text(
                            text = L.pick(
                                lang,
                                "আসসালামু আলাইকুম! আমি জনসাথী AI। চাকরি, পড়াশোনা, স্বাস্থ্য সচেতনতা বা অ্যাপের যেকোনো তথ্য খুঁজতে আমাকে বাংলায় প্রশ্ন করুন।",
                                "Hello! I am Jonosathi AI. Ask me about jobs, education, health awareness, or finding services in Bangladesh."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = if (msg.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        tonalElevation = if (msg.isUser) 0.dp else 2.dp,
                        modifier = Modifier.fillMaxWidth(0.86f)
                    ) {
                        Text(
                            text = msg.text,
                            color = if (msg.isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            when (chatState) {
                is AiTaskState.Loading -> {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(L.pick(lang, "উত্তর তৈরি হচ্ছে...", "Thinking..."), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                is AiTaskState.Streaming -> {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(0.88f)
                        ) {
                            Text(
                                text = chatState.text,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
                is AiTaskState.Error -> {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = chatState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
                else -> {}
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(L.pick(lang, "আপনার প্রশ্ন লিখুন...", "Type your question...")) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_chat_input"),
                maxLines = 3,
                shape = RoundedCornerShape(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    val q = input.trim()
                    if (q.isNotEmpty()) {
                        input = ""
                        onSendMessage(q)
                    }
                },
                enabled = chatState !is AiTaskState.Loading && chatState !is AiTaskState.Streaming,
                modifier = Modifier.testTag("ai_chat_send")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = L.pick(lang, "পাঠান", "Send"),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun AiSummarizerTab(
    lang: AppLanguage,
    toolState: AiTaskState,
    onSummarizeDocument: (String, Bitmap?) -> Unit,
    onResetTool: () -> Unit
) {
    val context = LocalContext.current
    var docText by remember { mutableStateOf("") }
    var pickedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pickedFileName by remember { mutableStateOf("") }

    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val payload = DocumentImportHelper.readUriForAi(context, uri)
            pickedFileName = payload.fileName
            docText = payload.extractedText
            pickedBitmap = payload.bitmap
            onResetTool()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val payload = DocumentImportHelper.readUriForAi(context, uri)
            pickedFileName = payload.fileName
            pickedBitmap = payload.bitmap
            onResetTool()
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
            text = L.pick(lang, "নথি, নোটিশ বা ছবি সারসংক্ষেপ করুন", "Summarize Any Notice, PDF, Text or Image"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    docPicker.launch(arrayOf("text/*", "application/json", "application/pdf", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(L.pick(lang, "ফাইল বাছুন", "Pick File"))
            }
            OutlinedButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(L.pick(lang, "ছবি বাছুন", "Pick Photo"))
            }
        }

        if (pickedFileName.isNotBlank()) {
            Text(
                text = "${L.pick(lang, "নির্বাচিত ফাইল", "Selected")}: $pickedFileName",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        pickedBitmap?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Selected Document Image",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
        }

        OutlinedTextField(
            value = docText,
            onValueChange = { docText = it },
            label = { Text(L.pick(lang, "অথবা এখানে লেখা পেস্ট করুন", "Or paste document text here")) },
            minLines = 4,
            maxLines = 8,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = { onSummarizeDocument(docText, pickedBitmap) },
            enabled = (docText.isNotBlank() || pickedBitmap != null) && toolState !is AiTaskState.Loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Description, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(L.pick(lang, "Gemini দিয়ে সারসংক্ষেপ করুন", "Summarize with Gemini"))
        }

        when (toolState) {
            is AiTaskState.Loading -> CircularProgressIndicator()
            is AiTaskState.Success -> {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Text(
                        text = toolState.text,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            is AiTaskState.Error -> {
                Text(toolState.message, color = MaterialTheme.colorScheme.error)
            }
            else -> {}
        }
    }
}
