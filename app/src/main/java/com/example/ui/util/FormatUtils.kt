package com.example.ui.util

import com.example.data.model.ArisanGroup
import com.example.data.model.ArisanMember
import com.example.data.model.DrawHistory
import com.example.data.model.PaymentPeriod
import com.google.firebase.Timestamp
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val indonesianLocale = Locale("id", "ID")

fun formatRupiah(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(indonesianLocale)
    return if (amount < 0L) {
        "-Rp ${formatter.format(-amount)}"
    } else {
        "Rp ${formatter.format(amount)}"
    }
}

fun formatDateMillis(millis: Long): String {
    if (millis <= 0L) return "-"
    val sdf = SimpleDateFormat("dd MMM yyyy", indonesianLocale)
    return sdf.format(Date(millis))
}

fun formatTimestamp(ts: Timestamp?): String {
    val date = ts?.toDate() ?: return "Baru saja"
    val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", indonesianLocale)
    return sdf.format(date)
}

fun generateDrawAuditHash(
    arisanId: String,
    periodId: String,
    winnerId: String,
    candidateIds: List<String>,
): String {
    val nonceBytes = ByteArray(16)
    SecureRandom().nextBytes(nonceBytes)
    val nonceHex = nonceBytes.joinToString("") { "%02x".format(it) }
    val raw = "$arisanId|$periodId|${System.currentTimeMillis()}|${candidateIds.sorted().joinToString(",")}|$winnerId|$nonceHex"
    val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
}

fun buildTransparencyReportText(
    arisan: ArisanGroup,
    totalArisanIn: Long,
    totalArisanDisbursed: Long,
    availableArisan: Long,
    totalKasIn: Long,
    totalKasOut: Long,
    availableKas: Long,
    members: List<ArisanMember>,
    activePeriod: PaymentPeriod?,
    paidArisanMemberIdsForActivePeriod: Set<String>,
    paidKasMemberIdsForActivePeriod: Set<String>,
    draws: List<DrawHistory>,
): String {
    val activeMembers = members.filter { it.active }
    val sb = StringBuilder()
    sb.appendLine("*LAPORAN TRANSPARANSI KSJZA*")
    sb.appendLine("Kegiatan Sarweh Jamaah Zainal Abidin")
    sb.appendLine("Grup: ${arisan.name}")
    sb.appendLine("Siklus #${arisan.currentCycle} • Iuran Arisan ${formatRupiah(arisan.contributionAmount)} | Iuran Kas ${formatRupiah(arisan.kasAmount)} (${arisan.frequencyEnum().label})")
    sb.appendLine()
    sb.appendLine("*1. Ringkasan Uang Arisan:*")
    sb.appendLine("• Saldo Dana Arisan: ${formatRupiah(availableArisan)}")
    sb.appendLine("• Total Arisan Masuk: ${formatRupiah(totalArisanIn)}")
    sb.appendLine("• Total Tersalurkan ke Pemenang: ${formatRupiah(totalArisanDisbursed)}")
    sb.appendLine()
    sb.appendLine("*2. Ringkasan Uang Kas Jamaah:*")
    sb.appendLine("• Saldo Uang Kas: ${formatRupiah(availableKas)}")
    sb.appendLine("• Total Kas Masuk: ${formatRupiah(totalKasIn)}")
    sb.appendLine("• Total Pengeluaran Kas: ${formatRupiah(totalKasOut)}")
    sb.appendLine()
    if (activePeriod != null) {
        sb.appendLine("*Status ${activePeriod.title}:*")
        sb.appendLine("• Jatuh Tempo: ${formatDateMillis(activePeriod.dueDateMillis)}")
        val paidArisan = activeMembers.filter { it.id in paidArisanMemberIdsForActivePeriod }.map { it.name }
        val unpaidArisan = activeMembers.filter { it.id !in paidArisanMemberIdsForActivePeriod }.map { it.name }
        sb.appendLine("• Arisan Lunas (${paidArisan.size}/${activeMembers.size}): ${if (paidArisan.isEmpty()) "-" else paidArisan.joinToString(", ")}")
        sb.appendLine("• Arisan Belum (${unpaidArisan.size}): ${if (unpaidArisan.isEmpty()) "Semua Lunas" else unpaidArisan.joinToString(", ")}")
        if (activePeriod.kasAmount > 0L) {
            val paidKas = activeMembers.filter { it.id in paidKasMemberIdsForActivePeriod }.map { it.name }
            sb.appendLine("• Kas Lunas (${paidKas.size}/${activeMembers.size}): ${if (paidKas.isEmpty()) "-" else paidKas.joinToString(", ")}")
        }
        sb.appendLine()
    }
    sb.appendLine("*Riwayat Pemenang Terbaru:*")
    if (draws.isEmpty()) {
        sb.appendLine("• Belum ada pengundian.")
    } else {
        draws.take(5).forEach { draw ->
            sb.appendLine("• Putaran #${draw.periodNumber}: ${draw.winnerName} (${formatRupiah(draw.prizeAmount)})")
            sb.appendLine("  Kode Audit: ${draw.auditHash.take(16)}...")
        }
    }
    return sb.toString().trim()
}

fun buildDrawResultShareText(arisanName: String, draw: DrawHistory): String {
    return buildString {
        appendLine("*HASIL PENGOCOKAN RESMI KSJZA*")
        appendLine("Kegiatan Sarweh Jamaah Zainal Abidin")
        appendLine("Grup: $arisanName")
        appendLine("Putaran #${draw.periodNumber} (Siklus ${draw.cycleNumber})")
        appendLine("Pemenang: *${draw.winnerName}*")
        appendLine("Total Hadiah Arisan: ${formatRupiah(draw.prizeAmount)}")
        appendLine("Peserta Undian (${draw.eligibleCount} orang): ${draw.candidateSummary}")
        appendLine("Waktu: ${formatTimestamp(draw.drawnAt)}")
        appendLine("Kode Verifikasi SHA-256: ${draw.auditHash}")
    }.trim()
}
