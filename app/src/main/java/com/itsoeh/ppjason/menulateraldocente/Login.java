package com.itsoeh.ppjason.menulateraldocente;

import static android.content.Context.MODE_PRIVATE;

import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.itsoeh.ppjason.menulateraldocente.conexion.API;
import com.itsoeh.ppjason.menulateraldocente.conexion.VolleySingleton;
import com.itsoeh.ppjason.menulateraldocente.modelo.MDocente;
import com.itsoeh.ppjason.menulateraldocente.util.Dialogo;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class Login extends Fragment {

    private MaterialButton btnEntrar;
    private NavController controladorDeNavegacion;
    private TextInputEditText txtCorreo;
    private TextInputEditText txtPass;
    private TextView txtRegistro;
    private Bundle paquete;
    private SharedPreferences prefs;

    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";

    private String mParam1;
    private String mParam2;

    public Login() {
        // Required empty public constructor
    }

    public static Login newInstance(String param1, String param2) {
        Login fragment = new Login();
        Bundle args = new Bundle();
        args.putString(ARG_PARAM1, param1);
        args.putString(ARG_PARAM2, param2);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            mParam1 = getArguments().getString(ARG_PARAM1);
            mParam2 = getArguments().getString(ARG_PARAM2);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_login, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        vincularComponentes(view);
        escuchadores(view);
    }

    private void vincularComponentes(View view) {
        btnEntrar = view.findViewById(R.id.login_btnentrar);
        controladorDeNavegacion = Navigation.findNavController(view);
        txtCorreo = view.findViewById(R.id.login_txtEmail);
        txtPass = view.findViewById(R.id.login_txtPassword);
        txtRegistro = view.findViewById(R.id.login_txtregistro);   // <-- bind the TextView

        // Test credentials for development — remove or guard for production
        txtCorreo.setText("22011136@itsoeh.edu.mx");
        txtPass.setText("123");
    }

    private void guardarCorreo(View view) {
        prefs = view.getContext().getSharedPreferences("MisPreferencias", MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString("correo", txtCorreo.getText().toString());
        editor.apply();
    }

    private void escuchadores(View view) {
        btnEntrar.setOnClickListener(v -> clicEntrar(v));
        // add listener for "¿Olvidaste tu contraseña?"
        txtRegistro.setOnClickListener(v -> clicOlvidaste(v));
    }

    private void clicOlvidaste(View view) {
        // Attempt to navigate to the forgot-password fragment.
        // If the action id is missing in your nav graph, show a friendly dialog instead of crashing.
        try {
            controladorDeNavegacion.navigate(R.id.action_login_to_olvideContrasena);
        } catch (Exception ex) {
            new Dialogo(requireContext()).mostrarDialogoBoton("Error", "No se pudo abrir recuperar contraseña: " + ex.getMessage());
        }
    }

    private void clicEntrar(View view) {
        String correo = txtCorreo.getText().toString().trim();
        String pass = txtPass.getText().toString();
        validaEntrada(correo, pass);
        guardarCorreo(view);
        // controladorDeNavegacion.navigate(R.id.action_login_to_menu);
    }

    private void validaEntrada(String correo, String pass) {
        Dialogo nuevo = new Dialogo(requireContext());
        nuevo.mostrarDialogoProgress("Por favor espere", "Conectando con el servidor");

        StringRequest solicitud = new StringRequest(Request.Method.POST, API.VERIFICA,
                response -> {
                    nuevo.cerrarDialogo();
                    try {
                        JSONObject obj = new JSONObject(response);
                        int op = obj.getInt("msg");
                        if (op == 0) {
                            nuevo.mostrarDialogoBoton("Aviso", "Usuario no registrado");
                            return;
                        } else if (op == 1) {
                            nuevo.mostrarDialogoBoton("Aviso", "Contraseña incorrecta");
                            return;
                        } else if (op == 2) {
                            nuevo.mostrarDialogoBoton("Aviso", "Usuario registrado");
                            paquete = new Bundle();
                            paquete.putString("correo", txtCorreo.getText().toString());
                            controladorDeNavegacion.navigate(R.id.action_login_to_menu, paquete);
                            return;
                        } else {
                            nuevo.mostrarDialogoBoton("Aviso", "Respuesta inesperada: " + op);
                        }
                    } catch (Exception ex) {
                        nuevo.mostrarDialogoBoton("Error", "Error de formato: " + ex.getMessage());
                    }
                }, error -> {
            nuevo.cerrarDialogo();
            nuevo.mostrarDialogoBoton("No se pudo conectar", "Verifique su conexión a Internet");
        }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> param = new HashMap<>();
                param.put("correo", correo);
                param.put("pass", pass);
                return param;
            }
        };

        // use your singleton helper to queue requests
        VolleySingleton.getInstance(requireContext()).addToRequestQueue(solicitud);
    }

    private void cargarModelo(String correo) {
        Dialogo nuevo = new Dialogo(requireContext());
        nuevo.mostrarDialogoProgress("Por favor espere", "Conectando con el servidor");

        StringRequest solicitud = new StringRequest(Request.Method.POST, API.DOC_BUSCAR_POR_CORREO,
                response -> {
                    nuevo.cerrarDialogo();
                    try {
                        JSONObject obj = new JSONObject(response);
                        JSONArray array = obj.getJSONArray("msg");
                        JSONArray reg0 = array.getJSONArray(0);
                        MDocente modelo = new MDocente();
                        modelo.setId_docente(reg0.getInt(0));
                        modelo.setNumero(reg0.getString(1));
                        modelo.setNombre(reg0.getString(2));
                        modelo.setApp(reg0.getString(3));
                        modelo.setApm(reg0.getString(4));
                        modelo.setCorreo(reg0.getString(5));
                        modelo.setEstado(reg0.getInt(6));
                        nuevo.mostrarDialogoBoton("Nombre", modelo.toString());
                    } catch (Exception ex) {
                        nuevo.mostrarDialogoBoton("Error", "Error de formato: " + ex.getMessage());
                    }
                }, error -> {
            nuevo.cerrarDialogo();
            nuevo.mostrarDialogoBoton("No se pudo conectar", "Verifique su conexión a Internet");
        }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> param = new HashMap<>();
                param.put("correo", correo);
                return param;
            }
        };

        VolleySingleton.getInstance(requireContext()).addToRequestQueue(solicitud);
    }
}
