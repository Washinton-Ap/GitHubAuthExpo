package com.example.githubauthdemo;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.tasks.Task;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.AdditionalUserInfo;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.OAuthCredential;
import com.google.firebase.auth.OAuthProvider;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Pantalla de inicio de sesion con GitHub mediante Firebase Authentication.
 */
public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "GITHUB_AUTH";

    private FirebaseAuth mAuth;
    private TokenManager tokenManager;
    private MaterialButton btnGithub;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        mAuth        = FirebaseAuth.getInstance();
        tokenManager = new TokenManager(this);

        btnGithub    = findViewById(R.id.btnGithub);
        progressBar  = findViewById(R.id.progressBar);

        btnGithub.setOnClickListener(v -> iniciarSesionConGithub());
    }

    @Override
    protected void onStart() {
        super.onStart();

        // CASO 1: sesion guardada Y token guardado -> entrar directo.
        // Se exige tambien el token, porque sin el no se puede usar la API de GitHub.
        FirebaseUser usuarioActual = mAuth.getCurrentUser();
        if (usuarioActual != null && tokenManager.hayToken()) {
            irAlPerfil();
            return;
        }

        // Si hay sesion pero se perdio el token, se fuerza un nuevo login
        // para volver a obtener el OAuthCredential.
        if (usuarioActual != null && !tokenManager.hayToken()) {
            mAuth.signOut();
        }

        // CASO 2: flujo OAuth pendiente (la app se cerro mientras el usuario
        // estaba en el navegador). Firebase guarda el resultado y lo recuperamos.
        Task<AuthResult> tareaPendiente = mAuth.getPendingAuthResult();
        if (tareaPendiente != null) {
            mostrarCarga(true);
            tareaPendiente
                    .addOnSuccessListener(this::manejarExito)
                    .addOnFailureListener(this::manejarError);
        }
    }

    /** Construye el proveedor OAuth de GitHub y lanza el flujo. */
    private void iniciarSesionConGithub() {
        mostrarCarga(true);

        // 1) Proveedor identificado por su ID oficial
        OAuthProvider.Builder proveedor = OAuthProvider.newBuilder("github.com");

        // 2) SCOPES: permisos solicitados a GitHub.
        //    "repo"        -> crear, listar y editar repositorios (publicos y privados)
        //    "delete_repo" -> eliminar repositorios
        //    Estos permisos son mucho mas invasivos que solo leer el perfil,
        //    y GitHub los muestra explicitamente al usuario en la autorizacion.
        List<String> scopes = new ArrayList<>();
        scopes.add("user:email");
        scopes.add("read:user");
        scopes.add("repo");
        scopes.add("delete_repo");
        proveedor.setScopes(scopes);

        proveedor.addCustomParameter("allow_signup", "true");

        // 3) Firebase abre el navegador y devuelve el usuario autenticado
        mAuth.startActivityForSignInWithProvider(this, proveedor.build())
                .addOnSuccessListener(this::manejarExito)
                .addOnFailureListener(this::manejarError);
    }

    /** Autenticacion exitosa: se guarda el token y se pasa al perfil. */
    private void manejarExito(@NonNull AuthResult resultado) {
        mostrarCarga(false);

        // ---- (a) ACCESS TOKEN de GitHub ----
        // ATENCION: Firebase solo entrega el OAuthCredential AQUI, una unica vez.
        // Si no se guarda ahora, se pierde para siempre y habria que
        // volver a iniciar sesion para recuperarlo.
        String accessToken = null;
        if (resultado.getCredential() instanceof OAuthCredential) {
            OAuthCredential credencial = (OAuthCredential) resultado.getCredential();
            accessToken = credencial.getAccessToken();
            Log.d(TAG, "Access token obtenido correctamente");
        }

        // ---- (b) Perfil crudo devuelto por GitHub ----
        String usernameGithub = null;
        AdditionalUserInfo info = resultado.getAdditionalUserInfo();
        if (info != null && info.getProfile() != null) {
            Map<String, Object> perfil = info.getProfile();
            Object login = perfil.get("login");
            if (login != null) usernameGithub = login.toString();

            Log.d(TAG, "Username: " + login
                    + " | Repos: " + perfil.get("public_repos")
                    + " | Nuevo: " + info.isNewUser());
        }

        // ---- (c) Persistir el token para poder consumir la API despues ----
        if (accessToken != null) {
            tokenManager.guardar(accessToken, usernameGithub);
        }

        FirebaseUser usuario = resultado.getUser();
        String nombre = (usuario != null && usuario.getDisplayName() != null)
                ? usuario.getDisplayName() : "usuario";

        Toast.makeText(this, "Bienvenido " + nombre, Toast.LENGTH_SHORT).show();
        irAlPerfil();
    }

    private void manejarError(@NonNull Exception e) {
        mostrarCarga(false);
        Log.e(TAG, "Error de autenticacion", e);
        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
    }

    private void irAlPerfil() {
        startActivity(new Intent(LoginActivity.this, PerfilActivity.class));
        finish();
    }

    private void mostrarCarga(boolean cargando) {
        progressBar.setVisibility(cargando ? View.VISIBLE : View.GONE);
        btnGithub.setEnabled(!cargando);
    }
}
