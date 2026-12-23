package com.littlewood.brouillard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CashBookTest {
    @Test
    fun synthesisGroupsReceiptsByMonthAndPaymentMethod() {
        val entries = listOf(
            CashEntry("1", "Ferme", "2026-01-05", "08:00", "recette", "especes", "farine", 10000),
            CashEntry("2", "Ferme", "2026-01-20", "09:00", "recette", "carte", "ble", 5025),
            CashEntry("3", "Ferme", "2026-02-01", "10:00", "recette", "especes", "pates", 2000),
            CashEntry("4", "Ferme", "2026-01-10", "11:00", "apport", "especes", "", 99900),
            CashEntry("5", "Ferme", "2025-12-31", "12:00", "recette", "virement", "ble", 7000),
        )

        val result = CashBook.synthesis(entries, 2026)

        assertEquals(10000L, result.months[0]["especes"] ?: 0L)
        assertEquals(5025L, result.months[0]["carte"] ?: 0L)
        assertEquals(2000L, result.months[1]["especes"] ?: 0L)
        assertEquals(12000L, result.totals["especes"] ?: 0L)
        assertEquals(17025L, result.grandTotal)
        assertEquals(0L, result.months[11]["especes"] ?: -1L)
    }

    @Test
    fun csvContainsFrenchHeadersAndEscapedFields() {
        val entry = CashEntry(
            "1",
            "Ferme \"Centre\"",
            "2026-01-05",
            "08:30",
            "recette",
            "especes",
            "farine",
            1250,
        )

        val csv = CashBook.toCsv(listOf(entry))

        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("\"Lieu\";\"Date\";\"Heure\";\"Nature du mouvement\";\"Moyen de paiement\";\"Nature du produit\";\"Montant\""))
        assertTrue(csv.contains("\"Ferme \"\"Centre\"\"\""))
        assertTrue(csv.contains("\"Recette\";\"Espèces\";\"Farine\";\"12,50\""))
    }

    @Test
    fun parseAmountAcceptsFrenchAndEnglishDecimals() {
        assertEquals(1250L, CashBook.parseAmountToCents("12,50") ?: -1L)
        assertEquals(1250L, CashBook.parseAmountToCents("12.5") ?: -1L)
        assertNull(CashBook.parseAmountToCents("abc"))
        assertNull(CashBook.parseAmountToCents("12,345"))
    }

    @Test
    fun formatAmountUsesDecimalComma() {
        assertEquals("12,50", CashBook.formatAmount(1250))
        assertEquals("0,00", CashBook.formatAmount(0))
    }
}
