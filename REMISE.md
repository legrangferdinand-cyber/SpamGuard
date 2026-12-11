# Remise du TP — SpamGuard

Dépôt : **<https://github.com/legrangferdinand-cyber/SpamGuard>** (public, branche par défaut
`develop`).

Ce document sert de **point d'entrée pour la correction** : il explique le projet, où se trouve
chaque partie, comment compiler/lancer, ce qui a été testé, et quelles sont les contributions
individuelles.

## Binôme

| Rôle | Nom |
|------|-----|
| **Étudiant A** | ETOUNDI FERDINAND LE GRANG |
| **Étudiant B** | HADJA BEBE |

## Vue d'ensemble

SpamGuard détecte les SMS frauduleux :

1. un modèle **TF-IDF + Naive Bayes** est entraîné en Python sur le *SMS Spam Collection* (UCI) ;
2. une **API FastAPI** expose le modèle (`/api/sante`, `/api/modele`, `/api/analyser`) ;
3. une **application Android** (Java, MVVM, Retrofit) interroge l'API et affiche le verdict.

```
SpamGuard/
├── ml/          modèle et entraînement (Python)
├── api/         API FastAPI
├── android/     application Android (Java, MVVM)
├── captures/    captures d'écran
├── README.md    documentation générale
├── REPONSES.md  réponses des étapes + partie finale individuelle
└── REMISE.md    ce guide de remise
```

## Où se trouve chaque partie

| Partie du TP | Contenu | Emplacement |
|---|---|---|
| **Partie 1 — Modèle ML** | Nettoyage, TF-IDF, Naive Bayes / régression logistique, métriques | `ml/train.py`, `ml/modele/metrics.json`, section « Entraîner le modèle » du `README.md` |
| **Partie 2 — API FastAPI** | Routes santé / modèle / analyse, validation 1–1000 caractères | `api/main.py`, section « Lancer l'API » du `README.md` |
| **Partie 3 — Application Android** | Écran d'analyse, historique, « À propos du modèle », Retrofit/MVVM | `android/`, section « Application Android » du `README.md` |
| **Partie finale individuelle (HADJA BEBE)** | API hébergée HTTPS, pastille `/api/sante`, erreurs réseau, réponses A–D et questions | `REPONSES.md` (partie finale), code Android listé ci-dessous, `captures/pastille_*_hadja.png` |
| **Bonus (+2) — bascule local / serveur** | Choix de l'URL de l'API à l'exécution, sans recompiler | `network/ApiConfig.java`, `RetrofitClient`, menu et pastille `chipSource` |

## Contributions individuelles

### HADJA BEBE (branche `reponse-hadja`, PR #19 mergée dans `develop`)

- Partie finale « API hébergée » : `REPONSES.md` (Parties A à D + 4 questions de compréhension).
- Intégration réseau : `network/ApiService.java`, `network/RetrofitClient.java`,
  `data/AnalyseRepository.java`, `viewmodel/AnalyseViewModel.java`.
- Pastille d'état serveur : `model/EtatServeur.java`, `ui/MainActivity.java`,
  `res/layout/activity_main.xml`, `res/values/strings.xml`.
- Captures réelles sur téléphone (TECNO KL4, Android 14) :
  `captures/pastille_verte_hadja.png`, `captures/pastille_rouge_hadja.png`.
- **Bonus** : `network/ApiConfig.java`, `network/RetrofitClient.java` (URL modifiable),
  `data/AnalyseRepository.java` (client relu à chaque appel), `ui/MainActivity.java`
  (menu + dialogue + pastille de source), `res/menu/menu_main.xml`,
  `res/layout/activity_main.xml`, `res/drawable/ic_cloud.xml`,
  `src/debug/AndroidManifest.xml`, `src/debug/res/xml/network_security_config.xml`,
  documentation dans `REPONSES.md` et `README.md`.

### ETOUNDI FERDINAND LE GRANG

Le travail du binôme (modèle, API, écran historique, branche `feature/api-hebergee` /
`reponse-etoundi`) est **conservé intact** ; il n'a pas été modifié ni fusionné dans la
livraison individuelle.

> **Remarque sur le nom de branche demandé par le PDF.** Le sujet mentionne une PR
> `feature/api-hebergee → develop`. Cette branche appartient au travail du binôme ; la partie
> individuelle de HADJA BEBE a donc été livrée sur sa branche personnelle `reponse-hadja`
> (PR #19), puis complétée par le bonus sur la même branche (PR #20). Aucun historique n'a été
> réécrit.

## Compiler et lancer

### Modèle et API

```bash
python -m venv .venv
.venv\Scripts\activate
pip install -r requirements.txt

python ml/train.py                 # régénère ml/modele/spam_model.joblib + metrics.json
cd api
uvicorn main:app --reload --host 0.0.0.0 --port 8000
```

- Swagger : <http://localhost:8000/docs>
- Santé : <http://localhost:8000/api/sante> → `{"statut": "ok"}`

### Application Android

Ouvrir `android/` dans Android Studio (JDK 17, SDK Android) ou en ligne de commande :

```bash
cd android
gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

L'URL par défaut est le serveur hébergé : `https://spamguard.sikapal.org/`.

## Tester le bonus local / serveur

1. Démarrer l'API locale (`uvicorn ... --port 8000`).
2. Téléphone USB : `adb reverse tcp:8000 tcp:8000`.
3. Dans l'app : menu **⋮ → Source de l'API**, choisir :
   - **Serveur hébergé** (`https://spamguard.sikapal.org/`) ;
   - **PC local — émulateur** (`http://10.0.2.2:8000/`) ;
   - **PC local — téléphone USB** (`http://127.0.0.1:8000/`) ;
   - **URL personnalisée** (IP du PC en Wi-Fi, par ex. `http://192.168.1.10:8000/`).
4. La pastille `API : …` affiche le mode actif, la pastille d'état repasse en vert/rouge, et
   l'analyse utilise immédiatement la nouvelle URL.

Le build **debug** autorise le HTTP en clair pour joindre le PC local ; le build **release**
reste HTTPS-only, conformément à la Partie B.

## Vérifications réellement exécutées

| Vérification | Résultat |
|---|---|
| Entraînement du modèle sur 5 574 SMS (4 459 entraînement / 1 115 test) | Naive Bayes retenu, F1 spam **0,951** (exactitude 0,9874) |
| API locale — routes santé, modèle, analyse (spam / ham / vide / espaces / 1001 caractères) | 7/7 réponses conformes |
| API hébergée | lecture seule OK (`/api/sante`, `/api/modele`, `/api/analyser`) |
| Build Android `:app:assembleDebug` | **BUILD SUCCESSFUL** |
| Build Android `:app:assembleRelease` | **BUILD SUCCESSFUL** |
| Émulateur | pastille verte en ligne, carte rouge « Arnaque probable », pastille rouge hors ligne, log `ConnectException` / `ECONNREFUSED` |
| Téléphone réel — bonus local / serveur | bascule « PC local — USB », pastille verte, analyse « Arnaque probable 100 % » via l'API du PC (capture `captures/bonus_locale_usb_hadja.png`) |
| Téléphone réel — limite français | message d'arnaque FR (sans accents) classé à tort « Message fiable » 87 % (capture `captures/limite_francais_hadja.png`) |
| Téléphone réel — comparaison FR | message d'arnaque FR long classé « Arnaque probable » 98 % (capture `captures/arnaque_francais_long_hadja.png`) |
| Téléphone réel | captures pastille verte et rouge (mode avion) fournies |

## Accès pour le professeur

Le dépôt est **public** : aucune invitation n'est nécessaire. Lien direct :
<https://github.com/legrangferdinand-cyber/SpamGuard>. La branche par défaut `develop`
contient la partie finale individuelle (PR #19) et le bonus local / serveur (PR #20).
