package com.littlewood.brouillard

import java.text.NumberFormat
import java.util.Locale

data class CashEntry(
    val id: String,
    val lieu: String,
    val date: String,
    val heure: String,
    val nature: String,
    val moyen: String,
    val produit: String,
    val montant: Long,
)

data class CashSynthesis(
    val months: List<Map<String, Long>>,
    val totals: Map<String, Long>,
    val grandTotal: Long,
)

object CashBook {
    val paymentMethods = listOf(
        "especes" to "Espèces",
        "cheques" to "Chèques",
        "carte" to "Carte",
        "virement" to "Virement",
    )

    val movementLabels = mapOf(
        "recette" to "Recette",
        "apport" to "Apport de fonds",
        "sortie" to "Sortie / dépense espèces",
        "remise" to "Remise en banque",
    )

    val productLabels = mapOf(
        "farine" to "Farine",
        "pates" to "Pâtes",
        "legumineuses" to "Légumineuses",
        "ble" to "Blé",
    )

    val monthLabels = listOf(
        "Janvier",
        "Février",
        "Mars",
        "Avril",
        "Mai",
        "Juin",
        "Juillet",
        "Août",
        "Septembre",
        "Octobre",
        "Novembre",
        "Décembre",
    )

    fun parseAmountToCents(value: String): Long? {
        val normalized = value.trim().replace(',', '.')
        if (!Regex("^\\d+(\\.\\d{1,2})?$").matches(normalized)) return null
        val parts = normalized.split('.')
        val whole = parts[0].toLongOrNull() ?: return null
        val fraction = parts.getOrElse(1) { "" }.padEnd(2, '0').toLongOrNull() ?: return null
        return whole * 100 + fraction
    }

    fun formatAmount(cents: Long): String {
        val negative = cents < 0
        val absolute = if (negative) -cents else cents
        val whole = NumberFormat.getIntegerInstance(Locale.FRANCE).format(absolute / 100)
        val fraction = (absolute % 100).toString().padStart(2, '0')
        return (if (negative) "-" else "") + whole + "," + fraction
    }

    fun synthesis(entries: List<CashEntry>, year: Int): CashSynthesis {
        val months = List(12) {
            paymentMethods.associate { it.first to 0L }.toMutableMap()
        }
        val totals = paymentMethods.associate { it.first to 0L }.toMutableMap()
        var grandTotal = 0L

        for (entry in entries) {
            if (entry.nature != "recette" || entry.date.length < 7) continue
            val entryYear = entry.date.substring(0, 4).toIntOrNull() ?: continue
            val month = entry.date.substring(5, 7).toIntOrNull() ?: continue
            if (entryYear != year || month !in 1..12 || entry.moyen !in totals) continue
            val monthTotals = months[month - 1]
            monthTotals[entry.moyen] = (monthTotals[entry.moyen] ?: 0L) + entry.montant
            totals[entry.moyen] = (totals[entry.moyen] ?: 0L) + entry.montant
            grandTotal += entry.montant
        }

        return CashSynthesis(months, totals, grandTotal)
    }

    fun toCsv(entries: List<CashEntry>): String {
        val header = listOf(
            "Lieu",
            "Date",
            "Heure",
            "Nature du mouvement",
            "Moyen de paiement",
            "Nature du produit",
            "Montant",
        )
        val rows = entries.sortedBy { "${it.date}T${it.heure}" }.map { entry ->
            listOf(
                entry.lieu,
                entry.date,
                entry.heure,
                movementLabels[entry.nature] ?: entry.nature,
                paymentMethods.find { it.first == entry.moyen }?.second ?: entry.moyen,
                if (entry.produit.isEmpty()) "" else productLabels[entry.produit] ?: entry.produit,
                formatCsvAmount(entry.montant),
            )
        }
        return buildString {
            append('\uFEFF')
            append((listOf(header) + rows).joinToString("\r\n") { row ->
                row.joinToString(";") { csvEscape(it) }
            })
        }
    }

    private fun formatCsvAmount(cents: Long): String {
        val negative = cents < 0
        val absolute = if (negative) -cents else cents
        val whole = absolute / 100
        val fraction = (absolute % 100).toString().padStart(2, '0')
        return (if (negative) "-" else "") + whole + "," + fraction
    }

    private fun csvEscape(value: String): String = "\"${value.replace("\"", "\"\"")}\""
}
