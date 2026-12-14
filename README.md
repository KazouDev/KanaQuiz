# KanaQuiz

Application Android (Kotlin + Jetpack Compose) pour apprendre les hiragana, katakana et kanji jōyō.

## Fonctionnalités

- Page d'accueil : lancer un quiz, explorer les caractères, crédits
- Quiz de 5 à 20 questions (10 par défaut) à 4 propositions sur les hiragana, katakana ou kanji (grade du quiz calculé à partir du grade du joueur), avec aide et synthèse vocale en option
- Parcours des hiragana, katakana et kanji avec les boutons Précédent / Suivant
- Fiche kanji : traduction anglaise, lectures on / kun, grade
- Prononciation par synthèse vocale japonaise, en alternant vitesse normale et lente

- Quiz en mode Mix (tous les caractères et types de questions mélangés)
- Grade du joueur affiché sur l'accueil, page de progression avec graphique, chiffres clés et derniers quiz

## Battle à deux

Deux joueurs s'affrontent sur le même téléphone, chacun d'un côté de l'écran (l'interface du haut est tournée de 180°).
Ils reçoivent les mêmes 10 questions de kanji ; la question se termine quand les deux ont répondu, puis la correction s'affiche.
Une bonne réponse vaut 1 point, le gagnant est celui qui a le plus de points. Les résultats ne sont pas enregistrés.
Pendant la correction, chaque joueur voit ce qu'a répondu l'autre.
Le bouton « Arrêter » au milieu de l'écran met fin à la battle.

## Battle à distance

Deux joueurs s'affrontent sur les mêmes questions de kanji (kanji -> sens ou sens -> kanji) via le serveur WebSocket du TP,
en suivant le protocole commun (`join`, `joinACK`, `ready`, `start_game`, `send_question`, `submit_answer`, `end_question`,
`end_game`, `leave`). Le joueur qui crée la room est l'hôte : il génère les questions, valide les réponses et envoie les scores.
Avant de créer la room, l'hôte choisit le niveau de la partie (kanji de grade <= ce niveau).
Pour que le client sache ce qu'a répondu l'hôte, l'hôte envoie aussi son `submit_answer` juste avant `end_question`
(donc une fois que les deux ont répondu). Les autres implémentations peuvent l'ignorer.

Pendant la partie, le bouton « Abandonner » (ou le bouton retour) demande une confirmation. Celui qui abandonne envoie `leave`
et perd la battle ; l'autre joueur est déclaré vainqueur.

L'URL du serveur et les identifiants fournis par l'enseignant se mettent dans `local.properties` (non versionné) :

```
battle.serverUrl=https://...
battle.clientId=...
battle.clientSecret=...
```

## Historique de la partie

À la fin d'un quiz, d'une battle à deux ou d'une battle à distance, l'historique liste chaque question,
la bonne réponse et ce que chaque joueur a cliqué (en vert si c'est juste, en rouge sinon).

## Calcul du grade

Chaque question a une **difficulté** :

- hiragana / katakana : 1
- kanji d'un quiz de grade `g` (kanji de grade <= g) : `g + 1`, donc de 2 à 9

À la fin d'un quiz, on calcule son **score** = somme des difficultés des questions réussies / nombre de questions.
Exemple : quiz Kanji <= 3 (difficulté 4) avec 8/10 -> score = 4 x 0,8 = 3,2.

Si le joueur quitte un quiz après avoir répondu à au moins une question, le quiz est enregistré et les questions restantes
comptent comme fausses. Les quiz en mode debug ne sont pas enregistrés.

Le **grade du joueur** = moyenne des scores de ses **10 derniers quiz** (fenêtre glissante). Il va de 0 à 9.

Le **grade d'un quiz kanji** n'est pas choisi par le joueur : c'est son grade de joueur arrondi à l'entier inférieur
(minimum 1, maximum 8). Les kanji sont tirés parmi ceux de grade <= ce grade. En réussissant ses quiz de grade `g`
(score `g + 1`), le joueur fait monter sa moyenne et débloque les kanji du grade suivant.

Pourquoi ce choix :

- la difficulté pousse à monter de niveau : réussir parfaitement les kana plafonne à 1, il faut passer aux kanji pour progresser ;
- le taux de réussite compte aussi : jouer un niveau trop dur avec beaucoup d'erreurs ne rapporte pas plus que réussir un niveau un peu plus simple ;
- la fenêtre de 10 quiz fait que le grade reflète le niveau actuel et réagit vite aux progrès, sans s'effondrer après un seul mauvais quiz.

## Tests

- Tests unitaires : `./gradlew testDebugUnitTest`
- `GenerateFakeResultsTest` (androidTest) : insère 12 résultats factices dans la base, vérifie le calcul du grade et l'affichage du graphique.
- `CleanFakeResultsTest` (androidTest) : supprime uniquement les résultats factices.

`./gradlew connectedDebugAndroidTest` désinstalle l'application à la fin. Pour voir les résultats factices dans l'application,
lancer `GenerateFakeResultsTest` depuis Android Studio (bouton Run à côté de la classe).

## Bibliothèques

- [Room](https://developer.android.com/training/data-storage/room) pour la base de données
- [MPAndroidChart](https://github.com/PhilJay/MPAndroidChart) de Philipp Jahoda pour le graphique de progression

## Crédits

Les données des kanji proviennent du projet [kanji-data](https://github.com/davidluzgouveia/kanji-data) de David Luz Gouveia.
