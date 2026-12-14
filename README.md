# KanaQuiz

Une application Android pour apprendre à lire le japonais : hiragana, katakana et kanji.

On peut :

- parcourir les caractères et écouter leur prononciation ;
- faire des quiz et suivre sa progression ;
- jouer à deux, sur le même téléphone ou à distance.

## Installation

Il faut :

- une version récente d'Android Studio ;
- un téléphone sous Android 7 ou plus, ou un émulateur.

1. Récupérer le projet :

   ```
   git clone https://github.com/KazouDev/KanaQuiz.git
   ```

2. Ouvrir le dossier dans Android Studio et attendre la fin du chargement (il télécharge les bibliothèques tout seul).

3. Pour jouer à distance, ajouter ces lignes dans le fichier `local.properties`, à la racine du projet :

   ```
   battle.serverUrl=https://...
   battle.clientId=...
   battle.clientSecret=...
   ```

   Ces valeurs sont confidentiel. Le fichier n'est pas envoyé sur git.
   Sans elles, tout le reste de l'application fonctionne.

## Lancement

**Avec Android Studio** : choisir un téléphone ou un émulateur, puis cliquer sur Run ▶.

**En ligne de commande**, avec un téléphone branché ou un émulateur ouvert :

```
./gradlew installDebug
```

Puis ouvrir KanaQuiz sur le téléphone.

Si le bouton « Écouter » ne marche pas, il faut installer la voix japonaise dans les paramètres de synthèse vocale du téléphone.

### Lancer les tests

```
./gradlew testDebugUnitTest
```

Ces tests vérifient la création des quiz et le calcul du grade.

Deux autres tests se lancent sur un téléphone, depuis Android Studio :

- `GenerateFakeResultsTest` ajoute 12 faux résultats, pour voir le graphique de progression ;
- `CleanFakeResultsTest` supprime ces faux résultats, sans toucher aux vrais.

## Petite doc technique

### Les bibliothèques

| Bibliothèque | À quoi elle sert | Pourquoi elle |
| --- | --- | --- |
| Jetpack Compose et Material 3 | Dessiner les écrans | On écrit l'interface en Kotlin, sans XML, et elle se met à jour toute seule |
| ViewModel | Garder l'état d'un écran | Rien n'est perdu quand on tourne le téléphone |
| Kotlinx Serialization | Lire et écrire du JSON | Simple à utiliser avec les `data class` |
| Room | Enregistrer les résultats des quiz | Plus simple et plus sûr que d'écrire tout le SQL à la main |
| MPAndroidChart | Afficher le graphique de progression | Le graphique est déjà prêt, il reste à lui donner les données |
| Socket.IO | Jouer à distance | C'est ce qu'utilise le serveur du TP |

La voix utilise `TextToSpeech`, déjà inclus dans Android.

### Le rangement du code

Tout est dans `app/src/main/java/fr/enssat/kanaquiz/elevache` :

| Emplacement | Contenu |
| --- | --- |
| `MainActivity.kt` | Le point de départ, et le passage d'un écran à l'autre |
| `*ViewModel.kt` | La logique de chaque partie de l'application |
| `ui/` | Les écrans et les éléments visuels |
| `data/` | La lecture des caractères |
| `quiz/` | La création des questions |
| `stats/` | La base de données et le calcul du grade |
| `battle/` | La communication avec le serveur |
| `tts/` | La voix japonaise |

Les caractères sont dans deux fichiers JSON, dans `app/src/main/res/raw`.

### Comment ça marche

L'écran affiche l'état du ViewModel. Quand on appuie sur un bouton, l'écran prévient le ViewModel.
Le ViewModel change son état, et Compose redessine l'écran.

**Un quiz**

1. `QuizGenerator` tire des caractères au hasard, sans doublon.
2. Pour chacun, il ajoute trois mauvaises réponses et mélange le tout.
3. À la fin, le résultat est enregistré avec Room.

Si on quitte un quiz en cours de route, les questions restantes comptent comme fausses.
Si on n'a répondu à aucune question, ou si le mode debug est activé, rien n'est enregistré.

**Le grade**

Le grade est le niveau du joueur, de 0 à 9.

- Une question sur un kana vaut 1 point.
- Une question sur un kanji vaut le grade du quiz + 1.
- Score d'un quiz = points gagnés / nombre de questions.
- Grade du joueur = moyenne des scores de ses 10 derniers quiz.

Exemple : 8 bonnes réponses sur 10 dans un quiz de kanji de grade 3 donnent 4 x 8 / 10 = 3,2.

Le grade du quiz est celui du joueur, arrondi en dessous (entre 1 et 8). Les kanji proposés ont un grade inférieur ou égal.

On a choisi ce calcul car il pousse à essayer des kanji plus difficiles.
Et avec 10 quiz, le grade suit les progrès sans chuter après un seul mauvais résultat.

**La battle sur un téléphone**

Chaque joueur a une moitié de l'écran, et celle du haut est retournée.
Les deux répondent aux mêmes 10 questions. Une bonne réponse vaut 1 point.

**La battle à distance**

1. L'application se connecte au serveur.
2. Un joueur crée une room : c'est l'hôte. L'autre la rejoint et appuie sur « Je suis prêt ».
3. L'hôte envoie les questions, vérifie les réponses et compte les points.
4. Quand les deux ont répondu, on passe à la question suivante.

Le serveur fait seulement passer les messages entre les deux téléphones.
Quitter pendant la partie compte comme une défaite.

Les messages sont en JSON et suivent le protocole commun du TP : `join`, `joinACK`, `ready`, `start_game`, `send_question`,
`submit_answer`, `end_question`, `end_game` et `leave`.
On a ajouté une chose : l'hôte envoie aussi sa réponse avec `submit_answer`, juste avant `end_question`, pour que l'autre joueur puisse la voir.

Les résultats des battles ne changent pas le grade.

## Crédits

- Données des kanji : [kanji-data](https://github.com/davidluzgouveia/kanji-data), de David Luz Gouveia
- Graphique : [MPAndroidChart](https://github.com/PhilJay/MPAndroidChart), de Philipp Jahoda

Projet réalisé dans le cadre du TP Android de l'ENSSAT.

## Utilisation de l'IA

J'ai utilisé l'intelligence artificielle pour écrire le code de ce projet. La réflexion, elle, vient de moi : j'ai guidé l'IA tout au long du travail.

**Ce que j'ai fait moi-même :**

- choisir les bibliothèques
- décider des tests à mettre en place
- définir le fonctionnement de l'application et l'organisation du code
- participer activement à la création du protocole commun pour la battle à distance.

**Ce que l'IA a fait :**

- écrire le code à partir de mes consignes
- relire le projet et proposer des améliorations, dont quelques tests unitaires
