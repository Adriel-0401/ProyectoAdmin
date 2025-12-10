package com.itsoeh.ppjason.menulateraldocente;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.navigation.Navigation;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.itsoeh.ppjason.menulateraldocente.adapter.DocenteAdapter;
import com.itsoeh.ppjason.menulateraldocente.conexion.API;
import com.itsoeh.ppjason.menulateraldocente.conexion.VolleySingleton;
import com.itsoeh.ppjason.menulateraldocente.modelo.MDocente;
import com.itsoeh.ppjason.menulateraldocente.util.Dialogo;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class Opcion4 extends Fragment {

    private RecyclerView recycler;
    private DocenteAdapter adapter;
    private EditText searchInput;
    private FloatingActionButton fab;

    private androidx.swiperefreshlayout.widget.SwipeRefreshLayout swipeRefresh;
    private ProgressBar progressLoading;
    private TextView tvEmpty;

    public Opcion4() { /* empty constructor */ }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_opcion4, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);

        recycler = view.findViewById(R.id.recycler_students); // kept same id in layout
        searchInput = view.findViewById(R.id.search_input);
        fab = view.findViewById(R.id.fab_add_docente);

        swipeRefresh = view.findViewById(R.id.swipe_refresh);
        progressLoading = view.findViewById(R.id.progress_loading);
        tvEmpty = view.findViewById(R.id.tv_empty);

        // Adapter: expects a DocenteAdapter with a click listener that returns MDocente
        adapter = new DocenteAdapter(docente -> {
            // On item click: open docente profile
            int idDoc = 0;
            try { idDoc = docente.getId_docente(); } catch (Exception ignored) {}

            String numero = docente.getNumero();
            String nombre = docente.getNombre();
            String app = docente.getApp();
            String apm = docente.getApm();
            String correo = docente.getCorreo();
            String pw = ""; // password is not usually returned by API
            int estado = docente.getEstado();
            int genero = docente.getGenero();


            try {
                // create profile fragment (you must have DocenteProfileFragment.newInstance that matches params)
                // collect grado (make sure this variable is defined below when parsing JSON)
                int grado = 0;
                try { grado = docente.getGrado(); } catch (Exception ignored) { grado = 0; }

                DocenteProfileFragment frag = DocenteProfileFragment.newInstance(
                        idDoc,
                        numero,
                        nombre,
                        app,
                        apm,
                        correo,
                        pw,
                        estado,
                        genero,
                        grado   // <-- new arg
                );


                getParentFragmentManager()
                        .beginTransaction()
                        .replace(R.id.menu_contenedor_interno, frag)
                        .addToBackStack(null)
                        .commit();
            } catch (Exception ex) {
                Toast.makeText(requireContext(), "Abrir perfil: " + (nombre.isEmpty() ? numero : nombre), Toast.LENGTH_SHORT).show();
            }
        });

        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        recycler.setAdapter(adapter);

        // Search wiring (adapter must implement Filterable)
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override
            public void afterTextChanged(Editable s) {
                if (adapter != null) adapter.getFilter().filter(s.toString());
            }
        });

        // Listen for new docente results (sent by AddDocenteFragment with key "new_docente")
        getParentFragmentManager().setFragmentResultListener("new_docente", this, (requestKey, bundle) -> {
            if (bundle != null) {
                MDocente d = new MDocente();
                // attempt to get server-provided id
                try { d.setId_docente(bundle.getInt("id_docente", 0)); } catch (Exception ignored) {}
                try { d.setNumero(bundle.getString("numero", "")); } catch (Exception ignored) {}
                try { d.setNombre(bundle.getString("nombre", "")); } catch (Exception ignored) {}
                try { d.setCorreo(bundle.getString("correo", "")); } catch (Exception ignored) {}
                // estado/genero optional
                try { d.setEstado(bundle.getInt("estado", 1)); } catch (Exception ignored) {}
                try { d.setGenero(bundle.getInt("genero", 1)); } catch (Exception ignored) {}

                adapter.addDocente(d);
                recycler.smoothScrollToPosition(adapter.getItemCount() - 1);
            }
        });

        // FAB action: open AddDocenteFragment (try nav action, fallback to fragment transaction)
        fab.setOnClickListener(v -> {
            try {
                // replace with your nav action id if present
                Navigation.findNavController(v).navigate(R.id.action_opcion4_to_addDocenteFragment);
                return;
            } catch (Exception ignored) { }

            AddDocenteFragment f = new AddDocenteFragment();
            getParentFragmentManager()
                    .beginTransaction()
                    .replace(R.id.menu_contenedor_interno, f)
                    .addToBackStack(null)
                    .commit();
        });

        // wire swipe-to-refresh
        swipeRefresh.setOnRefreshListener(this::loadDocentesFromServer);

        // initial UI state & load
        progressLoading.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);
        recycler.setVisibility(View.GONE);
        loadDocentesFromServer();
    }

    private void loadDocentesFromServer() {
        // show progress unless swipe is active
        if (!swipeRefresh.isRefreshing()) progressLoading.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);
        recycler.setVisibility(View.GONE);

        Dialogo dlg = new Dialogo(requireContext()); // renamed from `d` to `dlg`

        String url = API.LISTAR_DOCENTES;
        RequestQueue q = VolleySingleton.getInstance(requireContext()).getRequestQueue();
        StringRequest req = new StringRequest(Request.Method.GET, url,
                response -> {
                    if (swipeRefresh.isRefreshing()) swipeRefresh.setRefreshing(false);
                    progressLoading.setVisibility(View.GONE);
                    try { dlg.cerrarDialogo(); } catch (Exception ignored) {}

                    try {
                        JSONObject obj = new JSONObject(response);
                        boolean ok = obj.optBoolean("success", false);
                        if (!ok) {
                            tvEmpty.setText("No se pudo obtener la lista de docentes");
                            tvEmpty.setVisibility(View.VISIBLE);
                            recycler.setVisibility(View.GONE);
                            return;
                        }
                        JSONArray arr = obj.optJSONArray("data");
                        List<MDocente> lista = new ArrayList<>();
                        if (arr != null) {
                            for (int i = 0; i < arr.length(); i++) {
                                JSONObject r = arr.getJSONObject(i);
                                MDocente docente = new MDocente(); // renamed variable (no collision)
                                try { docente.setId_docente(r.optInt("id_docente", 0)); } catch (Exception ignored) {}
                                try { docente.setNumero(r.optString("numero", "")); } catch (Exception ignored) {}
                                try { docente.setNombre(r.optString("nombre", "")); } catch (Exception ignored) {}
                                try { docente.setApp(r.optString("app", "")); } catch (Exception ignored) {}
                                try { docente.setApm(r.optString("apm", "")); } catch (Exception ignored) {}
                                try { docente.setCorreo(r.optString("correo", "")); } catch (Exception ignored) {}
                                try { docente.setEstado(r.optInt("estado", 0)); } catch (Exception ignored) {}
                                try { docente.setGenero(r.optInt("genero", 0)); } catch (Exception ignored) {}
                                try { docente.setGrado(r.optInt("grado", 0)); } catch (Exception ignored) {}
                                lista.add(docente);
                            }
                        }

                        if (lista.isEmpty()) {
                            tvEmpty.setText("No se encontraron docentes");
                            tvEmpty.setVisibility(View.VISIBLE);
                            recycler.setVisibility(View.GONE);
                        } else {
                            adapter.setDocentes(lista);
                            recycler.setVisibility(View.VISIBLE);
                            tvEmpty.setVisibility(View.GONE);
                        }

                    } catch (Exception ex) {
                        tvEmpty.setText("Error al parsear datos");
                        tvEmpty.setVisibility(View.VISIBLE);
                        recycler.setVisibility(View.GONE);
                    }
                },
                error -> {
                    if (swipeRefresh.isRefreshing()) swipeRefresh.setRefreshing(false);
                    progressLoading.setVisibility(View.GONE);
                    try { dlg.cerrarDialogo(); } catch (Exception ignored) {}
                    tvEmpty.setText("Error de red: " + (error.getMessage() != null ? error.getMessage() : "compruebe su conexión"));
                    tvEmpty.setVisibility(View.VISIBLE);
                    recycler.setVisibility(View.GONE);
                });
        q.add(req);
    }

}
