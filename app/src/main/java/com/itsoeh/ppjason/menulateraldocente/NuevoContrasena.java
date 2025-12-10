package com.itsoeh.ppjason.menulateraldocente;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.android.volley.DefaultRetryPolicy;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.itsoeh.ppjason.menulateraldocente.conexion.API;
import com.itsoeh.ppjason.menulateraldocente.util.Dialogo;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/**
 * Fragment to set a new password and update it on the server.
 * Keeps ids: editTextNewPassword, editTextConfirmPassword, buttonSavePassword, textViewBack
 */
public class NuevoContrasena extends Fragment {

    private TextInputEditText etNewPassword;
    private TextInputEditText etConfirmPassword;
    private MaterialButton btnSave;
    private TextView tvBack;
    private View rootView;

    public NuevoContrasena() {
        // Required empty public constructor
    }

    public static NuevoContrasena newInstance(String param1, String param2) {
        NuevoContrasena fragment = new NuevoContrasena();
        Bundle args = new Bundle();
        args.putString("param1", param1);
        args.putString("param2", param2);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_nuevo_contrasena, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        rootView = view;
        bindViews(view);
        setupListeners(view);
    }

    private void bindViews(View view) {
        etNewPassword = view.findViewById(R.id.editTextNewPassword);
        etConfirmPassword = view.findViewById(R.id.editTextConfirmPassword);
        btnSave = view.findViewById(R.id.buttonSavePassword);
        tvBack = view.findViewById(R.id.textViewBack);
    }

    private void setupListeners(View view) {
        btnSave.setOnClickListener(v -> attemptSavePassword());
        tvBack.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
    }

    private void attemptSavePassword() {
        String newPass = etNewPassword.getText() != null ? etNewPassword.getText().toString().trim() : "";
        String confirm = etConfirmPassword.getText() != null ? etConfirmPassword.getText().toString().trim() : "";

        // basic validation
        if (TextUtils.isEmpty(newPass)) {
            etNewPassword.setError("Ingrese la nueva contraseña");
            etNewPassword.requestFocus();
            return;
        }
        if (newPass.length() < 3) {
            etNewPassword.setError("La contraseña debe tener al menos 3 caracteres");
            etNewPassword.requestFocus();
            return;
        }
        if (!newPass.equals(confirm)) {
            etConfirmPassword.setError("Las contraseñas no coinciden");
            etConfirmPassword.requestFocus();
            return;
        }

        // Get correo from arguments
        Bundle args = getArguments();
        String correo = (args != null) ? args.getString("correo", "") : "";
        if (TextUtils.isEmpty(correo)) {
            // If correo not provided, show an error and abort
            new Dialogo(requireContext()).mostrarDialogoBoton("Error", "No se recibió el correo. Vuelve a solicitar el cambio desde Olvidé contraseña.");
            return;
        }

        // Show progress dialog
        Dialogo dlg = new Dialogo(requireContext());
        dlg.mostrarDialogoProgress("Por favor espere", "Actualizando contraseña...");

        // Step 1: consultarPorCorreo to obtain 'numero' (safe field to use for modificarPerfilAdmin)
        String urlConsulta = API.URL + "apiD.php?api=consultarPorCorreo";
        RequestQueue rq = Volley.newRequestQueue(requireContext());
        StringRequest srConsulta = new StringRequest(Request.Method.POST, urlConsulta,
                response -> {
                    try {
                        JSONObject jo = new JSONObject(response);
                        boolean err = jo.optBoolean("error", true);
                        if (err) {
                            dlg.cerrarDialogo();
                            String msg = jo.optString("message", "No se encontró el docente con ese correo.");
                            new Dialogo(requireContext()).mostrarDialogoBoton("Error", msg);
                            return;
                        }

                        // 'data' is expected to be an array of records. Take first.
                        JSONArray data = jo.optJSONArray("data");
                        if (data == null || data.length() == 0) {
                            dlg.cerrarDialogo();
                            new Dialogo(requireContext()).mostrarDialogoBoton("Error", "No se encontró información del docente para ese correo.");
                            return;
                        }

                        JSONObject registro = data.getJSONObject(0);
                        String numero = registro.optString("numero", "");
                        if (TextUtils.isEmpty(numero)) {
                            dlg.cerrarDialogo();
                            new Dialogo(requireContext()).mostrarDialogoBoton("Error", "El registro no contiene número (matrícula). No se puede cambiar la contraseña.");
                            return;
                        }

                        // Step 2: call modificarPerfilAdmin with numero and nuevaPass
                        modificarPassPorNumero(numero, newPass, dlg, rq);

                    } catch (JSONException e) {
                        dlg.cerrarDialogo();
                        e.printStackTrace();
                        new Dialogo(requireContext()).mostrarDialogoBoton("Error", "Respuesta inválida del servidor.");
                    }
                },
                error -> {
                    dlg.cerrarDialogo();
                    String msg = (error.getMessage() != null) ? error.getMessage() : "Error de red";
                    new Dialogo(requireContext()).mostrarDialogoBoton("Error", "Fallo al consultar por correo: " + msg);
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String,String> p = new HashMap<>();
                p.put("correo", correo);
                return p;
            }
        };

        // Retry policy (increase timeouts a bit)
        srConsulta.setRetryPolicy(new DefaultRetryPolicy(10000, DefaultRetryPolicy.DEFAULT_MAX_RETRIES, DefaultRetryPolicy.DEFAULT_BACKOFF_MULT));
        rq.add(srConsulta);
    }

    /**
     * Calls modificarPerfilAdmin with numero and nuevaPass to update the password safely.
     */
    private void modificarPassPorNumero(String numero, String nuevaPass, Dialogo dlg, RequestQueue rq) {
        String urlModificar = API.URL + "apiD.php?api=modificarPerfilAdmin";
        StringRequest srModificar = new StringRequest(Request.Method.POST, urlModificar,
                response -> {
                    try {
                        dlg.cerrarDialogo();
                        JSONObject jo = new JSONObject(response);
                        boolean err = jo.optBoolean("error", true);
                        String message = jo.optString("message", "");
                        if (!err) {
                            // success
                            new Dialogo(requireContext()).mostrarDialogoBoton("Éxito", "Contraseña actualizada correctamente.");
                            // navigate back to login (reuse your previous logic)
                            try {
                                Navigation.findNavController(rootView).navigate(R.id.action_nuevoContrasena_to_login);
                                return;
                            } catch (Exception ignored) { }

                            try {
                                boolean popped = Navigation.findNavController(rootView).popBackStack(R.id.login, false);
                                if (popped) return;
                            } catch (Exception ignored) { }

                            try {
                                Navigation.findNavController(rootView).navigateUp();
                            } catch (Exception ex) {
                                new Dialogo(requireContext()).mostrarDialogoBoton("Navegación", "No se pudo regresar al inicio: " + ex.getMessage());
                            }
                        } else {
                            new Dialogo(requireContext()).mostrarDialogoBoton("Error", message.isEmpty() ? "No se pudo actualizar la contraseña." : message);
                        }
                    } catch (JSONException e) {
                        dlg.cerrarDialogo();
                        e.printStackTrace();
                        new Dialogo(requireContext()).mostrarDialogoBoton("Error", "Respuesta inválida del servidor al modificar.");
                    }
                },
                error -> {
                    dlg.cerrarDialogo();
                    String msg = (error.getMessage() != null) ? error.getMessage() : "Error de red";
                    new Dialogo(requireContext()).mostrarDialogoBoton("Error", "Fallo al actualizar contraseña: " + msg);
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String,String> p = new HashMap<>();
                p.put("numero", numero);
                p.put("nuevaPass", nuevaPass);
                return p;
            }
        };

        srModificar.setRetryPolicy(new DefaultRetryPolicy(10000, DefaultRetryPolicy.DEFAULT_MAX_RETRIES, DefaultRetryPolicy.DEFAULT_BACKOFF_MULT));
        rq.add(srModificar);
    }
}
