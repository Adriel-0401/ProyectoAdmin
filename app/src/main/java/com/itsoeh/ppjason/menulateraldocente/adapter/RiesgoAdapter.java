package com.itsoeh.ppjason.menulateraldocente.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.itsoeh.ppjason.menulateraldocente.R;
import com.itsoeh.ppjason.menulateraldocente.modelo.MRiesgo;

import java.util.ArrayList;
import java.util.List;

public class RiesgoAdapter extends RecyclerView.Adapter<RiesgoAdapter.VH> {

    private final List<MRiesgo> items = new ArrayList<>();

    public RiesgoAdapter() {}

    public void setItems(List<MRiesgo> newItems) {
        items.clear();
        if (newItems != null) items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_riesgo, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        MRiesgo r = items.get(position);
        holder.tvNombre.setText(r.getNombre() != null && !r.getNombre().isEmpty() ? r.getNombre() : "—");
        holder.tvMatricula.setText(r.getMatricula() != null && !r.getMatricula().isEmpty() ? r.getMatricula() : "—");
        holder.tvFaltas.setText(String.valueOf(r.getFaltas()));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView tvNombre, tvMatricula, tvFaltas;

        VH(@NonNull View itemView) {
            super(itemView);
            tvNombre = itemView.findViewById(R.id.item_riesgo_nombre);
            tvMatricula = itemView.findViewById(R.id.item_riesgo_matricula);
            tvFaltas = itemView.findViewById(R.id.item_riesgo_faltas);
        }
    }
}
