package com.supptic.spamguard.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.core.widget.NestedScrollView;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;
import com.supptic.spamguard.R;
import com.supptic.spamguard.data.Resultat;
import com.supptic.spamguard.model.EtatServeur;
import com.supptic.spamguard.model.ReponseAnalyse;
import com.supptic.spamguard.network.ApiConfig;
import com.supptic.spamguard.viewmodel.AnalyseViewModel;

public class MainActivity extends AppCompatActivity {

    private AnalyseViewModel viewModel;
    private TextInputLayout tilMessage;
    private MaterialButton btnAnalyser;
    private LinearProgressIndicator progress;
    private MaterialCardView cardResultat;
    private Chip chipServeur;
    private Chip chipSource;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Bonus : applique la source d'API mémorisée (serveur ou PC local) avant tout appel.
        ApiConfig.appliquer(this);

        tilMessage = findViewById(R.id.tilMessage);
        btnAnalyser = findViewById(R.id.btnAnalyser);
        progress = findViewById(R.id.progress);
        cardResultat = findViewById(R.id.cardResultat);
        chipServeur = findViewById(R.id.chipServeur);
        chipSource = findViewById(R.id.chipSource);
        mettreAJourSourceApi();

        // Menu de la barre
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_historique) {
                startActivity(new Intent(this, HistoriqueActivity.class));
                return true;
            }
            if (item.getItemId() == R.id.action_modele) {
                startActivity(new Intent(this, ModeleActivity.class));
                return true;
            }
            if (item.getItemId() == R.id.action_source_api) {
                choisirSourceApi();
                return true;
            }
            return false;
        });

        // Bouton Coller
        findViewById(R.id.btnColler).setOnClickListener(v -> collerDepuisPressePapiers());

        // Exemples
        findViewById(R.id.chipArnaque).setOnClickListener(v ->
                tilMessage.getEditText().setText(R.string.texte_exemple_arnaque));
        findViewById(R.id.chipNormal).setOnClickListener(v ->
                tilMessage.getEditText().setText(R.string.texte_exemple_normal));

        // ViewModel
        viewModel = new ViewModelProvider(this).get(AnalyseViewModel.class);
        viewModel.getAnalyse().observe(this, resultat -> {
            switch (resultat.etat) {
                case CHARGEMENT:
                    progress.setVisibility(View.VISIBLE);
                    btnAnalyser.setEnabled(false);
                    break;
                case SUCCES:
                    progress.setVisibility(View.GONE);
                    btnAnalyser.setEnabled(true);
                    afficherResultat(resultat.donnees);
                    break;
                case ERREUR:
                    progress.setVisibility(View.GONE);
                    btnAnalyser.setEnabled(true);
                    Snackbar.make(findViewById(R.id.racine), resultat.message, Snackbar.LENGTH_LONG)
                            .setAction(R.string.reessayer, v -> lancerAnalyse())
                            .show();
                    break;
            }
        });

        btnAnalyser.setOnClickListener(v -> lancerAnalyse());

        // Pastille d'état du serveur : vérification au retour sur l'écran et au clic
        viewModel.getServeur().observe(this, this::afficherEtatServeur);
        chipServeur.setOnClickListener(v -> viewModel.verifierServeur());
        chipSource.setOnClickListener(v -> choisirSourceApi());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.verifierServeur();
        }
    }

    private void afficherEtatServeur(Resultat<EtatServeur> resultat) {
        int fond;
        String texte;
        switch (resultat.etat) {
            case CHARGEMENT:
                texte = getString(R.string.serveur_verification);
                fond = ContextCompat.getColor(this, R.color.on_primary_20);
                break;
            case SUCCES:
                boolean ok = resultat.donnees != null
                        && "ok".equalsIgnoreCase(resultat.donnees.getStatut());
                texte = getString(ok ? R.string.serveur_en_ligne : R.string.serveur_hors_ligne);
                fond = ContextCompat.getColor(this, ok ? R.color.safe : R.color.danger);
                break;
            default:
                texte = getString(R.string.serveur_hors_ligne);
                fond = ContextCompat.getColor(this, R.color.danger);
                break;
        }
        chipServeur.setText(texte);
        chipServeur.setChipBackgroundColor(ColorStateList.valueOf(fond));
    }

    /** Affiche la source d'API active dans la seconde pastille. */
    private void mettreAJourSourceApi() {
        chipSource.setText(getString(R.string.source_api_prefix, ApiConfig.libelleMode(this)));
    }

    /** Bonus « bascule local / serveur » : choix de l'URL de l'API à l'exécution. */
    private void choisirSourceApi() {
        int mode = ApiConfig.getMode(this);
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_source_titre)
                .setSingleChoiceItems(ApiConfig.libellesMenu(this), mode, (dialog, which) -> {
                    dialog.dismiss();
                    if (which == ApiConfig.MODE_PERSONNALISEE) {
                        saisirUrlPersonnalisee();
                    } else {
                        appliquerModeApi(which);
                    }
                })
                .setNegativeButton(R.string.annuler, null)
                .show();
    }

    private void saisirUrlPersonnalisee() {
        EditText champ = new EditText(this);
        champ.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        champ.setHint(R.string.source_url_hint);
        champ.setText(ApiConfig.getUrlPersonnalisee(this));
        champ.setSelection(champ.getText().length());

        int marge = Math.round(20 * getResources().getDisplayMetrics().density);
        FrameLayout conteneur = new FrameLayout(this);
        conteneur.setPadding(marge, marge / 2, marge, 0);
        conteneur.addView(champ, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        new AlertDialog.Builder(this)
                .setTitle(R.string.source_personnalisee_titre)
                .setView(conteneur)
                .setPositiveButton(R.string.valider, (dialog, which) -> {
                    String url = champ.getText() != null ? champ.getText().toString() : null;
                    if (!ApiConfig.estValide(url)) {
                        Snackbar.make(findViewById(R.id.racine),
                                R.string.source_url_invalide, Snackbar.LENGTH_LONG).show();
                        return;
                    }
                    ApiConfig.setUrlPersonnalisee(this, url);
                    appliquerModeApi(ApiConfig.MODE_PERSONNALISEE);
                })
                .setNegativeButton(R.string.annuler, null)
                .show();
    }

    /** Enregistre le mode, reconstruit Retrofit et relance la vérification de santé. */
    private void appliquerModeApi(int mode) {
        ApiConfig.setMode(this, mode);
        ApiConfig.appliquer(this);
        mettreAJourSourceApi();
        viewModel.verifierServeur();
        Snackbar.make(findViewById(R.id.racine),
                getString(R.string.source_changee, ApiConfig.getBaseUrl(this)),
                Snackbar.LENGTH_LONG).show();
    }

    private void lancerAnalyse() {
        String texte = tilMessage.getEditText().getText().toString().trim();
        if (texte.isEmpty()) {
            tilMessage.setError(getString(R.string.erreur_vide));
            return;
        }
        tilMessage.setError(null);
        cacherClavier();
        viewModel.analyser(texte);
    }

    private void afficherResultat(ReponseAnalyse r) {
        boolean spam = r.isSpam();
        int couleur = ContextCompat.getColor(this, spam ? R.color.danger : R.color.safe);
        int fond = ContextCompat.getColor(this, spam ? R.color.danger_container : R.color.safe_container);

        // Couleurs de la carte
        cardResultat.setCardBackgroundColor(fond);
        cardResultat.setStrokeColor(couleur);

        // Icône
        ImageView ivVerdict = findViewById(R.id.ivVerdict);
        ivVerdict.setImageResource(spam ? R.drawable.ic_dangerous : R.drawable.ic_check_circle);
        ivVerdict.setBackgroundTintList(ColorStateList.valueOf(couleur));
        ImageViewCompat.setImageTintList(ivVerdict,
                ColorStateList.valueOf(ContextCompat.getColor(this, R.color.on_primary)));

        // Textes
        TextView tvVerdict = findViewById(R.id.tvVerdict);
        tvVerdict.setText(spam ? R.string.verdict_spam : R.string.verdict_fiable);
        tvVerdict.setTextColor(couleur);
        ((TextView) findViewById(R.id.tvConfiance))
                .setText(getString(R.string.confiance_format, r.getConfiance()));
        ((TextView) findViewById(R.id.tvConseil))
                .setText(spam ? R.string.conseil_spam : R.string.conseil_fiable);

        // Jauge animée
        LinearProgressIndicator barre = findViewById(R.id.barreConfiance);
        barre.setIndicatorColor(couleur);
        barre.setProgressCompat(0, false);
        barre.setProgressCompat(r.getConfiance(), true);

        // Apparition : fondu + glissement, puis défilement jusqu'à la carte
        cardResultat.setVisibility(View.VISIBLE);
        cardResultat.setAlpha(0f);
        cardResultat.setTranslationY(48f);
        cardResultat.animate().alpha(1f).translationY(0f).setDuration(350).start();

        NestedScrollView scroll = findViewById(R.id.scroll);
        scroll.post(() -> scroll.smoothScrollTo(0, cardResultat.getTop()));
    }

    private void collerDepuisPressePapiers() {
        ClipboardManager cm = getSystemService(ClipboardManager.class);
        if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip().getItemCount() > 0) {
            ClipData.Item item = cm.getPrimaryClip().getItemAt(0);
            tilMessage.getEditText().setText(item.coerceToText(this));
        } else {
            Snackbar.make(findViewById(R.id.racine), R.string.presse_papiers_vide, Snackbar.LENGTH_SHORT).show();
        }
    }

    private void cacherClavier() {
        InputMethodManager imm = getSystemService(InputMethodManager.class);
        if (imm != null && getCurrentFocus() != null) {
            imm.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
        }
    }
}
