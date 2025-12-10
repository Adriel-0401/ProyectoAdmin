package com.itsoeh.ppjason.menulateraldocente;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import androidx.navigation.fragment.NavHostFragment;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.itsoeh.ppjason.menulateraldocente.conexion.API;
import com.itsoeh.ppjason.menulateraldocente.conexion.VolleySingleton;
import com.itsoeh.ppjason.menulateraldocente.util.Dialogo;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class GrupoProfileFragment extends Fragment {

    private static final String TAG = "GrupoProfileFragment";

    private int idGrupo = 0;
    private String mode = "view"; // "view" or "edit"

    private EditText etAsignatura, etCarrera, etClave, etPeriodo, etHorario;
    private TextView tvIdGrupo, tvInscripciones;
    private Button btnVerInscripciones, btnEditar;

    public GrupoProfileFragment() { /* required empty ctor */ }

    public static GrupoProfileFragment newInstance(int id_grupo, String mode, Bundle extras) {
        GrupoProfileFragment f = new GrupoProfileFragment();
        Bundle b = new Bundle();
        b.putInt("id_grupo", id_grupo);
        if (mode != null) b.putString("mode", mode);
        if (extras != null) b.putAll(extras);
        f.setArguments(b);
        return f;
    }

    public static GrupoProfileFragment newInstance(int id_grupo, String mode) {
        return newInstance(id_grupo, mode, null);
    }

    public static GrupoProfileFragment newInstance(String id_grupo, String mode) {
        int id = 0;
        try { id = Integer.parseInt(id_grupo); } catch (Exception ignored) {}
        return newInstance(id, mode, null);
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Bundle b = getArguments();
        if (b != null) {
            idGrupo = b.getInt("id_grupo", idGrupo);
            mode = b.getString("mode", mode);
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_grupo_profile, container, false);
    }

    private void setFieldsEditable(boolean editable) {
        etAsignatura.setEnabled(editable);
        etCarrera.setEnabled(editable);
        etClave.setEnabled(editable);
        etPeriodo.setEnabled(editable);
        etHorario.setEnabled(editable);

        etAsignatura.setFocusable(editable);
        etCarrera.setFocusable(editable);
        etClave.setFocusable(editable);
        etPeriodo.setFocusable(editable);
        etHorario.setFocusable(editable);

        etAsignatura.setFocusableInTouchMode(editable);
        etCarrera.setFocusableInTouchMode(editable);
        etClave.setFocusableInTouchMode(editable);
        etPeriodo.setFocusableInTouchMode(editable);
        etHorario.setFocusableInTouchMode(editable);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        etAsignatura = view.findViewById(R.id.et_asignatura);
        etCarrera = view.findViewById(R.id.et_carrera);
        etClave = view.findViewById(R.id.et_clave);
        etPeriodo = view.findViewById(R.id.et_periodo);
        etHorario = view.findViewById(R.id.et_horario);
        tvIdGrupo = view.findViewById(R.id.tv_id_grupo);
        tvInscripciones = view.findViewById(R.id.tv_inscripciones);

        btnVerInscripciones = view.findViewById(R.id.btn_ver_inscripciones);
        btnEditar = view.findViewById(R.id.btn_editar_grupo);

        Bundle b = getArguments();
        if (b != null) {
            etAsignatura.setText(b.getString("asignatura", ""));
            etCarrera.setText(b.getString("carrera", ""));
            etClave.setText(b.getString("clave", ""));
            etPeriodo.setText(b.getString("periodo", ""));
            etHorario.setText(b.getString("horario", ""));
            idGrupo = b.getInt("id_grupo", idGrupo);
            tvIdGrupo.setText(String.valueOf(idGrupo));
            tvInscripciones.setText(String.valueOf(b.getInt("inscripciones", 0)));
            mode = b.getString("mode", mode);
        }

        if ("edit".equalsIgnoreCase(mode)) {
            setFieldsEditable(true);
            btnEditar.setText("Guardar");
        } else {
            setFieldsEditable(false);
            btnEditar.setText("Editar");
        }

        btnEditar.setOnClickListener(v -> {
            if (!"edit".equalsIgnoreCase(mode)) {
                mode = "edit";
                setFieldsEditable(true);
                btnEditar.setText("Guardar");
                etClave.requestFocus();
                Toast.makeText(requireContext(), "Edite los campos y presione Guardar", Toast.LENGTH_SHORT).show();
                return;
            }
            btnEditar.setEnabled(false);
            guardarCambios();
        });

        // navigation to inscripciones (robust)
        if (btnVerInscripciones != null) {
            btnVerInscripciones.setOnClickListener(v -> {
                if (!isAdded()) {
                    Log.w(TAG, "Fragment not attached; cannot navigate to inscripciones.");
                    Toast.makeText(requireContext(), "Error interno: fragment no está adjunto.", Toast.LENGTH_LONG).show();
                    return;
                }

                Bundle args = new Bundle();
                args.putInt("id_grupo", idGrupo);
                args.putString("clave", etClave.getText() != null ? etClave.getText().toString() : "");

                // Preferred: NavHostFragment controller from this fragment
                try {
                    NavHostFragment.findNavController(GrupoProfileFragment.this)
                            .navigate(R.id.action_grupoProfileFragment_to_inscripcionesFragment, args);
                    Log.d(TAG, "Navigated to inscripciones via NavHostFragment action.");
                    return;
                } catch (Exception ex) {
                    Log.w(TAG, "NavHostFragment action failed: " + ex.getMessage(), ex);
                }

                // Try navigating by destination id (if action not present)
                try {
                    NavHostFragment.findNavController(GrupoProfileFragment.this)
                            .navigate(R.id.inscripcionesFragment, args);
                    Log.d(TAG, "Navigated to inscripciones via destination id.");
                    return;
                } catch (Exception ex) {
                    Log.w(TAG, "NavHostFragment destination navigation failed: " + ex.getMessage(), ex);
                }

                // Fallback: explicit fragment transaction into a known container
                try {
                    int containerId = findAvailableContainerId();
                    if (containerId == -1) {
                        String msg = "No se encontró contenedor de fragments para mostrar Inscripciones. Verifica el id del NavHost.";
                        Log.e(TAG, msg);
                        Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show();
                        return;
                    }

                    InscripcionesFragment frag = InscripcionesFragment.newInstance(idGrupo);
                    FragmentTransaction ft = getParentFragmentManager().beginTransaction();
                    ft.replace(containerId, frag);
                    ft.addToBackStack(null);
                    ft.commitAllowingStateLoss();
                    Log.d(TAG, "Fallback transaction: replaced container with InscripcionesFragment");
                    return;
                } catch (Exception ex) {
                    Log.e(TAG, "Fallback fragment transaction failed: " + ex.getMessage(), ex);
                    Toast.makeText(requireContext(), "No se pudo abrir Inscripciones: " + ex.getMessage(), Toast.LENGTH_LONG).show();
                }
            });
        } else {
            Log.w(TAG, "btnVerInscripciones is null — check fragment layout (id btn_ver_inscripciones).");
        }
    }

    private int findAvailableContainerId() {
        if (getActivity() == null) return -1;
        int[] candidates = new int[] {
                R.id.navsecundario,
                android.R.id.content
        };
        for (int id : candidates) {
            try {
                if (getActivity().findViewById(id) != null) {
                    Log.d(TAG, "Found container id: " + id);
                    return id;
                }
            } catch (Exception ignored) {}
        }
        return -1;
    }

    private void guardarCambios() {
        String clave = etClave.getText() != null ? etClave.getText().toString().trim() : "";
        String periodo = etPeriodo.getText() != null ? etPeriodo.getText().toString().trim() : "";
        String carrera = etCarrera.getText() != null ? etCarrera.getText().toString().trim() : "";
        String asignatura = etAsignatura.getText() != null ? etAsignatura.getText().toString().trim() : "";
        String horario = etHorario.getText() != null ? etHorario.getText().toString().trim() : "";

        if (TextUtils.isEmpty(clave)) {
            etClave.setError("Clave requerida");
            etClave.requestFocus();
            btnEditar.setEnabled(true);
            return;
        }
        if (TextUtils.isEmpty(asignatura)) {
            etAsignatura.setError("Asignatura requerida");
            etAsignatura.requestFocus();
            btnEditar.setEnabled(true);
            return;
        }

        Dialogo dlg = new Dialogo(requireContext());
        dlg.mostrarDialogoProgress("Por favor espere", "Guardando grupo...");

        RequestQueue q = VolleySingleton.getInstance(requireContext()).getRequestQueue();
        String url = API.ACTUALIZAR_GRUPO;

        StringRequest post = new StringRequest(Request.Method.POST, url,
                response -> {
                    dlg.cerrarDialogo();
                    btnEditar.setEnabled(true);
                    try {
                        JSONObject obj = new JSONObject(response);
                        if (obj.optBoolean("success", false)) {
                            setFieldsEditable(false);
                            mode = "view";
                            btnEditar.setText("Editar");
                            Toast.makeText(requireContext(), "Grupo actualizado correctamente.", Toast.LENGTH_SHORT).show();
                            Bundle result = new Bundle();
                            result.putInt("id_grupo_actualizado", idGrupo);
                            getParentFragmentManager().setFragmentResult("grupo_actualizado", result);
                            return;
                        }

                        if (obj.optBoolean("error", false)) {
                            String msg = obj.optString("message", obj.optString("msg", "Error al actualizar"));
                            Toast.makeText(requireContext(), "Servidor: " + msg, Toast.LENGTH_LONG).show();
                            return;
                        }

                        if (obj.has("data") || obj.has("msg")) {
                            setFieldsEditable(false);
                            mode = "view";
                            btnEditar.setText("Editar");
                            Toast.makeText(requireContext(), "Actualizado (respuesta no estándar).", Toast.LENGTH_SHORT).show();
                            Bundle result = new Bundle();
                            result.putInt("id_grupo_actualizado", idGrupo);
                            getParentFragmentManager().setFragmentResult("grupo_actualizado", result);
                            return;
                        }

                        Toast.makeText(requireContext(), "Respuesta desconocida del servidor.", Toast.LENGTH_LONG).show();
                    } catch (Exception ex) {
                        Log.e(TAG, "Error parsing server response", ex);
                        Toast.makeText(requireContext(), "Error parseando respuesta del servidor.", Toast.LENGTH_LONG).show();
                    }
                },
                error -> {
                    dlg.cerrarDialogo();
                    btnEditar.setEnabled(true);
                    String msg = error.getMessage() != null ? error.getMessage() : "Compruebe su conexión";
                    Log.e(TAG, "Network error updating grupo: " + msg, error);
                    Toast.makeText(requireContext(), "Error de red: " + msg, Toast.LENGTH_LONG).show();
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String,String> p = new HashMap<>();
                p.put("identificador", String.valueOf(idGrupo));
                p.put("id_grupo", String.valueOf(idGrupo));
                p.put("clave", clave);
                p.put("periodo", periodo);
                p.put("carrera", carrera);
                p.put("asignatura", asignatura);
                p.put("horario", horario);
                p.put("by", "id");
                return p;
            }
        };

        q.add(post);
    }
}
