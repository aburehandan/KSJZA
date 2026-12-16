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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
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
import com.example.data.model.KasTransactionType
import com.example.data.model.PaymentPeriod
import com.example.ui.util.formatDateMillis
import com.example.ui.util.formatRupiah
import java.util.Calendar

@Composable
fun CreateOrEditArisanDialog(
    initial: ArisanGroup? = null,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        description: String,
        contributionAmount: Long,
        kasAmount: Long,
        frequency: ArisanFrequency,
        firstEventLocation: String,
    ) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var firstLocation by remember { mutableStateOf("") }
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
                text = if (initial == null) "Buat Grup Kegiatan" else "Edit Grup Kegiatan",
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
                    label = { Text("Nama Grup KSJZA") },
                    placeholder = { Text("Misal: Sarweh Jamaah KSJZA") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("arisan_name_input"),
                )

                if (initial == null) {
                    OutlinedTextField(
                        value = firstLocation,
                        onValueChange = {
                            firstLocation = it.take(100)
                            validationError = null
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null)
                        },
                        label = { Text("Tempat Acara Pertama (Opsional)") },
                        placeholder = { Text("Misal: Rumah Bapak Ahmad / Masjid") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("first_location_input"),
                    )
                }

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
                    text = "Frekuensi Pertemuan",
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
                    placeholder = { Text("Misal: Acara bergilir ke rumah anggota") },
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
                        trimmed.length < 3 -> validationError = "Nama grup minimal 3 karakter."
                        amount <= 0L -> validationError = "Nominal uang arisan harus lebih dari Rp 0."
                        kasAmount < 0L -> validationError = "Nominal uang kas tidak valid."
                        else -> onSave(
                            trimmed,
                            description.trim(),
                            amount,
                            kasAmount,
                            frequency,
                            firstLocation.trim(),
                        )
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
                    label = { Text("No. HP / Alamat Singkat (Opsional)") },
                    placeholder = { Text("Misal: 0812xxxx / Blok C") },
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
                                "Anggota nonaktif tidak muncul di checklist iuran.",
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
fun CreateOrEditPeriodDialog(
    initial: PaymentPeriod? = null,
    nextPeriodNumber: Long,
    defaultAmount: Long,
    defaultKasAmount: Long,
    defaultIntervalDays: Int,
    members: List<ArisanMember>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        eventLocation: String,
        dueDateMillis: Long,
        amount: Long,
        kasAmount: Long,
        completed: Boolean,
    ) -> Unit,
) {
    var title by remember { mutableStateOf(initial?.title ?: "Pertemuan #$nextPeriodNumber") }
    var eventLocation by remember { mutableStateOf(initial?.eventLocation ?: "") }
    var amountText by remember {
        mutableStateOf((initial?.contributionAmount ?: defaultAmount).toString())
    }
    var kasAmountText by remember {
        mutableStateOf((initial?.kasAmount ?: defaultKasAmount).toString())
    }
    var completed by remember { mutableStateOf(initial?.completed ?: false) }
    var dueDateMillis by remember {
        mutableLongStateOf(
            initial?.dueDateMillis ?: Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, defaultIntervalDays)
            }.timeInMillis
        )
    }
    var selectedOffsetDays by remember { mutableLongStateOf(if (initial == null) defaultIntervalDays.toLong() else -1L) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val activeMembers = remember(members) { members.filter { it.active } }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = {
            Text(
                text = if (initial == null) "Jadwal & Tempat Acara Baru" else "Ubah Jadwal & Tempat Acara",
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
                    value = title,
                    onValueChange = {
                        title = it.take(80)
                        validationError = null
                    },
                    label = { Text("Label Pertemuan") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("period_title_input"),
                )

                OutlinedTextField(
                    value = eventLocation,
                    onValueChange = {
                        eventLocation = it.take(100)
                        validationError = null
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null)
                    },
                    label = { Text("Nama Tempat Acara") },
                    placeholder = { Text("Misal: Rumah Bapak Ahmad") },
                    supportingText = { Text("Ketik nama tempat atau pilih rumah anggota di bawah") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("period_location_input"),
                )

                if (activeMembers.isNotEmpty()) {
                    Text(
                        text = "Pilih Cepat Rumah Anggota:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        activeMembers.forEach { member ->
                            val houseLabel = "Rumah ${member.name}"
                            FilterChip(
                                selected = eventLocation.equals(houseLabel, ignoreCase = true),
                                onClick = {
                                    eventLocation = houseLabel.take(100)
                                    validationError = null
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Home,
                                        contentDescription = null,
                                    )
                                },
                                label = { Text(houseLabel) },
                            )
                        }
                    }
                }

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
                    text = "Tanggal Acara: ${formatDateMillis(dueDateMillis)}",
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
                            onClick = {
                                selectedOffsetDays = days
                                dueDateMillis = Calendar.getInstance().apply {
                                    add(Calendar.DAY_OF_YEAR, days.toInt())
                                }.timeInMillis
                            },
                            label = { Text(label) },
                        )
                    }
                }

                if (initial != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Tandai Acara Selesai", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Aktifkan jika pertemuan di lokasi ini sudah terlaksana.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = completed, onCheckedChange = { completed = it })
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
                        trimmed.length < 2 -> validationError = "Label pertemuan minimal 2 karakter."
                        amount <= 0L -> validationError = "Nominal uang arisan harus lebih dari Rp 0."
                        kasAmount < 0L -> validationError = "Nominal uang kas tidak valid."
                        else -> onSave(trimmed, eventLocation.trim(), dueDateMillis, amount, kasAmount, completed)
                    }
                },
                modifier = Modifier.testTag("save_period_button"),
            ) {
                Text(if (initial == null) "Buat Jadwal" else "Simpan")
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
                text = "Pilih Grup KSJZA",
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Semua data tersimpan lokal di perangkat tanpa memerlukan koneksi internet.",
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
                Text("Buat Grup Baru")
            }
        }
    }

    if (pendingDelete != null) {
        val target = pendingDelete!!
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Hapus Grup Kegiatan?") },
            text = { Text("Grup \"${target.name}\" dan seluruh datanya akan dihapus dari perangkat.") },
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
