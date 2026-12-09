package com.supptic.spamguard.ui;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.supptic.spamguard.R;
import com.supptic.spamguard.viewmodel.AnalyseViewModel;

public class HistoriqueActivity extends AppCompatActivity {

    private AnalyseViewModel viewModel;
    private RecyclerView liste;
    private View etatVide;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_historique);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        liste = findViewById(R.id.liste);
        etatVide = findViewById(R.id.etatVide);

        AnalyseAdapter adapter = new AnalyseAdapter();
        liste.setLayoutManager(new LinearLayoutManager(this));
        liste.setAdapter(adapter);

        viewModel = new ViewModelProvider(this).get(AnalyseViewModel.class);
        viewModel.getHistorique().observe(this, analyses -> {
            adapter.soumettre(analyses);
            boolean vide = analyses == null || analyses.isEmpty();
            liste.setVisibility(vide ? View.GONE : View.VISIBLE);
            etatVide.setVisibility(vide ? View.VISIBLE : View.GONE);
            toolbar.getMenu().findItem(R.id.action_vider).setEnabled(!vide);
        });

        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_vider) {
                confirmerVidage();
                return true;
            }
            return false;
        });
    }

    private void confirmerVidage() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.confirmer_vider_titre)
                .setMessage(R.string.confirmer_vider_message)
                .setNegativeButton(R.string.annuler, null)
                .setPositiveButton(R.string.vider,
                        (dialog, which) -> viewModel.viderHistorique())
                .show();
    }
}
