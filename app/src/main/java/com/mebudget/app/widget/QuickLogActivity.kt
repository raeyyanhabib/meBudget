package com.mebudget.app.widget

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.mebudget.app.MainActivity
import com.mebudget.app.MeBudgetApp
import com.mebudget.app.R
import com.mebudget.app.data.local.LoanDirection
import com.mebudget.app.data.prefs.AppThemeMode
import com.mebudget.app.domain.voice.OnDeviceVoiceManager
import com.mebudget.app.ui.Formatters
import com.mebudget.app.ui.components.VoiceBar
import com.mebudget.app.ui.theme.MeBudgetIcons
import com.mebudget.app.ui.theme.MeBudgetTheme
import java.util.UUID
import kotlinx.coroutines.launch

/**
 * Translucent, write-only quick logging sheet launched from the home-screen widget.
 * Never shows saved financial data, skips App Lock, and finishes only after DB commit.
 */
class QuickLogActivity : AppCompatActivity() {

    private var voiceManager: OnDeviceVoiceManager? = null

    private var themeMode by mutableStateOf(AppThemeMode.SYSTEM)
    private var voiceLanguageTag by mutableStateOf("en-US")
    private var isVoiceMode by mutableStateOf(false)
    private var isListening by mutableStateOf(false)
    private var partialTranscript by mutableStateOf("")
    private var entryText by mutableStateOf("")
    private var statusMessage by mutableStateOf<String?>(null)
    private var statusError by mutableStateOf(false)
    private var showAppSettingsAction by mutableStateOf(false)
    private var showVoiceSettingsAction by mutableStateOf(false)
    private var isSaving by mutableStateOf(false)
    private var ready by mutableStateOf(false)

    private val micPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            beginVoiceListening()
        } else {
            isVoiceMode = false
            isListening = false
            statusMessage = getString(R.string.quick_log_mic_denied)
            statusError = false
            showAppSettingsAction = true
            showVoiceSettingsAction = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val container = (application as MeBudgetApp).container

        if (savedInstanceState != null) {
            entryText = savedInstanceState.getString(KEY_ENTRY_TEXT).orEmpty()
            isVoiceMode = savedInstanceState.getBoolean(KEY_VOICE_MODE, false)
            statusMessage = savedInstanceState.getString(KEY_STATUS_MESSAGE)
            statusError = savedInstanceState.getBoolean(KEY_STATUS_ERROR, false)
        } else {
            isVoiceMode = intent?.action == QuickLogActions.ACTION_QUICK_LOG_VOICE
        }

        voiceManager = OnDeviceVoiceManager(
            context = this,
            onPartialResult = { partial -> partialTranscript = partial },
            onFinalResult = { finalText ->
                isListening = false
                partialTranscript = ""
                handleSubmit(finalText, fromVoice = true)
            },
            onNoSpeech = {
                isListening = false
                isVoiceMode = false
                partialTranscript = ""
                statusMessage = getString(R.string.quick_log_no_speech)
                statusError = false
                showAppSettingsAction = false
                showVoiceSettingsAction = false
            },
            onError = {
                isListening = false
                isVoiceMode = false
                partialTranscript = ""
                statusMessage = getString(R.string.quick_log_voice_unavailable)
                statusError = true
                showAppSettingsAction = false
                showVoiceSettingsAction = true
            }
        )

        lifecycleScope.launch {
            val settings = container.settingsDataStore.readSettings()
            if (!settings.onboardingComplete) {
                startActivity(Intent(this@QuickLogActivity, MainActivity::class.java))
                finish()
                return@launch
            }
            themeMode = settings.themeMode
            voiceLanguageTag = settings.voiceLanguageTag
            ready = true

            if (isVoiceMode && savedInstanceState == null) {
                requestVoiceAndStart()
            }
        }

        setContent {
            val systemDark = isSystemInDarkTheme()
            val dark = when (themeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            MeBudgetTheme(darkTheme = dark) {
                if (ready) {
                    QuickLogSheet(
                        entryText = entryText,
                        isVoiceMode = isVoiceMode,
                        isListening = isListening,
                        partialTranscript = partialTranscript,
                        statusMessage = statusMessage,
                        statusError = statusError,
                        showAppSettingsAction = showAppSettingsAction,
                        showVoiceSettingsAction = showVoiceSettingsAction,
                        isSaving = isSaving,
                        onEntryTextChange = {
                            entryText = it
                            if (statusError) {
                                statusMessage = null
                                statusError = false
                            }
                        },
                        onSaveClick = { handleSubmit(entryText, fromVoice = false) },
                        onMicClick = { requestVoiceAndStart() },
                        onConfirmVoice = { voiceManager?.stopAndFinalize() },
                        onCancelVoice = {
                            voiceManager?.cancel()
                            isListening = false
                            isVoiceMode = false
                            partialTranscript = ""
                        },
                        onOpenAppSettings = {
                            val settingsIntent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", packageName, null)
                            )
                            runCatching { startActivity(settingsIntent) }
                        },
                        onOpenVoiceSettings = {
                            runCatching {
                                startActivity(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS))
                            }
                        },
                        onDismiss = {
                            voiceManager?.cancel()
                            finish()
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val wantVoice = intent.action == QuickLogActions.ACTION_QUICK_LOG_VOICE
        if (wantVoice) {
            requestVoiceAndStart()
        } else {
            voiceManager?.cancel()
            isListening = false
            isVoiceMode = false
            partialTranscript = ""
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_ENTRY_TEXT, entryText)
        outState.putBoolean(KEY_VOICE_MODE, isVoiceMode)
        outState.putString(KEY_STATUS_MESSAGE, statusMessage)
        outState.putBoolean(KEY_STATUS_ERROR, statusError)
    }

    override fun onStop() {
        if (isListening) {
            voiceManager?.cancel()
            isListening = false
        }
        super.onStop()
    }

    override fun onDestroy() {
        voiceManager?.destroy()
        voiceManager = null
        super.onDestroy()
    }

    private fun requestVoiceAndStart() {
        statusMessage = null
        statusError = false
        showAppSettingsAction = false
        showVoiceSettingsAction = false
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            beginVoiceListening()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun beginVoiceListening() {
        isVoiceMode = true
        isListening = true
        partialTranscript = ""
        voiceManager?.startListening(voiceLanguageTag)
    }

    private fun handleSubmit(rawInput: String, fromVoice: Boolean) {
        if (isSaving) return
        val clean = rawInput.trim()
        if (clean.isEmpty()) return
        lifecycleScope.launch {
            isSaving = true
            try {
                val container = (application as MeBudgetApp).container
                val parsed = container.saveEntryUseCase.parseForConfirmation(clean)
                if (parsed == null) {
                    if (fromVoice) {
                        entryText = clean
                        isVoiceMode = false
                    }
                    statusMessage = getString(R.string.quick_log_no_amount)
                    statusError = true
                    return@launch
                }

                val isAllowance = parsed.type == "ALLOWANCE"
                val isLoan = parsed.type == "LOAN"
                val isBorrowed = isLoan && parsed.loanDirection == LoanDirection.TAKEN
                val amountText = Formatters.formatMoney(
                    parsed.amount,
                    parsed.currencyCode,
                    showPlus = isAllowance
                )
                val label = when {
                    isBorrowed -> "Loan from ${parsed.personName ?: "Person"}"
                    isLoan -> "Loan to ${parsed.personName ?: "Person"}"
                    parsed.categoryName != null -> parsed.categoryName
                    isAllowance -> "Allowance"
                    else -> "Expense"
                }

                val draft = PendingWidgetDraft(
                    draftId = UUID.randomUUID().toString(),
                    rawInput = parsed.rawInput,
                    titleLine = "$amountText  $label",
                    noteLine = parsed.displayText,
                    createdAtMillis = System.currentTimeMillis()
                )
                PendingWidgetDraftStore.save(this@QuickLogActivity, draft)
                QuickLogWidgetUpdater.updateAll(this@QuickLogActivity)
                finish()
            } catch (_: Throwable) {
                if (fromVoice) {
                    entryText = clean
                    isVoiceMode = false
                }
                statusMessage = getString(R.string.quick_log_save_failed)
                statusError = true
            } finally {
                isSaving = false
            }
        }
    }

    private companion object {
        const val KEY_ENTRY_TEXT = "quick_log_entry_text"
        const val KEY_VOICE_MODE = "quick_log_voice_mode"
        const val KEY_STATUS_MESSAGE = "quick_log_status_message"
        const val KEY_STATUS_ERROR = "quick_log_status_error"
    }
}

@Composable
private fun QuickLogSheet(
    entryText: String,
    isVoiceMode: Boolean,
    isListening: Boolean,
    partialTranscript: String,
    statusMessage: String?,
    statusError: Boolean,
    showAppSettingsAction: Boolean,
    showVoiceSettingsAction: Boolean,
    isSaving: Boolean,
    onEntryTextChange: (String) -> Unit,
    onSaveClick: () -> Unit,
    onMicClick: () -> Unit,
    onConfirmVoice: () -> Unit,
    onCancelVoice: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenVoiceSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(isVoiceMode, isListening) {
        if (!isVoiceMode && !isListening) {
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onDismiss
            )
            .imePadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = {}
                ),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.widget_add_expense),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = MeBudgetIcons.Close,
                            contentDescription = stringResource(R.string.action_cancel),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (isVoiceMode && isListening) {
                    VoiceBar(
                        partialText = partialTranscript,
                        onConfirm = onConfirmVoice,
                        onCancel = onCancelVoice
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = entryText,
                            onValueChange = onEntryTextChange,
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.quick_entry_hint),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            },
                            singleLine = true,
                            enabled = !isSaving,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { onSaveClick() }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(focusRequester)
                        )
                        Surface(
                            onClick = onMicClick,
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = MeBudgetIcons.Mic,
                                    contentDescription = stringResource(R.string.widget_voice_cd),
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    if (!statusMessage.isNullOrBlank()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = statusMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (statusError) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            if (showAppSettingsAction) {
                                TextButton(onClick = onOpenAppSettings) {
                                    Text(stringResource(R.string.quick_log_open_settings))
                                }
                            }
                            if (showVoiceSettingsAction) {
                                TextButton(onClick = onOpenVoiceSettings) {
                                    Text(stringResource(R.string.quick_log_voice_settings))
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (entryText.isNotBlank() && !isSaving) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = MeBudgetIcons.Delete,
                                    contentDescription = stringResource(R.string.action_delete),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else {
                            Box(modifier = Modifier.size(48.dp))
                        }

                        Button(
                            onClick = onSaveClick,
                            enabled = !isSaving && entryText.isNotBlank(),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onSecondary
                                )
                            } else {
                                Text(stringResource(R.string.action_save))
                            }
                        }
                    }
                }
            }
        }
    }
}
