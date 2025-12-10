package com.itsoeh.ppjason.menulateraldocente.adapter;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.itsoeh.ppjason.menulateraldocente.GrupoProfileFragment;
import com.itsoeh.ppjason.menulateraldocente.R;
import com.itsoeh.ppjason.menulateraldocente.conexion.API;
import com.itsoeh.ppjason.menulateraldocente.conexion.VolleySingleton;
import com.itsoeh.ppjason.menulateraldocente.modelo.MGrupo;
import com.itsoeh.ppjason.menulateraldocente.util.Dialogo;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class AdapterGrupo extends RecyclerView.Adapter<AdapterGrupo.ViewHolderGrupo> {

    private final ArrayList<MGrupo> lista;

    public AdapterGrupo(ArrayList<MGrupo> lista) {
        this.lista = lista;
    }

    @NonNull
    @Override
    public AdapterGrupo.ViewHolderGrupo onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Inflar correctamente pasando parent
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_grupo, parent, false);
        return new ViewHolderGrupo(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AdapterGrupo.ViewHolderGrupo holder, int position) {
        MGrupo grupo = lista.get(position);

        // Usar setText solo si los TextView existen
        if (holder.txtasignatura != null) holder.txtasignatura.setText(grupo.getAsignatura());
        if (holder.txtclave != null) holder.txtclave.setText(grupo.getClave());
        if (holder.txtperiodo != null) holder.txtperiodo.setText(grupo.getPeriodo());
        if (holder.txthorario != null) holder.txthorario.setText(grupo.getHorario());
        if (holder.txtcarrera != null) holder.txtcarrera.setText(grupo.getCarrera());
        if (holder.txtinscripciones != null)
            holder.txtinscripciones.setText("Total de Estudiantes=" + grupo.getInscripciones());

        // Click en el botón siguiente (ver inscripciones) — navigate to GrupoProfileFragment in "view" mode
        if (holder.imgSiguiente != null) {
            holder.imgSiguiente.setOnClickListener(v -> {
                try {
                    // Prepare extras to prefill the GrupoProfileFragment
                    Bundle extras = new Bundle();
                    extras.putString("asignatura", grupo.getAsignatura());
                    extras.putString("carrera", grupo.getCarrera());
                    extras.putString("clave", grupo.getClave());
                    extras.putString("periodo", grupo.getPeriodo());
                    extras.putString("horario", grupo.getHorario());
                    extras.putInt("inscripciones", grupo.getInscripciones());

                    // Use the correct newInstance signature (int id_grupo, String mode, Bundle extras)
                    Fragment frag = GrupoProfileFragment.newInstance(
                            grupo.getId_grupo(),   // MUST be an int
                            "view",
                            extras
                    );

                    // Try fragment transaction first (replace container you use for fragments)
                    androidx.fragment.app.FragmentManager fm = ((androidx.fragment.app.FragmentActivity) v.getContext()).getSupportFragmentManager();
                    fm.beginTransaction()
                            .replace(R.id.menu_contenedor_interno, frag)
                            .addToBackStack(null)
                            .commit();

                } catch (Exception ex) {
                    // Fallback to Navigation component if available
                    try {
                        NavController nav = Navigation.findNavController(v);
                        Bundle b = new Bundle();
                        b.putInt("id_grupo", grupo.getId_grupo());
                        b.putString("mode", "view");
                        b.putString("asignatura", grupo.getAsignatura());
                        b.putString("carrera", grupo.getCarrera());
                        b.putString("clave", grupo.getClave());
                        b.putString("periodo", grupo.getPeriodo());
                        b.putString("horario", grupo.getHorario());
                        b.putInt("inscripciones", grupo.getInscripciones());
                        nav.navigate(R.id.action_opcion3_to_grupoProfileFragment, b);
                    } catch (Exception ignored) {
                        Toast.makeText(v.getContext(), "Ver grupo: " + grupo.getClave(), Toast.LENGTH_SHORT).show();
                    }
                }
            });
        }


        // EDIT button: open GrupoProfileFragment in edit mode, pass full group data
        if (holder.imgeditar != null) {
            holder.imgeditar.setOnClickListener(v -> {
                try {
                    // Prepare extras to prefill the GrupoProfileFragment
                    Bundle bundle = new Bundle();
                    bundle.putInt("id_grupo", grupo.getId_grupo());
                    bundle.putString("clave", grupo.getClave());
                    bundle.putString("periodo", grupo.getPeriodo());
                    bundle.putString("carrera", grupo.getCarrera());
                    bundle.putString("asignatura", grupo.getAsignatura());
                    bundle.putString("horario", grupo.getHorario());
                    bundle.putInt("inscripciones", grupo.getInscripciones());

                    // Use the correct newInstance signature (int id_grupo, String mode, Bundle extras)
                    GrupoProfileFragment frag = GrupoProfileFragment.newInstance(
                            grupo.getId_grupo(),   // int
                            "edit",                // mode
                            bundle                 // extras
                    );

                    // Replace using your fragment container
                    androidx.fragment.app.FragmentManager fm =
                            ((androidx.fragment.app.FragmentActivity) v.getContext()).getSupportFragmentManager();
                    fm.beginTransaction()
                            .replace(R.id.menu_contenedor_interno, frag)
                            .addToBackStack(null)
                            .commit();

                } catch (Exception ex) {
                    // fallback to Navigation component if available
                    try {
                        NavController nav = Navigation.findNavController(v);
                        Bundle b = new Bundle();
                        b.putInt("id_grupo", grupo.getId_grupo());
                        b.putString("mode", "edit");
                        b.putString("clave", grupo.getClave());
                        b.putString("periodo", grupo.getPeriodo());
                        b.putString("carrera", grupo.getCarrera());
                        b.putString("asignatura", grupo.getAsignatura());
                        b.putString("horario", grupo.getHorario());
                        b.putInt("inscripciones", grupo.getInscripciones());
                        nav.navigate(R.id.action_opcion3_to_grupoProfileFragment, b);
                    } catch (Exception e2) {
                        Toast.makeText(v.getContext(), "No se pudo abrir edición.", Toast.LENGTH_SHORT).show();
                    }
                }
            });
        }


        // DELETE button: confirm and call server to disable/delete
        if (holder.imglimpiar != null) {
            holder.imglimpiar.setOnClickListener(v -> {
                // confirmation dialog
                AlertDialog.Builder bld = new AlertDialog.Builder(v.getContext());
                bld.setTitle("Eliminar grupo");
                bld.setMessage("¿Desea eliminar este grupo? Esta acción puede desactivarlo en el servidor.");
                bld.setNegativeButton("Cancelar", (d, which) -> d.dismiss());
                bld.setPositiveButton("Eliminar", (d, which) -> {
                    d.dismiss();
                    // call API to set estado = 0 (modificarEstadoGrupo)
                    Dialogo dlg = new Dialogo(v.getContext());
                    dlg.mostrarDialogoProgress("Eliminando", "Enviando petición al servidor...");
                    String url = API.URL;
                    if (!url.endsWith("/")) url += "/";
                    url += "ApiAdmin.php?api=modificarEstadoGrupo";

                    RequestQueue rq = VolleySingleton.getInstance(v.getContext()).getRequestQueue();
                    StringRequest req = new StringRequest(Request.Method.POST, url,
                            response -> {
                                dlg.cerrarDialogo();
                                try {
                                    JSONObject obj = new JSONObject(response);
                                    boolean success = obj.optBoolean("success", false);
                                    if (success) {
                                        // remove from list and notify adapter
                                        int pos = holder.getAdapterPosition();
                                        if (pos >= 0 && pos < lista.size()) {
                                            lista.remove(pos);
                                            notifyItemRemoved(pos);
                                            notifyItemRangeChanged(pos, lista.size());
                                        } else {
                                            notifyDataSetChanged();
                                        }
                                        Toast.makeText(v.getContext(), "Grupo eliminado.", Toast.LENGTH_SHORT).show();
                                        return;
                                    }
                                    // try legacy response shapes
                                    if (obj.has("error") && obj.optBoolean("error", false)) {
                                        String msg = obj.optString("message", obj.optString("msg", "No fue posible eliminar"));
                                        Toast.makeText(v.getContext(), msg, Toast.LENGTH_LONG).show();
                                        return;
                                    }
                                    // fallback: if success not present but msg returns data
                                    String raw = obj.optString("message", obj.optString("msg", "Respuesta desconocida"));
                                    Toast.makeText(v.getContext(), raw, Toast.LENGTH_LONG).show();
                                } catch (Exception ex) {
                                    Toast.makeText(v.getContext(), "Respuesta inválida del servidor.", Toast.LENGTH_LONG).show();
                                }
                            },
                            error -> {
                                dlg.cerrarDialogo();
                                Toast.makeText(v.getContext(), "Error de red al eliminar.", Toast.LENGTH_LONG).show();
                            }) {
                        @Override
                        protected Map<String, String> getParams() {
                            Map<String, String> p = new HashMap<>();
                            p.put("identificador", String.valueOf(grupo.getId_grupo()));
                            p.put("estado", "0");
                            p.put("by", "id");
                            return p;
                        }
                    };
                    rq.add(req);
                });
                bld.show();
            });
        }
    }


    @Override
    public int getItemCount() {
        return lista.size();
    }

    public static class ViewHolderGrupo extends RecyclerView.ViewHolder {

        TextView txtasignatura, txtclave, txtperiodo, txthorario, txtcarrera, txtinscripciones;
        ImageView imgeditar, imglimpiar, imgSiguiente;

        public ViewHolderGrupo(@NonNull View itemView) {
            super(itemView);
            txtasignatura     = itemView.findViewById(R.id.item_grupo_txtasignatura);
            txtclave          = itemView.findViewById(R.id.item_grupo_txtclave);
            txtperiodo        = itemView.findViewById(R.id.item_grupo_txtperiodo);
            txthorario        = itemView.findViewById(R.id.item_grupo_txthorario);
            txtcarrera        = itemView.findViewById(R.id.item_grupo_txtcarrera);
            txtinscripciones  = itemView.findViewById(R.id.item_grupo_txtinscripciones);
            imgeditar         = itemView.findViewById(R.id.item_grupo_imgeditar);
            imglimpiar        = itemView.findViewById(R.id.item_grupo_imglimpiar);
            imgSiguiente      = itemView.findViewById(R.id.item_grupo_imver);
        }
    }
}
