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

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.itsoeh.ppjason.menulateraldocente.adapter.StudentAdapter;
import com.itsoeh.ppjason.menulateraldocente.conexion.API;
import com.itsoeh.ppjason.menulateraldocente.conexion.VolleySingleton;
import com.itsoeh.ppjason.menulateraldocente.modelo.MEstudiante;
import com.itsoeh.ppjason.menulateraldocente.util.Dialogo;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class Opcion2 extends Fragment {

    private RecyclerView recycler;
    private StudentAdapter adapter;
    private EditText searchInput;
    private FloatingActionButton fab;

    private androidx.swiperefreshlayout.widget.SwipeRefreshLayout swipeRefresh;
    private ProgressBar progressLoading;
    private TextView tvEmpty;

    public Opcion2() { /* empty constructor */ }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_opcion2, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);

        recycler = view.findViewById(R.id.recycler_students);
        searchInput = view.findViewById(R.id.search_input);
        fab = view.findViewById(R.id.fab_add_student);

        swipeRefresh = view.findViewById(R.id.swipe_refresh);
        progressLoading = view.findViewById(R.id.progress_loading);
        tvEmpty = view.findViewById(R.id.tv_empty);

        adapter = new StudentAdapter(estudiante -> {
            // On item click: open a student profile fragment (adapt to your own fragment)
            int idEst = 0;
            try { idEst = estudiante.getId_estudiante(); } catch (Exception ignored) {}

            int matricula = 0;
            try { matricula = estudiante.getMatricula(); } catch (Exception ignored) {}

            String nombre = "";
            try { nombre = estudiante.getNombre(); } catch (Exception ignored) {}

            String app = "";
            try { app = estudiante.getApp(); } catch (Exception ignored) {}

            String apm = "";
            try { apm = estudiante.getApm(); } catch (Exception ignored) {}

            String correo = "";
            try { correo = estudiante.getCorreo(); } catch (Exception ignored) {}

            String pass = ""; // not provided by API typically
            int estado = 1;
            try { estado = estudiante.getEstado(); } catch (Exception ignored) {}
            int genero = 1;
            try { genero = estudiante.getGenero(); } catch (Exception ignored) {}

            try {
                // NOTE: param order: id, matricula, nombre, app, apm, carrera, correo, pass, estado, genero
                StudentProfileFragment frag = StudentProfileFragment.newInstance(
                        idEst,
                        matricula,
                        nombre,
                        app,
                        apm,
                        correo,
                        pass,
                        estado,
                        genero
                );
                getParentFragmentManager()
                        .beginTransaction()
                        .replace(R.id.menu_contenedor_interno, frag)
                        .addToBackStack(null)
                        .commit();
            } catch (Exception ex) {
                Toast.makeText(requireContext(), "Abrir perfil: " + (nombre.isEmpty() ? String.valueOf(matricula) : nombre), Toast.LENGTH_SHORT).show();
            }

        });

        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        recycler.setAdapter(adapter);

        // Search wiring
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                if (adapter != null) adapter.getFilter().filter(s.toString());
            }
        });


        // Listen for new student results from AddStudentFragment
        getParentFragmentManager().setFragmentResultListener("new_student", this, (requestKey, bundle) -> {
            if (bundle != null) {
                // matricula may be sent as int or String; handle both
                int matricula = 0;
                try {
                    matricula = bundle.getInt("matricula", 0);
                } catch (Exception ignored) {
                    try {
                        String mS = bundle.getString("matricula", "0");
                        matricula = Integer.parseInt(mS);
                    } catch (Exception ignored2) { matricula = 0; }
                }

                String nombre = bundle.getString("nombre", "");
                String carrera = bundle.getString("carrera", "");
                String correo = bundle.getString("correo", "");

                MEstudiante e = new MEstudiante();
                try { e.setMatricula(matricula); } catch (Exception ignored) {}
                try { e.setNombre(nombre); } catch (Exception ignored) {}
                try { e.setCorreo(correo); } catch (Exception ignored) {}

                adapter.addStudent(e);
                recycler.smoothScrollToPosition(adapter.getItemCount() - 1);
            }
        });

        // FAB action: open AddStudentFragment (navigation if available)
        fab.setOnClickListener(v -> {
            try {
                androidx.navigation.Navigation.findNavController(v).navigate(R.id.action_opcion2_to_addStudentFragment);
                return;
            } catch (Exception ignored) { }

            AddStudentFragment f = new AddStudentFragment();
            getParentFragmentManager()
                    .beginTransaction()
                    .replace(R.id.menu_contenedor_interno, f)
                    .addToBackStack(null)
                    .commit();
        });

        // wire swipe-to-refresh
        swipeRefresh.setOnRefreshListener(() -> loadStudentsFromServer());

        // initial UI state & load
        progressLoading.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);
        recycler.setVisibility(View.GONE);
        loadStudentsFromServer();
    }

    private void loadStudentsFromServer() {
        // show progress unless swipe is active
        if (!swipeRefresh.isRefreshing()) progressLoading.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);
        recycler.setVisibility(View.GONE);

        // optional: show dialog helper (keeps behavior consistent with other screens)
        Dialogo d = new Dialogo(requireContext());
        // d.mostrarDialogoProgress("Por favor espere", "Cargando estudiantes"); // optional; we use progress bar

        String url = API.LISTAR_ESTUDIANTES;
        RequestQueue q = VolleySingleton.getInstance(requireContext()).getRequestQueue();
        StringRequest req = new StringRequest(Request.Method.GET, url,
                response -> {
                    if (swipeRefresh.isRefreshing()) swipeRefresh.setRefreshing(false);
                    progressLoading.setVisibility(View.GONE);
                    // if you used Dialogo, close it:
                    try { d.cerrarDialogo(); } catch (Exception ignored) {}

                    try {
                        JSONObject obj = new JSONObject(response);
                        boolean ok = obj.optBoolean("success", false);
                        if (!ok) {
                            tvEmpty.setText("No se pudo obtener la lista");
                            tvEmpty.setVisibility(View.VISIBLE);
                            recycler.setVisibility(View.GONE);
                            return;
                        }
                        JSONArray arr = obj.optJSONArray("data");
                        List<MEstudiante> lista = new ArrayList<>();
                        if (arr != null) {
                            for (int i = 0; i < arr.length(); i++) {
                                JSONObject r = arr.getJSONObject(i);
                                MEstudiante e = new MEstudiante();
                                try { e.setId_estudiante(r.optInt("id_estudiante", 0)); } catch (Exception ignored) {}
                                // handle matricula coming as number or string
                                try {
                                    e.setMatricula(r.optInt("matricula", 0));
                                } catch (Exception exMat) {
                                    try {
                                        String mS = r.optString("matricula", "0");
                                        e.setMatricula(Integer.parseInt(mS));
                                    } catch (Exception ignore) { e.setMatricula(0); }
                                }
                                try { e.setNombre(r.optString("nombre", "")); } catch (Exception ignored) {}
                                try { e.setApp(r.optString("app", "")); } catch (Exception ignored) {}
                                try { e.setApm(r.optString("apm", "")); } catch (Exception ignored) {}
                                try { e.setCorreo(r.optString("correo", "")); } catch (Exception ignored) {}
                                try { e.setEstado(r.optInt("estado", 0)); } catch (Exception ignored) {}
                                try { e.setGenero(r.optInt("genero", 0)); } catch (Exception ignored) {}
                                lista.add(e);
                            }
                        }

                        if (lista.isEmpty()) {
                            tvEmpty.setText("No se encontraron estudiantes");
                            tvEmpty.setVisibility(View.VISIBLE);
                            recycler.setVisibility(View.GONE);
                        } else {
                            adapter.setStudents(lista);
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
                    try { d.cerrarDialogo(); } catch (Exception ignored) {}
                    tvEmpty.setText("Error de red: " + (error.getMessage() != null ? error.getMessage() : "compruebe su conexión"));
                    tvEmpty.setVisibility(View.VISIBLE);
                    recycler.setVisibility(View.GONE);
                });
        q.add(req);
    }
}
