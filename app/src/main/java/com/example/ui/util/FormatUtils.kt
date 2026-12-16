package com.example.ui.util

import com.example.data.model.ArisanGroup
import com.example.data.model.ArisanMember
import com.example.data.model.PaymentPeriod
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

fun buildTransparencyReportText(
    arisan: ArisanGroup,
    totalArisanIn: Long,
    totalKasIn: Long,
    totalKasOut: Long,
    availableKas: Long,
    members: List<ArisanMember>,
    activePeriod: PaymentPeriod?,
    periods: List<PaymentPeriod>,
    paidArisanMemberIdsForActivePeriod: Set<String>,
    paidKasMemberIdsForActivePeriod: Set<String>,
): String {
    val activeMembers = members.filter { it.active }
    val sb = StringBuilder()
    sb.appendLine("*LAPORAN KEGIATAN KSJZA*")
    sb.appendLine("Kegiatan Sarweh Jamaah Zainal Abidin")
    sb.appendLine("Grup: ${arisan.name}")
    sb.appendLine("Iuran Arisan ${formatRupiah(arisan.contributionAmount)} | Iuran Kas ${formatRupiah(arisan.kasAmount)} (${arisan.frequencyEnum().label})")
    sb.appendLine()
    sb.appendLine("*1. Ringkasan Uang Arisan:*")
    sb.appendLine("• Total Uang Arisan Terkumpul: ${formatRupiah(totalArisanIn)}")
    sb.appendLine()
    sb.appendLine("*2. Ringkasan Uang Kas Jamaah:*")
    sb.appendLine("• Saldo Uang Kas: ${formatRupiah(availableKas)}")
    sb.appendLine("• Total Kas Masuk: ${formatRupiah(totalKasIn)}")
    sb.appendLine("• Total Pengeluaran Kas: ${formatRupiah(totalKasOut)}")
    sb.appendLine()
    if (activePeriod != null) {
        sb.appendLine("*Jadwal Aktif — ${activePeriod.title}:*")
        val locationLabel = activePeriod.eventLocation.ifBlank { "Belum ditentukan" }
        sb.appendLine("• Tempat Acara: $locationLabel")
        sb.appendLine("• Tanggal: ${formatDateMillis(activePeriod.dueDateMillis)}")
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
    sb.appendLine("*Riwayat Jadwal & Tempat Acara:*")
    if (periods.isEmpty()) {
        sb.appendLine("• Belum ada jadwal pertemuan.")
    } else {
        periods.take(5).forEach { period ->
            val location = period.eventLocation.ifBlank { "Tempat belum ditentukan" }
            sb.appendLine("• ${period.title} (${formatDateMillis(period.dueDateMillis)}) — $location [${period.statusLabel()}]")
        }
    }
    return sb.toString().trim()
}
