package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.ArisanMember
import com.example.data.model.DrawHistory
import com.example.data.model.PaymentPeriod
import com.example.data.model.PeriodStatus
import com.example.ui.ArisanWorkspaceData
import com.example.ui.DrawAnimationState
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldBright
import com.example.ui.theme.MonospaceFontFamily
import com.example.ui.util.formatRupiah

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DrawScreen(
    workspace: ArisanWorkspaceData,
    drawState: DrawAnimationState,
    isBusy: Boolean,
    onRunDraw: (period: PaymentPeriod, candidates: List<ArisanMember>, prizeAmount: Long) -> Unit,
    onDismissReveal: () -> Unit,
    onStartNewCycle: () -> Unit,
    onCreatePeriod: () -> Unit,
    onInspectDraw: (DrawHistory) -> Unit,
    onShareDraw: (DrawHistory) -> Unit,
) {
    val openPeriods = workspace.periods.filter { it.statusEnum() == PeriodStatus.OPEN }.sortedBy { it.periodNumber }
    var selectedPeriodId by remember(workspace.arisan.id) { mutableStateOf(openPeriods.firstOrNull()?.id) }
    var onlyPaidMembers by remember { mutableStateOf(false) }

    LaunchedEffect(openPeriods) {
        if (selectedPeriodId == null || openPeriods.none { it.id == selectedPeriodId }) {
            selectedPeriodId = openPeriods.firstOrNull()?.id
        }
    }

    val targetPeriod = openPeriods.firstOrNull { it.id == selectedPeriodId }
    val paidSet = targetPeriod?.let { workspace.paidMemberIdsByPeriod[it.id] }.orEmpty()
    val eligibleCandidates = remember(workspace.eligibleForDrawAll, onlyPaidMembers, paidSet) {
        if (onlyPaidMembers) {
            workspace.eligibleForDrawAll.filter { it.id in paidSet }
        } else {
            workspace.eligibleForDrawAll
        }
    }

    val activeMemberCount = workspace.members.count { it.active }
    val defaultPotAmount = if (targetPeriod != null) {
        val paidAmount = paidSet.size * targetPeriod.contributionAmount
        if (paidAmount > 0L) paidAmount else activeMemberCount * targetPeriod.contributionAmount
    } else 0L

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                DrawWheelStageCard(
                    drawState = drawState,
                    candidateCount = eligibleCandidates.size,
                    targetPeriod = targetPeriod,
                    prizeAmount = defaultPotAmount,
                    cycleCompleted = workspace.cycleCompleted,
                    isBusy = isBusy,
                    onStartDraw = {
                        if (targetPeriod != null) {
                            onRunDraw(targetPeriod, eligibleCandidates, defaultPotAmount)
                        }
                    },
                    onStartNewCycle = onStartNewCycle,
                    onCreatePeriod = onCreatePeriod,
                )
            }

            if (openPeriods.size > 1) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Pilih Putaran yang Diundi", style = MaterialTheme.typography.titleSmall)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            openPeriods.forEach { period ->
                                FilterChip(
                                    selected = period.id == targetPeriod?.id,
                                    onClick = { selectedPeriodId = period.id },
                                    label = { Text(period.title) },
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Hanya Peserta Lunas Putaran Ini",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "Aktifkan agar anggota yang belum membayar tidak ikut dikocok.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = onlyPaidMembers,
                                onCheckedChange = { onlyPaidMembers = it },
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Kandidat Memenuhi Syarat (${eligibleCandidates.size} peserta):",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        if (eligibleCandidates.isEmpty()) {
                            Text(
                                text = if (workspace.cycleCompleted) {
                                    "Semua anggota aktif telah menang pada Siklus #${workspace.arisan.currentCycle}."
                                } else if (onlyPaidMembers && workspace.eligibleForDrawAll.isNotEmpty()) {
                                    "Belum ada peserta yang ditandai Lunas pada putaran ini."
                                } else {
                                    "Tambahkan anggota aktif terlebih dahulu."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                eligibleCandidates.forEach { member ->
                                    AssistChip(
                                        onClick = {},
                                        label = { Text(member.name) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Log Pengundian & Audit Transparansi",
                    style = MaterialTheme.typography.titleLarge,
                )
            }

            if (workspace.draws.isEmpty()) {
                item {
                    OutlinedCard(
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Setiap pengocokan akan menghasilkan bukti acak CSPRNG dan kode hash SHA-256 yang tidak dapat diubah.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                }
            } else {
                items(workspace.draws, key = { it.id }) { draw ->
                    WinnerHistoryCard(draw = draw, onClick = { onInspectDraw(draw) })
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (drawState is DrawAnimationState.Revealed) {
        val draw = drawState.drawHistory
        AlertDialog(
            onDismissRequest = onDismissReveal,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = GoldAccent,
                    modifier = Modifier.size(44.dp),
                )
            },
            title = {
                Text(
                    text = "Selamat Kepada Pemenang!",
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = draw.winnerName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Putaran #${draw.periodNumber} • ${formatRupiah(draw.prizeAmount)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = MonospaceFontFamily,
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "SHA-256: ${draw.auditHash.take(24)}...",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = MonospaceFontFamily,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onShareDraw(draw)
                        onDismissReveal()
                    }
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Bagikan Hasil")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissReveal) {
                    Text("Tutup")
                }
            },
        )
    }
}

@Composable
private fun DrawWheelStageCard(
    drawState: DrawAnimationState,
    candidateCount: Int,
    targetPeriod: PaymentPeriod?,
    prizeAmount: Long,
    cycleCompleted: Boolean,
    isBusy: Boolean,
    onStartDraw: () -> Unit,
    onStartNewCycle: () -> Unit,
    onCreatePeriod: () -> Unit,
) {
    val isSpinning = drawState is DrawAnimationState.Spinning
    val infiniteTransition = rememberInfiniteTransition(label = "wheel_spin")
    val idleAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isSpinning) 420 else 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wheel_angle",
    )

    Card(
        shape = RoundedCornerShape(26.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(EmeraldDeep, EmeraldPrimary)
                    )
                )
                .padding(22.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = targetPeriod?.title ?: "Pengundian Arisan Fair",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier.size(156.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val segmentCount = maxOf(6, minOf(candidateCount, 12))
                        val sweep = 360f / segmentCount
                        val palette = listOf(
                            GoldBright,
                            EmeraldBright,
                            Color(0xFFFDE68A),
                            Color(0xFF10B981),
                        )
                        rotate(degrees = idleAngle) {
                            for (i in 0 until segmentCount) {
                                drawArc(
                                    color = palette[i % palette.size],
                                    startAngle = i * sweep,
                                    sweepAngle = sweep,
                                    useCenter = true,
                                    size = Size(size.width, size.height),
                                )
                            }
                        }
                        drawCircle(
                            color = EmeraldDeep,
                            radius = size.minDimension * 0.22f,
                            center = Offset(size.width / 2f, size.height / 2f),
                        )
                        drawCircle(
                            color = GoldBright,
                            radius = size.minDimension * 0.14f,
                            center = Offset(size.width / 2f, size.height / 2f),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                AnimatedContent(
                    targetState = when (drawState) {
                        is DrawAnimationState.Spinning -> drawState.highlightedName
                        is DrawAnimationState.Revealed -> drawState.drawHistory.winnerName
                        DrawAnimationState.Idle -> if (targetPeriod != null) {
                            "Pot Undian: ${formatRupiah(prizeAmount)}"
                        } else {
                            "Siap Mengundi"
                        }
                    },
                    label = "draw_name_ticker",
                ) { tickerText ->
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text(
                            text = tickerText,
                            style = MaterialTheme.typography.titleLarge,
                            color = if (isSpinning) GoldBright else Color.White,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Menggunakan SecureRandom (CSPRNG) + Hash SHA-256",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f),
                )

                Spacer(modifier = Modifier.height(18.dp))

                when {
                    cycleCompleted -> {
                        Button(
                            enabled = !isBusy,
                            onClick = onStartNewCycle,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldBright,
                                contentColor = Color(0xFF3E1C00),
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Semua Sudah Menang • Mulai Siklus Baru")
                        }
                    }
                    targetPeriod == null -> {
                        Button(
                            enabled = !isBusy,
                            onClick = onCreatePeriod,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldBright,
                                contentColor = Color(0xFF3E1C00),
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                        ) {
                            Text("Buat Putaran Terbuka Dulu")
                        }
                    }
                    else -> {
                        Button(
                            enabled = !isBusy && !isSpinning && candidateCount > 0,
                            onClick = onStartDraw,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldBright,
                                contentColor = Color(0xFF3E1C00),
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("start_draw_button"),
                        ) {
                            Icon(Icons.Rounded.Casino, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isSpinning) "Mengocok Secara Acak..." else "Kocok Acak Sekarang ($candidateCount Peserta)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}
