# Réponses aux questions de cours

## Étape 1 — Entraînement et évaluation du modèle

### 1. Un modèle qui répond toujours `ham`

Sur notre jeu de test (1 115 SMS, dont 149 spams et 966 ham), un modèle qui répondrait
toujours `ham` aurait une exactitude de **86,6 %** (966 / 1 115). Ce chiffre paraît bon,
mais il est trompeur : le dataset est **déséquilibré** (86,6 % de ham). Un tel modèle a une
exactitude élevée tout en ne détectant **aucun** spam : son rappel sur la classe spam vaut 0.
L'exactitude seule ne suffit donc pas ; il faut regarder la **précision**, le **rappel**, le
**F1** de la classe spam et la **matrice de confusion**.

### 2. Faux positif ou faux négatif : quelle erreur est la plus grave ?

Pour un filtre anti-arnaque, l'erreur la plus grave est le **faux négatif** : un vrai spam
classé `ham` passe le filtre et l'utilisateur peut se faire piéger (perte d'argent, vol de
code). Un **faux positif** (message légitime signalé comme spam) est gênant, mais sans danger
direct : l'utilisateur peut vérifier lui-même le message.

La métrique à surveiller en priorité est donc le **rappel (recall) sur la classe spam**.
On le lit avec la précision et le F1 pour éviter l'excès inverse (un filtre qui bloque tout
aurait un rappel de 100 % mais une précision catastrophique).

## Étape 4 — Test d'un SMS d'arnaque en français

Nous avons saisi un SMS d'arnaque en français du type :
« FELICITATIONS! Vous avez gagne 500000 FCFA. Cliquez sur ce lien pour recevoir votre prix. »

Résultat observé : **« Message fiable », confiance 87 %**. Le message n'a donc **pas** été
détecté comme une arnaque. C'est un **faux négatif**, cohérent avec la limite affichée dans
l'application : le modèle a été entraîné sur des SMS **en anglais** (SMS Spam Collection,
UCI). Les mots français (« félicitations », « gagne », « cliquez », « prix ») sont inconnus
du vocabulaire appris et ne pèsent donc pas en faveur du spam. Pour corriger cela, il faudrait
un jeu de données francophone (ou multilingue) et réentraîner le modèle, ou au minimum ajouter
une étape de traduction/normalisation avant l'analyse.

## Étape 5 — Que devient l'historique après fermeture complète ?

**L'historique est perdu** : après fermeture complète de l'application puis réouverture, la
liste est vide. C'est le comportement attendu de notre implémentation.

**Pourquoi ?** Les analyses sont stockées dans une `MutableLiveData<List<Analyse>>` à
l'intérieur du singleton `AnalyseRepository`. Ce singleton vit uniquement en **mémoire**
(dans le processus de l'application). Quand l'utilisateur ferme vraiment l'application
(et non quand il la met simplement en arrière-plan), Android tue le processus : toutes les
variables Java, y compris le singleton et sa liste, sont détruites. Aucune donnée n'est
écrite sur le disque.

**Comment conserver l'historique ?** Comme dans le TP « Carnet de Personnes », il faut une
**persistance locale** :

1. créer une base **Room** (`AppDatabase`) avec une entité `AnalyseEntity` (`texte`,
   `spam`, `label`, `probabiliteSpam`, `horodatage`) et un `AnalyseDao` (`insert`, `deleteAll`,
   `getAll` trié par date décroissante) ;
2. dans `AnalyseRepository`, remplacer la liste en mémoire par le DAO : après chaque analyse
   réussie, insérer la ligne ; exposer `LiveData<List<AnalyseEntity>>` ; pour « Tout effacer »,
   appeler `deleteAll()` ;
3. au démarrage, Room recharge automatiquement les lignes enregistrées, donc l'historique
   survit à la fermeture du processus.

Une alternative plus légère serait de sérialiser la liste en JSON dans un fichier interne ou
dans `DataStore`, mais Room est la solution recommandée par le TP et celle qui passe le mieux
à l'échelle (requêtes, tri, suppression).
