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
import com.itsoeh.ppjason.menulateraldocente.modelo.MEstudiante;

import java.util.ArrayList;
import java.util.List;

public class StudentAdapter extends RecyclerView.Adapter<StudentAdapter.VH> implements Filterable {

    private final List<MEstudiante> originalList = new ArrayList<>();
    private final List<MEstudiante> filteredList = new ArrayList<>();
    private final OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(MEstudiante estudiante);
    }

    public StudentAdapter(OnItemClickListener listener) {
        this.listener = listener;
    }

    public void setStudents(List<MEstudiante> students) {
        originalList.clear();
        if (students != null) originalList.addAll(students);
        filteredList.clear();
        filteredList.addAll(originalList);
        notifyDataSetChanged();
    }

    public void addStudent(MEstudiante s) {
        if (s == null) return;
        originalList.add(s);
        filteredList.add(s);
        notifyItemInserted(filteredList.size() - 1);
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_student, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        MEstudiante e = filteredList.get(position);

        // Use getFullName() convenience method from MEstudiante (falls back to constructed name)
        String nombre = "";
        try {
            nombre = e.getFullName();
        } catch (Exception ex) {
            // safe fallback: build using available fields
            StringBuilder sb = new StringBuilder();
            if (e.getNombre() != null) sb.append(e.getNombre());
            if (e.getApp() != null && !e.getApp().isEmpty()) {
                if (sb.length() > 0) sb.append(" ");
                sb.append(e.getApp());
            }
            if (e.getApm() != null && !e.getApm().isEmpty()) {
                if (sb.length() > 0) sb.append(" ");
                sb.append(e.getApm());
            }
            nombre = sb.toString().trim();
        }
        if (nombre == null || nombre.isEmpty()) nombre = "Sin nombre";

        // Subtitle (career or fallback)
        String sub = "ING. SISTEMAS COMPUTACIONALES";

        holder.name.setText(nombre);
        holder.sub.setText(sub);
        holder.icon.setImageResource(R.drawable.ic_usuario);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(e);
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
            name = v.findViewById(R.id.student_name);
            sub = v.findViewById(R.id.student_sub);
            icon = v.findViewById(R.id.student_icon);
        }
    }

    // Filter by full name / matricula (case-insensitive)
    @Override
    public Filter getFilter() {
        return new Filter() {
            @Override protected FilterResults performFiltering(CharSequence constraint) {
                List<MEstudiante> filtered = new ArrayList<>();
                if (constraint == null || constraint.length() == 0) {
                    filtered.addAll(originalList);
                } else {
                    String q = constraint.toString().toLowerCase().trim();
                    for (MEstudiante e : originalList) {
                        boolean match = false;
                        try {
                            String nombre = e.getFullName() != null ? e.getFullName().toLowerCase() : "";
                            if (nombre.contains(q)) match = true;
                        } catch (Exception ex) {
                            // ignore
                        }
                        // matricula is an int now: convert to string for searching
                        try {
                            if (!match) {
                                String m = String.valueOf(e.getMatricula());
                                if (m.toLowerCase().contains(q)) match = true;
                            }
                        } catch (Exception ignored) {}
                        if (match) filtered.add(e);
                    }
                }
                FilterResults results = new FilterResults();
                results.values = filtered;
                return results;
            }

            @Override @SuppressWarnings("unchecked")
            protected void publishResults(CharSequence constraint, FilterResults results) {
                filteredList.clear();
                if (results.values != null) filteredList.addAll((List<MEstudiante>) results.values);
                notifyDataSetChanged();
            }
        };
    }
}
