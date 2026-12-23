const STORAGE_KEY = 'brouillard-caisse.entries.v1';

const PAYMENT_METHODS = [
  { value: 'especes', label: 'Espèces' },
  { value: 'cheques', label: 'Chèques' },
  { value: 'carte', label: 'Carte' },
  { value: 'virement', label: 'Virement' },
];

const MOVEMENT_LABELS = {
  recette: 'Recette',
  apport: 'Apport de fonds',
  sortie: 'Sortie / dépense espèces',
  remise: 'Remise en banque',
};

const PRODUCT_LABELS = {
  farine: 'Farine',
  pates: 'Pâtes',
  legumineuses: 'Légumineuses',
  ble: 'Blé',
};

const MONTH_LABELS = [
  'Janvier',
  'Février',
  'Mars',
  'Avril',
  'Mai',
  'Juin',
  'Juillet',
  'Août',
  'Septembre',
  'Octobre',
  'Novembre',
  'Décembre',
];

const amountFormatter = new Intl.NumberFormat('fr-FR', {
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
});

function formatAmount(value) {
  const amount = Number(value);
  return amountFormatter.format(Number.isFinite(amount) ? amount : 0);
}

function formatDateFr(value) {
  const parts = String(value || '').split('-');
  if (parts.length !== 3) return String(value || '');
  return `${parts[2]}/${parts[1]}/${parts[0]}`;
}

function paymentLabel(value) {
  const method = PAYMENT_METHODS.find((item) => item.value === value);
  return method ? method.label : String(value || '');
}

function calculateSynthesis(entries, year) {
  const emptyTotals = () => Object.fromEntries(PAYMENT_METHODS.map((method) => [method.value, 0]));
  const monthsInCents = Array.from({ length: 12 }, emptyTotals);
  const totalsInCents = emptyTotals();
  let grandTotalInCents = 0;

  for (const entry of entries) {
    if (entry.nature !== 'recette' || !String(entry.date || '').startsWith(`${year}-`)) continue;
    const monthIndex = Number(String(entry.date).slice(5, 7)) - 1;
    const amount = Number(entry.montant);
    if (monthIndex < 0 || monthIndex > 11 || !Number.isFinite(amount) || !Object.hasOwn(totalsInCents, entry.moyen)) continue;
    const amountInCents = Math.round(amount * 100);
    monthsInCents[monthIndex][entry.moyen] += amountInCents;
    totalsInCents[entry.moyen] += amountInCents;
    grandTotalInCents += amountInCents;
  }

  const toUnits = (totals) => Object.fromEntries(
    PAYMENT_METHODS.map((method) => [method.value, totals[method.value] / 100]),
  );

  return {
    months: monthsInCents.map(toUnits),
    totals: toUnits(totalsInCents),
    grandTotal: grandTotalInCents / 100,
  };
}

function csvEscape(value) {
  return `"${String(value ?? '').replace(/"/g, '""')}"`;
}

function entriesToCsv(entries) {
  const header = ['Lieu', 'Date', 'Heure', 'Nature du mouvement', 'Moyen de paiement', 'Nature du produit', 'Montant'];
  const rows = entries.map((entry) => [
    entry.lieu,
    entry.date,
    entry.heure,
    MOVEMENT_LABELS[entry.nature] || entry.nature,
    paymentLabel(entry.moyen),
    entry.produit ? PRODUCT_LABELS[entry.produit] || entry.produit : '',
    Number(entry.montant).toFixed(2).replace('.', ','),
  ]);
  const lines = [header, ...rows].map((row) => row.map(csvEscape).join(';'));
  return `\uFEFF${lines.join('\r\n')}`;
}

function createId() {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID();
  }
  return `${Date.now()}-${Math.random().toString(16).slice(2)}`;
}

function toDateInputValue(date) {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

function toTimeInputValue(date) {
  return `${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`;
}

function loadEntries() {
  try {
    const stored = JSON.parse(localStorage.getItem(STORAGE_KEY) || '[]');
    if (!Array.isArray(stored)) return [];
    return stored.filter((entry) => entry && entry.id && entry.lieu && entry.date && entry.nature && entry.moyen && Number.isFinite(Number(entry.montant)));
  } catch {
    return [];
  }
}

function init() {
  const form = document.getElementById('entry-form');
  if (!form) return;

  const dateInput = document.getElementById('date');
  const timeInput = document.getElementById('heure');
  const natureInput = document.getElementById('nature');
  const productInput = document.getElementById('produit');
  const yearInput = document.getElementById('annee');
  const entriesBody = document.getElementById('entries-body');
  const entryCount = document.getElementById('entry-count');
  const synthesisBody = document.getElementById('synthesis-body');
  const synthesisFooter = document.getElementById('synthesis-footer');
  const exportButton = document.getElementById('export-csv');
  let entries = loadEntries();

  function setNowDefaults() {
    const now = new Date();
    dateInput.value = toDateInputValue(now);
    timeInput.value = toTimeInputValue(now);
  }

  function saveEntries() {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(entries));
    } catch {
      window.alert('Impossible d’enregistrer les données dans ce navigateur.');
    }
  }

  function updateProductRequirement() {
    const required = natureInput.value === 'recette';
    productInput.required = required;
    if (!required) productInput.value = '';
  }

  function renderYearOptions() {
    const currentYear = new Date().getFullYear();
    const years = new Set([currentYear]);
    for (const entry of entries) {
      const year = Number(String(entry.date).slice(0, 4));
      if (Number.isInteger(year) && year > 0) years.add(year);
    }
    const sortedYears = [...years].sort((a, b) => b - a);
    const previousYear = Number(yearInput.value);
    yearInput.replaceChildren();
    for (const year of sortedYears) {
      const option = document.createElement('option');
      option.value = String(year);
      option.textContent = String(year);
      yearInput.append(option);
    }
    yearInput.value = String(sortedYears.includes(previousYear) ? previousYear : currentYear);
  }

  function renderSynthesis() {
    const synthesis = calculateSynthesis(entries, yearInput.value);
    synthesisBody.replaceChildren();
    synthesisFooter.replaceChildren();

    synthesis.months.forEach((monthTotals, monthIndex) => {
      const row = document.createElement('tr');
      const monthTotal = PAYMENT_METHODS.reduce((sum, method) => sum + monthTotals[method.value], 0);
      const values = [
        MONTH_LABELS[monthIndex],
        ...PAYMENT_METHODS.map((method) => formatAmount(monthTotals[method.value])),
        formatAmount(monthTotal),
      ];
      values.forEach((value, cellIndex) => {
        const cell = document.createElement(cellIndex === 0 ? 'th' : 'td');
        if (cellIndex === 0) cell.scope = 'row';
        cell.textContent = value;
        row.append(cell);
      });
      synthesisBody.append(row);
    });

    const footerRow = document.createElement('tr');
    const footerValues = [
      'Total année',
      ...PAYMENT_METHODS.map((method) => formatAmount(synthesis.totals[method.value])),
      formatAmount(synthesis.grandTotal),
    ];
    footerValues.forEach((value, cellIndex) => {
      const cell = document.createElement(cellIndex === 0 ? 'th' : 'td');
      if (cellIndex === 0) cell.scope = 'row';
      cell.textContent = value;
      footerRow.append(cell);
    });
    synthesisFooter.append(footerRow);
  }

  function renderEntries() {
    entriesBody.replaceChildren();
    entryCount.textContent = `${entries.length} mouvement${entries.length > 1 ? 's' : ''}`;
    const sortedEntries = [...entries].sort((a, b) => {
      return `${b.date}T${b.heure || ''}`.localeCompare(`${a.date}T${a.heure || ''}`);
    });

    if (sortedEntries.length === 0) {
      const row = document.createElement('tr');
      const cell = document.createElement('td');
      cell.colSpan = 8;
      cell.textContent = 'Aucun mouvement enregistré.';
      row.append(cell);
      entriesBody.append(row);
      return;
    }

    for (const entry of sortedEntries) {
      const row = document.createElement('tr');
      const values = [
        entry.lieu,
        formatDateFr(entry.date),
        entry.heure,
        MOVEMENT_LABELS[entry.nature] || entry.nature,
        paymentLabel(entry.moyen),
        entry.produit ? PRODUCT_LABELS[entry.produit] || entry.produit : '—',
        formatAmount(entry.montant),
      ];
      values.forEach((value) => {
        const cell = document.createElement('td');
        cell.textContent = value;
        row.append(cell);
      });
      const actionCell = document.createElement('td');
      const deleteButton = document.createElement('button');
      deleteButton.type = 'button';
      deleteButton.className = 'delete-button';
      deleteButton.dataset.id = entry.id;
      deleteButton.textContent = 'Supprimer';
      deleteButton.setAttribute('aria-label', `Supprimer le mouvement du ${formatDateFr(entry.date)}`);
      actionCell.append(deleteButton);
      row.append(actionCell);
      entriesBody.append(row);
    }
  }

  function renderAll() {
    renderYearOptions();
    renderSynthesis();
    renderEntries();
  }

  form.addEventListener('submit', (event) => {
    event.preventDefault();
    if (!form.reportValidity()) return;
    const data = new FormData(form);
    const nature = String(data.get('nature'));
    const entry = {
      id: createId(),
      lieu: String(data.get('lieu')).trim(),
      date: String(data.get('date')),
      heure: String(data.get('heure')),
      nature,
      moyen: String(data.get('moyen')),
      produit: nature === 'recette' ? String(data.get('produit')) : '',
      montant: Number(data.get('montant')),
    };
    if (!entry.lieu) {
      window.alert('Veuillez indiquer le lieu.');
      return;
    }
    entries.push(entry);
    saveEntries();
    renderAll();
    yearInput.value = entry.date.slice(0, 4);
    renderSynthesis();
    form.reset();
    setNowDefaults();
    updateProductRequirement();
    document.getElementById('lieu').focus();
  });

  natureInput.addEventListener('change', updateProductRequirement);
  yearInput.addEventListener('change', renderSynthesis);

  entriesBody.addEventListener('click', (event) => {
    const button = event.target.closest('button[data-id]');
    if (!button || !window.confirm('Supprimer ce mouvement ?')) return;
    entries = entries.filter((entry) => entry.id !== button.dataset.id);
    saveEntries();
    renderAll();
  });

  exportButton.addEventListener('click', () => {
    if (entries.length === 0) {
      window.alert('Aucun mouvement à exporter.');
      return;
    }
    const blob = new Blob([entriesToCsv(entries)], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `brouillard-caisse-${toDateInputValue(new Date())}.csv`;
    document.body.append(link);
    link.click();
    link.remove();
    setTimeout(() => URL.revokeObjectURL(url), 0);
  });

  setNowDefaults();
  updateProductRequirement();
  renderAll();
}

if (typeof module !== 'undefined' && module.exports) {
  module.exports = {
    calculateSynthesis,
    entriesToCsv,
    formatAmount,
    formatDateFr,
  };
}

if (typeof document !== 'undefined') {
  document.addEventListener('DOMContentLoaded', init);
}
