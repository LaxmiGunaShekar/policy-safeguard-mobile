package com.policysafeguard.mobile.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policysafeguard.mobile.model.AppSettings
import com.policysafeguard.mobile.ui.theme.PsColors

@Composable
fun PasteTextDialog(
    onDismiss: () -> Unit,
    onAnalyze: (text: String, title: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Paste Policy Text", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("App / Site Name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Privacy Policy or Terms text") },
                    placeholder = { Text("Paste text copied from any app or webpage…") },
                    minLines = 6,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (text.isNotBlank()) {
                        onAnalyze(text, title.ifBlank { "Pasted Policy" })
                    }
                },
                enabled = text.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = PsColors.Indigo)
            ) { Text("Analyze") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        shape = RoundedCornerShape(18.dp)
    )
}

@Composable
fun UrlScannerDialog(
    onDismiss: () -> Unit,
    onScan: (url: String) -> Unit
) {
    var url by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Scan Policy URL", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    "Enter any Privacy Policy or Terms page link. HTML boilerplate is stripped automatically.",
                    fontSize = 12.5.sp,
                    color = PsColors.TextSecondary
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("https://example.com/privacy") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (url.isNotBlank()) onScan(url) },
                enabled = url.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = PsColors.Indigo)
            ) { Text("Fetch & Scan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        shape = RoundedCornerShape(18.dp)
    )
}

@Composable
fun SettingsDialog(
    current: AppSettings,
    onDismiss: () -> Unit,
    onSave: (AppSettings) -> Unit
) {
    var apiKey by remember { mutableStateOf(current.geminiApiKey) }
    var model by remember { mutableStateOf(current.geminiModel) }
    var backendUrl by remember { mutableStateOf(current.backendUrl) }
    var autoDetect by remember { mutableStateOf(current.autoDetectEnabled) }
    var floatingPill by remember { mutableStateOf(current.floatingPillEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Settings & 3-Tier AI", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Rule scanning always works 100% offline. For AI Lawyer, Ask Q&A, and Screenshot OCR, configure Tier 1 (free Gemini key) or Tier 2 (your FastAPI backend). Otherwise Tier 3 offline summaries run automatically.",
                    fontSize = 12.sp,
                    color = PsColors.TextSecondary,
                    lineHeight = 17.sp
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("Tier 1: Free Gemini API Key") },
                    placeholder = { Text("AIza… (stored locally only)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Preferred Gemini Model") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = backendUrl,
                    onValueChange = { backendUrl = it },
                    label = { Text("Tier 2: FastAPI Backend URL (optional)") },
                    placeholder = { Text("http://192.168.1.5:8000") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto-detect policy screens", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = autoDetect, onCheckedChange = { autoDetect = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Show floating pill overlay", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = floatingPill, onCheckedChange = { floatingPill = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        AppSettings(
                            geminiApiKey = apiKey,
                            geminiModel = model,
                            backendUrl = backendUrl,
                            autoDetectEnabled = autoDetect,
                            floatingPillEnabled = floatingPill
                        )
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = PsColors.Indigo)
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        shape = RoundedCornerShape(18.dp)
    )
}
