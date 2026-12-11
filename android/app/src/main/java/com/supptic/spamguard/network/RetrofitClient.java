package com.supptic.spamguard.network;

import com.supptic.spamguard.BuildConfig;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class RetrofitClient {

    // URL de base par défaut, définie dans app/build.gradle (BuildConfig.API_BASE_URL).
    // Le bonus « bascule local / serveur » peut la remplacer à l'exécution via setBaseUrl(...)
    // sans recompiler l'application (voir ApiConfig).
    private static String baseUrl = BuildConfig.API_BASE_URL;
    private static ApiService api;

    public static synchronized ApiService getApi() {
        if (api == null) {
            api = construire(baseUrl);
        }
        return api;
    }

    /**
     * Change l'URL de base utilisée par tous les appels Retrofit et reconstruit le client.
     * L'ancienne instance de ApiService n'est plus utilisée : le Repository récupère
     * l'instance courante à chaque appel.
     */
    public static synchronized void setBaseUrl(String nouvelleBaseUrl) {
        if (nouvelleBaseUrl == null || nouvelleBaseUrl.trim().isEmpty()) {
            return;
        }
        String url = nouvelleBaseUrl.trim();
        if (!url.endsWith("/")) {
            url = url + "/";
        }
        if (api == null || !url.equals(baseUrl)) {
            baseUrl = url;
            api = construire(url);
        }
    }

    public static synchronized String getBaseUrl() {
        return baseUrl;
    }

    private static ApiService construire(String urlBase) {
        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .build();
        return new Retrofit.Builder()
                .baseUrl(urlBase)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ApiService.class);
    }
}
