package com.itsoeh.ppjason.menulateraldocente;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.android.volley.NetworkResponse;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;
import com.google.gson.Gson;
import com.itsoeh.ppjason.menulateraldocente.conexion.API;
import com.itsoeh.ppjason.menulateraldocente.conexion.VolleySingleton;
import com.itsoeh.ppjason.menulateraldocente.modelo.MDocente;
import com.itsoeh.ppjason.menulateraldocente.util.Dialogo;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class AddGrupoFragment extends Fragment {

    private static final String TAG = "AddGrupoFragment";

    private TextInputEditText inputClave, inputPeriodo, inputCarrera, inputAsignatura, inputIdDocente, inputEstado;
    private CardView btnAdd;
    private SwitchMaterial switchAssignMe;

    private MDocente currentUser;

    public AddGrupoFragment() { /* empty */ }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_add_grupo, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        inputClave = view.findViewById(R.id.input_clave);
        inputPeriodo = view.findViewById(R.id.input_periodo);
        inputCarrera = view.findViewById(R.id.input_carrera);
        inputAsignatura = view.findViewById(R.id.input_asignatura);
        inputIdDocente = view.findViewById(R.id.input_id_docente);
        inputEstado = view.findViewById(R.id.input_estado_grupo);
        btnAdd = view.findViewById(R.id.btn_add_group);
        switchAssignMe = view.findViewById(R.id.switch_assign_me);

        // Load current user from shared prefs (if present)
        loadCurrentUser();

        // default: if we have current user, assign to them and disable manual field
        if (currentUser != null) {
            if (inputIdDocente != null) inputIdDocente.setText(String.valueOf(currentUser.getId_docente()));
            if (switchAssignMe != null) {
                switchAssignMe.setChecked(true);
                inputIdDocente.setEnabled(false);
            }
        } else {
            // no user in prefs: switch stays unchecked and field editable
            if (switchAssignMe != null) {
                switchAssignMe.setChecked(false);
                if (inputIdDocente != null) inputIdDocente.setEnabled(true);
            }
        }

        // switch behavior: when checked -> assign to currentUser (disable manual editing)
        if (switchAssignMe != null) {
            switchAssignMe.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    // require current user
                    if (currentUser != null) {
                        if (inputIdDocente != null) {
                            inputIdDocente.setText(String.valueOf(currentUser.getId_docente()));
                            inputIdDocente.setEnabled(false);
                        }
                    } else {
                        // if no current user, revert and notify
                        switchAssignMe.setChecked(false);
                        Toast.makeText(requireContext(), "No se encontró usuario actual", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    // allow manual editing (clear to encourage user to type)
                    if (inputIdDocente != null) {
                        inputIdDocente.setEnabled(true);
                        inputIdDocente.setText("");
                    }
                }
            });
        }

        if (btnAdd != null) {
            btnAdd.setOnClickListener(v -> onAgregarClicked());
        } else {
            Log.w(TAG, "btn_add_group is null — check fragment_add_grupo.xml id");
        }
    }

    private void loadCurrentUser() {
        try {
            SharedPreferences prefs = requireActivity().getSharedPreferences("MisPreferencias", Context.MODE_PRIVATE);
            String json = prefs.getString("usuario", "");
            if (json != null && !json.isEmpty()) {
                Gson g = new Gson();
                currentUser = g.fromJson(json, MDocente.class);
            } else {
                currentUser = null;
            }
        } catch (Exception ex) {
            Log.w(TAG, "Error reading current user from prefs: " + ex.getMessage(), ex);
            currentUser = null;
        }
    }

    private void onAgregarClicked() {
        String clave = inputClave.getText() != null ? inputClave.getText().toString().trim() : "";
        String periodo = inputPeriodo.getText() != null ? inputPeriodo.getText().toString().trim() : "";
        String carrera = inputCarrera.getText() != null ? inputCarrera.getText().toString().trim() : "";
        String asignatura = inputAsignatura.getText() != null ? inputAsignatura.getText().toString().trim() : "";
        String idDocenteS = inputIdDocente.getText() != null ? inputIdDocente.getText().toString().trim() : "";
        String estadoS = inputEstado.getText() != null ? inputEstado.getText().toString().trim() : "";

        if (TextUtils.isEmpty(clave)) {
            if (inputClave != null) { inputClave.setError("Ingrese la clave"); inputClave.requestFocus(); }
            return;
        }
        if (TextUtils.isEmpty(asignatura)) {
            if (inputAsignatura != null) { inputAsignatura.setError("Ingrese la Asignatura"); inputAsignatura.requestFocus(); }
            return;
        }

        // determine id_docente to send (priority: if switch is checked use currentUser; else use manual number; else null)
        Integer idDocente = null;
        if (switchAssignMe != null && switchAssignMe.isChecked()) {
            if (currentUser != null) idDocente = currentUser.getId_docente();
            else {
                Toast.makeText(requireContext(), "No hay usuario actual para asignar", Toast.LENGTH_SHORT).show();
                return;
            }
        } else {
            // parse manual input; if <=0 treat as null (server will receive NULL)
            try {
                int tmp = Integer.parseInt(idDocenteS);
                if (tmp > 0) idDocente = tmp;
            } catch (Exception ignored) { idDocente = null; }
        }

        int estado = 1;
        try { estado = Integer.parseInt(estadoS); } catch (Exception ignored) {}

        Dialogo dlg = new Dialogo(requireContext());
        dlg.mostrarDialogoProgress("Por favor espere", "Guardando grupo...");

        String url = API.GUARDAR_GRUPO;
        Integer finalIdDocente = idDocente;
        int finalEstado = estado;

        StringRequest post = new StringRequest(Request.Method.POST, url,
                response -> {
                    try { dlg.cerrarDialogo(); } catch (Exception ignored) {}
                    Log.d(TAG, "Server raw response: " + response);

                    try {
                        JSONObject obj = new JSONObject(response);
                        boolean success = obj.optBoolean("success", false);
                        if (success) {
                            Bundle result = new Bundle();
                            result.putString("clave", clave);
                            result.putString("periodo", periodo);
                            result.putString("carrera", carrera);
                            result.putString("asignatura", asignatura);

                            if (obj.has("data")) {
                                JSONObject data = obj.optJSONObject("data");
                                if (data != null) {
                                    result.putInt("id_grupo", data.optInt("id_grupo", 0));
                                }
                            }

                            getParentFragmentManager().setFragmentResult("new_group", result);

                            // try to pop back safely
                            boolean popped = false;
                            try {
                                Navigation.findNavController(requireActivity(), R.id.navsecundario)
                                        .popBackStack(R.id.opcion3, false);
                                popped = true;
                            } catch (Exception ex) { Log.w(TAG, "popBackStack activity failed: " + ex.getMessage()); }

                            if (!popped) {
                                try { Navigation.findNavController(requireView()).popBackStack(R.id.opcion3, false); popped = true; }
                                catch (Exception ex) { Log.w(TAG, "popBackStack view failed: " + ex.getMessage()); }
                            }

                            if (!popped) {
                                try { getParentFragmentManager().popBackStack(); } catch (Exception ignored) {}
                            }

                            Toast.makeText(requireContext(), "Grupo guardado", Toast.LENGTH_SHORT).show();
                            clearInputs();
                        } else {
                            String msg = obj.optString("error", obj.optString("message", ""));
                            if (msg == null || msg.isEmpty()) msg = obj.toString();
                            // Detect FK SQL error and show user-friendly message
                            if (msg.contains("SQLSTATE[23000]") || msg.contains("1452") || msg.toLowerCase().contains("foreign key")) {
                                Toast.makeText(requireContext(), "Error: id_docente no existe o infringe la clave foránea. Use un id válido o asigne al docente actual.", Toast.LENGTH_LONG).show();
                            } else {
                                Toast.makeText(requireContext(), "Error servidor: " + msg, Toast.LENGTH_LONG).show();
                            }
                            Log.e(TAG, "Server error saving group: " + msg);
                        }
                    } catch (Exception ex) {
                        Log.e(TAG, "Parse error for response: " + ex.getMessage(), ex);
                        String toastMsg = "Respuesta inesperada del servidor: " + (response == null ? "null" : response);
                        Toast.makeText(requireContext(), toastMsg, Toast.LENGTH_LONG).show();
                    }
                },
                error -> {
                    try { dlg.cerrarDialogo(); } catch (Exception ignored) {}
                    NetworkResponse nr = error.networkResponse;
                    if (nr != null && nr.data != null && nr.data.length > 0) {
                        try {
                            String body = new String(nr.data);
                            Log.e(TAG, "Volley network response body: " + body);
                            // If body contains SQL / FK error, show friendly message
                            if (body.contains("SQLSTATE[23000]") || body.contains("1452") || body.toLowerCase().contains("foreign key")) {
                                Toast.makeText(requireContext(), "Error del servidor: id_docente inválido (clave foránea). Compruebe el id o asigne al docente actual.", Toast.LENGTH_LONG).show();
                                return;
                            }
                            Toast.makeText(requireContext(), "Error de red/server: " + body, Toast.LENGTH_LONG).show();
                            return;
                        } catch (Exception ex) {
                            Log.e(TAG, "Failed reading error body: " + ex.getMessage(), ex);
                        }
                    }
                    String m = error.getMessage() != null ? error.getMessage() : "Compruebe su conexión";
                    Log.e(TAG, "Volley error: " + m, error);
                    Toast.makeText(requireContext(), "Error de red: " + m, Toast.LENGTH_LONG).show();
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String,String> p = new HashMap<>();
                p.put("clave", clave);
                p.put("periodo", periodo);
                p.put("carrera", carrera);
                p.put("asignatura", asignatura);
                // send id_docente only if provided (not null)
                if (finalIdDocente != null && finalIdDocente > 0) {
                    p.put("id_docente", String.valueOf(finalIdDocente));
                }
                // always send estado (server will use default if missing but we include for clarity)
                p.put("estado", String.valueOf(finalEstado));
                return p;
            }
        };

        RequestQueue queue = VolleySingleton.getInstance(requireContext()).getRequestQueue();
        queue.add(post);
    }

    private void clearInputs() {
        if (inputClave != null) inputClave.setText("");
        if (inputPeriodo != null) inputPeriodo.setText("");
        if (inputCarrera != null) inputCarrera.setText("");
        if (inputAsignatura != null) inputAsignatura.setText("");
        if (switchAssignMe != null) switchAssignMe.setChecked(false);
        if (inputIdDocente != null) { inputIdDocente.setText(""); inputIdDocente.setEnabled(true); }
        if (inputEstado != null) inputEstado.setText("");
    }
}
