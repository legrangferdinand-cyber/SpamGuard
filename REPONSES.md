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

> **Capture réelle** (Pixel 7a, Android 17) : `captures/limite_francais_hadja.png` — message
> « FELICITATIONS. Vous avez gagne 500000 FCFA… » classé « Message fiable », 87 %.
>
> **Nuance importante** : la même phrase **avec accents** (« FÉLICITATIONS », « gagné ») est au
> contraire classée **spam à 99,5 %** par le modèle hors application. Les accents changent les
> tokens et rendent la prédiction instable : c'est une illustration de plus de la limite d'un
> modèle appris sur un corpus anglais.
>
> **Comparaison sur téléphone** : un message d'arnaque français **plus long** (montant, lien
> `http://`, code gagnant, frais de dossier, service client) est lui classé
> **« Arnaque probable », 98 %** (`captures/arnaque_francais_long_hadja.png`). Le verdict dépend
> donc fortement des indices proches de l'anglais (`http`, `code`, `service client`, `24 h`) :
> le modèle n'a pas « compris » le français, il reconnaît des motifs appris.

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

## Partie finale — API hébergée (`https://spamguard.sikapal.org`)

Travail individuel — **HADJA BEBE**.

### Partie A — Explorer l'API avant de coder

#### 1. Réponse de `/api/sante`

Sur le PC (navigateur / PowerShell) et sur le téléphone :

```json
{"statut":"ok"}
```

#### 2. Documentation interactive

La documentation Swagger générée par FastAPI est disponible sur
<https://spamguard.sikapal.org/docs>.

#### 3. Tableau des routes (relevé sur le serveur hébergé)

| Méthode | URL | Corps envoyé (JSON) | Code HTTP reçu | Réponse (JSON) |
|---|---|---|---|---|
| `GET` | `/api/sante` | *(aucun)* | `200` | `{"statut":"ok"}` |
| `GET` | `/api/modele` | *(aucun)* | `200` | `{"algorithme":"Naive Bayes","exactitude":0.9874,"precision_spam":0.9927,"rappel_spam":0.9128,"f1_spam":0.951,"nb_entrainement":4459,"nb_test":1115,"date_entrainement":"2026-11-11 19:17"}` |
| `POST` | `/api/analyser` | `{"texte":"WINNER!! You have won a 900 prize. Call 09061701461 to claim code KL341."}` | `200` | `{"spam":true,"label":"spam","probabilite_spam":1.0}` |
| `POST` | `/api/analyser` (texte vide) | `{"texte":""}` | `422` | `{"status":422,"message":"Le texte doit contenir entre 1 et 1000 caractères."}` |

> Remarque : un texte composé uniquement d'espaces (`"   "`) est refusé de la même façon
> avec un code `422`, car le serveur applique `strip()` avant de valider.

#### 4. Fichiers Android correspondant aux routes

| Route | Fichier Android | Rôle |
|---|---|---|
| `GET /api/sante` | `network/ApiService.java` (`etatServeur()`) | Interface Retrofit décrivant l'appel |
| `GET /api/modele` | `network/ApiService.java` (`infosModele()`) | Interface Retrofit décrivant l'appel |
| `POST /api/analyser` | `network/ApiService.java` (`analyser()`) | Interface Retrofit décrivant l'appel |
| Réponse de `/api/analyser` | `model/ReponseAnalyse.java` | Champs `spam`, `label`, `probabilite_spam` (Gson) |
| Réponse de `/api/sante` | `model/EtatServeur.java` | Champ `statut` (Gson) |
| Requête de `/api/analyser` | `model/RequeteAnalyse.java` | Champ `texte` sérialisé en JSON |

L'interface qui décrit **tous** les appels est donc `network/ApiService.java`, et la classe
Java qui correspond à la réponse de `/api/analyser` est `model/ReponseAnalyse.java`.

### Partie B — Faire pointer l'app vers le serveur

1. **La seule ligne à modifier** est l'URL de base, dans
   `android/app/build.gradle` :

   ```groovy
   ?: 'https://spamguard.sikapal.org/'
   ```

   Elle alimente `BuildConfig.API_BASE_URL`, utilisée par `RetrofitClient`. Aucune autre
   ligne Java n'a changé.

2. **Retiré** : l'attribut `android:networkSecurityConfig` du `AndroidManifest.xml` et le
   fichier `res/xml/network_security_config.xml` (ils n'autorisaient le HTTP en clair que
   vers `localhost`, `127.0.0.1` et `10.0.2.2`).
   **Conservé** : la permission `android.permission.INTERNET`, indispensable.
   > Le bonus « bascule local / serveur » ajoute plus bas une configuration réseau
   > **limitée au build `debug`** pour joindre le PC local ; l'APK `release` (celui de la
   > Partie B) reste sans configuration et n'autorise que le HTTPS.

3. Ancienne version désinstallée puis nouvelle version installée sur le téléphone réel
   (voir la procédure `adb` du README).

4. L'exemple d'arnaque (« WINNER!! … claim code KL341 ») affiche bien la **carte rouge**
   « Arnaque probable », confiance 100 %.

5. **Icône** : l'APK utilise une icône personnalisée (bouclier blanc avec coche verte sur
   fond bleu `#1E3A8A`), déclinée dans les dossiers `mipmap-*`.

**Indice — URL de base sans `/` final** : Retrofit lève immédiatement une
`IllegalArgumentException` :

```
baseUrl must end in /
```

car il concatène ensuite les chemins relatifs (`api/sante`, `api/analyser`) à cette base.

### Partie C — Appel `GET /api/sante` (état du serveur)

Chaîne respectée : `MainActivity → AnalyseViewModel → AnalyseRepository → ApiService → GET api/sante`,
puis `LiveData<Resultat<EtatServeur>>` remonte jusqu'à l'Activity (aucun appel Retrofit dans l'Activity).

| Fichier | Ajout |
|---|---|
| `model/EtatServeur.java` | Champ `statut` + getter `getStatut()` |
| `network/ApiService.java` | `@GET("api/sante") Call<EtatServeur> etatServeur();` |
| `data/AnalyseRepository.java` | `verifierServeur(Rappel<EtatServeur>)` qui réutilise `executer(...)` |
| `viewmodel/AnalyseViewModel.java` | `MutableLiveData<Resultat<EtatServeur>>`, getter, `verifierServeur()` publiant `CHARGEMENT` |
| `ui/MainActivity.java` | Observe le LiveData, met à jour `chipServeur`, vérifie dans `onResume()` et au clic |
| `res/layout/activity_main.xml` | `Chip` `@+id/chipServeur` sous le sous-titre |

Comportement de la pastille :

| État reçu | Texte | Couleur de fond |
|---|---|---|
| `CHARGEMENT` | Vérification… | `on_primary_20` (blanc transparent) |
| `SUCCES` avec `statut == "ok"` | Serveur en ligne | `safe` (vert) |
| `ERREUR` (ou statut inattendu) | Serveur hors ligne | `danger` (rouge) |

> **Captures réelles sur téléphone** (TECNO KL4, Android 14) : `captures/pastille_verte_hadja.png`
> (pastille verte, « Serveur en ligne ») et `captures/pastille_rouge_hadja.png` (pastille rouge,
> « Serveur hors ligne » en mode avion avec Wi-Fi et données coupés). Ces deux images sont aussi
> affichées dans le tableau « Captures » du `README.md`.


### Partie D — Comprendre les erreurs réseau

`onFailure` construit désormais le message avec `t.getClass().getSimpleName()` et
`t.getMessage()`, et journalise l'URL fautive avec `Log.e("SpamGuard", …)` dans Logcat.

| # | Situation provoquée | Méthode appelée | Message / exception obtenue | Explication en une phrase |
|---|---|---|---|---|
| 1 | Téléphone en **mode avion** | `onFailure` | `UnknownHostException : Unable to resolve host "spamguard.sikapal.org": No address associated with hostname` | Sans réseau, le DNS ne peut pas traduire le nom de domaine en adresse IP. |
| 2 | **Faute de frappe** dans le domaine (`spamguard.sikapal.orgg`) | `onFailure` | `UnknownHostException : Unable to resolve host "spamguard.sikapal.orgg": No address associated with hostname` | Ce nom de domaine n'existe pas, la résolution DNS échoue. |
| 3 | URL en **`http://`** au lieu de `https://` | `onFailure` | `UnknownServiceException : CLEARTEXT communication to spamguard.sikapal.org not permitted by network security policy` | Android refuse le trafic HTTP en clair par défaut (et nous avons retiré l'exception locale). |
| 4 | **Chemin erroné** dans `ApiService` (`api/sant`) | `onResponse` | HTTP `404`, message affiché « Erreur 404 » (corps `{"detail":"Not Found"}`) | Le serveur répond, mais aucune route ne correspond à ce chemin. |
| 5 | Texte composé **uniquement d'espaces**, envoyé sans contrôle côté app | `onResponse` | HTTP `422`, message « Le texte doit contenir entre 1 et 1000 caractères. » | La requête atteint le serveur, qui rejette la validation métier (texte vide après `strip()`). |

> Après chaque test, le code correct a été rétabli (URL `https://`, chemin `api/sante`,
> contrôle du texte vide dans l'Activity).

### Questions de compréhension

**1. Une seule ligne Java a changé pour passer de l'API locale à l'API hébergée. Pourquoi le
reste du code n'a-t-il pas eu besoin d'être modifié ?**
Parce que l'architecture est découplée : les modèles, le Repository, le ViewModel et les
écrans ne connaissent que l'interface `ApiService` et des chemins **relatifs**
(`api/analyser`, `api/sante`). Seule la *base URL* change ; le contrat JSON et les types Java
restent identiques. Retrofit centralise la configuration réseau dans `RetrofitClient`.

**2. Pourquoi l'adresse `10.0.2.2` fonctionnait-elle dans l'émulateur, mais pas sur un vrai
téléphone ?**
`10.0.2.2` est une adresse spéciale de l'émulateur Android qui pointe vers le `localhost` de
la machine hôte. Sur un téléphone réel, cette adresse n'existe pas sur le réseau : il faut
une adresse joignable (IP publique ou nom de domaine comme `spamguard.sikapal.org`).

**3. Quelle est la différence entre un appel qui arrive dans `onFailure` et une réponse 404 ou
422 qui arrive dans `onResponse` ?**
`onFailure` signifie qu'**aucune réponse HTTP** n'a été reçue : problème de transport (DNS,
réseau coupé, TLS, timeout). Une réponse 404 ou 422 arrive dans `onResponse` : le serveur a
bien répondu, mais avec un code d'erreur ; l'app lit alors `errorBody()` pour afficher le
message renvoyé par l'API.

**4. Pourquoi n'avons-nous plus besoin du fichier `network_security_config.xml` ?**
Ce fichier ne servait qu'à autoriser le **HTTP en clair** vers les adresses de développement
(`localhost`, `127.0.0.1`, `10.0.2.2`). L'API hébergée est en **HTTPS**, chiffré avec un
certificat reconnu : Android l'autorise par défaut. La permission `INTERNET` suffit donc.
Le bonus « bascule local / serveur » ne rétablit ce fichier que pour le build **debug**
(voir ci-dessous), jamais pour l'APK release.

### Bonus — bascule local / serveur (+2)

L'application peut désormais changer d'URL d'API **sans recompiler** : le mode choisi est
mémorisé dans `SharedPreferences` et appliqué à `RetrofitClient` au démarrage.

| Élément | Rôle |
|---|---|
| `network/ApiConfig.java` | Modes `SERVEUR`, `LOCAL_EMULATEUR`, `LOCAL_USB`, `PERSONNALISEE` ; lecture/écriture du choix ; normalisation de l'URL (barre finale obligatoire). |
| `network/RetrofitClient.java` | `setBaseUrl(...)` reconstruit le client Retrofit avec la nouvelle URL. |
| `data/AnalyseRepository.java` | Récupère `RetrofitClient.getApi()` **à chaque appel** (plus de référence figée). |
| `ui/MainActivity.java` | Option de menu « Source de l'API », pastille `chipSource`, boîte de dialogue à choix unique, saisie d'une URL personnalisée. |
| `res/menu/menu_main.xml` | Nouvelle entrée `action_source_api`. |
| `res/layout/activity_main.xml` | `chipSource` affiche en clair le mode actif (« API : Hébergée / Locale / Personnalisée »). |
| `src/debug/AndroidManifest.xml` + `src/debug/res/xml/network_security_config.xml` | Autorise le HTTP en clair **uniquement dans le build debug** pour joindre le PC local. |

Modes proposés :

| Mode | URL | Usage |
|---|---|---|
| Serveur hébergé | `https://spamguard.sikapal.org/` | défaut, téléphone réel |
| PC local — émulateur | `http://10.0.2.2:8000/` | émulateur Android |
| PC local — téléphone USB | `http://127.0.0.1:8000/` | `adb reverse tcp:8000 tcp:8000` |
| URL personnalisée | par ex. `http://192.168.1.10:8000/` | téléphone sur le même Wi-Fi que le PC |

Procédure de test :

1. lancer l'API : `uvicorn main:app --host 0.0.0.0 --port 8000` ;
2. pour un téléphone USB : `adb reverse tcp:8000 tcp:8000` ;
3. dans l'app, menu **⋮ → Source de l'API**, choisir le mode ; la pastille de source et la
   pastille d'état se mettent à jour, et un message confirme l'URL active ;
4. analyser un SMS : le verdict vient de l'API locale ; couper l'API puis relancer une
   analyse affiche l'erreur réseau détaillée (`onFailure`), sans changer de code.

Les erreurs réseau restent gérées par `AnalyseRepository.executer(...)` : nom de l'exception,
message et journalisation `Log.e("SpamGuard", …)`. En mode local, la pastille passe
immédiatement au rouge si l'API du PC n'est pas démarrée.

> **Capture réelle sur téléphone** (Pixel 7a, Android 17) : `captures/bonus_locale_usb_hadja.png`
> — mode « API : Locale (USB) », pastille « Serveur en ligne », verdict « Arnaque probable 100 % »
> obtenu via l'API FastAPI du PC (`adb reverse tcp:8000 tcp:8000`).
