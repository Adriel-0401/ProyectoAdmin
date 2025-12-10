package com.itsoeh.ppjason.menulateraldocente;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.google.android.material.textfield.TextInputEditText;
import com.itsoeh.ppjason.menulateraldocente.conexion.API;
import com.itsoeh.ppjason.menulateraldocente.conexion.VolleySingleton;
import com.itsoeh.ppjason.menulateraldocente.util.Dialogo;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class AddStudentFragment extends Fragment {

    private TextInputEditText inputId, inputMatricula, inputNombre, inputApp, inputApm, inputCorreo, inputPassword, inputEstado, inputGenero;
    private CardView btnAdd;

    public AddStudentFragment() { /* empty */ }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_add_student, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        inputId = view.findViewById(R.id.input_id_estudiante);
        inputMatricula = view.findViewById(R.id.input_matricula);
        inputNombre = view.findViewById(R.id.input_nombre);
        inputApp = view.findViewById(R.id.input_app);
        inputApm = view.findViewById(R.id.input_apm);
        inputCorreo = view.findViewById(R.id.input_correo);
        inputPassword = view.findViewById(R.id.input_password);
        inputEstado = view.findViewById(R.id.input_estado);
        inputGenero = view.findViewById(R.id.input_genero);
        btnAdd = view.findViewById(R.id.btn_add_student);

        btnAdd.setOnClickListener(v -> onAgregarClicked());
    }

    private void onAgregarClicked() {
        String matricula = inputMatricula.getText() != null ? inputMatricula.getText().toString().trim() : "";
        String nombre = inputNombre.getText() != null ? inputNombre.getText().toString().trim() : "";
        String app = inputApp.getText() != null ? inputApp.getText().toString().trim() : "";
        String apm = inputApm.getText() != null ? inputApm.getText().toString().trim() : "";
        String correo = inputCorreo.getText() != null ? inputCorreo.getText().toString().trim() : "";
        String password = inputPassword.getText() != null ? inputPassword.getText().toString() : "";
        String estadoS = inputEstado.getText() != null ? inputEstado.getText().toString().trim() : "";
        String generoS = inputGenero.getText() != null ? inputGenero.getText().toString().trim() : "";

        // Basic validation
        if (TextUtils.isEmpty(nombre)) {
            inputNombre.setError("Ingrese el nombre");
            inputNombre.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(correo)) {
            inputCorreo.setError("Ingrese el correo");
            inputCorreo.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(password) || password.length() < 6) {
            inputPassword.setError("La contraseña debe tener al menos 6 caracteres");
            inputPassword.requestFocus();
            return;
        }

        // Optional: default values
        int estado = 1;
        int genero = 1;
        try { estado = Integer.parseInt(estadoS); } catch (Exception ignored) {}
        try { genero = Integer.parseInt(generoS); } catch (Exception ignored) {}

        // Show progress dialog
        Dialogo dlg = new Dialogo(requireContext());
        dlg.mostrarDialogoProgress("Por favor espere", "Guardando estudiante...");

        // Prepare POST
        String url = API.GUARDAR_ESTUDIANTE; // uses ApiAdmin.php?api=guardarEstudiante
        int finalEstado = estado;
        int finalGenero = genero;
        StringRequest post = new StringRequest(Request.Method.POST, url,
                response -> {
                    dlg.cerrarDialogo();
                    try {
                        JSONObject obj = new JSONObject(response);
                        boolean success = obj.optBoolean("success", false);
                        if (success) {
                            // send result back to caller (Opcion2)
                            Bundle result = new Bundle();
                            result.putString("matricula", matricula);
                            result.putString("nombre", nombre);
                            result.putString("correo", correo);

                            if (obj.has("data")) {
                                JSONObject data = obj.optJSONObject("data");
                                if (data != null) {
                                    result.putInt("id_estudiante", data.optInt("id_estudiante", 0));
                                    result.putInt("matricula_int", data.optInt("matricula", 0));
                                }
                            }

                            getParentFragmentManager().setFragmentResult("new_student", result);

                            // navigate back specifically to Opcion2Fragment (do NOT go to login)
                            try {
                                // Replace 'R.id.nav_host_fragment' with your nav host id if different.
                                // Replace 'R.id.opcion2Fragment' with the exact id of Opcion2 in your nav_graph.
                                Navigation.findNavController(requireActivity(), R.id.navsecundario)
                                        .popBackStack(R.id.opcion2, false);
                            } catch (Exception ex) {
                                // fallback: attempt normal popBackStack on current view
                                try {
                                    Navigation.findNavController(requireView()).popBackStack(R.id.opcion2, false);
                                } catch (Exception ex2) {
                                    // final fallback: fragment manager pop (may not return to Opcion2)
                                    getParentFragmentManager().popBackStack();
                                }
                            }

                            Toast.makeText(requireContext(), "Estudiante guardado", Toast.LENGTH_SHORT).show();

                            // Optionally clear fields
                            clearInputs();

                        } else {
                            String msg = obj.optString("error", obj.optString("message", "No se pudo guardar"));
                            Toast.makeText(requireContext(), "Error servidor: " + msg, Toast.LENGTH_LONG).show();
                        }
                    } catch (Exception ex) {
                        Toast.makeText(requireContext(), "Respuesta inesperada del servidor", Toast.LENGTH_LONG).show();
                    }
                },
                error -> {
                    dlg.cerrarDialogo();
                    String m = error.getMessage() != null ? error.getMessage() : "Compruebe su conexión";
                    Toast.makeText(requireContext(), "Error de red: " + m, Toast.LENGTH_LONG).show();
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String,String> p = new HashMap<>();
                // Send the fields expected by ApiAdmin::guardarEstudiante
                p.put("matricula", matricula);
                p.put("nombre", nombre);
                p.put("app", app);
                p.put("apm", apm);
                p.put("correo", correo);
                p.put("pass", password);
                // Optionally include estado/genero if your server supports them for creation
                p.put("estado", String.valueOf(finalEstado));
                p.put("genero", String.valueOf(finalGenero));
                return p;
            }
        };

        // Use your VolleySingleton instance to queue the request
        RequestQueue queue = VolleySingleton.getInstance(requireContext()).getRequestQueue();
        queue.add(post);
    }

    private void clearInputs() {
        if (inputId != null) inputId.setText("");
        if (inputMatricula != null) inputMatricula.setText("");
        if (inputNombre != null) inputNombre.setText("");
        if (inputApp != null) inputApp.setText("");
        if (inputApm != null) inputApm.setText("");
        if (inputCorreo != null) inputCorreo.setText("");
        if (inputPassword != null) inputPassword.setText("");
        if (inputEstado != null) inputEstado.setText("");
        if (inputGenero != null) inputGenero.setText("");
    }
}
