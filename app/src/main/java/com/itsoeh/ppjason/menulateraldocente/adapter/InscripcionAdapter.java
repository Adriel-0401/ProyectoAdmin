package com.itsoeh.ppjason.menulateraldocente.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.itsoeh.ppjason.menulateraldocente.R;
import com.itsoeh.ppjason.menulateraldocente.modelo.MInscripcion;

import java.util.ArrayList;
import java.util.List;

public class InscripcionAdapter extends RecyclerView.Adapter<InscripcionAdapter.ViewHolder> {

    private final List<MInscripcion> items;

    public InscripcionAdapter(List<MInscripcion> items) {
        this.items = items != null ? items : new ArrayList<>();
    }

    @NonNull
    @Override
    public InscripcionAdapter.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_inscripcion, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull InscripcionAdapter.ViewHolder holder, int position) {
        MInscripcion ins = items.get(position);

        holder.tvNombre.setText(ins.getNombre().isEmpty() ? "Nombre desconocido" : ins.getNombre());
        holder.tvMatricula.setText("Matrícula: " + (ins.getMatricula().isEmpty() ? "—" : ins.getMatricula()));
        holder.tvModalidad.setText("Modalidad: " + modalidadToString(ins.getModalidad()));
        holder.tvEstado.setText(estadoToString(ins.getEstado()));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public void setItems(List<MInscripcion> newItems) {
        items.clear();
        if (newItems != null) items.addAll(newItems);
        notifyDataSetChanged();
    }

    public MInscripcion getItem(int pos) {
        if (pos < 0 || pos >= items.size()) return null;
        return items.get(pos);
    }

    private String modalidadToString(int m) {
        switch (m) {
            case 1: return "Presencial";
            case 2: return "En línea";
            case 3: return "Híbrida";
            default: return m == 0 ? "No especificada" : String.valueOf(m);
        }
    }

    private String estadoToString(int e) {
        switch (e) {
            case 0: return "Pendiente";
            case 1: return "Aceptado";
            case 2: return "Rechazado";
            default: return "Estado: " + e;
        }
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvNombre, tvMatricula, tvModalidad, tvEstado;
        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNombre = itemView.findViewById(R.id.tv_ins_nombre);
            tvMatricula = itemView.findViewById(R.id.tv_ins_matricula);
            tvModalidad = itemView.findViewById(R.id.tv_ins_modalidad);
            tvEstado = itemView.findViewById(R.id.tv_ins_estado);
        }
    }
}
