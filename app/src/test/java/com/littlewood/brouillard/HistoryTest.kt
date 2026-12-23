package com.littlewood.brouillard

import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryTest {
    @Test
    fun groupsOnlyExistingPeriodsInDescendingOrder() {
        val entries = listOf(
            CashEntry("1", "Ferme", "2026-01-05", "08:00", "recette", "especes", "farine", 1000),
            CashEntry("2", "Ferme", "2026-01-05", "09:00", "recette", "carte", "ble", 2000),
            CashEntry("3", "Ferme", "2026-02-01", "10:00", "recette", "especes", "pates", 3000),
            CashEntry("4", "Ferme", "2025-12-31", "12:00", "recette", "virement", "ble", 4000),
        )

        val years = History.group(entries)

        assertEquals(2, years.size)
        assertEquals(2026, years[0].year)
        assertEquals(2025, years[1].year)
        assertEquals(2, years[0].months.size)
        assertEquals(2, years[0].months[0].month)
        assertEquals(1, years[0].months[1].month)
        assertEquals(2, years[0].months[1].days[0].entries.size)
        assertEquals(3, years[0].count)
        assertEquals(6000L, years[0].total)
    }

    @Test
    fun filterByAmountKeepsOnlyMatchingPeriods() {
        val entries = listOf(
            CashEntry("1", "Ferme", "2026-01-05", "08:00", "recette", "especes", "farine", 1000),
            CashEntry("2", "Ferme", "2026-01-05", "09:00", "recette", "carte", "ble", 2000),
            CashEntry("3", "Ferme", "2026-02-01", "10:00", "recette", "especes", "pates", 3000),
        )

        val filtered = History.filterByAmount(entries, 2000)
        val years = History.group(filtered)

        assertEquals(1, filtered.size)
        assertEquals(1, years.size)
        assertEquals(2026, years[0].year)
        assertEquals(1, years[0].months.size)
        assertEquals(1, years[0].months[0].days.size)
        assertEquals(1, years[0].months[0].days[0].entries.size)
    }
}
