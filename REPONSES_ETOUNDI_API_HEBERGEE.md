# Réponses — Partie finale : intégration de l'API hébergée

**Étudiant :** ETOUNDI FERDINAND LE GRANG  
**Cours :** Développement des services et applications mobiles (L3, SUP'PTIC)  
**Projet :** SpamGuard  
**API hébergée :** https://spamguard.sikapal.org  

---

## Partie A — Explorer l'API avant de coder

### 1. Réponse de `/api/sante`

En ouvrant `https://spamguard.sikapal.org/api/sante` sur le PC et sur le téléphone, le serveur renvoie :

```json
{"statut":"ok"}
```

Cela confirme que l'API est en ligne et accessible.

### 2. Documentation interactive

La documentation Swagger générée automatiquement par FastAPI est accessible à l'adresse :
https://spamguard.sikapal.org/docs

Elle permet de tester chaque route avec « Try it out » puis « Execute ».

### 3. Tableau des routes

| Méthode | URL | Corps envoyé (JSON) | Code HTTP reçu | Réponse (JSON) |
|---|---|---|---:|---|
| GET | `/api/sante` | *(aucun corps)* | 200 | `{"statut":"ok"}` |
| GET | `/api/modele` | *(aucun corps)* | 200 | `{"algorithme":"Naive Bayes","exactitude":0.9874,"precision_spam":0.9927,"rappel_spam":0.9128,"f1_spam":0.951,"nb_entrainement":4459,"nb_test":1115,"date_entrainement":"2026-11-11 19:17"}` |
| POST | `/api/analyser` | `{"texte":"WINNER!! You have won a 900 prize. Call 09061701461 to claim code KL341."}` | 200 | `{"spam":true,"label":"spam","probabilite_spam":1.0}` |
| POST | `/api/analyser` | `{"texte":""}` | 422 | `{"status":422,"message":"Le texte doit contenir entre 1 et 1000 caractères."}` |

**Remarque :** si on envoie un texte composé uniquement d'espaces (`{"texte":"   "}`), le serveur renvoie aussi un code `422` avec le même message, car il supprime les espaces avant de valider le texte.

### 4. Fichiers Android correspondant aux routes

- **Interface Java qui décrit les appels :** `network/ApiService.java`.  
  C'est cette interface Retrofit qui déclare les routes :
  - `@GET("api/sante")` → `etatServeur()`
  - `@GET("api/modele")` → `infosModele()`
  - `@POST("api/analyser")` → `analyser(...)`

- **Classe Java qui correspond à la réponse de `/api/analyser` :** `model/ReponseAnalyse.java`.  
  Elle contient les champs `spam`, `label` et `probabilite_spam`, avec les getters utilisés par l'écran.

- **Autres classes liées :**
  - `model/RequeteAnalyse.java` : corps JSON envoyé à `/api/analyser` (champ `texte`).
  - `model/EtatServeur.java` : réponse de `/api/sante` (champ `statut`).
  - `model/InfosModele.java` : réponse de `/api/modele`.

---

## Partie B — Faire pointer l'app vers le serveur

### 1. La seule ligne modifiée

La seule modification nécessaire pour passer du PC local au serveur hébergé est l'URL de base de l'API, dans `android/app/build.gradle` :

```groovy
def apiBaseUrl = project.findProperty('apiBaseUrl')
        ?: localProperties.getProperty('apiBaseUrl')
        ?: 'https://spamguard.sikapal.org/'
```

Cette valeur est ensuite transmise à `BuildConfig.API_BASE_URL`, utilisée par `RetrofitClient.java`.  
Je n'ai pas eu à modifier les modèles, le ViewModel ni les écrans.

### 2. Ce qui a été retiré / conservé

- **Retiré :** l'attribut `android:networkSecurityConfig="@xml/network_security_config"` dans `AndroidManifest.xml`, ainsi que le fichier `res/xml/network_security_config.xml`. Ce fichier ne servait qu'à autoriser le HTTP en clair vers les adresses locales (`localhost`, `127.0.0.1`, `10.0.2.2`).
- **Conservé :** la permission `android.permission.INTERNET` dans le Manifest, car l'application doit toujours accéder au réseau.

### 3. Installation sur téléphone réel

L'ancienne version a été désinstallée puis la nouvelle version installée sur le téléphone via ADB :

```powershell
adb uninstall com.supptic.spamguard
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

### 4. Test de l'exemple d'arnaque

En analysant le message d'exemple :

> WINNER!! As a valued network customer you have been selected to receive a 900 prize reward! To claim call 09061701461. Claim code KL341.

L'application affiche bien la carte rouge avec le verdict **« Arnaque probable »** et une confiance de **100 %**.

### 5. Icône de l'APK

L'APK a été personnalisé avec une icône « bouclier anti-spam néon avec robot gardien », intégrée dans les dossiers `mipmap-*` (mdpi à xxxhdpi) et déclarée dans le Manifest (`@mipmap/ic_launcher`).

### Indice : que se passe-t-il si l'URL de base ne se termine pas par `/` ?

Si on oublie le `/` final (par exemple `https://spamguard.sikapal.org`), Retrofit lève une exception au démarrage :

```text
IllegalArgumentException: baseUrl must end in /
```

Explication : Retrofit utilise l'URL de base comme préfixe et y concatène les chemins relatifs des endpoints (`api/analyser`, `api/sante`, etc.). Le `/` final est donc obligatoire.

---

## Partie C — Coder l'appel `/api/sante` (état du serveur)

J'ai suivi la même chaîne que pour l'analyse déjà existante, en respectant l'architecture MVVM :

`MainActivity → AnalyseViewModel → AnalyseRepository → ApiService (Retrofit) → GET /api/sante`

### Fichiers modifiés / créés

| Fichier | Ce qui a été fait |
|---|---|
| `model/EtatServeur.java` *(nouveau)* | Classe représentant la réponse JSON `{"statut":"ok"}` avec le champ `statut` et le getter `getStatut()`. |
| `network/ApiService.java` | Ajout de la méthode Retrofit : `@GET("api/sante") Call<EtatServeur> etatServeur();` |
| `data/AnalyseRepository.java` | Ajout de `verifierServeur(Rappel<EtatServeur> rappel)` qui réutilise la méthode privée `executer(...)`. |
| `viewmodel/AnalyseViewModel.java` | Ajout d'un `MutableLiveData<Resultat<EtatServeur>>`, d'un getter `getServeur()` et d'une méthode `verifierServeur()` qui publie d'abord l'état `CHARGEMENT`. |
| `ui/MainActivity.java` | Observation du LiveData, mise à jour de la pastille selon l'état, vérification du serveur dans `onResume()` et au clic sur la pastille. Aucun appel Retrofit dans l'Activity. |
| `res/layout/activity_main.xml` | Ajout de la `Chip` `@+id/chipServeur` sous le sous-titre de l'en-tête. |
| `res/values/strings.xml` | Ajout des textes `Vérification…`, `Serveur en ligne`, `Serveur hors ligne`. |

### Comportement attendu de la pastille

| État reçu | Texte affiché | Couleur de fond |
|---|---|---|
| `CHARGEMENT` | Vérification… | blanc transparent (`on_primary_20`) |
| `SUCCES` et `statut` vaut `"ok"` | Serveur en ligne | vert (`safe`) |
| `ERREUR` | Serveur hors ligne | rouge (`danger`) |

La vérification est lancée automatiquement à chaque retour sur l'écran (`onResume()`) et manuellement quand l'utilisateur appuie sur la pastille.

---

## Partie D — Comprendre les erreurs réseau

### Modification effectuée

Dans `AnalyseRepository`, la méthode `onFailure` a été modifiée pour :
- construire un message contenant le nom de l'exception (`t.getClass().getSimpleName()`) et son message ;
- écrire le détail dans le Logcat avec `Log.e("SpamGuard", ...)` ;
- afficher ce message à l'utilisateur au lieu d'un message générique.

### Tableau des erreurs

| # | Situation provoquée | Méthode appelée | Message / exception obtenue | Explication |
|---:|---|---|---|---|
| 1 | Téléphone en mode avion | `onFailure` | `UnknownHostException : Unable to resolve host "spamguard.sikapal.org": No address associated with hostname` | Sans connexion réseau, le téléphone ne peut pas contacter le DNS pour résoudre le nom de domaine. |
| 2 | Faute de frappe dans le nom de domaine | `onFailure` | `UnknownHostException : Unable to resolve host "spamguard.sikapal.orgg": No address associated with hostname` | Le nom de domaine saisi n'existe pas, donc la résolution DNS échoue. |
| 3 | URL en `http://` au lieu de `https://` | `onFailure` | `UnknownServiceException : CLEARTEXT communication to spamguard.sikapal.org not permitted by network security policy` | Android bloque le trafic HTTP non chiffré par défaut, et l'exception locale de sécurité a été retirée. |
| 4 | Chemin erroné dans `ApiService` (`api/sant`) | `onResponse` | Code HTTP `404`, corps `{"detail":"Not Found"}`, message affiché « Erreur 404 » | Le serveur a bien reçu la requête, mais aucune route ne correspond à ce chemin. |
| 5 | Analyse d'un texte composé uniquement d'espaces, envoyé sans vérification côté app | `onResponse` | Code HTTP `422`, corps `{"status":422,"message":"Le texte doit contenir entre 1 et 1000 caractères."}` | La requête arrive jusqu'au serveur, mais FastAPI rejette le texte car il est vide après nettoyage (`strip()`). |

Après chaque test, le code correct a été rétabli.

---

## Questions de compréhension

### 1. Pour passer de l'API locale à l'API hébergée, une seule ligne Java a changé. Pourquoi le reste du code (modèles, ViewModel, écrans) n'a-t-il pas eu besoin d'être modifié ?

Parce que l'application est bien séparée en couches. Les modèles (`RequeteAnalyse`, `ReponseAnalyse`, `EtatServeur`, etc.), le `ViewModel` et les écrans ne dépendent pas directement de l'adresse du serveur : ils utilisent l'interface `ApiService` et le contrat JSON de l'API.  
La seule chose qui change est l'endroit où l'API est hébergée (la base URL). Comme cette URL est centralisée dans `RetrofitClient` / `BuildConfig.API_BASE_URL`, il suffit de la modifier une fois. Les routes (`api/analyser`, `api/sante`, `api/modele`) et le format des données restent les mêmes.

### 2. Pourquoi l'adresse `10.0.2.2` fonctionnait-elle dans l'émulateur, mais pas sur un vrai téléphone ?

`10.0.2.2` est une adresse spéciale fournie par l'émulateur Android. Elle permet à l'émulateur d'accéder au `localhost` (127.0.0.1) de la machine qui l'exécute.  
Sur un vrai téléphone, `10.0.2.2` ne pointe vers rien d'utile : le téléphone n'est pas dans le même environnement réseau que l'émulateur et cette adresse ne correspond pas au PC. Pour qu'un vrai téléphone joigne l'API, il faut utiliser une adresse accessible depuis le réseau, comme l'URL publique `https://spamguard.sikapal.org`, ou l'adresse IP locale du PC sur le même Wi-Fi.

### 3. Quelle est la différence entre un appel qui arrive dans `onFailure` et une réponse 404 ou 422 qui arrive dans `onResponse` ?

- **`onFailure`** est appelé quand la requête n'a pas pu aboutir au niveau réseau/transport : pas de connexion, DNS impossible, timeout, problème TLS, HTTP en clair refusé, etc. Dans ce cas, l'application ne reçoit pas de réponse HTTP du serveur.
- **`onResponse`** est appelé quand le serveur a bien répondu avec une réponse HTTP, même si cette réponse est une erreur comme `404` (route introuvable) ou `422` (données invalides). Le code doit alors vérifier `response.isSuccessful()` et, en cas d'erreur, lire le code HTTP et le corps d'erreur (`errorBody()`).

### 4. Pourquoi n'avez-vous plus besoin du fichier `network_security_config.xml` ?

Ce fichier servait uniquement à autoriser les requêtes HTTP en clair vers les adresses de développement local (`localhost`, `127.0.0.1`, `10.0.2.2`).  
L'API hébergée utilise maintenant HTTPS (`https://spamguard.sikapal.org`), ce qui est le comportement sécurisé attendu par Android. Comme la communication est chiffrée avec un certificat valide, Android l'autorise par défaut. Il suffit donc de garder la permission Internet.

---

## Captures prises sur un vrai téléphone

1. **Pastille verte** : « Serveur en ligne » (connexion Wi-Fi / 4G active).
2. **Pastille rouge** : « Serveur hors ligne » (mode avion activé).

| Pastille verte | Pastille rouge |
|---|---|
| ![Serveur en ligne](captures/serveur-en-ligne-14h59.jpg) | ![Serveur hors ligne](captures/serveur-hors-ligne-mode-avion.jpg) |

Autres captures :

| Pastille verte (2ᵉ prise) | Logo SpamGuard |
|---|---|
| ![Serveur en ligne](captures/serveur-en-ligne-13h22.jpg) | ![Logo SpamGuard](captures/concept-icone-spamguard.jpg) |

Les fichiers sont dans le dossier `captures/` :
- `serveur-en-ligne-14h59.jpg`
- `serveur-hors-ligne-mode-avion.jpg`
- `serveur-en-ligne-13h22.jpg`
- `concept-icone-spamguard.jpg`
