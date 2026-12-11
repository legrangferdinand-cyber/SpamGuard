package com.supptic.spamguard.network;

import android.content.Context;
import android.content.SharedPreferences;

import com.supptic.spamguard.BuildConfig;
import com.supptic.spamguard.R;

import okhttp3.HttpUrl;

/**
 * Bonus « bascule local / serveur » : choix de la source de l'API à l'exécution,
 * mémorisé dans {@link SharedPreferences}, donc sans recompiler l'application.
 */
public final class ApiConfig {

    /** Serveur hébergé en HTTPS (valeur par défaut, Partie B). */
    public static final int MODE_SERVEUR = 0;
    /** API FastAPI du PC vue depuis l'émulateur Android. */
    public static final int MODE_LOCAL_EMULATEUR = 1;
    /** API du PC vue depuis un téléphone réel branché en USB (adb reverse). */
    public static final int MODE_LOCAL_USB = 2;
    /** Toute autre URL saisie par l'utilisateur (par ex. IP du PC en Wi-Fi). */
    public static final int MODE_PERSONNALISEE = 3;

    public static final String URL_SERVEUR = "https://spamguard.sikapal.org/";
    public static final String URL_LOCAL_EMULATEUR = "http://10.0.2.2:8000/";
    public static final String URL_LOCAL_USB = "http://127.0.0.1:8000/";
    public static final String URL_PERSONNALISEE_DEFAUT = "http://192.168.1.10:8000/";

    private static final String PREFS = "spamguard_prefs";
    private static final String CLE_MODE = "api_mode";
    private static final String CLE_URL_PERSO = "api_url_perso";

    private ApiConfig() {
    }

    public static int getMode(Context context) {
        return prefs(context).getInt(CLE_MODE, MODE_SERVEUR);
    }

    public static void setMode(Context context, int mode) {
        prefs(context).edit().putInt(CLE_MODE, mode).apply();
    }

    public static String getUrlPersonnalisee(Context context) {
        String valeur = prefs(context).getString(CLE_URL_PERSO, URL_PERSONNALISEE_DEFAUT);
        return normaliser(valeur);
    }

    public static void setUrlPersonnalisee(Context context, String url) {
        prefs(context).edit().putString(CLE_URL_PERSO, normaliser(url)).apply();
    }

    /** URL de base réellement utilisée par Retrofit pour le mode courant. */
    public static String getBaseUrl(Context context) {
        switch (getMode(context)) {
            case MODE_LOCAL_EMULATEUR:
                return URL_LOCAL_EMULATEUR;
            case MODE_LOCAL_USB:
                return URL_LOCAL_USB;
            case MODE_PERSONNALISEE:
                return getUrlPersonnalisee(context);
            case MODE_SERVEUR:
            default:
                return URL_SERVEUR;
        }
    }

    /** Libellé court affiché dans la pastille de source. */
    public static String libelleMode(Context context) {
        switch (getMode(context)) {
            case MODE_LOCAL_EMULATEUR:
                return context.getString(R.string.source_api_locale_emulateur);
            case MODE_LOCAL_USB:
                return context.getString(R.string.source_api_locale_usb);
            case MODE_PERSONNALISEE:
                return context.getString(R.string.source_api_personnalisee);
            case MODE_SERVEUR:
            default:
                return context.getString(R.string.source_api_serveur);
        }
    }

    /** Entrées de la boîte de dialogue « Source de l'API ». */
    public static String[] libellesMenu(Context context) {
        return new String[]{
                context.getString(R.string.source_serveur),
                context.getString(R.string.source_local_emulateur),
                context.getString(R.string.source_local_usb),
                context.getString(R.string.source_personnalisee, getUrlPersonnalisee(context))
        };
    }

    /** Applique le mode mémorisé au client Retrofit (à appeler avant tout appel réseau). */
    public static void appliquer(Context context) {
        RetrofitClient.setBaseUrl(getBaseUrl(context));
    }

    /** Retrofit exige une base terminée par « / ». */
    public static String normaliser(String url) {
        if (url == null) {
            return URL_PERSONNALISEE_DEFAUT;
        }
        String u = url.trim();
        if (u.isEmpty()) {
            return URL_PERSONNALISEE_DEFAUT;
        }
        return u.endsWith("/") ? u : u + "/";
    }

    public static boolean estValide(String url) {
        HttpUrl parsed = HttpUrl.parse(normaliser(url));
        if (parsed == null) {
            return false;
        }
        String schema = parsed.scheme();
        return "http".equals(schema) || "https".equals(schema);
    }

    /** URL par défaut du build (BuildConfig), utile pour l'affichage/documentation. */
    public static String urlParDefautDuBuild() {
        return BuildConfig.API_BASE_URL;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
