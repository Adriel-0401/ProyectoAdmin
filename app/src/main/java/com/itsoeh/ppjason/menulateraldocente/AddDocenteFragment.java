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
import com.android.volley.toolbox.StringRequest;
import com.android.volley.RequestQueue;
import com.google.android.material.textfield.TextInputEditText;
import com.itsoeh.ppjason.menulateraldocente.conexion.API;
import com.itsoeh.ppjason.menulateraldocente.conexion.VolleySingleton;
import com.itsoeh.ppjason.menulateraldocente.util.Dialogo;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class AddDocenteFragment extends Fragment {

    private TextInputEditText inputId, inputNumero, inputNombre, inputApp, inputApm, inputCorreo,
            inputPassword, inputEstado, inputGenero, inputGrado;
    private CardView btnAdd;

    public AddDocenteFragment() { /* empty */ }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_add_docente, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        // IDs must match fragment_add_docente.xml
        inputId = view.findViewById(R.id.input_id_docente);        // optional / read-only
        inputNumero = view.findViewById(R.id.input_matricula);     // holds docente.numero
        inputNombre = view.findViewById(R.id.input_nombre);
        inputApp = view.findViewById(R.id.input_app);
        inputApm = view.findViewById(R.id.input_apm);
        inputCorreo = view.findViewById(R.id.input_correo);
        inputPassword = view.findViewById(R.id.input_password);
        inputGrado = view.findViewById(R.id.input_grado);
        inputEstado = view.findViewById(R.id.input_estado);
        inputGenero = view.findViewById(R.id.input_genero);
        btnAdd = view.findViewById(R.id.btn_add_docente);

        // ID optional read-only
        if (inputId != null) inputId.setEnabled(true);

        btnAdd.setOnClickListener(v -> onAgregarClicked());
    }

    private void onAgregarClicked() {
        String numero = inputNumero.getText() != null ? inputNumero.getText().toString().trim() : "";
        String nombre = inputNombre.getText() != null ? inputNombre.getText().toString().trim() : "";
        String app = inputApp.getText() != null ? inputApp.getText().toString().trim() : "";
        String apm = inputApm.getText() != null ? inputApm.getText().toString().trim() : "";
        String correo = inputCorreo.getText() != null ? inputCorreo.getText().toString().trim() : "";
        String password = inputPassword.getText() != null ? inputPassword.getText().toString() : "";
        String gradoS = inputGrado != null ? inputGrado.getText().toString().trim() : "";
        String estadoS = inputEstado != null ? inputEstado.getText().toString().trim() : "";
        String generoS = inputGenero != null ? inputGenero.getText().toString().trim() : "";

        // Basic validation
        if (TextUtils.isEmpty(nombre)) {
            inputNombre.setError("Ingrese el nombre del docente");
            inputNombre.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(correo)) {
            inputCorreo.setError("Ingrese el correo del docente");
            inputCorreo.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(password) || password.length() < 6) {
            inputPassword.setError("La contraseña debe tener al menos 6 caracteres");
            inputPassword.requestFocus();
            return;
        }

        int grado = 0;
        int estado = 1;
        int genero = 1;
        try { grado = Integer.parseInt(gradoS); } catch (Exception ignored) {}
        try { estado = Integer.parseInt(estadoS); } catch (Exception ignored) {}
        try { genero = Integer.parseInt(generoS); } catch (Exception ignored) {}

        // Show progress dialog
        Dialogo dlg = new Dialogo(requireContext());
        dlg.mostrarDialogoProgress("Por favor espere", "Guardando docente...");

        // Use ApiAdmin endpoint for creating docente
        String url = API.DOC_GUARDAR_ADMIN; // new constant in API.java
        String finalNumero = numero;
        int finalGrado = grado;
        int finalEstado = estado;
        int finalGenero = genero;

        StringRequest post = new StringRequest(Request.Method.POST, url,
                response -> {
                    dlg.cerrarDialogo();
                    try {
                        JSONObject obj = new JSONObject(response);
                        boolean success = obj.optBoolean("success", false);
                        if (success) {
                            // build result for Opcion4
                            Bundle result = new Bundle();
                            result.putString("numero", finalNumero);
                            result.putString("nombre", nombre);
                            result.putString("correo", correo);
                            result.putInt("grado", finalGrado);
                            result.putInt("estado", finalEstado);
                            result.putInt("genero", finalGenero);

                            if (obj.has("data")) {
                                JSONObject data = obj.optJSONObject("data");
                                if (data != null) {
                                    result.putInt("id_docente", data.optInt("id_docente", 0));
                                }
                            }

                            getParentFragmentManager().setFragmentResult("new_docente", result);

                            // navigate back to Opcion4 (try safe navigation, else pop)
                            boolean popped = false;
                            try {
                                Navigation.findNavController(requireView()).popBackStack(R.id.opcion4, false);
                                popped = true;
                            } catch (Exception ignored) { }
                            if (!popped) {
                                try { getParentFragmentManager().popBackStack(); } catch (Exception ignored) {}
                            }

                            Toast.makeText(requireContext(), "Docente guardado", Toast.LENGTH_SHORT).show();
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
                p.put("numero", finalNumero);
                p.put("nombre", nombre);
                p.put("app", app);
                p.put("apm", apm);
                p.put("correo", correo);
                p.put("pass", password);
                p.put("grado", String.valueOf(finalGrado));
                p.put("estado", String.valueOf(finalEstado));
                p.put("genero", String.valueOf(finalGenero));
                return p;
            }
        };

        RequestQueue queue = VolleySingleton.getInstance(requireContext()).getRequestQueue();
        queue.add(post);
    }

    private void clearInputs() {
        if (inputId != null) inputId.setText("");
        if (inputNumero != null) inputNumero.setText("");
        if (inputNombre != null) inputNombre.setText("");
        if (inputApp != null) inputApp.setText("");
        if (inputApm != null) inputApm.setText("");
        if (inputCorreo != null) inputCorreo.setText("");
        if (inputPassword != null) inputPassword.setText("");
        if (inputGrado != null) inputGrado.setText("");
        if (inputEstado != null) inputEstado.setText("");
        if (inputGenero != null) inputGenero.setText("");
    }
}
