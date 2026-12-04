package com.budgeddubs.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Rule
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.budgeddubs.app.data.db.AccountEntity
import com.budgeddubs.app.data.db.AppSettingsEntity
import com.budgeddubs.app.data.db.BankImportRuleEntity
import com.budgeddubs.app.data.db.CategoryEntity
import com.budgeddubs.app.data.db.ExchangeRateEntity
import com.budgeddubs.app.data.model.RateSource
import com.budgeddubs.app.data.model.TransactionType
import com.budgeddubs.app.data.repository.ImportMode
import com.budgeddubs.app.domain.BankCsvImporter
import com.budgeddubs.app.domain.ParsedBankCsvRow
import com.budgeddubs.app.security.AppLockManager
import com.budgeddubs.app.ui.components.MoneyFormatters
import com.budgeddubs.app.ui.components.SectionHeader
import com.budgeddubs.app.ui.components.SemanticBadge
import com.budgeddubs.app.ui.components.SemanticTone
import com.budgeddubs.app.ui.components.TallerCard
import com.budgeddubs.app.ui.theme.LocalTallerStyle
import java.time.LocalDate
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun SettingsScreen(
    settings: AppSettingsEntity,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    exchangeRates: List<ExchangeRateEntity>,
    bankImportRules: List<BankImportRuleEntity>,
    statusMessage: String?,
    onClearStatusMessage: () -> Unit,
    onUpdateSettings: ((AppSettingsEntity) -> AppSettingsEntity) -> Unit,
    onSaveExchangeRate: (ExchangeRateEntity) -> Unit,
    onDeleteExchangeRate: (ExchangeRateEntity) -> Unit,
    onRefreshOnlineRates: () -> Unit,
    onExportJsonToText: (onReady: (String) -> Unit) -> Unit,
    onExportCsvToText: (onReady: (String) -> Unit) -> Unit,
    onImportJsonFromText: (rawJson: String, mode: ImportMode) -> Unit,
    onSaveBankRule: (BankImportRuleEntity) -> Unit,
    onDeleteBankRule: (BankImportRuleEntity) -> Unit,
    onImportBankCsvRows: (rows: List<ParsedBankCsvRow>, accountId: Long, currency: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val style = LocalTallerStyle.current
    val canUseBiometrics = remember { AppLockManager.canUseBiometrics(context) }

    var showVisualStudio by remember { mutableStateOf(false) }
    var showRateDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showRuleDialog by remember { mutableStateOf(false) }
    var pendingJsonImportText by remember { mutableStateOf<String?>(null) }
    var pendingBankCsvRows by remember { mutableStateOf<List<ParsedBankCsvRow>?>(null) }

    // SAF Launchers (Android system file picker — zero storage permissions needed!)
    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportJsonToText { jsonText ->
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(jsonText.toByteArray(Charsets.UTF_8)) }
                }
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            onExportCsvToText { csvText ->
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(csvText.toByteArray(Charsets.UTF_8)) }
                }
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull()
            if (!content.isNullOrBlank()) {
                pendingJsonImportText = content
            }
        }
    }

    val importBankCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull()
            if (!content.isNullOrBlank()) {
                val defaultExpCat = categories.firstOrNull { it.name.contains("Otros gastos", ignoreCase = true) }?.id
                    ?: categories.firstOrNull()?.id
                val defaultIncCat = categories.firstOrNull { it.name.contains("Otros ingresos", ignoreCase = true) }?.id
                val rows = BankCsvImporter.parseCsv(
                    rawCsv = content,
                    rules = bankImportRules,
                    defaultExpenseCategoryId = defaultExpCat,
                    defaultIncomeCategoryId = defaultIncCat,
                )
                pendingBankCsvRows = rows
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Local permission handled gracefully */ }

    val daysSinceBackup = remember(settings.lastBackupEpochMillis) {
        settings.lastBackupEpochMillis?.let {
            TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - it)
        }
    }
    val backupOverdue = settings.backupReminderDays > 0 &&
        (daysSinceBackup == null || daysSinceBackup >= settings.backupReminderDays)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(style.sectionSpacing),
    ) {
        item {
            Column {
                Text("Ajustes", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Budged dubs · 100% local · Español (México)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (!statusMessage.isNullOrBlank()) {
            item {
                TallerCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = statusMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onClearStatusMessage) { Text("OK") }
                    }
                }
            }
        }

        // 1. Privacy guarantee card
        item {
            TallerCard(containerColor = style.semantic.positiveContainer.copy(alpha = 0.4f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = style.semantic.positive)
                    Column {
                        Text("Privacidad verificada en este dispositivo", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Sin login, sin cuentas, sin anuncios ni analíticas. Respaldo en la nube de Android desactivado (allowBackup=\"false\").",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // 2. Original & Customizable Design Studio
        item {
            TallerCard(onClick = { showVisualStudio = true }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("Personalización visual y del Inicio", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${settings.themePalette.labelEs} · ${settings.themeMode.labelEs} · Tarjetas ${settings.cardStyle.labelEs}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    TextButton(onClick = { showVisualStudio = true }) { Text("Abrir") }
                }
            }
        }

        // 3. Base Currency & Multi-Currency + Optional Internet Rates
        item {
            TallerCard {
                SectionHeader(
                    title = "Moneda base y tipos de cambio",
                    subtitle = "Moneda por defecto: ${settings.baseCurrency} · Idioma: Español (México)",
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MoneyFormatters.supportedCurrencies.forEach { (code, _) ->
                        FilterChip(
                            selected = settings.baseCurrency == code,
                            onClick = { onUpdateSettings { it.copy(baseCurrency = code) } },
                            label = { Text(code) },
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Actualizar tipos de cambio por internet", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text(
                            "Apagado por defecto. Solo envía códigos de moneda en un único módulo; nunca datos personales.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = settings.onlineRatesEnabled,
                        onCheckedChange = { enabled -> onUpdateSettings { it.copy(onlineRatesEnabled = enabled) } },
                    )
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SemanticBadge(
                        text = settings.lastRatesFetchEpochMillis?.let {
                            "Última consulta: ${MoneyFormatters.formatTimestamp(it)}"
                        } ?: "Sin consultas a internet",
                        tone = if (settings.onlineRatesEnabled) SemanticTone.INFO else SemanticTone.POSITIVE,
                        icon = if (settings.onlineRatesEnabled) Icons.Rounded.CurrencyExchange else Icons.Rounded.CloudOff,
                    )
                    if (settings.onlineRatesEnabled) {
                        OutlinedButton(
                            onClick = onRefreshOnlineRates,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Actualizar")
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                SectionHeader(
                    title = "Tasas guardadas (${exchangeRates.size})",
                    actionLabel = "+ Manual",
                    onActionClick = { showRateDialog = true },
                )
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    exchangeRates.forEach { rate ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    "1 ${rate.fromCurrency} = ${String.format(Locale.US, "%.4f", rate.rate)} ${rate.toCurrency}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    "${rate.source.labelEs} · ${MoneyFormatters.formatTimestamp(rate.updatedAtEpochMillis)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { onDeleteExchangeRate(rate) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar tasa", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // 4. Local Security (PIN + Biometric)
        item {
            TallerCard {
                SectionHeader(title = "Bloqueo local", subtitle = "Protege el acceso con PIN o huella sin crear cuentas")
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("Bloqueo por PIN (4 dígitos)", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                if (settings.lockEnabled && !settings.pinHash.isNullOrBlank()) "Activo (almacenado con hash SHA-256 local)" else "Desactivado",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    OutlinedButton(onClick = { showPinDialog = true }, shape = RoundedCornerShape(12.dp)) {
                        Text(if (settings.lockEnabled) "Cambiar" else "Configurar")
                    }
                }

                if (settings.lockEnabled) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Desbloqueo por huella / biometría", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    if (canUseBiometrics) "Disponible en este teléfono" else "No disponible o sin huella registrada",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Switch(
                            enabled = canUseBiometrics,
                            checked = settings.biometricEnabled,
                            onCheckedChange = { enabled -> onUpdateSettings { it.copy(biometricEnabled = enabled) } },
                        )
                    }
                    TextButton(onClick = {
                        onUpdateSettings {
                            it.copy(lockEnabled = false, biometricEnabled = false, pinHash = null, pinSalt = null)
                        }
                    }) {
                        Text("Desactivar bloqueo", color = style.semantic.danger)
                    }
                }
            }
        }

        // 5. Local Reminders
        item {
            TallerCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("Recordatorios locales", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Notificaciones de pagos programados y aviso de respaldo",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Switch(
                        checked = settings.remindersEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            onUpdateSettings { it.copy(remindersEnabled = enabled) }
                        },
                    )
                }
            }
        }

        // 6. Manual File Backup & Restore (Section 10)
        item {
            TallerCard {
                SectionHeader(
                    title = "Respaldo manual por archivo",
                    subtitle = settings.lastBackupEpochMillis?.let {
                        "Último respaldo: ${MoneyFormatters.formatTimestamp(it)}"
                    } ?: "Aún no has exportado un respaldo local.",
                )

                if (backupOverdue) {
                    Spacer(Modifier.height(8.dp))
                    SemanticBadge(
                        text = if (daysSinceBackup == null) "Recomendado: exporta tu primer respaldo JSON" else "Han pasado $daysSinceBackup días sin respaldar",
                        tone = SemanticTone.WARNING,
                        icon = Icons.Rounded.WarningAmber,
                    )
                }

                Spacer(Modifier.height(10.dp))
                Text("Avisar si pasan N días sin respaldar", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(7 to "7 días", 14 to "14 días", 30 to "30 días", 0 to "Nunca").forEach { (days, label) ->
                        FilterChip(
                            selected = settings.backupReminderDays == days,
                            onClick = { onUpdateSettings { it.copy(backupReminderDays = days) } },
                            label = { Text(label) },
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { exportJsonLauncher.launch("budged_dubs_respaldo_${LocalDate.now()}.json") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Exportar JSON")
                    }
                    OutlinedButton(
                        onClick = { importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Importar JSON")
                    }
                }

                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { exportCsvLauncher.launch("budged_dubs_movimientos_${LocalDate.now()}.csv") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Exportar movimientos a CSV (Excel)")
                }
            }
        }

        // 7. Phase 7 Optional: Local Bank CSV Import with keyword rules (zero cloud AI)
        item {
            TallerCard {
                SectionHeader(
                    title = "Importar CSV bancario (reglas locales)",
                    subtitle = "Clasifica automáticamente estados de cuenta CSV sin IA en la nube.",
                    actionLabel = "+ Regla",
                    onActionClick = { showRuleDialog = true },
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { importBankCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*")) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Rule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Seleccionar archivo CSV de banco")
                }
                if (bankImportRules.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Reglas activas (${bankImportRules.size}): " +
                            bankImportRules.take(8).joinToString(", ") { it.keyword } +
                            if (bankImportRules.size > 8) "…" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item { Spacer(Modifier.height(84.dp)) }
    }

    if (showVisualStudio) {
        HomeCustomizationSheet(
            settings = settings,
            onUpdateSettings = onUpdateSettings,
            onDismiss = { showVisualStudio = false },
        )
    }

    if (showRateDialog) {
        ManualRateDialog(
            baseCurrency = settings.baseCurrency,
            onDismiss = { showRateDialog = false },
            onSave = {
                onSaveExchangeRate(it)
                showRateDialog = false
            },
        )
    }

    if (showPinDialog) {
        SetPinDialog(
            onDismiss = { showPinDialog = false },
            onSavePin = { pin ->
                val salt = AppLockManager.generateSaltHex()
                val hash = AppLockManager.hashPin(pin, salt)
                onUpdateSettings { it.copy(lockEnabled = true, pinSalt = salt, pinHash = hash) }
                showPinDialog = false
            },
        )
    }

    if (showRuleDialog) {
        BankRuleEditorDialog(
            categories = categories,
            rules = bankImportRules,
            onDismiss = { showRuleDialog = false },
            onSave = onSaveBankRule,
            onDelete = onDeleteBankRule,
        )
    }

    pendingJsonImportText?.let { rawJson ->
        AlertDialog(
            onDismissRequest = { pendingJsonImportText = null },
            title = { Text("Importar respaldo JSON") },
            text = {
                Text(
                    "Elige cómo importar este archivo:\n\n" +
                        "• Reemplazar todo: borra los datos actuales y reproduce exactamente los del respaldo.\n" +
                        "• Combinar: conserva tus datos actuales y agrega o actualiza los del archivo."
                )
            },
            confirmButton = {
                Row {
                    TextButton(onClick = {
                        onImportJsonFromText(rawJson, ImportMode.MERGE)
                        pendingJsonImportText = null
                    }) { Text("Combinar") }
                    TextButton(onClick = {
                        onImportJsonFromText(rawJson, ImportMode.REPLACE)
                        pendingJsonImportText = null
                    }) { Text("Reemplazar todo", color = style.semantic.danger) }
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingJsonImportText = null }) { Text("Cancelar") }
            },
        )
    }

    pendingBankCsvRows?.let { rows ->
        var targetAccId by remember { mutableLongStateOf(accounts.firstOrNull()?.id ?: 0L) }
        val targetAcc = accounts.firstOrNull { it.id == targetAccId } ?: accounts.firstOrNull()
        AlertDialog(
            onDismissRequest = { pendingBankCsvRows = null },
            title = { Text("Importar CSV bancario (${rows.size} filas)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (rows.isEmpty()) {
                        Text("No se reconocieron movimientos válidos en el archivo CSV.")
                    } else {
                        val matched = rows.count { it.matchedRuleKeyword != null }
                        Text("Se detectaron ${rows.size} movimientos ($matched clasificados por tus reglas locales). Elige la cuenta destino:")
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            accounts.forEach { acc ->
                                FilterChip(
                                    selected = acc.id == targetAccId,
                                    onClick = { targetAccId = acc.id },
                                    label = { Text(acc.name) },
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = rows.isNotEmpty() && targetAcc != null,
                    onClick = {
                        targetAcc?.let { onImportBankCsvRows(rows, it.id, it.currency) }
                        pendingBankCsvRows = null
                    },
                ) { Text("Importar") }
            },
            dismissButton = {
                TextButton(onClick = { pendingBankCsvRows = null }) { Text("Cancelar") }
            },
        )
    }
}

@Composable
private fun ManualRateDialog(
    baseCurrency: String,
    onDismiss: () -> Unit,
    onSave: (ExchangeRateEntity) -> Unit,
) {
    var fromCurrency by remember { mutableStateOf(if (baseCurrency == "USD") "MXN" else "USD") }
    var rateText by remember { mutableStateOf("18.00") }
    val rateVal = rateText.toDoubleOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tipo de cambio manual") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Moneda origen", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MoneyFormatters.supportedCurrencies
                        .filter { it.first != baseCurrency }
                        .forEach { (code, _) ->
                            FilterChip(selected = fromCurrency == code, onClick = { fromCurrency = code }, label = { Text(code) })
                        }
                }
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,6}$"))) rateText = it },
                    label = { Text("1 $fromCurrency equivale a ($baseCurrency)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = rateVal != null && rateVal > 0.0,
                onClick = {
                    onSave(
                        ExchangeRateEntity(
                            fromCurrency = fromCurrency,
                            toCurrency = baseCurrency,
                            rate = rateVal ?: 1.0,
                            updatedAtEpochMillis = System.currentTimeMillis(),
                            source = RateSource.MANUAL,
                        )
                    )
                },
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun SetPinDialog(
    onDismiss: () -> Unit,
    onSavePin: (String) -> Unit,
) {
    var pin1 by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    val valid = pin1.length == 4 && pin1 == pin2

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configurar PIN local (4 dígitos)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pin1,
                    onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) pin1 = it },
                    label = { Text("Nuevo PIN (4 dígitos)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = pin2,
                    onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) pin2 = it },
                    label = { Text("Confirma tu PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (pin2.length == 4 && pin1 != pin2) {
                    Text("Los PIN no coinciden", color = LocalTallerStyle.current.semantic.danger, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = { onSavePin(pin1) }) { Text("Activar PIN") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun BankRuleEditorDialog(
    categories: List<CategoryEntity>,
    rules: List<BankImportRuleEntity>,
    onDismiss: () -> Unit,
    onSave: (BankImportRuleEntity) -> Unit,
    onDelete: (BankImportRuleEntity) -> Unit,
) {
    var keyword by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(TransactionType.EXPENSE) }
    var catId by remember { mutableLongStateOf(categories.firstOrNull()?.id ?: 0L) }
    val catMap = remember(categories) { categories.associateBy { it.id } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reglas locales de CSV bancario") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = keyword,
                    onValueChange = { keyword = it },
                    label = { Text("Palabra clave (ej. OXXO, CFE, NOMINA)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = type == TransactionType.EXPENSE, onClick = { type = TransactionType.EXPENSE }, label = { Text("Gasto") })
                    FilterChip(selected = type == TransactionType.INCOME, onClick = { type = TransactionType.INCOME }, label = { Text("Ingreso") })
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    categories.forEach { cat ->
                        FilterChip(selected = cat.id == catId, onClick = { catId = cat.id }, label = { Text(cat.name) })
                    }
                }
                OutlinedButton(
                    enabled = keyword.isNotBlank() && catId > 0L,
                    onClick = {
                        onSave(BankImportRuleEntity(keyword = keyword.trim().uppercase(), categoryId = catId, transactionType = type))
                        keyword = ""
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Agregar regla")
                }

                rules.take(10).forEach { rule ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${rule.keyword} → ${catMap[rule.categoryId]?.name ?: "Cat"}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        IconButton(onClick = { onDelete(rule) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Borrar regla", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Listo") } },
    )
}
