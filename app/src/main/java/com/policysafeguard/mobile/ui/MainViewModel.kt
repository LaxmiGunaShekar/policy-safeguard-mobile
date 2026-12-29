package com.policysafeguard.mobile.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.policysafeguard.mobile.PolicySafeguardApp
import com.policysafeguard.mobile.data.HybridAiService
import com.policysafeguard.mobile.data.UrlPolicyFetcher
import com.policysafeguard.mobile.engine.RiskEngine
import com.policysafeguard.mobile.model.AiSummaryResult
import com.policysafeguard.mobile.model.AppSettings
import com.policysafeguard.mobile.model.QaMessage
import com.policysafeguard.mobile.model.RiskReport
import com.policysafeguard.mobile.model.ScanRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MainUiState(
    val settings: AppSettings = AppSettings(),
    val history: List<ScanRecord> = emptyList(),
    val currentReport: RiskReport? = null,
    val currentText: String = "",
    val previousScore: Int? = null,
    val aiSummary: AiSummaryResult? = null,
    val aiLoading: Boolean = false,
    val qaMessages: List<QaMessage> = emptyList(),
    val qaLoading: Boolean = false,
    val busyMessage: String? = null,
    val errorMessage: String? = null,
    val activeTab: Int = 0
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val store = (application as PolicySafeguardApp).store
    private val _state = MutableStateFlow(
        MainUiState(
            settings = store.loadSettings(),
            history = store.loadHistory()
        )
    )
    val state: StateFlow<MainUiState> = _state.asStateFlow()

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    fun selectTab(index: Int) {
        _state.value = _state.value.copy(activeTab = index)
    }

    fun goHome() {
        _state.value = _state.value.copy(
            currentReport = null,
            aiSummary = null,
            qaMessages = emptyList(),
            activeTab = 0,
            errorMessage = null
        )
    }

    fun saveSettings(settings: AppSettings) {
        store.saveSettings(settings)
        _state.value = _state.value.copy(settings = settings)
    }

    fun clearHistory() {
        store.clearHistory()
        _state.value = _state.value.copy(history = emptyList())
    }

    fun analyzeText(
        text: String,
        label: String = "Pasted Policy",
        url: String = "",
        contextOverride: String? = null,
        saveToHistory: Boolean = true
    ) {
        val report = RiskEngine.analyze(
            rawText = text,
            url = url,
            sourceLabel = label,
            contextOverride = contextOverride
        )
        val record = if (saveToHistory && text.isNotBlank()) store.saveScan(report, text) else null
        _state.value = _state.value.copy(
            currentReport = report,
            currentText = text,
            previousScore = record?.previousScore ?: _state.value.previousScore,
            history = if (record != null) store.loadHistory() else _state.value.history,
            aiSummary = null,
            qaMessages = emptyList(),
            activeTab = if (contextOverride != null) _state.value.activeTab else 0,
            busyMessage = null,
            errorMessage = null
        )
    }

    fun changeContext(contextKey: String) {
        val report = _state.value.currentReport ?: return
        val text = _state.value.currentText
        val updated = RiskEngine.analyze(
            rawText = text,
            url = report.sourceUrl,
            sourceLabel = report.sourceLabel,
            contextOverride = contextKey
        )
        _state.value = _state.value.copy(
            currentReport = updated,
            aiSummary = null
        )
    }

    fun openHistoryRecord(record: ScanRecord) {
        if (record.policyText.isBlank()) return
        val report = RiskEngine.analyze(
            rawText = record.policyText,
            url = record.url,
            sourceLabel = record.label
        )
        _state.value = _state.value.copy(
            currentReport = report,
            currentText = record.policyText,
            previousScore = record.previousScore,
            aiSummary = null,
            qaMessages = emptyList(),
            activeTab = 0
        )
    }

    fun analyzeUrl(rawUrl: String) {
        if (rawUrl.isBlank()) {
            _state.value = _state.value.copy(errorMessage = "Please enter a valid policy URL.")
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(busyMessage = "Fetching policy from URL…", errorMessage = null)
            val result = UrlPolicyFetcher.fetch(rawUrl)
            result.onSuccess { fetched ->
                analyzeText(
                    text = fetched.text,
                    label = fetched.title,
                    url = fetched.finalUrl
                )
            }.onFailure { err ->
                _state.value = _state.value.copy(
                    busyMessage = null,
                    errorMessage = err.message ?: "Failed to fetch URL."
                )
            }
        }
    }

    fun analyzeScreenshot(uri: Uri) {
        viewModelScope.launch {
            _state.value = _state.value.copy(busyMessage = "Reading screenshot via OCR…", errorMessage = null)
            val readResult = withContext(Dispatchers.IO) {
                runCatching {
                    val cr = getApplication<Application>().contentResolver
                    val mime = cr.getType(uri) ?: "image/png"
                    val bytes = cr.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Could not read selected image.")
                    bytes to mime
                }
            }
            readResult.onFailure {
                _state.value = _state.value.copy(busyMessage = null, errorMessage = it.message)
                return@launch
            }
            val (bytes, mime) = readResult.getOrThrow()
            val ocr = HybridAiService.extractTextFromImage(bytes, mime, _state.value.settings)
            ocr.onSuccess { extracted ->
                analyzeText(
                    text = extracted,
                    label = "Screenshot OCR"
                )
            }.onFailure { err ->
                _state.value = _state.value.copy(
                    busyMessage = null,
                    errorMessage = err.message ?: "Screenshot OCR failed."
                )
            }
        }
    }

    fun generateAiSummary() {
        val report = _state.value.currentReport ?: return
        val text = _state.value.currentText
        viewModelScope.launch {
            _state.value = _state.value.copy(aiLoading = true)
            val result = HybridAiService.summarize(text, report, _state.value.settings)
            _state.value = _state.value.copy(aiSummary = result, aiLoading = false)
        }
    }

    fun askQuestion(question: String) {
        val q = question.trim()
        val report = _state.value.currentReport ?: return
        val text = _state.value.currentText
        if (q.isEmpty()) return

        viewModelScope.launch {
            val msgs = _state.value.qaMessages + QaMessage(isUser = true, text = q)
            _state.value = _state.value.copy(qaMessages = msgs, qaLoading = true)
            val (answer, source) = HybridAiService.ask(text, q, report, _state.value.settings)
            _state.value = _state.value.copy(
                qaMessages = msgs + QaMessage(isUser = false, text = answer, source = source),
                qaLoading = false
            )
        }
    }

    fun runDemoLoanPolicy() {
        val sample = """
            CashQuick Instant Loan & Credit Services - Privacy Policy & Terms of Service
            To evaluate loan eligibility, we may access your contact list and phone book to verify your identity.
            The app may collect and read your SMS messages and call logs for fraud prevention purposes.
            We collect continuous location data including background location tracking for risk assessment.
            We may collect biometric data including fingerprint and face scan for verification.
            We may monetize user data and share your personal data and information with third-party marketing partners, advertisers, and data brokers.
            In case of default, we reserve the right to contact your contacts, friends, or family members regarding your outstanding balance.
            You authorize automatic debit of repayment amounts from your linked bank account.
            Additional processing fees and service charges may apply. Late fees and penalty charges of up to 36% per annum will apply.
            We retain your personal data indefinitely. We may terminate your account at any time without notice and with no refund.
            All disputes shall be resolved through mandatory binding arbitration and you waive your right to file a class-action lawsuit.
            We may modify these terms at any time without prior notice. Continued use constitutes acceptance.
        """.trimIndent()
        analyzeText(sample, label = "CashQuick Loan (Demo)", url = "https://cashquick-loans.example/privacy")
    }
}
