# Brouillard de caisse

Application de caisse en deux versions : application web et application Android native en Kotlin.

## Application Android

Le projet Android est à la racine du dépôt. Ouvrez le dépôt dans Android Studio, laissez Gradle synchroniser le projet, puis exécutez l’application sur un émulateur ou un appareil Android.

L’application permet de saisir les mouvements, de consulter les recettes par mois, année et moyen de paiement, de supprimer une saisie et d’exporter les données en CSV avec le sélecteur de fichiers Android.

Les données sont enregistrées dans le stockage privé de l’application. Exportez régulièrement le CSV pour faire une sauvegarde.

Tests unitaires depuis la racine du dépôt :

```sh
./gradlew test
```

Ces commandes nécessitent JDK 17 et le SDK Android.

## Version web

Ouvrez `web/index.html` dans un navigateur. Les données de cette version sont stockées dans le stockage local du navigateur.

Tests de la version web :

```sh
node --test web/tests/app.test.js
```
