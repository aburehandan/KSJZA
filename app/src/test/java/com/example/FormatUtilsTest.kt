package com.example

import com.example.data.model.ArisanFrequency
import com.example.data.model.ArisanGroup
import com.example.data.model.ArisanMember
import com.example.data.model.PaymentPeriod
import com.example.ui.util.buildTransparencyReportText
import com.example.ui.util.formatDateMillis
import com.example.ui.util.formatRupiah
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatUtilsTest {
    @Test
    fun `formatRupiah formats Indonesian currency cleanly including negative`() {
        val formatted = formatRupiah(1_500_000L)
        assertTrue(formatted.startsWith("Rp "))
        assertTrue(formatted.contains("1.500.000"))

        val negative = formatRupiah(-25_000L)
        assertTrue(negative.startsWith("-Rp "))
        assertTrue(negative.contains("25.000"))
    }

    @Test
    fun `enum parsing falls back safely on unknown values`() {
        assertEquals(ArisanFrequency.BULANAN, ArisanFrequency.fromRaw("UNKNOWN_VALUE"))
        assertEquals(ArisanFrequency.MINGGUAN, ArisanFrequency.fromRaw("MINGGUAN"))
    }

    @Test
    fun `transparency report includes event location and separates arisan and kas`() {
        val group = ArisanGroup(
            id = "g1",
            name = "Jamaah KSJZA",
            contributionAmount = 50_000L,
            kasAmount = 10_000L,
        )
        val member = ArisanMember(id = "m1", arisanId = "g1", name = "Bapak Ahmad")
        val period = PaymentPeriod(
            id = "p1",
            arisanId = "g1",
            periodNumber = 1L,
            title = "Pertemuan #1",
            eventLocation = "Rumah Bapak Ahmad",
            dueDateMillis = 1_735_000_000_000L,
            contributionAmount = 50_000L,
            kasAmount = 10_000L,
        )

        val report = buildTransparencyReportText(
            arisan = group,
            totalArisanIn = 50_000L,
            totalKasIn = 10_000L,
            totalKasOut = 0L,
            availableKas = 10_000L,
            members = listOf(member),
            activePeriod = period,
            periods = listOf(period),
            paidArisanMemberIdsForActivePeriod = setOf("m1"),
            paidKasMemberIdsForActivePeriod = setOf("m1"),
        )

        assertTrue(report.contains("Ringkasan Uang Arisan"))
        assertTrue(report.contains("Ringkasan Uang Kas Jamaah"))
        assertTrue(report.contains("Tempat Acara: Rumah Bapak Ahmad"))
        assertTrue(formatDateMillis(1_735_000_000_000L).isNotBlank())
    }
}
