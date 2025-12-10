package com.itsoeh.ppjason.menulateraldocente;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.text.method.PasswordTransformationMethod;
import android.util.Log;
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
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.itsoeh.ppjason.menulateraldocente.conexion.API;
import com.itsoeh.ppjason.menulateraldocente.conexion.VolleySingleton;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class DocenteProfileFragment extends Fragment {

    private static final String ARG_ID     = "id_docente";
    private static final String ARG_NUMERO = "numero";
    private static final String ARG_NOMBRE = "nombre";
    private static final String ARG_APP    = "app";
    private static final String ARG_APM    = "apm";
    private static final String ARG_CORREO = "correo";
    private static final String ARG_PASS   = "pass";
    private static final String ARG_ESTADO = "estado";
    private static final String ARG_GENERO = "genero";
    private static final String ARG_GRADO  = "grado";

    private int id_docente = 0;
    private String numero = "";
    private String nombre = "";
    private String app = "";
    private String apm = "";
    private String correo = "";
    private String pass = "";
    private int estado = 1;
    private int genero = 1;
    private int grado = 0;

    // UI
    private TextView tvId, tvNumero, tvNombre, tvApp, tvApm, tvCorreo, tvPassword, tvEstado, tvGenero, tvGrado;
    private ImageView imgAvatar;
    private Button btnEdit;
    private FrameLayout avatarContainer;

    public DocenteProfileFragment() {}

    public static DocenteProfileFragment newInstance(int id_docente,
                                                     String numero,
                                                     String nombre,
                                                     String app,
                                                     String apm,
                                                     String correo,
                                                     String password,
                                                     int estado,
                                                     int genero,
                                                     int grado) {

        DocenteProfileFragment f = new DocenteProfileFragment();
        Bundle a = new Bundle();

        a.putInt(ARG_ID, id_docente);
        a.putString(ARG_NUMERO, numero);
        a.putString(ARG_NOMBRE, nombre);
        a.putString(ARG_APP, app);
        a.putString(ARG_APM, apm);
        a.putString(ARG_CORREO, correo);
        a.putString(ARG_PASS, password);
        a.putInt(ARG_ESTADO, estado);
        a.putInt(ARG_GENERO, genero);
        a.putInt(ARG_GRADO, grado);

        f.setArguments(a);
        return f;
    }

    @Override
    public void onCreate(@Nullable Bundle savedState) {
        super.onCreate(savedState);
        Bundle a = getArguments();
        if (a != null) {
            id_docente = a.getInt(ARG_ID, 0);
            numero = a.getString(ARG_NUMERO, "");
            nombre = a.getString(ARG_NOMBRE, "");
            app = a.getString(ARG_APP, "");
            apm = a.getString(ARG_APM, "");
            correo = a.getString(ARG_CORREO, "");
            pass = a.getString(ARG_PASS, "");
            estado = a.getInt(ARG_ESTADO, 1);
            genero = a.getInt(ARG_GENERO, 1);
            grado = a.getInt(ARG_GRADO, 0);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inf, @Nullable ViewGroup c, @Nullable Bundle s) {
        return inf.inflate(R.layout.fragment_docente_profile, c, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle s) {

        tvId = v.findViewById(R.id.tv_id_estudiante);
        tvNumero = v.findViewById(R.id.tv_matricula);
        tvNombre = v.findViewById(R.id.tv_nombre);
        tvApp = v.findViewById(R.id.tv_app);
        tvApm = v.findViewById(R.id.tv_apm);
        tvCorreo = v.findViewById(R.id.tv_correo);
        tvPassword = v.findViewById(R.id.tv_password);
        tvEstado = v.findViewById(R.id.tv_estado);
        tvGenero = v.findViewById(R.id.tv_genero);
        tvGrado = v.findViewById(R.id.tv_grado);

        imgAvatar = v.findViewById(R.id.student_avatar);
        avatarContainer = v.findViewById(R.id.avatar_container);
        btnEdit = v.findViewById(R.id.btn_edit_student);

        refreshUI();

        try { imgAvatar.setImageResource(R.drawable.ic_usuario); } catch (Exception ignored) {}

        btnEdit.setOnClickListener(view -> showEditDialog());
    }


    // --- UI helpers --------------------------------------------------

    private void refreshUI() {
        tvId.setText(String.valueOf(id_docente));
        tvNumero.setText(numero);
        tvCorreo.setText(correo);

        tvNombre.setText((nombre + " " + app + " " + apm).trim());
        tvApp.setText(app);
        tvApm.setText(apm);

        tvPassword.setText(maskPassword(pass));
        tvEstado.setText(estado == 1 ? "Activo" : "Inactivo");
        tvGenero.setText(genero == 2 ? "Femenino" : "Masculino");
        tvGrado.setText(grado + "");

        avatarContainer.setAlpha(estado == 1 ? 1f : 0.5f);
    }

    private String maskPassword(String p) {
        if (p == null || p.isEmpty()) return "********";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.max(6, p.length()); i++) sb.append('*');
        return sb.toString();
    }


    // --- EDIT DIALOG --------------------------------------------------

    private void showEditDialog() {

        AlertDialog.Builder b = new AlertDialog.Builder(requireContext());
        b.setTitle("Editar Docente");

        LinearLayout L = new LinearLayout(requireContext());
        L.setOrientation(LinearLayout.VERTICAL);
        int pad = (int)(12 * getResources().getDisplayMetrics().density);
        L.setPadding(pad,pad,pad,pad);

        EditText etNumero = makeField(L, "Número", numero);
        EditText etNombre = makeField(L, "Nombre", nombre);
        EditText etApp    = makeField(L, "Apellido Paterno", app);
        EditText etApm    = makeField(L, "Apellido Materno", apm);
        EditText etCorreo = makeField(L, "Correo", correo);

        EditText etPass = new EditText(requireContext());
        etPass.setHint("Nueva contraseña (opcional)");
        etPass.setTransformationMethod(PasswordTransformationMethod.getInstance());
        L.addView(etPass);

        EditText etGrado = makeField(L, "Grado", String.valueOf(grado));
        etGrado.setInputType(InputType.TYPE_CLASS_NUMBER);

        EditText etEstado = makeField(L, "Estado (1=Activo, 2=Inactivo)", String.valueOf(estado));
        etEstado.setInputType(InputType.TYPE_CLASS_NUMBER);

        EditText etGenero = makeField(L, "Género (1=M, 2=F)", String.valueOf(genero));
        etGenero.setInputType(InputType.TYPE_CLASS_NUMBER);

        b.setView(L);

        b.setNegativeButton("Cancelar", (d,w)->d.dismiss());
        b.setPositiveButton("Guardar", (d,w)->{

            numero = etNumero.getText().toString().trim();
            nombre = etNombre.getText().toString().trim();
            app    = etApp.getText().toString().trim();
            apm    = etApm.getText().toString().trim();
            correo = etCorreo.getText().toString().trim();

            String newPass = etPass.getText().toString().trim();
            if (!newPass.isEmpty()) pass = newPass;

            try { grado = Integer.parseInt(etGrado.getText().toString().trim()); } catch (Exception ignored) {}
            try { estado = Integer.parseInt(etEstado.getText().toString().trim()); } catch (Exception ignored) {}
            try { genero = Integer.parseInt(etGenero.getText().toString().trim()); } catch (Exception ignored) {}

            refreshUI();

            sendDocenteUpdateToServer(id_docente, numero, nombre, app, apm, correo, newPass, estado, genero, grado);
        });

        b.show();
    }

    private EditText makeField(ViewGroup parent, String hint, String value) {
        EditText e = new EditText(requireContext());
        e.setHint(hint);
        e.setText(value);
        parent.addView(e);
        return e;
    }


    // --- SERVER UPDATE --------------------------------------------------

    private void sendDocenteUpdateToServer(int idDoc,
                                           String numeroVal,
                                           String nombreVal,
                                           String appVal,
                                           String apmVal,
                                           String correoVal,
                                           String newPass,
                                           int estadoVal,
                                           int generoVal,
                                           int gradoVal) {

        RequestQueue q = VolleySingleton.getInstance(requireContext()).getRequestQueue();

        StringRequest req = new StringRequest(
                Request.Method.POST,
                API.MODIFICAR_DOCENTE,  // <-- this now points to ApiAdmin.php?api=actualizarDocente
                response -> {

                    Log.d("DocUpdate", "SERVER RESPONSE: " + response);

                    try {
                        JSONObject jo = new JSONObject(response);

                        if (!jo.optBoolean("success", false)) {
                            Toast.makeText(requireContext(),
                                    "Error: " + jo.optString("error", "Error desconocido"),
                                    Toast.LENGTH_LONG).show();
                            return;
                        }

                        Toast.makeText(requireContext(),
                                "Docente actualizado correctamente.",
                                Toast.LENGTH_SHORT).show();

                    } catch (JSONException e) {
                        Toast.makeText(requireContext(),
                                "Respuesta inválida del servidor",
                                Toast.LENGTH_LONG).show();
                    }
                },
                error -> {
                    Log.e("DocUpdate", "Volley Error", error);
                    Toast.makeText(requireContext(),
                            "Error de red o servidor.",
                            Toast.LENGTH_LONG).show();
                }
        ) {
            @Override
            protected Map<String, String> getParams() {
                Map<String,String> P = new HashMap<>();

                P.put("identificador", String.valueOf(idDoc));
                P.put("by", "id");

                P.put("numero", numeroVal);
                P.put("nombre", nombreVal);
                P.put("app", appVal);
                P.put("apm", apmVal);
                P.put("correo", correoVal);
                P.put("estado", String.valueOf(estadoVal));
                P.put("genero", String.valueOf(generoVal));
                P.put("grado", String.valueOf(gradoVal));

                if (newPass != null && !newPass.isEmpty()) {
                    P.put("nuevaPass", newPass);
                }

                return P;
            }
        };

        q.add(req);
    }
}
