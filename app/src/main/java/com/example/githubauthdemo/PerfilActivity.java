package com.example.githubauthdemo;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserInfo;

/**
 * Pantalla que demuestra que el usuario se autentico con GitHub,
 * y que da acceso a la gestion de sus repositorios.
 */
public class PerfilActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private TokenManager tokenManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_perfil);

        mAuth        = FirebaseAuth.getInstance();
        tokenManager = new TokenManager(this);

        ImageView imgAvatar      = findViewById(R.id.imgAvatar);
        TextView txtNombre       = findViewById(R.id.txtNombre);
        TextView txtUsuario      = findViewById(R.id.txtUsuario);
        TextView txtEmail        = findViewById(R.id.txtEmail);
        TextView txtProveedor    = findViewById(R.id.txtProveedor);
        TextView txtUid          = findViewById(R.id.txtUid);
        MaterialButton btnRepos  = findViewById(R.id.btnRepositorios);
        MaterialButton btnCerrar = findViewById(R.id.btnCerrarSesion);

        FirebaseUser usuario = mAuth.getCurrentUser();
        if (usuario == null) {
            volverAlLogin();
            return;
        }

        // 1) Nombre publico del perfil de GitHub
        txtNombre.setText(usuario.getDisplayName() != null
                ? usuario.getDisplayName() : "Sin nombre publico");

        // 2) Username de GitHub (guardado durante el login)
        String username = tokenManager.getUsername();
        if (username != null) {
            txtUsuario.setText("@" + username);
        } else {
            txtUsuario.setVisibility(View.GONE);
        }

        // 3) DESVENTAJA DEMOSTRADA: si el correo es privado en GitHub, llega null
        txtEmail.setText(usuario.getEmail() != null
                ? "Correo: " + usuario.getEmail()
                : getString(R.string.email_no_disponible));

        // 4) Proveedor usado (debe decir github.com)
        for (UserInfo perfil : usuario.getProviderData()) {
            if (!"firebase".equals(perfil.getProviderId())) {
                txtProveedor.setText("Proveedor: " + perfil.getProviderId());
            }
        }

        // 5) UID unico asignado por Firebase
        txtUid.setText("UID: " + usuario.getUid());

        // 6) Avatar de GitHub
        Glide.with(this)
                .load(usuario.getPhotoUrl())
                .circleCrop()
                .placeholder(R.drawable.ic_github)
                .into(imgAvatar);

        // 7) VENTAJA DEMOSTRADA: con el access token se accede a la API de GitHub
        btnRepos.setOnClickListener(v ->
                startActivity(new Intent(PerfilActivity.this, RepositoriosActivity.class)));

        // 8) Cerrar sesion: Firebase borra el token y se limpia el guardado
        btnCerrar.setOnClickListener(v -> {
            mAuth.signOut();
            tokenManager.limpiar();
            volverAlLogin();
        });
    }

    private void volverAlLogin() {
        Intent intent = new Intent(PerfilActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
