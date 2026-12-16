package com.example

import com.example.data.model.ArisanFrequency
import com.example.data.model.PeriodStatus
import com.example.ui.util.formatRupiah
import com.example.ui.util.generateDrawAuditHash
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatUtilsTest {
    @Test
    fun `formatRupiah formats Indonesian currency cleanly`() {
        val formatted = formatRupiah(1_500_000L)
        assertTrue(formatted.startsWith("Rp "))
        assertTrue(formatted.contains("1.500.000"))
    }

    @Test
    fun `generateDrawAuditHash produces 64-char unique SHA-256 hex`() {
        val h1 = generateDrawAuditHash("arisan1", "period1", "m1", listOf("m1", "m2", "m3"))
        val h2 = generateDrawAuditHash("arisan1", "period1", "m1", listOf("m1", "m2", "m3"))
        assertEquals(64, h1.length)
        assertEquals(64, h2.length)
        assertNotEquals(h1, h2)
    }

    @Test
    fun `enum parsing falls back safely on unknown values`() {
        assertEquals(ArisanFrequency.BULANAN, ArisanFrequency.fromRaw("UNKNOWN_VALUE"))
        assertEquals(ArisanFrequency.MINGGUAN, ArisanFrequency.fromRaw("MINGGUAN"))
        assertEquals(PeriodStatus.OPEN, PeriodStatus.fromRaw("INVALID"))
        assertEquals(PeriodStatus.DRAWN, PeriodStatus.fromRaw("DRAWN"))
    }
}
