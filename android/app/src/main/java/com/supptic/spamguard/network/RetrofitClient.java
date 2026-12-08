package com.supptic.spamguard.network;

import com.supptic.spamguard.BuildConfig;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class RetrofitClient {

    // Définie dans app/build.gradle (BuildConfig.API_BASE_URL) : émulateur par défaut,
    // surchargeable pour un téléphone réel via -PapiBaseUrl=http://127.0.0.1:8000/
    private static final String BASE_URL = BuildConfig.API_BASE_URL;
    private static ApiService api;

    public static synchronized ApiService getApi() {
        if (api == null) {
            OkHttpClient client = new OkHttpClient.Builder()
                    .connectTimeout(10, TimeUnit.SECONDS)
                    .readTimeout(10, TimeUnit.SECONDS)
                    .build();
            api = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(ApiService.class);
        }
        return api;
    }
}
