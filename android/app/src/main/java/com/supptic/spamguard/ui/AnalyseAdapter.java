package com.supptic.spamguard.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.supptic.spamguard.R;
import com.supptic.spamguard.model.Analyse;
import com.supptic.spamguard.model.ReponseAnalyse;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Affiche l'historique des analyses de la session. */
public class AnalyseAdapter extends RecyclerView.Adapter<AnalyseAdapter.VueAnalyse> {

    private final List<Analyse> analyses = new ArrayList<>();
    private final SimpleDateFormat formatDate =
            new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE);

    /** Remplace le contenu affiché par la liste fournie (la plus récente en tête). */
    public void soumettre(List<Analyse> nouvelles) {
        analyses.clear();
        if (nouvelles != null) {
            analyses.addAll(nouvelles);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VueAnalyse onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View vue = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_analyse, parent, false);
        return new VueAnalyse(vue);
    }

    @Override
    public void onBindViewHolder(@NonNull VueAnalyse holder, int position) {
        holder.afficher(analyses.get(position));
    }

    @Override
    public int getItemCount() {
        return analyses.size();
    }

    class VueAnalyse extends RecyclerView.ViewHolder {

        private final ImageView ivVerdict;
        private final TextView tvTexte;
        private final TextView tvDetails;
        private final TextView tvBadge;

        VueAnalyse(@NonNull View itemView) {
            super(itemView);
            ivVerdict = itemView.findViewById(R.id.ivVerdict);
            tvTexte = itemView.findViewById(R.id.tvTexte);
            tvDetails = itemView.findViewById(R.id.tvDetails);
            tvBadge = itemView.findViewById(R.id.tvBadge);
        }

        void afficher(Analyse analyse) {
            Context contexte = itemView.getContext();
            ReponseAnalyse reponse = analyse.getReponse();
            boolean spam = reponse.isSpam();

            int couleur = ContextCompat.getColor(contexte,
                    spam ? R.color.danger : R.color.safe);
            int fond = ContextCompat.getColor(contexte,
                    spam ? R.color.danger_container : R.color.safe_container);

            tvTexte.setText(analyse.getTexte().trim());

            tvBadge.setText(spam ? R.string.badge_spam : R.string.badge_fiable);
            tvBadge.setBackgroundTintList(ColorStateList.valueOf(couleur));

            ivVerdict.setImageResource(spam
                    ? R.drawable.ic_dangerous
                    : R.drawable.ic_check_circle);
            ivVerdict.setBackgroundTintList(ColorStateList.valueOf(fond));
            ImageViewCompat.setImageTintList(ivVerdict, ColorStateList.valueOf(couleur));

            tvDetails.setText(contexte.getString(
                    R.string.details_analyse_format,
                    formatDate.format(new Date(analyse.getHorodatage())),
                    reponse.getConfiance()));
        }
    }
}
