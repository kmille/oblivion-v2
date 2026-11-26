package oblivion.v2.feature.guard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import oblivion.v2.R
import oblivion.v2.core.guard.GuardConfig
import oblivion.v2.core.guard.SecretConfig
import oblivion.v2.ui.settings.SettingsLinks

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuardScreen(
    onBack: () -> Unit,
    vm: GuardViewModel = hiltViewModel(),
) {
    val config by vm.config.collectAsStateWithLifecycle()
    val accessibilityEnabled by vm.accessibilityEnabled.collectAsStateWithLifecycle()
    val showPasswordOk by vm.showPasswordOk.collectAsStateWithLifecycle()
    val ctx = LocalContext.current

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshRuntimeState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.guard_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            MasterSection(
                config = config,
                accessibilityEnabled = accessibilityEnabled,
                onMasterToggle = vm::setMasterEnabled,
                onOpenAccessibility = {
                    runCatching { ctx.startActivity(vm.openAccessibilitySettingsIntent()) }
                },
                onOpenAppInfo = { SettingsLinks.openAppInfo(ctx) },
            )

            SecretSection(
                kind = GuardViewModel.Kind.PIN,
                secret = config.pin,
                onToggle = vm::setPinEnabled,
                onSave = { secret, real -> vm.saveSecret(GuardViewModel.Kind.PIN, secret, real) },
            )

            SecretSection(
                kind = GuardViewModel.Kind.PASSWORD,
                secret = config.password,
                onToggle = vm::setPasswordEnabled,
                onSave = { secret, real -> vm.saveSecret(GuardViewModel.Kind.PASSWORD, secret, real) },
                showPasswordOk = showPasswordOk,
                onOpenShowPassword = { SettingsLinks.openShowPassword(ctx) },
            )
        }
    }
}

@Composable
private fun MasterSection(
    config: GuardConfig,
    accessibilityEnabled: Boolean,
    onMasterToggle: (Boolean) -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenAppInfo: () -> Unit,
) {
    Card {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.guard_master_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = config.masterEnabled,
                    onCheckedChange = onMasterToggle,
                )
            }
            Text(
                text = stringResource(R.string.guard_master_desc),
                style = MaterialTheme.typography.bodySmall,
            )
            Divider()
            Text(
                text = stringResource(
                    if (accessibilityEnabled) R.string.guard_accessibility_ok
                    else R.string.guard_accessibility_off
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = if (accessibilityEnabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                },
                fontWeight = FontWeight.Bold,
            )
            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenAccessibility,
            ) {
                Text(text = stringResource(R.string.guard_open_accessibility))
            }
            if (!accessibilityEnabled) {
                // Sideloaded apps: the accessibility switch is greyed out until
                // "Allow restricted settings" is chosen in the app info menu.
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenAppInfo,
                ) {
                    Text(text = stringResource(R.string.guard_open_app_info))
                }
            }
        }
    }
}

/**
 * One duress code: the PIN (digits) or the password (any characters). Both work
 * the same way; they differ in the allowed characters and in the texts.
 */
@Composable
private fun SecretSection(
    kind: GuardViewModel.Kind,
    secret: SecretConfig,
    onToggle: (Boolean) -> Unit,
    onSave: (secret: String, realSecret: String) -> GuardViewModel.SaveResult,
    showPasswordOk: Boolean = true,
    onOpenShowPassword: () -> Unit = {},
) {
    val isPassword = kind == GuardViewModel.Kind.PASSWORD
    var secretInput by remember { mutableStateOf("") }
    var realSecretInput by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<GuardViewModel.SaveResult?>(null) }

    // PIN: digits only. Password: everything the keyboard offers.
    val accept: (String) -> String = { text ->
        if (isPassword) text.take(MAX_INPUT_LENGTH) else text.filter(Char::isDigit).take(MAX_INPUT_LENGTH)
    }
    val keyboard = KeyboardOptions(
        keyboardType = if (isPassword) KeyboardType.Password else KeyboardType.NumberPassword,
    )

    Card {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(if (isPassword) R.string.guard_password_title else R.string.guard_pin_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = secret.enabled,
                    enabled = secret.configured,
                    onCheckedChange = onToggle,
                )
            }
            Text(
                text = stringResource(if (isPassword) R.string.guard_password_desc else R.string.guard_pin_desc),
                style = MaterialTheme.typography.bodySmall,
            )
            if (isPassword && secret.configured && secret.prefixHash.isEmpty()) {
                // Saved by an earlier version: without the prefix hash it cannot trigger.
                Text(
                    text = stringResource(R.string.guard_password_resave),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (isPassword && !showPasswordOk) {
                // Only the password needs Android's "Show passwords"; the PIN does not.
                Text(
                    text = stringResource(R.string.guard_password_show_warn),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold,
                )
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenShowPassword,
                ) {
                    Text(text = stringResource(R.string.dash_warn_open_settings))
                }
            }
            Text(
                text = stringResource(if (secret.configured) R.string.guard_secret_saved_state else R.string.guard_secret_not_saved_state),
                style = MaterialTheme.typography.bodySmall,
                color = if (secret.configured) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )

            OutlinedTextField(
                value = secretInput,
                onValueChange = { secretInput = accept(it); result = null },
                label = { Text(stringResource(if (isPassword) R.string.guard_password_input_label else R.string.guard_pin_input_label)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = keyboard,
                modifier = Modifier.fillMaxWidth(),
                supportingText = {
                    Text(
                        text = stringResource(
                            if (isPassword) R.string.guard_password_min_hint else R.string.guard_pin_min_hint,
                            GuardConfig.MIN_SECRET_LENGTH,
                        ),
                    )
                },
            )

            OutlinedTextField(
                value = realSecretInput,
                onValueChange = { realSecretInput = accept(it); result = null },
                label = { Text(stringResource(if (isPassword) R.string.guard_real_password_label else R.string.guard_real_pin_label)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = keyboard,
                modifier = Modifier.fillMaxWidth(),
                supportingText = { Text(text = stringResource(R.string.guard_real_secret_hint)) },
            )

            result?.let { saveResult ->
                val (message, isError) = when (saveResult) {
                    GuardViewModel.SaveResult.SAVED -> R.string.guard_secret_saved to false
                    GuardViewModel.SaveResult.CLEARED -> R.string.guard_secret_cleared to false
                    GuardViewModel.SaveResult.TOO_SHORT -> R.string.guard_secret_err_short to true
                    GuardViewModel.SaveResult.ENDS_REAL_SECRET -> R.string.guard_secret_err_ends_real to true
                    GuardViewModel.SaveResult.REAL_SECRET_MISSING -> R.string.guard_secret_err_real_missing to true
                }
                Text(
                    text = stringResource(message),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = {
                        result = onSave(secretInput, realSecretInput)
                        if (result == GuardViewModel.SaveResult.SAVED) {
                            secretInput = ""
                            realSecretInput = ""
                        }
                    },
                    enabled = secretInput.isNotEmpty(),
                ) {
                    Text(stringResource(R.string.guard_secret_save))
                }
                if (secret.configured) {
                    TextButton(
                        onClick = {
                            result = onSave("", "")
                            secretInput = ""
                            realSecretInput = ""
                        },
                    ) {
                        Text(stringResource(R.string.guard_secret_clear))
                    }
                }
            }
        }
    }
}

private const val MAX_INPUT_LENGTH = 64
