# SpamGuard

Application de détection de SMS frauduleux — TP *Développement des services et applications
mobiles* (Licence 3, Sup'Ptic).

Un modèle de Machine Learning entraîné en Python (TF-IDF + classifieur scikit-learn) est exposé
par une API FastAPI. Une application Android en MVVM l'interroge avec Retrofit.

## Binôme

| Rôle | Nom |
|------|-----|
| **Étudiant A** | ETOUNDI FERDINAND LE GRANG |
| **Étudiant B** | HADJA BEBE |

## Architecture

```
SpamGuard/
├── ml/
│   ├── data/
│   │   ├── SMSSpamCollection    ← dataset SMS Spam Collection (UCI)
│   │   └── README_dataset.txt   ← documentation d'origine du dataset
│   ├── modele/                  ← généré par train.py (joblib + metrics.json)
│   └── train.py
├── api/
│   └── main.py                  ← FastAPI
├── android/                     ← projet Android Studio (Java, MVVM)
├── requirements.txt
├── .gitignore
└── README.md
```

Le modèle est entraîné **une seule fois** sur l'ordinateur. L'API le charge en mémoire au
démarrage. L'application Android ne contient aucune intelligence artificielle : elle envoie un
texte et affiche la réponse.

## Dataset

**SMS Spam Collection v.1** — 5 574 SMS réels en anglais, étiquetés `ham` (message légitime)
ou `spam`.

| Classe | Messages | Part |
|--------|---------:|-----:|
| `ham`  | 4 827    | 86,6 % |
| `spam` | 747      | 13,4 % |
| **Total** | **5 574** | **100 %** |

Le corpus est **déséquilibré** (13,4 % de spams) : c'est pourquoi l'exactitude seule est
trompeuse et qu'il faut regarder précision, rappel et F1 sur la classe spam (voir les
questions de cours plus bas).

### Composition du corpus

Le corpus a été compilé à partir de sources libres ou libres pour la recherche :

- **425 spams** extraits manuellement du forum britannique *Grumbletext* ;
- **450 ham** issus de la thèse de Caroline Tagg (Université de Birmingham) ;
- **3 375 ham** du *NUS SMS Corpus* (National University of Singapore) ;
- **1 002 ham** et **322 spams** du *SMS Spam Corpus v0.1 Big* de José María Gómez Hidalgo.

### Format

Un message par ligne, deux colonnes séparées par une **tabulation** :

```
ham   Ok lar... Joking wif u oni...
spam  Free entry in 2 a wkly comp to win FA Cup final tkts 21st May 2005...
```

Les messages ne sont pas triés chronologiquement. Fichier :
`ml/data/SMSSpamCollection` (477 907 octets). La documentation d'origine est conservée dans
`ml/data/README_dataset.txt`.

### Licence et citation

- Licence **CC BY 4.0** : partage et modification autorisés avec attribution de la source.
- Copyright © Tiago Agostinho de Almeida et José María Gómez Hidalgo.
- Citation du dataset :
  > Almeida, T. & Hidalgo, J. (2011). *SMS Spam Collection* [Dataset].
  > UCI Machine Learning Repository. <https://doi.org/10.24432/C5CC84>
- Article associé :
  > Almeida, T.A., Gómez Hidalgo, J.M., Yamakami, A. *Contributions to the study of SMS Spam
  > Filtering: New Collection and Results*. ACM DOCENG'11, Mountain View, CA, USA, 2011.

Le dataset est en anglais : le modèle reconnaîtra mal les arnaques en français (limite connue,
piste de bonus).

## Environnement Python

```bash
python -m venv .venv
.venv\Scripts\activate          # Windows
source .venv/bin/activate       # Linux / macOS
pip install -r requirements.txt
python -c "import sklearn, fastapi, pandas; print('OK')"
```

> **Windows — Smart App Control** : si `import pandas` échoue avec
> `DLL load failed ... stratégie de contrôle d'application`, c'est Smart App Control qui bloque
> les extensions natives de pandas 3.x. Le projet épingle donc `pandas<3` (la version 2.3.3
> fonctionne). Sinon, désactiver Smart App Control dans Sécurité Windows → Contrôle des
> applications et du navigateur (opération irréversible sans réinstallation de Windows).

## Entraîner le modèle

```bash
python ml/train.py
```

Génère `ml/modele/spam_model.joblib` et `ml/modele/metrics.json`.

### Résultats obtenus (jeu de test : 1 115 SMS, dont 149 spams)

| Modèle | Exactitude | Précision spam | Rappel spam | F1 spam |
|---|---|---|---|---|
| Naive Bayes | 0,9874 | 0,993 | 0,913 | **0,951** |
| Régression logistique | 0,9830 | 0,939 | 0,933 | 0,936 |

Matrice de confusion du modèle retenu (Naive Bayes) :

```
                  prédit ham   prédit spam
vrai ham              965           1
vrai spam              13         136
```

Le modèle retenu est **Naive Bayes** (meilleur F1 sur la classe spam). Il rate 13 spams
(faux négatifs) et ne bloque qu'un seul message légitime (faux positif).

### Questions de cours

1. **Un modèle qui répond toujours `ham`** aurait une exactitude de **86,6 %**
   (966 ham sur 1 115 dans le jeu de test, soit la part des ham dans le dataset). L'exactitude
   seule est trompeuse car le dataset est déséquilibré : ce modèle a l'air « bon » alors qu'il
   ne détecte **aucun** spam (rappel = 0). Il faut regarder la précision, le rappel, le F1 sur
   la classe spam et la matrice de confusion.
2. **L'erreur la plus grave est le faux négatif** : une arnaque classée `ham` passe et
   l'utilisateur peut se faire piéger. Un faux positif (message légitime signalé) est
   pénible mais sans danger direct. La métrique à surveiller en priorité est donc le
   **rappel (recall) sur la classe spam**, en le lisant avec la précision et le F1 pour ne pas
   transformer l'application en filtre qui bloque tout.

Les réponses détaillées (questions des étapes 1 et 5, test d'un SMS français) sont dans
[REPONSES.md](REPONSES.md).

### Captures

| Analyse (arnaque) | Analyse (fiable) | Historique | Modèle |
|---|---|---|---|
| ![](captures/spam.png) | ![](captures/fiable.png) | ![](captures/historique.png) | ![](captures/modele.png) |

Partie finale — pastille d'état du serveur, prises sur mon téléphone réel (TECNO KL4, Android 14) :

| Serveur en ligne (pastille verte) | Serveur hors ligne (pastille rouge, mode avion) |
|---|---|
| ![](captures/pastille_verte_hadja.png) | ![](captures/pastille_rouge_hadja.png) |

Bonus « bascule local / serveur » sur téléphone réel (Pixel 7a, Android 17), API FastAPI du PC
jointe via `adb reverse` — mode **« API : Locale (USB) »**, serveur en ligne et verdict rendu par
l'API locale :

| API locale (USB) + analyse |
|---|
| ![](captures/bonus_locale_usb_hadja.png) |

Limite du modèle — deux messages d'arnaque **en français** sur le téléphone réel. Le même type de
message donne deux verdicts opposés selon sa longueur et son contenu (faux négatif dû à
l'entraînement sur des SMS anglais) :

| Message court → **« Message fiable » 87 %** (faux négatif) | Message long → **« Arnaque probable » 98 %** |
|---|---|
| ![](captures/limite_francais_hadja.png) | ![](captures/arnaque_francais_long_hadja.png) |


## Lancer l'API

```bash
cd api
uvicorn main:app --reload --host 0.0.0.0 --port 8000
```

- Documentation Swagger : <http://localhost:8000/docs>
- Depuis l'émulateur Android, l'hôte est joignable sur `http://10.0.2.2:8000/`.

### Contrat d'API

| Méthode | URL            | Corps envoyé                                   | Réponse                                  |
|---------|----------------|------------------------------------------------|------------------------------------------|
| GET     | `/api/sante`   | —                                              | `200` + `{"statut": "ok"}`               |
| GET     | `/api/modele`  | —                                              | `200` + métriques du modèle              |
| POST    | `/api/analyser`| `{"texte": "..."}` (1 à 1 000 caractères)      | `200` + verdict, ou `422` + message      |

Réponse de `POST /api/analyser` :

```json
{
  "spam": true,
  "label": "spam",
  "probabilite_spam": 0.9821
}
```

## Application Android

Ouvrir le dossier `android/` dans Android Studio, puis lancer sur un téléphone (API 24+).
L'URL de l'API est définie par `BuildConfig.API_BASE_URL`
(`https://spamguard.sikapal.org/` par défaut, surchargeable avec `-PapiBaseUrl=...`).

L'en-tête de l'écran d'analyse affiche une **pastille d'état du serveur** (« Vérification… »,
« Serveur en ligne » en vert, « Serveur hors ligne » en rouge), vérifiée à chaque retour sur
l'écran et au clic sur la pastille.

**Bonus — bascule local / serveur (sans recompiler)** : le menu **⋮ → Source de l'API**
permet de choisir l'URL à l'exécution :

- **Serveur hébergé** (HTTPS) — mode par défaut ;
- **PC local — émulateur** : `http://10.0.2.2:8000/` ;
- **PC local — téléphone USB** : `http://127.0.0.1:8000/`, après
  `adb reverse tcp:8000 tcp:8000` ;
- **URL personnalisée** : par exemple l'IP du PC en Wi-Fi (`http://192.168.1.10:8000/`).

Le choix est mémorisé dans `SharedPreferences` et rappelé par la pastille `API : …` de
l'en-tête ; il s'applique à la vérification de santé, aux analyses et à l'écran « À propos du
modèle ». Le build **debug** autorise le HTTP en clair pour joindre le PC local ; le build
**release** reste HTTPS-only (Partie B inchangée).

```bash
adb reverse tcp:8000 tcp:8000
cd android && gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Le pont `adb reverse` fait pointer `127.0.0.1:8000` du téléphone vers le PC, sans dépendre du
Wi-Fi ni de l'adresse IP de la machine. Il est à recréer après chaque reconnexion USB.

Écrans disponibles : analyse d'un SMS, **historique** des analyses de la session (menu ☰ de la
barre d'outils, bouton « Tout effacer ») et « À propos du modèle ».

### Question de cours — l'historique disparaît à la fermeture

L'historique est stocké dans un `MutableLiveData<List<Analyse>>` à l'intérieur du
`AnalyseRepository`, un singleton conservé **en mémoire**. Le `ViewModel` le protège contre les
rotations d'écran, mais ni le `ViewModel` ni le singleton ne survivent à la mort du processus :
quand Android ferme l'application, la RAM est libérée et la liste est perdue.

Pour conserver l'historique entre deux lancements, il faut l'écrire sur le disque, par exemple
avec **Room** (surcouche SQLite) :

1. créer une entité `AnalyseEntity` (texte, verdict, probabilité, horodatage) et un `AnalyseDao`
   avec les requêtes `insert`, `deleteAll` et `SELECT * ORDER BY horodatage DESC` ;
2. dans le repository, remplacer la liste en mémoire par le `LiveData` renvoyé par le DAO ;
3. après chaque analyse réussie, insérer la ligne dans la base, et implémenter « Tout effacer »
   avec `deleteAll()`.

Le `ViewModel` et l'interface ne changent pas : ils continuent d'observer un `LiveData`. On peut
aussi utiliser `SharedPreferences`/`DataStore` (plus simple mais mal adapté à une liste) ou un
fichier JSON (sans requêtes ni migrations).


## Organisation Git

| Étape | Branche                    | Qui                        | Contenu                              |
|-------|----------------------------|----------------------------|--------------------------------------|
| 0     | `main`, `develop`          | ETOUNDI FERDINAND LE GRANG | Dépôt, environnement, dataset        |
| 1     | `feature/ml-training`      | ETOUNDI FERDINAND LE GRANG | Entraînement et évaluation du modèle |
| 2     | `feature/api`              | ETOUNDI FERDINAND LE GRANG | API FastAPI                          |
| 3     | `feature/android-network`  | HADJA BEBE                 | Retrofit, Repository, ViewModel      |
| 4     | `feature/android-analyse`  | HADJA BEBE                 | Écran d'analyse                      |
| 5     | `feature/android-historique` | ETOUNDI FERDINAND LE GRANG | Écran historique                   |
| 6     | `feature/android-modele`   | HADJA BEBE                 | Écran « À propos du modèle »         |
| 7     | `develop` → `main`         | Les deux                   | Release v1.0                         |

Chaque étape fait l'objet d'une Pull Request vers `develop`.
