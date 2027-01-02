# Compteurs

Application Android pour tenir plusieurs compteurs, entièrement hors ligne.

## Fonctionnalités

- Pages, affichées en onglets, contenant chacune ses groupes et ses compteurs
- Compteurs avec un nom, une couleur et un pas (de combien avance chaque appui)
- Valeurs négatives et remise à zéro
- Historique de chaque compteur, totaux par jour ou par semaine, et annulation du dernier changement
- Groupes repliables, avec le total de leurs compteurs, et total de chaque page
- Son joué à chaque appui, choisi pour la page et modifiable par groupe ou par compteur
- Ajout de sons personnels (1 Mo maximum chacun), inclus dans les sauvegardes
- Widget pour l'écran d'accueil : un compteur avec + et −, ou le total d'un groupe ou d'une page
- Ordre des pages, des groupes et des compteurs modifiable
- Export et import d'une sauvegarde dans un fichier JSON
- Thèmes clair et sombre

## Installer

Télécharge le fichier APK de la [dernière version](https://github.com/Natfike/Counter-App/releases/latest)
sur le téléphone, puis ouvre-le. Android demande d'autoriser l'installation depuis cette source.
Les nouveautés sont dans [CHANGELOG.md](CHANGELOG.md).

## Confidentialité

- L'application ne demande pas la permission d'accéder à Internet.
- Les compteurs sont enregistrés uniquement sur le téléphone. La sauvegarde Google et le
  transfert automatique vers un autre appareil sont désactivés.
- **Désinstaller l'application efface les compteurs.** Pour les garder ou changer de téléphone,
  il faut d'abord exporter une sauvegarde.
- Le fichier exporté n'est pas chiffré. L'application demande à Android de ne proposer que des
  emplacements locaux pour l'enregistrer.

## Compiler le projet

Il faut Android Studio, ou un JDK et le SDK Android 37. L'application fonctionne à partir
d'Android 7.0 (API 24).

```sh
./gradlew assembleDebug        # APK de test, dans app/build/outputs/apk/debug
./gradlew testDebugUnitTest    # tests, sans téléphone ni émulateur
./gradlew lintDebug            # analyse du code
```

La compilation télécharge des bibliothèques. L'application, elle, n'utilise jamais le réseau.

La version release n'est pas signée. Les clés de signature ne doivent jamais être ajoutées au
dépôt : `.gitignore` exclut les fichiers `*.jks`, `*.keystore` et `keystore.properties`.

## Organisation du code

| Dossier | Rôle |
|---|---|
| `data/local` | Base de données Room (SQLite) |
| `data/backup` | Format et lecture des fichiers de sauvegarde |
| `data/CounterRepository.kt` | Règles de l'application et accès aux données |
| `ui/counters` | Écran principal, formulaires et `ViewModel` |
| `ui/sound` | Lecture des sons |
| `ui/theme` | Couleurs et thème |
| `widget` | Widget de l'écran d'accueil |

`app/schemas` contient l'historique de la structure de la base. Après une mise en service, tout
changement de structure demande une nouvelle version de la base et une migration.
