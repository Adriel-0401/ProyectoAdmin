package com.itsoeh.ppjason.menulateraldocente;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.NetworkResponse;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.gson.Gson;
import com.itsoeh.ppjason.menulateraldocente.adapter.AdapterGrupo;
import com.itsoeh.ppjason.menulateraldocente.conexion.API;
import com.itsoeh.ppjason.menulateraldocente.conexion.VolleySingleton;
import com.itsoeh.ppjason.menulateraldocente.modelo.MDocente;
import com.itsoeh.ppjason.menulateraldocente.modelo.MGrupo;
import com.itsoeh.ppjason.menulateraldocente.util.Dialogo;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class Opcion3 extends Fragment {

    private static final String TAG = "Opcion3";

    private RecyclerView recycler;
    private AdapterGrupo adapter;
    private EditText txtBuscar;
    private FloatingActionButton fab;
    private TextView txtDocente;
    private ArrayList<MGrupo> lista;           // visible (possibly filtered) list
    private ArrayList<MGrupo> listaCompleta;   // full list from server (for filtering)
    private SharedPreferences prefs;
    private MDocente objUser;

    // UI extras
    private androidx.swiperefreshlayout.widget.SwipeRefreshLayout swipeRefresh;
    private ProgressBar progressLoading;
    private TextView tvEmpty;

    public Opcion3() { /* empty constructor */ }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_opcion3, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // bind
        recycler = view.findViewById(R.id.listargrupo_recyclerview);
        txtBuscar = view.findViewById(R.id.listargrupo_buscador);
        fab = view.findViewById(R.id.listargrupo_btnmas);
        txtDocente = view.findViewById(R.id.listargrupo_txtdocente);

        swipeRefresh = view.findViewById(R.id.swipe_refresh);
        progressLoading = view.findViewById(R.id.progress_loading);
        tvEmpty = view.findViewById(R.id.tv_empty);

        // init lists & adapter
        lista = new ArrayList<>();
        listaCompleta = new ArrayList<>();
        adapter = new AdapterGrupo(lista);

        if (recycler != null) {
            recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
            recycler.setAdapter(adapter);
            recycler.setHasFixedSize(true);
        }

        // read user
        objUser = leerusuario();

        // swipe refresh
        if (swipeRefresh != null) {
            swipeRefresh.setOnRefreshListener(() -> cargarGruposDesdeServidor());
        }

        // FAB (safe navigation like Opcion2)
        if (fab != null) {
            fab.setOnClickListener(v -> {
                // try navigation via view's NavController (safe)
                try {
                    Navigation.findNavController(v).navigate(R.id.action_opcion3_to_addGrupoFragment);
                    return;
                } catch (Exception ex) {
                    Log.w(TAG, "Nav action (spanish) failed: " + ex.getMessage());
                }

                try {
                    Navigation.findNavController(v).navigate(R.id.action_opcion3_to_addGrupoFragment);
                    return;
                } catch (Exception ex) {
                    Log.w(TAG, "Nav action (english) failed: " + ex.getMessage());
                }

                // fallback: fragment transaction into internal container used by your app (same as Opcion2)
                try {
                    AddGrupoFragment f = new AddGrupoFragment();
                    getParentFragmentManager()
                            .beginTransaction()
                            .replace(R.id.menu_contenedor_interno, f)
                            .addToBackStack(null)
                            .commit();
                } catch (Exception tx) {
                    Log.e(TAG, "Fallback transaction failed: " + tx.getMessage(), tx);
                    Toast.makeText(requireContext(), "No se pudo abrir la pantalla. Revisa Logcat.", Toast.LENGTH_LONG).show();
                }
            });
        }

        // search text watcher (like Opcion2)
        if (txtBuscar != null) {
            txtBuscar.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
                @Override
                public void afterTextChanged(Editable s) {
                    if (s == null) filterLocalList("");
                    else filterLocalList(s.toString());
                }
            });
        }

        // listen for new group result from AddGrupoFragment
        getParentFragmentManager().setFragmentResultListener("new_group", this, (requestKey, bundle) -> {
            if (bundle == null) return;
            // build MGrupo from bundle (best-effort)
            MGrupo g = new MGrupo();
            try { g.setId_grupo(bundle.getInt("id_grupo", 0)); } catch (Exception ignored) {}
            try { g.setClave(bundle.getString("clave", "")); } catch (Exception ignored) {}
            try { g.setPeriodo(bundle.getString("periodo", "")); } catch (Exception ignored) {}
            try { g.setCarrera(bundle.getString("carrera", "")); } catch (Exception ignored) {}
            try { g.setAsignatura(bundle.getString("asignatura", "")); } catch (Exception ignored) {}

            // insert at top & refresh adapter (mirrors Opcion2 behaviour)
            try {
                lista.add(0, g);
                listaCompleta.add(0, g);
                adapter = new AdapterGrupo(lista);
                if (recycler != null) {
                    recycler.setAdapter(adapter);
                    recycler.smoothScrollToPosition(0);
                }
            } catch (Exception ex) {
                Log.w(TAG, "Failed to add new group to list: " + ex.getMessage(), ex);
            }
        });

        // initial UI state and load
        if (progressLoading != null) progressLoading.setVisibility(View.VISIBLE);
        if (tvEmpty != null) tvEmpty.setVisibility(View.GONE);
        if (recycler != null) recycler.setVisibility(View.GONE);

        cargarGruposDesdeServidor();
    }

    private MDocente leerusuario() {
        try {
            prefs = requireActivity().getSharedPreferences("MisPreferencias", requireContext().MODE_PRIVATE);
            String objeto = prefs.getString("usuario", "");
            if (objeto == null || objeto.isEmpty()) return null;
            Gson gson = new Gson();
            MDocente modelo = gson.fromJson(objeto, MDocente.class);
            if (txtDocente != null && modelo != null) {
                String full = (modelo.getNombre() == null ? "" : modelo.getNombre()) + " "
                        + (modelo.getApp() == null ? "" : modelo.getApp()) + " "
                        + (modelo.getApm() == null ? "" : modelo.getApm());
                txtDocente.setText(full.trim());
            }
            return modelo;
        } catch (Exception ex) {
            Log.w(TAG, "leerusuario failed: " + ex.getMessage());
            return null;
        }
    }

    private void cargarGruposDesdeServidor() {
        // UI
        try {
            if (swipeRefresh == null || !swipeRefresh.isRefreshing()) {
                if (progressLoading != null) progressLoading.setVisibility(View.VISIBLE);
            }
            if (tvEmpty != null) tvEmpty.setVisibility(View.GONE);
            if (recycler != null) recycler.setVisibility(View.GONE);
        } catch (Exception ignored) {}

        Dialogo d = new Dialogo(requireContext());

        String url = API.DOC_LISTAR_GRUPOS;
        RequestQueue q = VolleySingleton.getInstance(requireContext()).getRequestQueue();
        StringRequest req = new StringRequest(Request.Method.POST, url,
                response -> {
                    try { d.cerrarDialogo(); } catch (Exception ignored) {}
                    try { if (swipeRefresh != null && swipeRefresh.isRefreshing()) swipeRefresh.setRefreshing(false); } catch (Exception ignored) {}
                    if (progressLoading != null) progressLoading.setVisibility(View.GONE);

                    Log.d(TAG, "listarGrupos server response RAW length=" + (response==null?0:response.length()));
                    Log.v(TAG, "listarGrupos server response RAW: " + (response == null ? "NULL" : response));

                    // defensive: handle BOM
                    if (response != null && response.startsWith("\uFEFF")) {
                        response = response.substring(1);
                        Log.d(TAG, "Stripped BOM from response");
                    }

                    lista.clear();
                    listaCompleta.clear();

                    try {
                        // Try to parse as object first
                        Object top = new org.json.JSONTokener(response == null ? "" : response).nextValue();
                        JSONArray arr = null;

                        if (top instanceof JSONObject) {
                            JSONObject obj = (JSONObject) top;

                            // Prefer data, then msg, then check if these are strings containing JSON
                            arr = optAsArray(obj, "data");
                            if (arr == null) arr = optAsArray(obj, "msg");
                        } else if (top instanceof JSONArray) {
                            arr = (JSONArray) top;
                            Log.d(TAG, "Response is top-level JSONArray");
                        }

                        if (arr != null && arr.length() > 0) {
                            for (int i = 0; i < arr.length(); i++) {
                                JSONObject r = arr.getJSONObject(i);
                                MGrupo g = new MGrupo();
                                g.setId_grupo(r.optInt("id_grupo", r.optInt("id", 0)));
                                g.setClave(r.optString("clave", ""));
                                g.setPeriodo(r.optString("periodo", ""));
                                g.setCarrera(r.optString("carrera", ""));
                                String asign = r.optString("Asignatura", r.optString("asignatura", ""));
                                g.setAsignatura(asign);
                                g.setEstado(r.optInt("estado", 0));
                                g.setInscripciones(r.optInt("inscripciones", 0));
                                g.setHorario(r.optString("horarios", r.optString("horario", "")));
                                lista.add(g);
                            }
                        } else {
                            Log.w(TAG, "listarGrupos: parsed JSONArray is null or empty");
                        }
                    } catch (Exception parseEx) {
                        Log.e(TAG, "Exception parsing response: " + parseEx.getMessage(), parseEx);
                        // Helpful fallback: if response looks like "msg": "..." or similar, log it
                    }

                    listaCompleta.addAll(lista);

                    if (lista.isEmpty()) {
                        // Helpful debug Toast so you see in device
                        Toast.makeText(requireContext(), "No hay grupos (parsed " + lista.size() + ")", Toast.LENGTH_LONG).show();
                        if (tvEmpty != null) {
                            tvEmpty.setText("No se encontraron grupos");
                            tvEmpty.setVisibility(View.VISIBLE);
                        }
                        if (recycler != null) recycler.setVisibility(View.GONE);
                    } else {
                        adapter = new AdapterGrupo(lista);
                        if (recycler != null) {
                            recycler.setAdapter(adapter);
                            recycler.setVisibility(View.VISIBLE);
                        }
                        if (tvEmpty != null) tvEmpty.setVisibility(View.GONE);
                    }
                },
                error -> {
                    try { d.cerrarDialogo(); } catch (Exception ignored) {}
                    try { if (swipeRefresh != null && swipeRefresh.isRefreshing()) swipeRefresh.setRefreshing(false); } catch (Exception ignored) {}
                    if (progressLoading != null) progressLoading.setVisibility(View.GONE);

                    String msg = "Error de red: compruebe su conexión";
                    NetworkResponse nr = error.networkResponse;
                    if (nr != null) {
                        msg = "Error HTTP " + nr.statusCode;
                        try {
                            String body = new String(nr.data);
                            Log.e(TAG, "Server body on error: " + body);
                        } catch (Exception ignored) {}
                    } else if (error.getMessage() != null) {
                        msg = error.getMessage();
                    }

                    if (tvEmpty != null) {
                        tvEmpty.setText(msg);
                        tvEmpty.setVisibility(View.VISIBLE);
                    }
                    if (recycler != null) recycler.setVisibility(View.GONE);
                    Log.e(TAG, "Volley error listing groups: " + msg, error);
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String,String> p = new HashMap<>();
                int idDoc = 0;
                try { if (objUser != null) idDoc = objUser.getId_docente(); } catch (Exception ignored) {}
                Log.d(TAG, "listarGrupos sending id_docente param: " + idDoc);
                if (idDoc > 0) {
                    p.put("id_docente", String.valueOf(idDoc));
                }
                return p;
            }
        };

        q.add(req);
    }

    /**
     * Helper: tries to retrieve keyName from obj as JSONArray, or parse it if string/object
     */
    private JSONArray optAsArray(JSONObject obj, String keyName) {
        try {
            if (!obj.has(keyName)) return null;
            Object v = obj.get(keyName);
            if (v instanceof JSONArray) return (JSONArray)v;
            if (v instanceof JSONObject) {
                JSONArray a = new JSONArray();
                a.put((JSONObject)v);
                return a;
            }
            if (v instanceof String) {
                String s = (String)v;
                // strip BOM if present
                if (s.startsWith("\uFEFF")) s = s.substring(1);
                // try parse as array
                try { return new JSONArray(s); } catch (Exception e) {}
                // try parse as object
                try { JSONObject tmp = new JSONObject(s); JSONArray a = new JSONArray(); a.put(tmp); return a; } catch (Exception e) {}
            }
        } catch (Exception e) {
            Log.w(TAG, "optAsArray failed for key " + keyName + ": " + e.getMessage());
        }
        return null;
    }


    private void filterLocalList(String q) {
        if (q == null) q = "";
        q = q.trim().toLowerCase();

        if (q.isEmpty()) {
            lista.clear();
            lista.addAll(listaCompleta);
        } else {
            ArrayList<MGrupo> filtrado = new ArrayList<>();
            for (MGrupo g : listaCompleta) {
                String a = (g.getAsignatura() == null ? "" : g.getAsignatura()).toLowerCase();
                String c = (g.getClave() == null ? "" : g.getClave()).toLowerCase();
                String ca = (g.getCarrera() == null ? "" : g.getCarrera()).toLowerCase();
                if (a.contains(q) || c.contains(q) || ca.contains(q)) {
                    filtrado.add(g);
                }
            }
            lista.clear();
            lista.addAll(filtrado);
        }

        // refresh adapter (safe)
        adapter = new AdapterGrupo(lista);
        if (recycler != null) {
            recycler.setAdapter(adapter);
            if (lista.isEmpty()) {
                if (tvEmpty != null) {
                    tvEmpty.setText("No se encontraron grupos");
                    tvEmpty.setVisibility(View.VISIBLE);
                }
                recycler.setVisibility(View.GONE);
            } else {
                if (tvEmpty != null) tvEmpty.setVisibility(View.GONE);
                recycler.setVisibility(View.VISIBLE);
            }
        }
    }
}
