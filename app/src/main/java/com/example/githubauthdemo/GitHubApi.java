package com.example.githubauthdemo;

import android.content.Context;

import com.android.volley.AuthFailureError;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Cliente de la API REST de GitHub.
 *
 * Todas las peticiones se autentican con el access token que Firebase obtuvo
 * durante el inicio de sesion con GitHub. Este es el punto que demuestra la
 * ventaja de usar GitHub como proveedor: no solo autentica, sino que ademas
 * habilita el acceso a su ecosistema.
 *
 * Endpoints utilizados:
 *   GET    https://api.github.com/user/repos          -> listar repositorios
 *   POST   https://api.github.com/user/repos          -> crear repositorio
 *   PATCH  https://api.github.com/repos/{owner}/{repo}-> editar repositorio
 *   DELETE https://api.github.com/repos/{owner}/{repo}-> eliminar repositorio
 */
public class GitHubApi {

    private static final String BASE = "https://api.github.com";

    private final RequestQueue cola;
    private final String token;

    public GitHubApi(Context ctx, String token) {
        this.cola  = Volley.newRequestQueue(ctx.getApplicationContext());
        this.token = token;
    }

    /** Cabeceras obligatorias segun la documentacion oficial de GitHub. */
    private Map<String, String> cabeceras() {
        Map<String, String> h = new HashMap<>();
        h.put("Authorization", "Bearer " + token);
        h.put("Accept", "application/vnd.github+json");
        h.put("X-GitHub-Api-Version", "2022-11-28");
        h.put("User-Agent", "GitHubAuthDemo-UTEQ");
        return h;
    }

    // ---------------- Interfaces de respuesta ----------------
    public interface CallbackLista { void alTerminar(List<Repositorio> repos); void alFallar(String error); }
    public interface CallbackSimple { void alTerminar(String mensaje);          void alFallar(String error); }

    // ---------------- LISTAR ----------------
    public void listarRepositorios(final CallbackLista cb) {
        String url = BASE + "/user/repos?sort=updated&per_page=50&affiliation=owner";

        JsonArrayRequest req = new JsonArrayRequest(
                Request.Method.GET, url, null,
                new Response.Listener<JSONArray>() {
                    @Override public void onResponse(JSONArray arr) {
                        List<Repositorio> lista = new ArrayList<>();
                        for (int i = 0; i < arr.length(); i++) {
                            try {
                                JSONObject o = arr.getJSONObject(i);
                                lista.add(new Repositorio(
                                        o.optString("name"),
                                        o.optString("full_name"),
                                        o.isNull("description") ? "" : o.optString("description"),
                                        o.isNull("language")    ? "" : o.optString("language"),
                                        o.optBoolean("private"),
                                        o.optInt("stargazers_count"),
                                        o.optString("html_url")
                                ));
                            } catch (JSONException ignored) { }
                        }
                        cb.alTerminar(lista);
                    }
                },
                new Response.ErrorListener() {
                    @Override public void onErrorResponse(VolleyError e) { cb.alFallar(traducir(e)); }
                }) {
            @Override public Map<String, String> getHeaders() { return cabeceras(); }
        };

        cola.add(req);
    }

    // ---------------- CREAR ----------------
    public void crearRepositorio(String nombre, String descripcion,
                                 boolean privado, final CallbackSimple cb) {
        String url = BASE + "/user/repos";

        JSONObject cuerpo = new JSONObject();
        try {
            cuerpo.put("name", nombre);
            cuerpo.put("description", descripcion);
            cuerpo.put("private", privado);
            cuerpo.put("auto_init", true);   // crea el repo con un README inicial
        } catch (JSONException e) {
            cb.alFallar("Error al construir el JSON");
            return;
        }

        JsonObjectRequest req = new JsonObjectRequest(
                Request.Method.POST, url, cuerpo,
                new Response.Listener<JSONObject>() {
                    @Override public void onResponse(JSONObject o) {
                        cb.alTerminar("Repositorio creado: " + o.optString("full_name"));
                    }
                },
                new Response.ErrorListener() {
                    @Override public void onErrorResponse(VolleyError e) { cb.alFallar(traducir(e)); }
                }) {
            @Override public Map<String, String> getHeaders() { return cabeceras(); }
        };

        cola.add(req);
    }

    // ---------------- EDITAR (descripcion) ----------------
    public void editarDescripcion(String nombreCompleto, String nuevaDescripcion,
                                  final CallbackSimple cb) {
        String url = BASE + "/repos/" + nombreCompleto;

        JSONObject cuerpo = new JSONObject();
        try {
            cuerpo.put("description", nuevaDescripcion);
        } catch (JSONException e) {
            cb.alFallar("Error al construir el JSON");
            return;
        }

        JsonObjectRequest req = new JsonObjectRequest(
                Request.Method.PATCH, url, cuerpo,
                new Response.Listener<JSONObject>() {
                    @Override public void onResponse(JSONObject o) {
                        cb.alTerminar("Descripción actualizada");
                    }
                },
                new Response.ErrorListener() {
                    @Override public void onErrorResponse(VolleyError e) { cb.alFallar(traducir(e)); }
                }) {
            @Override public Map<String, String> getHeaders() { return cabeceras(); }
        };

        cola.add(req);
    }

    // ---------------- ELIMINAR ----------------
    // DELETE devuelve 204 sin cuerpo, por eso se usa StringRequest y no JsonObjectRequest.
    public void eliminarRepositorio(String nombreCompleto, final CallbackSimple cb) {
        String url = BASE + "/repos/" + nombreCompleto;

        StringRequest req = new StringRequest(
                Request.Method.DELETE, url,
                new Response.Listener<String>() {
                    @Override public void onResponse(String r) {
                        cb.alTerminar("Repositorio eliminado");
                    }
                },
                new Response.ErrorListener() {
                    @Override public void onErrorResponse(VolleyError e) { cb.alFallar(traducir(e)); }
                }) {
            @Override public Map<String, String> getHeaders() throws AuthFailureError { return cabeceras(); }
        };

        cola.add(req);
    }

    /** Traduce los codigos HTTP de GitHub a mensajes entendibles. */
    private String traducir(VolleyError e) {
        if (e.networkResponse == null) return "Sin conexión con GitHub";

        int codigo = e.networkResponse.statusCode;
        switch (codigo) {
            case 401: return "Token inválido o expirado (401). Cierra sesión y vuelve a entrar.";
            case 403: return "Permiso denegado (403). El token no tiene el scope necesario.";
            case 404: return "No encontrado (404). Falta el scope o el repositorio no existe.";
            case 422: return "Datos inválidos (422). Ese nombre de repositorio ya existe.";
            default:  return "Error HTTP " + codigo;
        }
    }
}
