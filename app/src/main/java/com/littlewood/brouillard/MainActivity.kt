package com.littlewood.brouillard

import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

class MainActivity : Activity() {
    private lateinit var store: EntryStore
    private lateinit var entries: MutableList<CashEntry>
    private lateinit var locationSpinner: Spinner
    private lateinit var lieuInput: EditText
    private lateinit var dateInput: EditText
    private lateinit var timeInput: EditText
    private lateinit var amountInput: EditText
    private lateinit var natureSpinner: Spinner
    private lateinit var paymentSpinner: Spinner
    private lateinit var productSpinner: Spinner
    private lateinit var yearSpinner: Spinner
    private lateinit var synthesisView: TextView

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.US)

    private val locationOptions = listOf(
        "Ferme" to "Ferme",
        "Evènement" to "Evènement",
        "autre" to "Autre…",
    )

    private val movementOptions = listOf(
        "" to "Sélectionner",
        "recette" to "Recette",
        "apport" to "Apport de fonds",
        "sortie" to "Sortie / dépense espèces",
        "remise" to "Remise en banque",
    )

    private val paymentOptions = listOf("" to "Sélectionner") + CashBook.paymentMethods

    private val productOptions = listOf(
        "" to "Sélectionner un produit",
        "farine" to "Farine",
        "pates" to "Pâtes",
        "legumineuses" to "Légumineuses",
        "ble" to "Blé",
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = EntryStore(this)
        buildContent()
        setNow()
    }

    override fun onResume() {
        super.onResume()
        entries = store.load()
        renderAll()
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

        container.addView(title("Brouillard de caisse"))
        container.addView(sectionTitle("Nouveau mouvement"))

        container.addView(label("Lieu"))
        locationSpinner = spinner(locationOptions)
        container.addView(locationSpinner)
        lieuInput = input("Précisez le lieu", InputType.TYPE_CLASS_TEXT)
        lieuInput.visibility = View.GONE
        container.addView(lieuInput)
        locationSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateLocationInput()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
            }
        }

        dateInput = input("Date", InputType.TYPE_NULL).apply {
            isFocusable = false
            setOnClickListener { showDatePicker() }
        }
        container.addView(dateInput)

        timeInput = input("Heure", InputType.TYPE_NULL).apply {
            isFocusable = false
            setOnClickListener { showTimePicker() }
        }
        container.addView(timeInput)

        container.addView(label("Nature du mouvement"))
        natureSpinner = spinner(movementOptions)
        container.addView(natureSpinner)

        container.addView(label("Moyen de paiement"))
        paymentSpinner = spinner(paymentOptions)
        container.addView(paymentSpinner)

        container.addView(label("Nature du produit vendu (requis pour une recette)"))
        productSpinner = spinner(productOptions)
        container.addView(productSpinner)

        amountInput = input(
            "Montant",
            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL,
        )
        container.addView(amountInput)

        val addButton = Button(this).apply {
            text = "Ajouter le mouvement"
            setOnClickListener { addEntry() }
        }
        container.addView(addButton)

        val historyButton = Button(this).apply {
            text = "Historique"
            setOnClickListener {
                startActivity(Intent(this@MainActivity, HistoryActivity::class.java))
            }
        }
        container.addView(historyButton)

        val exportButton = Button(this).apply {
            text = "Exporter CSV"
            setOnClickListener { exportCsv() }
        }
        container.addView(exportButton)

        container.addView(sectionTitle("Synthèse des recettes"))
        container.addView(label("Année"))
        yearSpinner = Spinner(this)
        yearSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                renderSynthesis()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
            }
        }
        container.addView(yearSpinner)

        synthesisView = TextView(this)
        synthesisView.setPadding(0, dp(8), 0, dp(8))
        container.addView(synthesisView)

        container.addView(
            note("Les données sont enregistrées dans l’application. Consultez l’historique pour les périodes et exportez régulièrement le CSV."),
        )
    }

    private fun addEntry() {
        val location = selectedValue(locationSpinner, locationOptions)
        val lieu = if (location == "autre") lieuInput.text.toString().trim() else location
        val nature = selectedValue(natureSpinner, movementOptions)
        val moyen = selectedValue(paymentSpinner, paymentOptions)
        val produit = if (nature == "recette") selectedValue(productSpinner, productOptions) else ""

        if (lieu.isEmpty()) {
            toast("Veuillez indiquer le lieu.")
            return
        }
        if (nature.isEmpty()) {
            toast("Veuillez choisir la nature du mouvement.")
            return
        }
        if (moyen.isEmpty()) {
            toast("Veuillez choisir le moyen de paiement.")
            return
        }
        if (nature == "recette" && produit.isEmpty()) {
            toast("Veuillez choisir le produit vendu.")
            return
        }
        val montant = CashBook.parseAmountToCents(amountInput.text.toString())
        if (montant == null || montant <= 0L) {
            toast("Veuillez saisir un montant valide.")
            return
        }

        val entry = CashEntry(
            id = UUID.randomUUID().toString(),
            lieu = lieu,
            date = dateInput.text.toString(),
            heure = timeInput.text.toString(),
            nature = nature,
            moyen = moyen,
            produit = produit,
            montant = montant,
        )
        entries.add(entry)
        store.save(entries)
        renderAll()
        selectYear(entry.date.take(4))
        amountInput.text.clear()
        locationSpinner.setSelection(0)
        lieuInput.text.clear()
        updateLocationInput()
        natureSpinner.setSelection(0)
        paymentSpinner.setSelection(0)
        productSpinner.setSelection(0)
        setNow()
        toast("Mouvement ajouté")
    }

    private fun updateLocationInput() {
        val showInput = selectedValue(locationSpinner, locationOptions) == "autre"
        lieuInput.visibility = if (showInput) View.VISIBLE else View.GONE
        if (showInput) lieuInput.requestFocus()
    }

    private fun renderAll() {
        renderYears()
        renderSynthesis()
    }

    private fun renderYears() {
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val years = (entries.mapNotNull { it.date.take(4).toIntOrNull() } + currentYear)
            .distinct()
            .sortedDescending()
        val previousYear = yearSpinner.selectedItem?.toString()
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, years.map { it.toString() })
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        yearSpinner.adapter = adapter
        val selected = previousYear?.toIntOrNull() ?: currentYear
        yearSpinner.setSelection(years.indexOf(selected).coerceAtLeast(0))
    }

    private fun renderSynthesis() {
        val year = yearSpinner.selectedItem?.toString()?.toIntOrNull()
            ?: Calendar.getInstance().get(Calendar.YEAR)
        val synthesis = CashBook.synthesis(entries, year)
        val builder = StringBuilder("Synthèse $year\n\n")
        builder.append("Mois | Espèces | Chèques | Carte | Virement | Total\n")

        for (index in 0 until 12) {
            val month = synthesis.months[index]
            val monthTotal = CashBook.paymentMethods.sumOf { method -> month[method.first] ?: 0L }
            builder.append(CashBook.monthLabels[index])
            for (method in CashBook.paymentMethods) {
                builder.append(" | ").append(CashBook.formatAmount(month[method.first] ?: 0L))
            }
            builder.append(" | ").append(CashBook.formatAmount(monthTotal)).append('\n')
        }

        builder.append("\nTotal année")
        for (method in CashBook.paymentMethods) {
            builder.append(" | ").append(CashBook.formatAmount(synthesis.totals[method.first] ?: 0L))
        }
        builder.append(" | ").append(CashBook.formatAmount(synthesis.grandTotal))
        synthesisView.text = builder.toString()
    }

    private fun exportCsv() {
        if (entries.isEmpty()) {
            toast("Aucun mouvement à exporter.")
            return
        }
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/csv"
            putExtra(Intent.EXTRA_TITLE, "brouillard-caisse-${dateFormat.format(Date())}.csv")
        }
        try {
            startActivityForResult(intent, REQUEST_CREATE_DOCUMENT)
        } catch (error: Exception) {
            toast("Export non disponible sur cet appareil.")
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_CREATE_DOCUMENT || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        try {
            val output = contentResolver.openOutputStream(uri)
            if (output == null) {
                toast("Impossible d’ouvrir le fichier.")
                return
            }
            output.use { it.write(CashBook.toCsv(entries).toByteArray(Charsets.UTF_8)) }
            toast("Export CSV enregistré.")
        } catch (error: Exception) {
            toast("Échec de l’export CSV.")
        }
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                dateInput.setText(
                    String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth),
                )
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH),
        ).show()
    }

    private fun showTimePicker() {
        val calendar = Calendar.getInstance()
        TimePickerDialog(
            this,
            { _, hourOfDay, minute ->
                timeInput.setText(String.format(Locale.US, "%02d:%02d", hourOfDay, minute))
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            true,
        ).show()
    }

    private fun setNow() {
        val now = Date()
        dateInput.setText(dateFormat.format(now))
        timeInput.setText(timeFormat.format(now))
    }

    private fun selectYear(year: String) {
        for (index in 0 until yearSpinner.count) {
            if (yearSpinner.getItemAtPosition(index).toString() == year) {
                yearSpinner.setSelection(index)
                break
            }
        }
        renderSynthesis()
    }

    private fun selectedValue(spinner: Spinner, options: List<Pair<String, String>>): String {
        val position = spinner.selectedItemPosition
        return if (position in options.indices) options[position].first else ""
    }

    private fun spinner(options: List<Pair<String, String>>): Spinner {
        val spinner = Spinner(this)
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, options.map { it.second })
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter
        return spinner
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

    private fun sectionTitle(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(24), 0, dp(8))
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

    private companion object {
        const val REQUEST_CREATE_DOCUMENT = 1
    }
}
