package com.example.githubauthdemo;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Guarda el access token de GitHub en SharedPreferences.
 *
 * IMPORTANTE (punto clave de la exposicion):
 * Firebase entrega el OAuthCredential con el access token UNICAMENTE en el
 * momento del inicio de sesion. Si la app se cierra y se vuelve a abrir,
 * getCurrentUser() devuelve el usuario, pero el token ya NO esta disponible.
 * Por eso hay que persistirlo manualmente si se quiere consumir la API de GitHub.
 */
public class TokenManager {

    private static final String PREFS   = "github_prefs";
    private static final String K_TOKEN = "access_token";
    private static final String K_USER  = "username";

    private final SharedPreferences prefs;

    public TokenManager(Context ctx) {
        prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void guardar(String token, String username) {
        prefs.edit()
             .putString(K_TOKEN, token)
             .putString(K_USER, username)
             .apply();
    }

    public String getToken()    { return prefs.getString(K_TOKEN, null); }
    public String getUsername() { return prefs.getString(K_USER, null); }
    public boolean hayToken()   { return getToken() != null; }

    public void limpiar() { prefs.edit().clear().apply(); }
}
