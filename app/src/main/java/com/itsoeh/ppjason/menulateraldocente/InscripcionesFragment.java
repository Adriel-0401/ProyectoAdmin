package com.itsoeh.ppjason.menulateraldocente;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.android.volley.AuthFailureError;
import com.android.volley.NetworkResponse;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.itsoeh.ppjason.menulateraldocente.adapter.InscripcionAdapter;
import com.itsoeh.ppjason.menulateraldocente.conexion.API;
import com.itsoeh.ppjason.menulateraldocente.conexion.VolleySingleton;
import com.itsoeh.ppjason.menulateraldocente.modelo.MInscripcion;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class InscripcionesFragment extends Fragment {

    private static final String TAG = "InscripcionesFragment";

    private RecyclerView rv;
    private ProgressBar progress;
    private TextView tvEmpty;
    private SwipeRefreshLayout swipeRefresh;
    private InscripcionAdapter adapter;
    private final ArrayList<MInscripcion> list = new ArrayList<>();
    private int idGrupo = 0;

    public InscripcionesFragment() { /* required empty ctor */ }

    public static InscripcionesFragment newInstance(int idGrupo) {
        InscripcionesFragment f = new InscripcionesFragment();
        Bundle b = new Bundle();
        b.putInt("id_grupo", idGrupo);
        f.setArguments(b);
        return f;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Bundle b = getArguments();
        if (b != null) idGrupo = b.getInt("id_grupo", 0);
        Log.d(TAG, "onCreate idGrupo=" + idGrupo);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View v = inflater.inflate(R.layout.fragment_inscripciones, container, false);

        rv = v.findViewById(R.id.rv_inscripciones);
        progress = v.findViewById(R.id.progress_inscripciones);
        tvEmpty = v.findViewById(R.id.tv_empty_inscripciones);
        swipeRefresh = v.findViewById(R.id.insc_swipe_refresh);


        if (tvEmpty != null) tvEmpty.setVisibility(View.GONE);
        if (progress != null) progress.setVisibility(View.VISIBLE);
        if (rv != null) rv.setVisibility(View.GONE);

        adapter = new InscripcionAdapter(list);
        if (rv != null) {
            rv.setLayoutManager(new LinearLayoutManager(requireContext()));
            rv.setAdapter(adapter);
        }

        if (swipeRefresh != null) swipeRefresh.setOnRefreshListener(this::fetchInscripciones);

        // start load
        fetchInscripciones();

        return v;
    }

    private void fetchInscripciones() {
        list.clear();
        if (adapter != null) adapter.notifyDataSetChanged();
        if (progress != null) progress.setVisibility(View.VISIBLE);
        if (tvEmpty != null) tvEmpty.setVisibility(View.GONE);
        if (rv != null) rv.setVisibility(View.GONE);

        if (idGrupo <= 0) {
            if (progress != null) progress.setVisibility(View.GONE);
            if (tvEmpty != null) {
                tvEmpty.setText("Grupo inválido (id_grupo=0). Abre Inscripciones desde el perfil del grupo.");
                tvEmpty.setVisibility(View.VISIBLE);
            }
            Log.w(TAG, "id_grupo inválido: " + idGrupo);
            if (swipeRefresh != null && swipeRefresh.isRefreshing()) swipeRefresh.setRefreshing(false);
            return;
        }

        RequestQueue q = VolleySingleton.getInstance(requireContext()).getRequestQueue();
        String url = API.LISTAR_INSCRIPCIONES;
        Log.d(TAG, "Requesting " + url + " id_grupo=" + idGrupo);

        StringRequest post = new StringRequest(Request.Method.POST, url,
                response -> {
                    if (swipeRefresh != null && swipeRefresh.isRefreshing()) swipeRefresh.setRefreshing(false);
                    if (progress != null) progress.setVisibility(View.GONE);

                    try {
                        Log.d(TAG, "Raw response (len=" + (response==null?0:response.length()) + "): " +
                                (response != null ? (response.length() > 2000 ? response.substring(0,2000) + "..." : response) : "null"));

                        JSONObject obj = new JSONObject(response);

                        if (!obj.optBoolean("success", true)) {
                            String err = obj.optString("error", obj.optString("message", "Respuesta de servidor no exitosa"));
                            if (tvEmpty != null) {
                                tvEmpty.setText("Servidor: " + err);
                                tvEmpty.setVisibility(View.VISIBLE);
                            }
                            Log.e(TAG, "Server returned success=false: " + obj.toString());
                            return;
                        }

                        JSONArray arr = null;
                        if (obj.has("data") && obj.get("data") instanceof JSONArray) {
                            arr = obj.getJSONArray("data");
                        } else if (obj.has("msg") && obj.get("msg") instanceof JSONArray) {
                            arr = obj.getJSONArray("msg");
                        } else if (obj.optBoolean("success", false) && obj.has("data")) {
                            arr = obj.optJSONArray("data");
                        } else if (obj.has("data") && obj.isNull("data")) {
                            arr = new JSONArray(); // empty
                        }

                        if (arr == null) {
                            list.clear();
                            if (adapter != null) adapter.notifyDataSetChanged();
                            if (tvEmpty != null) {
                                tvEmpty.setText("No hay inscripciones para este grupo.");
                                tvEmpty.setVisibility(View.VISIBLE);
                            }
                            if (rv != null) rv.setVisibility(View.GONE);
                            Log.i(TAG, "No data array in response (arr==null). Response object: " + obj.toString());
                            return;
                        }

                        parseArray(arr);
                    } catch (Exception ex) {
                        Log.e(TAG, "Error parsing response", ex);
                        if (progress != null) progress.setVisibility(View.GONE);
                        if (tvEmpty != null) {
                            tvEmpty.setText("Error parseando respuesta. Ver Logcat.");
                            tvEmpty.setVisibility(View.VISIBLE);
                        }
                        if (swipeRefresh != null && swipeRefresh.isRefreshing()) swipeRefresh.setRefreshing(false);
                        Toast.makeText(requireContext(), "Error parseando inscripciones: " + ex.getMessage(), Toast.LENGTH_LONG).show();
                    }
                },
                error -> {
                    if (swipeRefresh != null && swipeRefresh.isRefreshing()) swipeRefresh.setRefreshing(false);
                    if (progress != null) progress.setVisibility(View.GONE);

                    NetworkResponse nr = error.networkResponse;
                    String errMsg = error.getMessage();
                    if (nr != null) {
                        int status = nr.statusCode;
                        String body = "";
                        try { body = new String(nr.data); } catch (Exception ignored) {}
                        Log.e(TAG, "Volley error: status=" + status + " body=" + body, error);
                        if (tvEmpty != null) tvEmpty.setText("Error de red: HTTP " + status + ". Revisa servidor.");
                    } else {
                        Log.e(TAG, "Volley error (no networkResponse): " + errMsg, error);
                        if (tvEmpty != null) tvEmpty.setText("Error de red: " + (errMsg != null ? errMsg : "Sin conexión"));
                    }
                    if (tvEmpty != null) tvEmpty.setVisibility(View.VISIBLE);
                    if (rv != null) rv.setVisibility(View.GONE);
                    Toast.makeText(requireContext(), "Error de red al cargar inscripciones. Revisa Logcat.", Toast.LENGTH_LONG).show();
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String,String> p = new HashMap<>();
                p.put("id_grupo", String.valueOf(idGrupo));
                return p;
            }

            @Override
            public Map<String, String> getHeaders() throws AuthFailureError {
                Map<String,String> h = new HashMap<>();
                h.put("Accept", "application/json");
                return h;
            }
        };

        q.add(post);
    }

    private void parseArray(JSONArray arr) throws Exception {
        list.clear();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.getJSONObject(i);

            MInscripcion ins = new MInscripcion();
            ins.setIdInscripcion(o.optInt("id_inscripcion", o.optInt("id", 0)));
            ins.setIdEstudiante(o.optInt("id_estudiante", 0));
            ins.setMatricula(o.optString("matricula", ""));
            String nombre = o.optString("nombre", "");
            String app = o.optString("app", "");
            String apm = o.optString("apm", "");
            String fullName = (nombre + " " + app + " " + apm).trim();
            ins.setNombre(fullName);
            ins.setModalidad(o.optInt("modalidad", 0));
            ins.setEstado(o.optInt("estado", 0));
            list.add(ins);
        }

        if (adapter != null) adapter.notifyDataSetChanged();

        if (list.isEmpty()) {
            if (tvEmpty != null) {
                tvEmpty.setText("No hay inscripciones para este grupo.");
                tvEmpty.setVisibility(View.VISIBLE);
            }
            if (rv != null) rv.setVisibility(View.GONE);
        } else {
            if (tvEmpty != null) tvEmpty.setVisibility(View.GONE);
            if (rv != null) rv.setVisibility(View.VISIBLE);
        }
    }
}
