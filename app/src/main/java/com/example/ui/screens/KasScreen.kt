package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.KasTransaction
import com.example.data.model.KasTransactionType
import com.example.ui.ArisanWorkspaceData
import com.example.ui.theme.ErrorContainerLight
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldDarkText
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.MonospaceFontFamily
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.util.formatDateMillis
import com.example.ui.util.formatRupiah

private enum class KasFilter(val label: String) {
    ALL("Semua"),
    INCOME("Pemasukan"),
    EXPENSE("Pengeluaran"),
}

@Composable
fun KasScreen(
    workspace: ArisanWorkspaceData,
    onAddTransaction: () -> Unit,
    onDeleteTransaction: (KasTransaction) -> Unit,
) {
    var filter by remember { mutableStateOf(KasFilter.ALL) }
    var confirmDelete by remember { mutableStateOf<KasTransaction?>(null) }

    val filteredTx = remember(workspace.kasTransactions, filter) {
        workspace.kasTransactions.filter { tx ->
            when (filter) {
                KasFilter.ALL -> true
                KasFilter.INCOME -> tx.typeEnum() == KasTransactionType.INCOME
                KasFilter.EXPENSE -> tx.typeEnum() == KasTransactionType.EXPENSE
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Surface(
                                color = GoldSoft,
                                shape = RoundedCornerShape(50),
                            ) {
                                Text(
                                    text = "Buku Uang Kas (Terpisah dari Dana Arisan)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GoldDarkText,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Saldo Uang Kas",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = formatRupiah(workspace.availableKasBalance),
                                style = MaterialTheme.typography.displaySmall,
                                fontFamily = MonospaceFontFamily,
                                color = GoldDarkText,
                                fontWeight = FontWeight.Bold,
                            )

                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    color = SuccessContainer.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "Pemasukan Kas",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SuccessGreen,
                                        )
                                        Text(
                                            text = formatRupiah(workspace.totalKasIn),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontFamily = MonospaceFontFamily,
                                            color = SuccessGreen,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "Iuran: ${formatRupiah(workspace.kasFromMembers)} • Lain: ${formatRupiah(workspace.kasManualIncome)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SuccessGreen.copy(alpha = 0.85f),
                                        )
                                    }
                                }
                                Surface(
                                    color = ErrorContainerLight.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "Pengeluaran Kas",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ErrorRed,
                                        )
                                        Text(
                                            text = formatRupiah(workspace.totalKasOut),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontFamily = MonospaceFontFamily,
                                            color = ErrorRed,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "Operasional / konsumsi",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ErrorRed.copy(alpha = 0.85f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        KasFilter.entries.forEach { itemFilter ->
                            FilterChip(
                                selected = filter == itemFilter,
                                onClick = { filter = itemFilter },
                                label = { Text(itemFilter.label) },
                            )
                        }
                    }
                }

                if (filteredTx.isEmpty()) {
                    item {
                        OutlinedCard(
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Savings,
                                    contentDescription = null,
                                    tint = GoldDarkText,
                                    modifier = Modifier.size(40.dp),
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Belum Ada Catatan Transaksi Kas",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Catat pemasukan tambahan atau pengeluaran operasional (seperti konsumsi sarweh, santunan, dll) di sini.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(onClick = onAddTransaction) {
                                    Icon(Icons.Rounded.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Catat Transaksi Kas")
                                }
                            }
                        }
                    }
                } else {
                    items(filteredTx, key = { it.id }) { tx ->
                        KasTransactionRow(
                            tx = tx,
                            onDelete = { confirmDelete = tx },
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddTransaction,
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("add_kas_tx_fab"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Catat Transaksi Kas")
        }
    }

    if (confirmDelete != null) {
        val target = confirmDelete!!
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Hapus Transaksi Kas?") },
            text = { Text("Hapus catatan \"${target.title}\" (${formatRupiah(target.amount)})?") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = null
                        onDeleteTransaction(target)
                    }
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null }) {
                    Text("Batal")
                }
            },
        )
    }
}

@Composable
private fun KasTransactionRow(
    tx: KasTransaction,
    onDelete: () -> Unit,
) {
    val isIncome = tx.typeEnum() == KasTransactionType.INCOME
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (isIncome) SuccessContainer else ErrorContainerLight),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isIncome) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                    contentDescription = tx.typeEnum().label,
                    tint = if (isIncome) SuccessGreen else ErrorRed,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = buildString {
                        append(formatDateMillis(tx.dateMillis))
                        if (tx.note.isNotBlank()) {
                            append(" • ")
                            append(tx.note)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = (if (isIncome) "+" else "-") + formatRupiah(tx.amount),
                style = MaterialTheme.typography.titleSmall,
                fontFamily = MonospaceFontFamily,
                color = if (isIncome) SuccessGreen else ErrorRed,
                fontWeight = FontWeight.Bold,
            )
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Hapus ${tx.title}",
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}
