package com.itsoeh.ppjason.menulateraldocente;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.NetworkResponse;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.itsoeh.ppjason.menulateraldocente.R;
import com.itsoeh.ppjason.menulateraldocente.adapter.RiesgoAdapter;
import com.itsoeh.ppjason.menulateraldocente.conexion.API;
import com.itsoeh.ppjason.menulateraldocente.conexion.VolleySingleton;
import com.itsoeh.ppjason.menulateraldocente.modelo.MRiesgo;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

public class Opcion6 extends Fragment {
    private static final String TAG = "RiesgoFragment";

    private RecyclerView recycler;
    private ProgressBar progress;
    private TextView tvEmpty;
    private RiesgoAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View v = inflater.inflate(R.layout.fragment_riesgo, container, false);
        recycler = v.findViewById(R.id.riesgo_recycler);
        progress = v.findViewById(R.id.riesgo_progress);
        tvEmpty = v.findViewById(R.id.riesgo_empty);

        adapter = new RiesgoAdapter();
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        recycler.setAdapter(adapter);

        // Load all periods, limit 100
        cargarRiesgo("", 100);

        return v;
    }

    private void showLoading(boolean show) {
        progress.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) {
            tvEmpty.setVisibility(View.GONE);
            recycler.setVisibility(View.GONE);
        } else {
            recycler.setVisibility(View.VISIBLE);
        }
    }

    private void showEmpty(String msg) {
        adapter.setItems(new ArrayList<>());
        recycler.setVisibility(View.GONE);
        tvEmpty.setVisibility(View.VISIBLE);
        tvEmpty.setText(msg);
    }

    /**
     * Carga estudiantes en riesgo.
     *
     * @param periodo filtro por periodo ('' para todos)
     * @param limit   máximo de filas
     */
    private void cargarRiesgo(String periodo, int limit) {
        showLoading(true);
        try {
            String q = API.DETECTAR_RIESGO;
            StringBuilder sb = new StringBuilder(q);
            if (!q.contains("?")) sb.append("?");
            sb.append("limit=").append(limit);
            if (periodo != null && !periodo.trim().isEmpty()) {
                sb.append("&periodo=").append(URLEncoder.encode(periodo, "UTF-8"));
            }
            String url = sb.toString();
            Log.d(TAG, "Request URL: " + url);

            RequestQueue qv = VolleySingleton.getInstance(requireContext()).getRequestQueue();
            StringRequest req = new StringRequest(Request.Method.GET, url,
                    response -> {
                        showLoading(false);
                        Log.d(TAG, "Raw response: " + response);
                        try {
                            JSONObject root;
                            // Server might return array or object
                            if (response.trim().startsWith("[")) {
                                // older endpoints returned array directly
                                JSONArray arr = new JSONArray(response);
                                root = new JSONObject();
                                root.put("success", true);
                                root.put("data", arr);
                            } else {
                                root = new JSONObject(response);
                            }

                            boolean ok = root.optBoolean("success", true);
                            if (!ok) {
                                String err = root.optString("error", "Servidor: respuesta con error");
                                Log.w(TAG, "API returned error: " + err);
                                showEmpty("Error servidor: " + err);
                                return;
                            }

                            JSONArray data = root.optJSONArray("data");
                            if (data == null) {
                                showEmpty("No hay estudiantes en riesgo");
                                return;
                            }

                            if (data.length() == 0) {
                                showEmpty("No hay estudiantes en riesgo");
                                return;
                            }

                            List<MRiesgo> list = new ArrayList<>();
                            for (int i = 0; i < data.length(); i++) {
                                JSONObject o = data.getJSONObject(i);
                                MRiesgo r = new MRiesgo();

                                // Try several naming variants from server
                                r.setIdEstudiante(o.optInt("id_estudiante", o.optInt("idEstudiante", 0)));
                                r.setMatricula(o.optString("matricula", o.optString("matricula_estudiante", "")));

                                String nombre = o.optString("nombre_completo",
                                        (o.optString("nombre", "") + " " + o.optString("app", "") + " " + o.optString("apm", "")).trim());
                                r.setNombre(nombre.trim());

                                r.setFaltas(o.optInt("faltas", o.optInt("faltas_total", 0)));

                                list.add(r);
                            }

                            adapter.setItems(list);
                        } catch (Exception ex) {
                            Log.e(TAG, "Parse error", ex);
                            showEmpty("Error parseando respuesta");
                        }
                    },
                    error -> {
                        showLoading(false);
                        NetworkResponse nr = error.networkResponse;
                        String msg = error.getMessage();
                        if (nr != null) {
                            String body = "";
                            try { body = new String(nr.data); } catch (Exception ignored) {}
                            msg = "HTTP " + nr.statusCode + " - " + body;
                        }
                        Log.e(TAG, "Volley error cargarRiesgo: " + msg, error);
                        showEmpty("Error de red: " + msg);
                    });

            qv.add(req);
        } catch (Exception e) {
            showLoading(false);
            Log.e(TAG, "URL build error", e);
            showEmpty("Error construyendo URL");
        }
    }
}
