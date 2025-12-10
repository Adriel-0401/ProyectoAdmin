package com.itsoeh.ppjason.menulateraldocente.adapter;

import android.widget.Filter;
import android.widget.Filterable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.itsoeh.ppjason.menulateraldocente.R;
import com.itsoeh.ppjason.menulateraldocente.modelo.MDocente;

import java.util.ArrayList;
import java.util.List;

public class DocenteAdapter extends RecyclerView.Adapter<DocenteAdapter.VH> implements Filterable {

    private final List<MDocente> originalList = new ArrayList<>();
    private final List<MDocente> filteredList = new ArrayList<>();
    private final OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(MDocente docente);
    }

    public DocenteAdapter(OnItemClickListener listener) {
        this.listener = listener;
    }

    /**
     * Replace the current list of docentes.
     */
    public void setDocentes(List<MDocente> docentes) {
        originalList.clear();
        if (docentes != null) originalList.addAll(docentes);
        filteredList.clear();
        filteredList.addAll(originalList);
        notifyDataSetChanged();
    }

    /**
     * Add one docente to the adapter (keeps filtered+original in sync).
     */
    public void addDocente(MDocente d) {
        if (d == null) return;
        originalList.add(d);
        filteredList.add(d);
        notifyItemInserted(filteredList.size() - 1);
    }

    /**
     * Convenience wrapper so callers can just call adapter.filter(query)
     */
    public void filter(String query) {
        getFilter().filter(query == null ? "" : query);
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Make sure item_docente.xml exists and contains the views referenced below
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_docente, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        MDocente d = filteredList.get(position);

        // Build display name
        StringBuilder nameSb = new StringBuilder();
        if (d.getNombre() != null && !d.getNombre().isEmpty()) nameSb.append(d.getNombre());
        if (d.getApp() != null && !d.getApp().isEmpty()) {
            if (nameSb.length() > 0) nameSb.append(" ");
            nameSb.append(d.getApp());
        }
        if (d.getApm() != null && !d.getApm().isEmpty()) {
            if (nameSb.length() > 0) nameSb.append(" ");
            nameSb.append(d.getApm());
        }
        String displayName = nameSb.length() > 0 ? nameSb.toString() : "Sin nombre";

        // Subtitle: número or correo fallback
        String sub = (d.getNumero() != null && !d.getNumero().isEmpty()) ? d.getNumero()
                : (d.getCorreo() != null && !d.getCorreo().isEmpty() ? d.getCorreo() : "--");

        // safe set
        if (holder.name != null) holder.name.setText(displayName);
        if (holder.sub != null) holder.sub.setText(sub);

        if (holder.icon != null) {
            try { holder.icon.setImageResource(R.drawable.ic_usuario); } catch (Exception ignored) {}
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(d);
        });
    }

    @Override
    public int getItemCount() {
        return filteredList.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView name, sub;
        ImageView icon;

        VH(@NonNull View v) {
            super(v);
            // Adjust these IDs if your item_docente.xml uses different ids
            name = v.findViewById(R.id.docente_name);
            sub = v.findViewById(R.id.docente_sub);
            icon = v.findViewById(R.id.docente_icon);
        }
    }

    // Filter implementation: filters by full name or by numero or correo (case-insensitive)
    @Override
    public Filter getFilter() {
        return new Filter() {
            @Override protected FilterResults performFiltering(CharSequence constraint) {
                List<MDocente> filtered = new ArrayList<>();
                if (constraint == null || constraint.length() == 0) {
                    filtered.addAll(originalList);
                } else {
                    String q = constraint.toString().toLowerCase().trim();
                    for (MDocente d : originalList) {
                        boolean match = false;
                        try {
                            StringBuilder full = new StringBuilder();
                            if (d.getNombre() != null) full.append(d.getNombre());
                            if (d.getApp() != null && !d.getApp().isEmpty()) { if (full.length() > 0) full.append(" "); full.append(d.getApp()); }
                            if (d.getApm() != null && !d.getApm().isEmpty()) { if (full.length() > 0) full.append(" "); full.append(d.getApm()); }
                            String fullName = full.toString().toLowerCase();
                            if (fullName.contains(q)) match = true;
                        } catch (Exception ignored) {}

                        try {
                            if (!match && d.getNumero() != null && d.getNumero().toLowerCase().contains(q)) match = true;
                        } catch (Exception ignored) {}

                        try {
                            if (!match && d.getCorreo() != null && d.getCorreo().toLowerCase().contains(q)) match = true;
                        } catch (Exception ignored) {}

                        if (match) filtered.add(d);
                    }
                }
                FilterResults results = new FilterResults();
                results.values = filtered;
                return results;
            }

            @Override @SuppressWarnings("unchecked")
            protected void publishResults(CharSequence constraint, FilterResults results) {
                filteredList.clear();
                if (results.values != null) filteredList.addAll((List<MDocente>) results.values);
                notifyDataSetChanged();
            }
        };
    }
}
