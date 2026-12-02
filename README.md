# SpamGuard

Application de détection de SMS frauduleux — TP *Développement des services et applications
mobiles* (Licence 3, Sup'Ptic).

Un modèle de Machine Learning entraîné en Python (TF-IDF + classifieur scikit-learn) est exposé
par une API FastAPI. Une application Android en MVVM l'interroge avec Retrofit.

## Architecture

```
SpamGuard/
├── ml/
│   ├── data/SMSSpamCollection   ← dataset SMS Spam Collection (UCI)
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

- **SMS Spam Collection** : 5 574 SMS réels en anglais, étiquetés `ham` (normal) ou `spam`.
- Format : `label<TAB>message`, un message par ligne.
- Licence CC BY 4.0.
- Citation : Almeida, T. & Hidalgo, J. (2011). *SMS Spam Collection* [Dataset]. UCI Machine
  Learning Repository. <https://doi.org/10.24432/C5CC84>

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

Ouvrir le dossier `android/` dans Android Studio, puis lancer sur un émulateur (API 24+).
L'URL de l'API est définie par `BuildConfig.API_BASE_URL` (`http://10.0.2.2:8000/`).

## Organisation Git

| Étape | Branche                    | Qui        | Contenu                              |
|-------|----------------------------|------------|--------------------------------------|
| 0     | `main`, `develop`          | Étudiant A | Dépôt, environnement, dataset        |
| 1     | `feature/ml-training`      | Étudiant A | Entraînement et évaluation du modèle |
| 2     | `feature/api`              | Étudiant A | API FastAPI                          |
| 3     | `feature/android-network`  | Étudiant B | Retrofit, Repository, ViewModel      |
| 4     | `feature/android-analyse`  | Étudiant B | Écran d'analyse                      |
| 5     | `feature/android-historique` | Étudiant A | Écran historique                   |
| 6     | `feature/android-modele`   | Étudiant B | Écran « À propos du modèle »         |
| 7     | `develop` → `main`         | Les deux   | Release v1.0                         |

Chaque étape fait l'objet d'une Pull Request vers `develop`.
