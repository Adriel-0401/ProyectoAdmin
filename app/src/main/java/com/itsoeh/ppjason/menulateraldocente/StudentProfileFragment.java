package com.itsoeh.ppjason.menulateraldocente;

import android.os.Bundle;
import android.text.InputType;
import android.text.method.PasswordTransformationMethod;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.android.volley.RequestQueue;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

import com.itsoeh.ppjason.menulateraldocente.conexion.API;
import com.itsoeh.ppjason.menulateraldocente.modelo.MEstudiante;

/**
 * Student profile fragment with edit/save that posts changes to server (Volley).
 *
 * Requirements:
 *  - Add to API.java: String MODIFICAR_ESTUDIANTE = URL + "ApiAdmin.php?api=actualizarEstudiante";
 *  - Add Volley dependency if not present: implementation 'com.android.volley:volley:1.2.1'
 */
public class StudentProfileFragment extends Fragment {

    private static final String ARG_ID = "id_estudiante";
    private static final String ARG_MATRICULA = "matricula";
    private static final String ARG_NOMBRE = "nombre";
    private static final String ARG_APP = "app";
    private static final String ARG_APM = "apm";
    private static final String ARG_CORREO = "correo";
    private static final String ARG_PASS = "pass";
    private static final String ARG_ESTADO = "estado";
    private static final String ARG_GENERO = "genero";

    private int id_estudiante = 0;
    private int matricula = 0;
    private String nombre = "";
    private String app = "";
    private String apm = "";
    private String correo = "";
    private String pass = "";
    private int estado = 1; // 1 activo, 2 inactivo
    private int genero = 1; // 1 masculino, 2 femenino

    // Views
    private TextView tvIdEstudiante, tvMatricula, tvNombre, tvApp, tvApm, tvCorreo, tvPassword, tvEstado, tvGenero;
    private ImageView ivAvatar;
    private Button btnEditar;
    private FrameLayout avatarContainer;

    public StudentProfileFragment() { /* required empty */ }

    public static StudentProfileFragment newInstance(
            int id_estudiante,
            int matricula,
            String nombre,
            String app,
            String apm,
            String correo,
            String pass,
            int estado,
            int genero
    ) {
        StudentProfileFragment frag = new StudentProfileFragment();
        Bundle b = new Bundle();
        b.putInt(ARG_ID, id_estudiante);
        b.putInt(ARG_MATRICULA, matricula);
        b.putString(ARG_NOMBRE, nombre);
        b.putString(ARG_APP, app);
        b.putString(ARG_APM, apm);
        b.putString(ARG_CORREO, correo);
        b.putString(ARG_PASS, pass);
        b.putInt(ARG_ESTADO, estado);
        b.putInt(ARG_GENERO, genero);
        frag.setArguments(b);
        return frag;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Bundle a = getArguments();
        if (a != null) {
            id_estudiante = a.getInt(ARG_ID, 0);
            matricula = a.getInt(ARG_MATRICULA, 0);
            nombre = a.getString(ARG_NOMBRE, "");
            app = a.getString(ARG_APP, "");
            apm = a.getString(ARG_APM, "");
            correo = a.getString(ARG_CORREO, "");
            pass = a.getString(ARG_PASS, "");
            estado = a.getInt(ARG_ESTADO, 1);
            genero = a.getInt(ARG_GENERO, 1);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_student_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        tvIdEstudiante = view.findViewById(R.id.tv_id_estudiante);
        tvMatricula = view.findViewById(R.id.tv_matricula);
        tvNombre = view.findViewById(R.id.tv_nombre);
        tvApp = view.findViewById(R.id.tv_app);
        tvApm = view.findViewById(R.id.tv_apm);
        tvCorreo = view.findViewById(R.id.tv_correo);
        tvPassword = view.findViewById(R.id.tv_password);
        tvEstado = view.findViewById(R.id.tv_estado);
        tvGenero = view.findViewById(R.id.tv_genero);
        ivAvatar = view.findViewById(R.id.student_avatar);
        avatarContainer = view.findViewById(R.id.avatar_container);
        btnEditar = view.findViewById(R.id.btn_edit_student);

        // Fill UI with current values
        refreshUI();

        btnEditar.setOnClickListener(v -> showEditDialog());
    }

    private void refreshUI() {
        tvIdEstudiante.setText(String.valueOf(id_estudiante));
        tvMatricula.setText(matricula != 0 ? String.valueOf(matricula) : "--");
        String fullName = buildFullName(nombre, app, apm);
        tvNombre.setText(fullName.isEmpty() ? "Sin nombre" : fullName);
        tvApp.setText(app != null && !app.isEmpty() ? app : "-");
        tvApm.setText(apm != null && !apm.isEmpty() ? apm : "-");
        tvCorreo.setText(correo != null && !correo.isEmpty() ? correo : "--");
        tvPassword.setText(maskPassword(pass));
        tvEstado.setText(estado == 1 ? "Activo" : "Inactivo");
        tvGenero.setText(genero == 2 ? "Femenino" : "Masculino");
        try { avatarContainer.setAlpha(estado == 1 ? 1f : 0.5f); } catch (Exception ignored) {}
    }

    private String buildFullName(String nombre, String app, String apm) {
        StringBuilder sb = new StringBuilder();
        if (nombre != null && !nombre.isEmpty()) sb.append(nombre);
        if (app != null && !app.isEmpty()) {
            if (sb.length() > 0) sb.append(" ");
            sb.append(app);
        }
        if (apm != null && !apm.isEmpty()) {
            if (sb.length() > 0) sb.append(" ");
            sb.append(apm);
        }
        return sb.toString().trim();
    }

    private String maskPassword(String p) {
        if (p == null || p.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < p.length(); i++) sb.append('•');
        return sb.toString();
    }

    private void showEditDialog() {
        android.app.AlertDialog.Builder b = new android.app.AlertDialog.Builder(requireContext());
        b.setTitle("Editar estudiante");

        LinearLayout container = new LinearLayout(requireContext());
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (12 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad, pad, pad);

        final EditText etMat = new EditText(requireContext());
        etMat.setHint("Matrícula (número)");
        etMat.setInputType(InputType.TYPE_CLASS_NUMBER);
        etMat.setText(String.valueOf(matricula));
        container.addView(etMat);

        final EditText etNombre = new EditText(requireContext());
        etNombre.setHint("Nombre");
        etNombre.setInputType(InputType.TYPE_CLASS_TEXT);
        etNombre.setText(nombre);
        container.addView(etNombre);

        final EditText etApp = new EditText(requireContext());
        etApp.setHint("Apellido Paterno");
        etApp.setInputType(InputType.TYPE_CLASS_TEXT);
        etApp.setText(app);
        container.addView(etApp);

        final EditText etApm = new EditText(requireContext());
        etApm.setHint("Apellido Materno");
        etApm.setInputType(InputType.TYPE_CLASS_TEXT);
        etApm.setText(apm);
        container.addView(etApm);

        final EditText etCorreo = new EditText(requireContext());
        etCorreo.setHint("Correo");
        etCorreo.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        etCorreo.setText(correo);
        container.addView(etCorreo);

        final EditText etPass = new EditText(requireContext());
        etPass.setHint("Contraseña (dejar vacío para no cambiar)");
        etPass.setInputType(InputType.TYPE_TEXT_VARIATION_PASSWORD);
        etPass.setTransformationMethod(PasswordTransformationMethod.getInstance());
        etPass.setText("");
        container.addView(etPass);

        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);

        final EditText etEstado = new EditText(requireContext());
        etEstado.setHint("Estado (1 activo, 2 inactivo)");
        etEstado.setInputType(InputType.TYPE_CLASS_NUMBER);
        etEstado.setText(String.valueOf(estado));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        etEstado.setLayoutParams(lp);
        row.addView(etEstado);

        final EditText etGenero = new EditText(requireContext());
        etGenero.setHint("Género (1 M, 2 F)");
        etGenero.setInputType(InputType.TYPE_CLASS_NUMBER);
        etGenero.setText(String.valueOf(genero));
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        etGenero.setLayoutParams(lp2);
        row.addView(etGenero);

        container.addView(row);

        b.setView(container);

        b.setNegativeButton("Cancelar", (dialog, which) -> dialog.dismiss());
        b.setPositiveButton("Guardar", (dialog, which) -> {
            int newMat = matricula;
            try { newMat = Integer.parseInt(etMat.getText().toString().trim()); } catch (Exception ignored) {}

            String newNombre = etNombre.getText() != null ? etNombre.getText().toString().trim() : "";
            String newApp = etApp.getText() != null ? etApp.getText().toString().trim() : "";
            String newApm = etApm.getText() != null ? etApm.getText().toString().trim() : "";
            String newCorreo = etCorreo.getText() != null ? etCorreo.getText().toString().trim() : "";
            String newPass = etPass.getText() != null ? etPass.getText().toString() : "";

            int newEstado = estado;
            try { newEstado = Integer.parseInt(etEstado.getText().toString().trim()); } catch (Exception ignored) {}
            int newGenero = genero;
            try { newGenero = Integer.parseInt(etGenero.getText().toString().trim()); } catch (Exception ignored) {}

            // update local values
            matricula = newMat;
            nombre = newNombre;
            app = newApp;
            apm = newApm;
            correo = newCorreo;
            if (newPass != null && !newPass.isEmpty()) pass = newPass; // update password only if provided
            estado = (newEstado == 1 ? 1 : 2);
            genero = (newGenero == 2 ? 2 : 1);

            // refresh UI immediately
            refreshUI();

            // send to server
            sendUpdateToServer(id_estudiante, matricula, nombre, app, apm, correo,
                    (newPass != null && !newPass.isEmpty()) ? newPass : null,
                    estado, genero);
        });

        android.app.AlertDialog dlg = b.create();
        dlg.show();
    }

    private void sendUpdateToServer(int idEst, int matriculaVal, String nombreVal, String appVal, String apmVal,
                                    String correoVal, String nuevaPassOrNull, int estadoVal, int generoVal) {
        if (idEst <= 0) {
            Toast.makeText(requireContext(), "No hay id de estudiante; no se puede actualizar en servidor.", Toast.LENGTH_LONG).show();
            return;
        }

        Toast.makeText(requireContext(), "Guardando en servidor...", Toast.LENGTH_SHORT).show();

        RequestQueue queue = Volley.newRequestQueue(requireContext());
        String url = API.MODIFICAR_ESTUDIANTE; // make sure to add this constant in API.java

        StringRequest post = new StringRequest(Request.Method.POST, url,
                response -> {
                    try {
                        JSONObject jo = new JSONObject(response);
                        boolean success = jo.optBoolean("success", false);
                        if (success) {
                            JSONObject data = jo.optJSONObject("data");
                            if (data != null) {
                                matricula = data.optInt("matricula", matriculaVal);
                                nombre = data.optString("nombre", nombreVal);
                                app = data.optString("app", appVal);
                                apm = data.optString("apm", apmVal);
                                correo = data.optString("correo", correoVal);
                                estado = data.optInt("estado", estadoVal);
                                genero = data.optInt("genero", generoVal);

                                refreshUI();
                            }
                            Toast.makeText(requireContext(), "Estudiante actualizado en servidor.", Toast.LENGTH_SHORT).show();
                        } else {
                            String err = jo.optString("error", jo.optString("message", "Error desconocido"));
                            Toast.makeText(requireContext(), "Error servidor: " + err, Toast.LENGTH_LONG).show();
                        }
                    } catch (JSONException e) {
                        e.printStackTrace();
                        Toast.makeText(requireContext(), "Respuesta inválida del servidor.", Toast.LENGTH_LONG).show();
                    }
                },
                error -> {
                    error.printStackTrace();
                    Toast.makeText(requireContext(), "Error de red: " + (error.getMessage() != null ? error.getMessage() : "Timeout/Conexión"), Toast.LENGTH_LONG).show();
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> p = new HashMap<>();
                p.put("identificador", String.valueOf(idEst));
                p.put("by", "id");

                p.put("matricula", String.valueOf(matriculaVal));
                p.put("nombre", nombreVal != null ? nombreVal : "");
                p.put("app", appVal != null ? appVal : "");
                p.put("apm", apmVal != null ? apmVal : "");
                p.put("correo", correoVal != null ? correoVal : "");
                p.put("estado", String.valueOf(estadoVal));
                p.put("genero", String.valueOf(generoVal));

                if (nuevaPassOrNull != null && !nuevaPassOrNull.isEmpty()) {
                    p.put("nuevaPass", nuevaPassOrNull);
                }
                return p;
            }
        };

        queue.add(post);
    }

    public MEstudiante toModel() {
        MEstudiante e = new MEstudiante();
        e.setId_estudiante(id_estudiante);
        e.setMatricula(matricula);
        e.setNombre(nombre);
        e.setApp(app);
        e.setApm(apm);
        e.setCorreo(correo);
        e.setEstado(estado);
        e.setGenero(genero);
        return e;
    }
}
