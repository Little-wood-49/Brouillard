package com.littlewood.brouillard

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class HistoryActivity : Activity() {
    private lateinit var store: EntryStore
    private var entries: MutableList<CashEntry> = mutableListOf()
    private var filteredEntries: List<CashEntry> = emptyList()
    private var currentAmountCents: Long? = null
    private lateinit var amountInput: EditText
    private lateinit var summaryView: TextView
    private lateinit var historyContainer: LinearLayout
    private val expandedYears = mutableSetOf<Int>()
    private val expandedMonths = mutableSetOf<String>()
    private val expandedDays = mutableSetOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = EntryStore(this)
        entries = store.load()
        filteredEntries = entries
        buildContent()
        renderHistory()
    }

    private fun buildContent() {
        val scrollView = ScrollView(this)
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        }
        scrollView.addView(container)
        setContentView(scrollView)

        container.addView(title("Historique"))
        container.addView(label("Rechercher un montant exact"))
        amountInput = input(
            "Montant (ex. 12,50)",
            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL,
        )
        container.addView(amountInput)

        val searchButton = Button(this).apply {
            text = "Rechercher"
            setOnClickListener { searchByAmount() }
        }
        container.addView(searchButton)

        val clearButton = Button(this).apply {
            text = "Tout afficher"
            setOnClickListener { clearSearch() }
        }
        container.addView(clearButton)

        summaryView = TextView(this).apply {
            setPadding(0, dp(12), 0, dp(8))
            setTypeface(null, Typeface.BOLD)
        }
        container.addView(summaryView)

        historyContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        container.addView(historyContainer)

        container.addView(
            note("Seules les périodes contenant des mouvements sont affichées. Dépliez les années, les mois et les jours pour consulter le détail."),
        )
    }

    private fun searchByAmount() {
        val amount = CashBook.parseAmountToCents(amountInput.text.toString())
        if (amount == null) {
            toast("Saisissez un montant valide.")
            return
        }
        currentAmountCents = amount
        filteredEntries = History.filterByAmount(entries, amount)
        expandAll(History.group(filteredEntries))
        renderHistory()
    }

    private fun clearSearch() {
        amountInput.text.clear()
        currentAmountCents = null
        filteredEntries = entries
        expandedYears.clear()
        expandedMonths.clear()
        expandedDays.clear()
        renderHistory()
    }

    private fun expandAll(years: List<HistoryYear>) {
        expandedYears.clear()
        expandedMonths.clear()
        expandedDays.clear()
        for (year in years) {
            expandedYears.add(year.year)
            for (month in year.months) {
                expandedMonths.add("${year.year}-${month.month}")
                for (day in month.days) {
                    expandedDays.add(day.date)
                }
            }
        }
    }

    private fun renderHistory() {
        historyContainer.removeAllViews()
        val years = History.group(filteredEntries)
        if (years.isEmpty()) {
            historyContainer.addView(note("Aucun mouvement trouvé."))
        } else {
            for (year in years) {
                val yearExpanded = expandedYears.contains(year.year)
                val yearPrefix = if (yearExpanded) "▼" else "▶"
                historyContainer.addView(
                    historyButton(
                        "$yearPrefix ${year.year} — ${countLabel(year.count)} — Total : ${CashBook.formatAmount(year.total)}",
                        0,
                    ) {
                        if (yearExpanded) expandedYears.remove(year.year) else expandedYears.add(year.year)
                        renderHistory()
                    }
                )
                if (!yearExpanded) continue

                for (month in year.months) {
                    val monthKey = "${year.year}-${month.month}"
                    val monthExpanded = expandedMonths.contains(monthKey)
                    val monthPrefix = if (monthExpanded) "▼" else "▶"
                    val monthName = CashBook.monthLabels.getOrElse(month.month - 1) { month.month.toString() }
                    historyContainer.addView(
                        historyButton(
                            "$monthPrefix $monthName ${year.year} — ${countLabel(month.count)} — Total : ${CashBook.formatAmount(month.total)}",
                            16,
                        ) {
                            if (monthExpanded) expandedMonths.remove(monthKey) else expandedMonths.add(monthKey)
                            renderHistory()
                        }
                    )
                    if (!monthExpanded) continue

                    for (day in month.days) {
                        val dayExpanded = expandedDays.contains(day.date)
                        val dayPrefix = if (dayExpanded) "▼" else "▶"
                        historyContainer.addView(
                            historyButton(
                                "$dayPrefix ${formatDay(day.date)} — ${countLabel(day.entries.size)} — Total : ${CashBook.formatAmount(day.total)}",
                                32,
                            ) {
                                if (dayExpanded) expandedDays.remove(day.date) else expandedDays.add(day.date)
                                renderHistory()
                            }
                        )
                        if (!dayExpanded) continue

                        for (entry in day.entries) {
                            historyContainer.addView(entryRow(entry, 48))
                        }
                    }
                }
            }
        }
        updateSummary()
    }

    private fun updateSummary() {
        val total = filteredEntries.sumOf { it.montant }
        summaryView.text = "${countLabel(filteredEntries.size)} — Total : ${CashBook.formatAmount(total)}"
    }

    private fun entryRow(entry: CashEntry, indent: Int): LinearLayout {
        val product = if (entry.produit.isEmpty()) {
            ""
        } else {
            " | ${CashBook.productLabels[entry.produit] ?: entry.produit}"
        }
        val details = "${entry.heure} — ${CashBook.movementLabels[entry.nature] ?: entry.nature} — " +
            "${paymentLabel(entry.moyen)} — ${CashBook.formatAmount(entry.montant)}\n" +
            "${entry.lieu}$product"
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(indent), dp(4), dp(4), dp(4))
        }
        val detailsView = TextView(this).apply {
            text = details
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f,
            )
        }
        val deleteButton = Button(this).apply {
            text = "Supprimer"
            isAllCaps = false
            setOnClickListener { confirmDelete(entry) }
        }
        row.addView(detailsView)
        row.addView(deleteButton)
        return row
    }

    private fun confirmDelete(entry: CashEntry) {
        AlertDialog.Builder(this)
            .setTitle("Supprimer le mouvement")
            .setMessage("Voulez-vous supprimer ce mouvement ?")
            .setPositiveButton("Supprimer") { _, _ ->
                entries.remove(entry)
                store.save(entries)
                filteredEntries = History.filterByAmount(entries, currentAmountCents)
                renderHistory()
            }
            .setNegativeButton("Annuler", null)
            .show()
    }

    private fun historyButton(text: String, indent: Int, onClick: () -> Unit): Button {
        return Button(this).apply {
            this.text = text
            isAllCaps = false
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            setPadding(dp(indent + 8), dp(8), dp(8), dp(8))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
            setOnClickListener { onClick() }
        }
    }

    private fun formatDay(date: String): String {
        val parts = date.split('-')
        if (parts.size != 3) return date
        return "${parts[2]}/${parts[1]}/${parts[0]}"
    }

    private fun paymentLabel(value: String): String {
        return CashBook.paymentMethods.find { it.first == value }?.second ?: value
    }

    private fun countLabel(count: Int): String {
        return "$count mouvement${if (count > 1) "s" else ""}"
    }

    private fun input(hint: String, inputType: Int): EditText {
        return EditText(this).apply {
            this.hint = hint
            this.inputType = inputType
            isSingleLine = true
        }
    }

    private fun title(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 26f
            setTypeface(null, Typeface.BOLD)
        }
    }

    private fun label(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            setPadding(0, dp(12), 0, dp(4))
        }
    }

    private fun note(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 14f
            setPadding(0, dp(16), 0, dp(8))
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
