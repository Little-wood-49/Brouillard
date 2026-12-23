package com.littlewood.brouillard

data class HistoryDay(
    val date: String,
    val entries: List<CashEntry>,
) {
    val total: Long get() = entries.sumOf { it.montant }
}

data class HistoryMonth(
    val month: Int,
    val days: List<HistoryDay>,
) {
    val total: Long get() = days.sumOf { it.total }
    val count: Int get() = days.sumOf { it.entries.size }
}

data class HistoryYear(
    val year: Int,
    val months: List<HistoryMonth>,
) {
    val total: Long get() = months.sumOf { it.total }
    val count: Int get() = months.sumOf { it.count }
}

object History {
    fun filterByAmount(entries: List<CashEntry>, amountCents: Long?): List<CashEntry> {
        if (amountCents == null) return entries
        return entries.filter { it.montant == amountCents }
    }

    fun group(entries: List<CashEntry>): List<HistoryYear> {
        return entries.filter { isValidDate(it.date) }
            .groupBy { it.date.substring(0, 4).toInt() }
            .toList()
            .sortedByDescending { it.first }
            .map { (year, yearEntries) ->
                HistoryYear(
                    year = year,
                    months = yearEntries.groupBy { it.date.substring(5, 7).toInt() }
                        .toList()
                        .sortedByDescending { it.first }
                        .map { (month, monthEntries) ->
                            HistoryMonth(
                                month = month,
                                days = monthEntries.groupBy { it.date }
                                    .toList()
                                    .sortedByDescending { it.first }
                                    .map { (date, dayEntries) ->
                                        HistoryDay(
                                            date = date,
                                            entries = dayEntries.sortedByDescending { it.heure },
                                        )
                                    },
                            )
                        },
                )
            }
    }

    private fun isValidDate(date: String): Boolean {
        if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(date)) return false
        val month = date.substring(5, 7).toIntOrNull() ?: return false
        val day = date.substring(8, 10).toIntOrNull() ?: return false
        return month in 1..12 && day in 1..31
    }
}
