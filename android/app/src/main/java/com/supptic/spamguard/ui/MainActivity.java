package com.supptic.spamguard.ui;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.supptic.spamguard.R;

/** Point d'entrée de l'application. Les écrans sont ajoutés aux étapes suivantes. */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
    }
}
