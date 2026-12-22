# Brouillard de caisse

Application de caisse en deux versions : application web et application Android native en Kotlin.

## Application Android

Ouvrez le dossier `android/` dans Android Studio. Laissez Gradle synchroniser le projet, puis exécutez l’application sur un émulateur ou un appareil Android.

L’application permet de saisir les mouvements, de consulter les recettes par mois, année et moyen de paiement, de supprimer une saisie et d’exporter les données en CSV avec le sélecteur de fichiers Android.

Les données sont enregistrées dans le stockage privé de l’application. Exportez régulièrement le CSV pour faire une sauvegarde.

Tests unitaires :

```sh
cd android
./gradlew test
```

Ces commandes nécessitent JDK 17 et le SDK Android.

## Version web

Ouvrez `index.html` dans un navigateur. Les données de cette version sont stockées dans le stockage local du navigateur.
