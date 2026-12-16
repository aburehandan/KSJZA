package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.model.ArisanMember
import com.example.data.model.PaymentPeriod
import com.example.data.model.PeriodStatus
import com.example.ui.ArisanWorkspaceData
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDarkText
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.MonospaceFontFamily
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer
import com.example.ui.util.formatDateMillis
import com.example.ui.util.formatRupiah

@Composable
fun ScheduleScreen(
    workspace: ArisanWorkspaceData,
    onCreatePeriod: () -> Unit,
    onToggleArisanPayment: (period: PaymentPeriod, member: ArisanMember, currentlyPaid: Boolean) -> Unit,
    onToggleKasPayment: (period: PaymentPeriod, member: ArisanMember, currentlyKasPaid: Boolean) -> Unit,
    onNavigateToMembers: () -> Unit,
) {
    val periods = workspace.periods
    var selectedPeriodId by remember(workspace.arisan.id) {
        mutableStateOf(workspace.activePeriod?.id ?: periods.firstOrNull()?.id)
    }

    LaunchedEffect(periods, workspace.activePeriod?.id) {
        if (selectedPeriodId == null || periods.none { it.id == selectedPeriodId }) {
            selectedPeriodId = workspace.activePeriod?.id ?: periods.firstOrNull()?.id
        }
    }

    val selectedPeriod = periods.firstOrNull { it.id == selectedPeriodId }
    val activeMembers = workspace.members.filter { it.active }
    val paidArisanSet = selectedPeriod?.let { workspace.paidMemberIdsByPeriod[it.id] }.orEmpty()
    val paidKasSet = selectedPeriod?.let { workspace.kasPaidMemberIdsByPeriod[it.id] }.orEmpty()
    val paidArisanCount = activeMembers.count { it.id in paidArisanSet }
    val paidKasCount = activeMembers.count { it.id in paidKasSet }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Jadwal Pembayaran", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Catat pelunasan Uang Arisan dan Uang Kas secara terpisah",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FilledTonalButton(
                        onClick = onCreatePeriod,
                        modifier = Modifier.testTag("add_period_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Putaran")
                    }
                }
            }

            if (periods.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        periods.forEach { period ->
                            FilterChip(
                                selected = period.id == selectedPeriod?.id,
                                onClick = { selectedPeriodId = period.id },
                                label = {
                                    Text("#${period.periodNumber} • ${if (period.statusEnum() == PeriodStatus.DRAWN) "Selesai" else "Aktif"}")
                                },
                            )
                        }
                    }
                }
            }

            if (selectedPeriod == null) {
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
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Belum Ada Jadwal Putaran", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = onCreatePeriod) {
                                Text("Buat Putaran Pertama")
                            }
                        }
                    }
                }
            } else {
                item {
                    val arisanTarget = activeMembers.size * selectedPeriod.contributionAmount
                    val arisanCollected = paidArisanCount * selectedPeriod.contributionAmount
                    val arisanProgress = if (activeMembers.isNotEmpty()) {
                        paidArisanCount.toFloat() / activeMembers.size.toFloat()
                    } else 0f

                    val kasTarget = activeMembers.size * selectedPeriod.kasAmount
                    val kasCollected = paidKasCount * selectedPeriod.kasAmount
                    val kasProgress = if (activeMembers.isNotEmpty()) {
                        paidKasCount.toFloat() / activeMembers.size.toFloat()
                    } else 0f

                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = selectedPeriod.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Surface(
                                    color = if (selectedPeriod.statusEnum() == PeriodStatus.OPEN) {
                                        WarningContainer
                                    } else {
                                        SuccessContainer
                                    },
                                    shape = RoundedCornerShape(50),
                                ) {
                                    Text(
                                        text = selectedPeriod.statusEnum().label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selectedPeriod.statusEnum() == PeriodStatus.OPEN) {
                                            WarningAmber
                                        } else {
                                            SuccessGreen
                                        },
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Jatuh Tempo: ${formatDateMillis(selectedPeriod.dueDateMillis)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            if (selectedPeriod.statusEnum() == PeriodStatus.DRAWN && selectedPeriod.winnerName.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.EmojiEvents,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Pemenang: ${selectedPeriod.winnerName}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Uang Arisan ($paidArisanCount/${activeMembers.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "${formatRupiah(arisanCollected)} / ${formatRupiah(arisanTarget)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = MonospaceFontFamily,
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { arisanProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50)),
                            )

                            if (selectedPeriod.kasAmount > 0L) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Uang Kas ($paidKasCount/${activeMembers.size})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = GoldDarkText,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = "${formatRupiah(kasCollected)} / ${formatRupiah(kasTarget)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = MonospaceFontFamily,
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { kasProgress },
                                    color = GoldBright,
                                    trackColor = GoldSoft,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(50)),
                                )
                            }
                        }
                    }
                }

                if (activeMembers.isEmpty()) {
                    item {
                        OutlinedCard(
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "Belum ada anggota aktif untuk dicatat pembayarannya.",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                FilledTonalButton(onClick = onNavigateToMembers) {
                                    Text("Tambah Anggota Sekarang")
                                }
                            }
                        }
                    }
                } else {
                    items(activeMembers, key = { "${selectedPeriod.id}_${it.id}" }) { member ->
                        val isArisanPaid = member.id in paidArisanSet
                        val isKasPaid = member.id in paidKasSet
                        PaymentChecklistRow(
                            member = member,
                            arisanAmount = selectedPeriod.contributionAmount,
                            kasAmount = selectedPeriod.kasAmount,
                            arisanPaid = isArisanPaid,
                            kasPaid = isKasPaid,
                            onToggleArisan = { onToggleArisanPayment(selectedPeriod, member, isArisanPaid) },
                            onToggleKas = { onToggleKasPayment(selectedPeriod, member, isKasPaid) },
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun PaymentChecklistRow(
    member: ArisanMember,
    arisanAmount: Long,
    kasAmount: Long,
    arisanPaid: Boolean,
    kasPaid: Boolean,
    onToggleArisan: () -> Unit,
    onToggleKas: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = member.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    color = if (arisanPaid) SuccessContainer else WarningContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onToggleArisan)
                        .testTag("payment_arisan_${member.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (arisanPaid) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                            contentDescription = if (arisanPaid) "Arisan Lunas" else "Arisan Belum",
                            tint = if (arisanPaid) SuccessGreen else WarningAmber,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "Arisan • ${if (arisanPaid) "Lunas" else "Belum"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (arisanPaid) SuccessGreen else WarningAmber,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = formatRupiah(arisanAmount),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonospaceFontFamily,
                                color = if (arisanPaid) SuccessGreen else WarningAmber,
                            )
                        }
                    }
                }

                if (kasAmount > 0L) {
                    Surface(
                        color = if (kasPaid) SuccessContainer else GoldSoft,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onToggleKas)
                            .testTag("payment_kas_${member.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (kasPaid) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                                contentDescription = if (kasPaid) "Kas Lunas" else "Kas Belum",
                                tint = if (kasPaid) SuccessGreen else GoldDarkText,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = "Kas • ${if (kasPaid) "Lunas" else "Belum"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (kasPaid) SuccessGreen else GoldDarkText,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = formatRupiah(kasAmount),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = MonospaceFontFamily,
                                    color = if (kasPaid) SuccessGreen else GoldDarkText,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
