package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.ArisanFrequency
import com.example.data.model.ArisanGroup
import com.example.data.model.ArisanMember
import com.example.data.model.DrawHistory
import com.example.data.model.KasTransactionType
import com.example.ui.theme.MonospaceFontFamily
import com.example.ui.util.formatDateMillis
import com.example.ui.util.formatRupiah
import com.example.ui.util.formatTimestamp
import java.util.Calendar

@Composable
fun CreateOrEditArisanDialog(
    initial: ArisanGroup? = null,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, description: String, contributionAmount: Long, kasAmount: Long, frequency: ArisanFrequency) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var amountText by remember {
        mutableStateOf((initial?.contributionAmount ?: 100_000L).toString())
    }
    var kasAmountText by remember {
        mutableStateOf((initial?.kasAmount ?: 10_000L).toString())
    }
    var frequency by remember {
        mutableStateOf(initial?.frequencyEnum() ?: ArisanFrequency.BULANAN)
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = {
            Text(
                text = if (initial == null) "Buat Grup Arisan" else "Edit Grup Arisan",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(60)
                        validationError = null
                    },
                    label = { Text("Nama Grup Arisan") },
                    placeholder = { Text("Misal: Arisan Sarweh KSJZA") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("arisan_name_input"),
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        amountText = raw.filter { it.isDigit() }.take(10)
                        validationError = null
                    },
                    label = { Text("Nominal Uang Arisan / Orang (Rp)") },
                    prefix = { Text("Rp ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("arisan_amount_input"),
                )

                OutlinedTextField(
                    value = kasAmountText,
                    onValueChange = { raw ->
                        kasAmountText = raw.filter { it.isDigit() }.take(10)
                        validationError = null
                    },
                    label = { Text("Nominal Uang Kas / Orang (Rp)") },
                    supportingText = { Text("Terpisah dari uang arisan. Isi 0 jika hanya dicatat manual.") },
                    prefix = { Text("Rp ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("arisan_kas_amount_input"),
                )

                Text(
                    text = "Frekuensi Putaran",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ArisanFrequency.entries.forEach { freq ->
                        FilterChip(
                            selected = frequency == freq,
                            onClick = { frequency = freq },
                            label = { Text(freq.label) },
                        )
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(200) },
                    label = { Text("Catatan / Aturan (Opsional)") },
                    placeholder = { Text("Misal: Kocokan tiap minggu") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    val trimmed = name.trim()
                    val amount = amountText.toLongOrNull() ?: 0L
                    val kasAmount = if (kasAmountText.isBlank()) 0L else (kasAmountText.toLongOrNull() ?: -1L)
                    when {
                        trimmed.length < 3 -> validationError = "Nama arisan minimal 3 karakter."
                        amount <= 0L -> validationError = "Nominal uang arisan harus lebih dari Rp 0."
                        kasAmount < 0L -> validationError = "Nominal uang kas tidak valid."
                        else -> onSave(trimmed, description.trim(), amount, kasAmount, frequency)
                    }
                },
                modifier = Modifier.testTag("save_arisan_button"),
            ) {
                Text(if (initial == null) "Simpan" else "Perbarui")
            }
        },
        dismissButton = {
            TextButton(enabled = !isBusy, onClick = onDismiss) {
                Text("Batal")
            }
        },
    )
}

@Composable
fun MemberFormDialog(
    initial: ArisanMember? = null,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, active: Boolean) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var active by remember { mutableStateOf(initial?.active ?: true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = {
            Text(
                text = if (initial == null) "Tambah Anggota" else "Edit Anggota",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(50)
                        validationError = null
                    },
                    label = { Text("Nama Lengkap Anggota") },
                    placeholder = { Text("Misal: Bapak Ahmad") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("member_name_input"),
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.take(25) },
                    label = { Text("No. HP / Catatan (Opsional)") },
                    placeholder = { Text("Misal: 0812xxxx") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("member_phone_input"),
                )

                if (initial != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Status Anggota Aktif", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Anggota nonaktif tidak ikut jadwal dan kocokan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.length < 2) {
                        validationError = "Nama anggota minimal 2 karakter."
                    } else {
                        onSave(trimmed, phone.trim(), active)
                    }
                },
                modifier = Modifier.testTag("save_member_button"),
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(enabled = !isBusy, onClick = onDismiss) {
                Text("Batal")
            }
        },
    )
}

@Composable
fun CreatePeriodDialog(
    nextPeriodNumber: Long,
    defaultAmount: Long,
    defaultKasAmount: Long,
    defaultIntervalDays: Int,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onCreate: (title: String, dueDateMillis: Long, amount: Long, kasAmount: Long) -> Unit,
) {
    var title by remember { mutableStateOf("Putaran #$nextPeriodNumber") }
    var amountText by remember { mutableStateOf(defaultAmount.toString()) }
    var kasAmountText by remember { mutableStateOf(defaultKasAmount.toString()) }
    var selectedOffsetDays by remember { mutableLongStateOf(defaultIntervalDays.toLong()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val dueDateMillis = remember(selectedOffsetDays) {
        Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, selectedOffsetDays.toInt())
        }.timeInMillis
    }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text("Jadwal Putaran Baru", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it.take(80)
                        validationError = null
                    },
                    label = { Text("Label Putaran") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("period_title_input"),
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it.filter { ch -> ch.isDigit() }.take(10)
                        validationError = null
                    },
                    label = { Text("Nominal Uang Arisan (Rp)") },
                    prefix = { Text("Rp ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = kasAmountText,
                    onValueChange = {
                        kasAmountText = it.filter { ch -> ch.isDigit() }.take(10)
                        validationError = null
                    },
                    label = { Text("Nominal Uang Kas (Rp)") },
                    prefix = { Text("Rp ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = "Jatuh Tempo: ${formatDateMillis(dueDateMillis)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(0L to "Hari Ini", 7L to "+7 Hari", 14L to "+14 Hari", 30L to "+30 Hari").forEach { (days, label) ->
                        FilterChip(
                            selected = selectedOffsetDays == days,
                            onClick = { selectedOffsetDays = days },
                            label = { Text(label) },
                        )
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    val trimmed = title.trim()
                    val amount = amountText.toLongOrNull() ?: 0L
                    val kasAmount = if (kasAmountText.isBlank()) 0L else (kasAmountText.toLongOrNull() ?: -1L)
                    when {
                        trimmed.length < 2 -> validationError = "Label putaran minimal 2 karakter."
                        amount <= 0L -> validationError = "Nominal uang arisan harus lebih dari Rp 0."
                        kasAmount < 0L -> validationError = "Nominal uang kas tidak valid."
                        else -> onCreate(trimmed, dueDateMillis, amount, kasAmount)
                    }
                },
                modifier = Modifier.testTag("save_period_button"),
            ) {
                Text("Buat Jadwal")
            }
        },
        dismissButton = {
            TextButton(enabled = !isBusy, onClick = onDismiss) {
                Text("Batal")
            }
        },
    )
}

@Composable
fun CreateKasTransactionDialog(
    initialType: KasTransactionType = KasTransactionType.INCOME,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (type: KasTransactionType, title: String, note: String, amount: Long) -> Unit,
) {
    var txType by remember { mutableStateOf(initialType) }
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text("Catat Transaksi Uang Kas", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    KasTransactionType.entries.forEach { itemType ->
                        FilterChip(
                            selected = txType == itemType,
                            onClick = { txType = itemType },
                            label = { Text(if (itemType == KasTransactionType.INCOME) "Pemasukan" else "Pengeluaran") },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it.take(80)
                        validationError = null
                    },
                    label = { Text("Keterangan") },
                    placeholder = {
                        Text(
                            if (txType == KasTransactionType.INCOME) "Misal: Infaq / Tambahan Kas"
                            else "Misal: Konsumsi Sarweh"
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kas_tx_title_input"),
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it.filter { ch -> ch.isDigit() }.take(10)
                        validationError = null
                    },
                    label = { Text("Nominal (Rp)") },
                    prefix = { Text("Rp ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kas_tx_amount_input"),
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(200) },
                    label = { Text("Catatan (Opsional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    val trimmed = title.trim()
                    val amount = amountText.toLongOrNull() ?: 0L
                    when {
                        trimmed.length < 2 -> validationError = "Keterangan minimal 2 karakter."
                        amount <= 0L -> validationError = "Nominal harus lebih dari Rp 0."
                        else -> onSave(txType, trimmed, note.trim(), amount)
                    }
                },
                modifier = Modifier.testTag("save_kas_tx_button"),
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(enabled = !isBusy, onClick = onDismiss) {
                Text("Batal")
            }
        },
    )
}

@Composable
fun DrawAuditDetailDialog(
    arisanName: String,
    draw: DrawHistory,
    onShare: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(34.dp),
            )
        },
        title = {
            Text(
                text = "Bukti Pengundian #${draw.periodNumber}",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Pemenang Terpilih",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = draw.winnerName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Hadiah Dana Arisan: ${formatRupiah(draw.prizeAmount)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = MonospaceFontFamily,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }

                Text(
                    text = "Grup: $arisanName (Siklus ${draw.cycleNumber})",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "Waktu Undian: ${formatTimestamp(draw.drawnAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Kandidat yang Diikutkan (${draw.eligibleCount} anggota):",
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    text = draw.candidateSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Kode Verifikasi Acak (SHA-256)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = draw.auditHash,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = MonospaceFontFamily,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onShare) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Bagikan Bukti")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArisanSwitcherSheet(
    arisans: List<ArisanGroup>,
    selectedArisanId: String?,
    onSelect: (ArisanGroup) -> Unit,
    onCreateNew: () -> Unit,
    onDelete: (ArisanGroup) -> Unit,
    onDismiss: () -> Unit,
) {
    var pendingDelete by remember { mutableStateOf<ArisanGroup?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = "Pilih Grup Arisan",
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Kelola beberapa grup arisan dalam satu akun secara terpisah.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(14.dp))

            arisans.forEach { group ->
                val isSelected = group.id == selectedArisanId
                ListItem(
                    headlineContent = {
                        Text(group.name, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium)
                    },
                    supportingContent = {
                        Text(
                            "Arisan ${formatRupiah(group.contributionAmount)} • Kas ${formatRupiah(group.kasAmount)} • ${group.frequencyEnum().label}"
                        )
                    },
                    leadingContent = {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Aktif",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                    trailingContent = {
                        IconButton(onClick = { pendingDelete = group }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Hapus ${group.name}",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    },
                    colors = ListItemDefaults.colors(
                        containerColor = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelect(group)
                            onDismiss()
                        },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            }

            Spacer(modifier = Modifier.height(16.dp))
            OutlinedButton(
                onClick = {
                    onDismiss()
                    onCreateNew()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sheet_create_arisan_button"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Buat Grup Arisan Baru")
            }
        }
    }

    if (pendingDelete != null) {
        val target = pendingDelete!!
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Hapus Grup Arisan?") },
            text = { Text("Grup \"${target.name}\" akan dihapus dari daftar Anda.") },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDelete = null
                        onDelete(target)
                        onDismiss()
                    }
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Batal")
                }
            },
        )
    }
}
