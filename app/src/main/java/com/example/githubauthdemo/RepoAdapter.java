package com.example.githubauthdemo;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/** Adaptador que pinta la lista de repositorios en el RecyclerView. */
public class RepoAdapter extends RecyclerView.Adapter<RepoAdapter.VH> {

    public interface Acciones {
        void alEditar(Repositorio r);
        void alEliminar(Repositorio r);
        void alAbrir(Repositorio r);
    }

    private final List<Repositorio> datos;
    private final Acciones acciones;

    public RepoAdapter(List<Repositorio> datos, Acciones acciones) {
        this.datos = datos;
        this.acciones = acciones;
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView txtNombre, txtDescripcion, txtMeta;
        ImageButton btnEditar, btnEliminar;

        VH(@NonNull View v) {
            super(v);
            txtNombre      = v.findViewById(R.id.txtRepoNombre);
            txtDescripcion = v.findViewById(R.id.txtRepoDescripcion);
            txtMeta        = v.findViewById(R.id.txtRepoMeta);
            btnEditar      = v.findViewById(R.id.btnEditarRepo);
            btnEliminar    = v.findViewById(R.id.btnEliminarRepo);
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_repo, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        final Repositorio r = datos.get(pos);

        h.txtNombre.setText(r.getNombre());

        h.txtDescripcion.setText(
                r.getDescripcion().isEmpty() ? "Sin descripción" : r.getDescripcion());

        // Linea de metadatos: visibilidad, lenguaje y estrellas
        StringBuilder meta = new StringBuilder();
        meta.append(r.esPrivado() ? "Privado" : "Público");
        if (!r.getLenguaje().isEmpty()) meta.append("  ·  ").append(r.getLenguaje());
        meta.append("  ·  ").append(r.getEstrellas()).append(" estrellas");
        h.txtMeta.setText(meta.toString());

        h.btnEditar.setOnClickListener(v -> acciones.alEditar(r));
        h.btnEliminar.setOnClickListener(v -> acciones.alEliminar(r));
        h.itemView.setOnClickListener(v -> acciones.alAbrir(r));
    }

    @Override
    public int getItemCount() { return datos.size(); }
}
