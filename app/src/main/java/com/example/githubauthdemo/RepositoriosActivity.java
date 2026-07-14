package com.example.githubauthdemo;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pantalla de gestion de repositorios de GitHub.
 * CRUD completo + buscador local, consumiendo la API REST con el access token
 * obtenido a traves de Firebase Authentication.
 */
public class RepositoriosActivity extends AppCompatActivity implements RepoAdapter.Acciones {

    private GitHubApi api;
    private TokenManager tokenManager;

    private RecyclerView lista;
    private ProgressBar progressBar;
    private TextView txtVacio, txtContador;
    private TextInputEditText etBuscar;

    // "todos"     -> lo que devolvio la API (fuente de la verdad)
    // "visibles"  -> lo que se muestra actualmente (resultado del filtro)
    private final List<Repositorio> todos    = new ArrayList<>();
    private final List<Repositorio> visibles = new ArrayList<>();

    private RepoAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_repositorios);

        lista       = findViewById(R.id.listaRepos);
        progressBar = findViewById(R.id.progressRepos);
        txtVacio    = findViewById(R.id.txtVacio);
        txtContador = findViewById(R.id.txtContador);
        etBuscar    = findViewById(R.id.etBuscar);
        FloatingActionButton fab = findViewById(R.id.fabCrear);

        tokenManager = new TokenManager(this);

        if (!tokenManager.hayToken()) {
            Toast.makeText(this,
                    "No hay token de GitHub. Cierra sesión y vuelve a iniciarla.",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        api = new GitHubApi(this, tokenManager.getToken());

        adapter = new RepoAdapter(visibles, this);
        lista.setLayoutManager(new LinearLayoutManager(this));
        lista.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));
        lista.setAdapter(adapter);

        fab.setOnClickListener(v -> mostrarDialogoCrear());

        // ============ BUSCADOR ============
        // Filtra en memoria mientras el usuario escribe. No se llama a la API
        // en cada tecla: eso agotaria el limite de peticiones de GitHub
        // (5000 por hora con token OAuth).
        etBuscar.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                filtrar(s.toString());
            }
            @Override public void afterTextChanged(Editable s) { }
        });

        cargarRepositorios();
    }

    /** Filtra la lista por nombre, descripcion o lenguaje. */
    private void filtrar(String texto) {
        String q = texto.trim().toLowerCase(Locale.ROOT);

        visibles.clear();

        if (q.isEmpty()) {
            visibles.addAll(todos);
        } else {
            for (Repositorio r : todos) {
                boolean coincide =
                        r.getNombre().toLowerCase(Locale.ROOT).contains(q)      ||
                        r.getDescripcion().toLowerCase(Locale.ROOT).contains(q) ||
                        r.getLenguaje().toLowerCase(Locale.ROOT).contains(q);
                if (coincide) visibles.add(r);
            }
        }

        adapter.notifyDataSetChanged();
        actualizarEstadoVista(q);
    }

    /** Muestra el contador y el mensaje adecuado segun el resultado. */
    private void actualizarEstadoVista(String consulta) {
        txtContador.setText(visibles.size() + " de " + todos.size() + " repositorios");

        if (visibles.isEmpty()) {
            txtVacio.setVisibility(View.VISIBLE);
            txtVacio.setText(consulta.isEmpty()
                    ? getString(R.string.sin_repos)
                    : getString(R.string.sin_resultados));
        } else {
            txtVacio.setVisibility(View.GONE);
        }
    }

    // ---------------- LISTAR ----------------
    private void cargarRepositorios() {
        cargando(true);

        api.listarRepositorios(new GitHubApi.CallbackLista() {
            @Override public void alTerminar(List<Repositorio> repos) {
                cargando(false);

                todos.clear();
                todos.addAll(repos);

                // Se vuelve a aplicar el filtro activo, para que al crear un repo
                // y refrescar la lista no se pierda lo que el usuario esta buscando.
                String consulta = etBuscar.getText() == null ? "" : etBuscar.getText().toString();
                filtrar(consulta);
            }

            @Override public void alFallar(String error) {
                cargando(false);
                txtVacio.setText(error);
                txtVacio.setVisibility(View.VISIBLE);
                Toast.makeText(RepositoriosActivity.this, error, Toast.LENGTH_LONG).show();
            }
        });
    }

    // ---------------- CREAR ----------------
    private void mostrarDialogoCrear() {
        LinearLayout contenedor = new LinearLayout(this);
        contenedor.setOrientation(LinearLayout.VERTICAL);
        contenedor.setPadding(50, 40, 50, 10);

        final EditText etNombre = new EditText(this);
        etNombre.setHint("Nombre del repositorio");
        etNombre.setInputType(InputType.TYPE_CLASS_TEXT);
        contenedor.addView(etNombre);

        final EditText etDescripcion = new EditText(this);
        etDescripcion.setHint("Descripción (opcional)");
        etDescripcion.setInputType(InputType.TYPE_CLASS_TEXT);
        contenedor.addView(etDescripcion);

        final CheckBox cbPrivado = new CheckBox(this);
        cbPrivado.setText("Repositorio privado");
        contenedor.addView(cbPrivado);

        new AlertDialog.Builder(this)
                .setTitle("Nuevo repositorio")
                .setView(contenedor)
                .setPositiveButton("Crear", (d, w) -> {
                    String nombre = etNombre.getText().toString().trim();
                    if (nombre.isEmpty()) {
                        Toast.makeText(this, "El nombre es obligatorio", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    crearRepositorio(nombre,
                                     etDescripcion.getText().toString().trim(),
                                     cbPrivado.isChecked());
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void crearRepositorio(final String nombre, String descripcion, boolean privado) {
        cargando(true);

        api.crearRepositorio(nombre, descripcion, privado, new GitHubApi.CallbackSimple() {
            @Override public void alTerminar(String mensaje) {
                Toast.makeText(RepositoriosActivity.this, mensaje, Toast.LENGTH_LONG).show();

                // Se escribe el nombre en el buscador para que el repo recien creado
                // quede visible de inmediato. Esta es la demostracion en vivo.
                etBuscar.setText(nombre);

                cargarRepositorios();
            }

            @Override public void alFallar(String error) {
                cargando(false);
                Toast.makeText(RepositoriosActivity.this, error, Toast.LENGTH_LONG).show();
            }
        });
    }

    // ---------------- EDITAR ----------------
    @Override
    public void alEditar(final Repositorio r) {
        final EditText et = new EditText(this);
        et.setText(r.getDescripcion());
        et.setHint("Nueva descripción");

        new AlertDialog.Builder(this)
                .setTitle("Editar " + r.getNombre())
                .setView(et)
                .setPositiveButton("Guardar", (d, w) -> {
                    cargando(true);
                    api.editarDescripcion(r.getNombreCompleto(),
                            et.getText().toString().trim(),
                            new GitHubApi.CallbackSimple() {
                                @Override public void alTerminar(String m) {
                                    Toast.makeText(RepositoriosActivity.this, m, Toast.LENGTH_SHORT).show();
                                    cargarRepositorios();
                                }
                                @Override public void alFallar(String e) {
                                    cargando(false);
                                    Toast.makeText(RepositoriosActivity.this, e, Toast.LENGTH_LONG).show();
                                }
                            });
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    // ---------------- ELIMINAR ----------------
    @Override
    public void alEliminar(final Repositorio r) {
        new AlertDialog.Builder(this)
                .setTitle("Eliminar repositorio")
                .setMessage("¿Eliminar \"" + r.getNombre() + "\" de forma permanente?\n\n" +
                            "Esta acción no se puede deshacer.")
                .setPositiveButton("Eliminar", (d, w) -> {
                    cargando(true);
                    api.eliminarRepositorio(r.getNombreCompleto(), new GitHubApi.CallbackSimple() {
                        @Override public void alTerminar(String m) {
                            Toast.makeText(RepositoriosActivity.this, m, Toast.LENGTH_SHORT).show();
                            cargarRepositorios();
                        }
                        @Override public void alFallar(String e) {
                            cargando(false);
                            Toast.makeText(RepositoriosActivity.this, e, Toast.LENGTH_LONG).show();
                        }
                    });
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    // ---------------- ABRIR EN EL NAVEGADOR ----------------
    @Override
    public void alAbrir(Repositorio r) {
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(r.getUrlWeb())));
    }

    private void cargando(boolean b) {
        progressBar.setVisibility(b ? View.VISIBLE : View.GONE);
    }
}
