# Brouillard de caisse

Application web pour saisir les mouvements de caisse, produire des synthèses mensuelles et annuelles par moyen de paiement et exporter les données en CSV.

## Usage

Ouvrez `index.html` dans un navigateur, puis renseignez le lieu, la date, l’heure, la nature du mouvement, le moyen de paiement, le produit vendu pour une recette et le montant.

La synthèse des recettes présente les douze mois de l’année sélectionnée, les totaux par moyen de paiement et le total annuel. Le bouton **Exporter CSV** télécharge tous les mouvements au format CSV compatible avec Excel.

Les données sont stockées dans le stockage local du navigateur utilisé. Elles ne sont pas synchronisées entre appareils. Exportez régulièrement le CSV pour conserver une sauvegarde.

## Tests

```sh
node --test tests/app.test.js
```
