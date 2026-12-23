const test = require('node:test');
const assert = require('node:assert/strict');
const { calculateSynthesis, entriesToCsv, formatAmount, formatDateFr } = require('../app.js');

test('calculateSynthesis regroupe les recettes par mois et moyen de paiement', () => {
  const entries = [
    { date: '2026-01-05', nature: 'recette', moyen: 'especes', montant: 100 },
    { date: '2026-01-20', nature: 'recette', moyen: 'carte', montant: 50.25 },
    { date: '2026-02-01', nature: 'recette', moyen: 'especes', montant: 20 },
    { date: '2026-01-10', nature: 'apport', moyen: 'especes', montant: 999 },
    { date: '2025-12-31', nature: 'recette', moyen: 'virement', montant: 70 },
  ];

  const result = calculateSynthesis(entries, 2026);

  assert.equal(result.months.length, 12);
  assert.equal(result.months[0].especes, 100);
  assert.equal(result.months[0].carte, 50.25);
  assert.equal(result.months[1].especes, 20);
  assert.equal(result.totals.especes, 120);
  assert.equal(result.totals.carte, 50.25);
  assert.equal(result.grandTotal, 170.25);
  assert.equal(result.months[11].especes, 0);
});

test('calculateSynthesis additionne les montants en centimes', () => {
  const entries = Array.from({ length: 3 }, () => ({
    date: '2026-03-01',
    nature: 'recette',
    moyen: 'cheques',
    montant: 0.1,
  }));

  const result = calculateSynthesis(entries, '2026');

  assert.equal(result.totals.cheques, 0.3);
  assert.equal(result.grandTotal, 0.3);
});

test('entriesToCsv exporte les données avec des en-têtes français', () => {
  const csv = entriesToCsv([
    {
      lieu: 'Ferme "Centre"',
      date: '2026-01-05',
      heure: '08:30',
      nature: 'recette',
      moyen: 'especes',
      produit: 'farine',
      montant: 12.5,
    },
  ]);

  assert.ok(csv.startsWith('\uFEFF'));
  assert.ok(csv.includes('"Lieu";"Date";"Heure";"Nature du mouvement";"Moyen de paiement";"Nature du produit";"Montant"'));
  assert.ok(csv.includes('"Ferme ""Centre""";"2026-01-05";"08:30";"Recette";"Espèces";"Farine";"12,50"'));
});

test('entriesToCsv exporte les en-têtes sans mouvement', () => {
  const lines = entriesToCsv([]).replace(/^\uFEFF/, '').split('\r\n');

  assert.equal(lines.length, 1);
  assert.ok(lines[0].includes('"Montant"'));
});

test('formatAmount et formatDateFr utilisent le format français', () => {
  assert.equal(formatAmount(12.5), '12,50');
  assert.equal(formatAmount(0), '0,00');
  assert.equal(formatDateFr('2026-01-05'), '05/01/2026');
});
