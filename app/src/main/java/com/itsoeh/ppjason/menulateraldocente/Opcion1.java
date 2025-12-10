// Full Opcion1.java — updated to use id_docente / identificador (by=id) when sending updates

package com.itsoeh.ppjason.menulateraldocente;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.util.Base64;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.itsoeh.ppjason.menulateraldocente.conexion.API;
import com.itsoeh.ppjason.menulateraldocente.conexion.VolleySingleton;
import com.itsoeh.ppjason.menulateraldocente.modelo.MDocente;
import com.itsoeh.ppjason.menulateraldocente.util.Dialogo;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URLEncoder;
import java.util.HashMap;
import java.util.Map;

public class Opcion1 extends Fragment {

    private static final String TAG = "Opcion1";

    private TextView txtNumero, txtNombre, txtApp, txtApm, txtCorreo, tvGenero, tvEstado, tvGrado, tvIdOptional;
    private ImageView ivProfile;
    private Button btnEditar;
    private CardView crvGuardar;

    private String[] generos, grados, estados;

    // numeric values loaded from server
    private int loadedEstado = -999, loadedGenero = -999, loadedGrado = -999;

    // bundle args / identity
    private String bundleCorreo = null;
    private int bundleIdDocente = 0;
    private String bundleNumero = null;
    private String currentCorreo = null;

    private ActivityResultLauncher<String> pickImageLauncher;

    public Opcion1() { }

    public static Opcion1 newInstance(Bundle args) {
        Opcion1 f = new Opcion1();
        f.setArguments(args);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_opcion1, container, false);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        pickImageLauncher = registerForActivityResult(new ActivityResultContracts.GetContent(),
                new ActivityResultCallback<Uri>() {
                    @Override
                    public void onActivityResult(Uri uri) {
                        if (uri == null) return;
                        try {
                            InputStream is = requireContext().getContentResolver().openInputStream(uri);
                            Bitmap bmp = BitmapFactory.decodeStream(is);
                            if (bmp != null) {
                                ivProfile.setImageBitmap(bmp);
                                uploadPhotoToServer(bmp);
                            } else {
                                Toast.makeText(requireContext(), "No se pudo leer la imagen.", Toast.LENGTH_SHORT).show();
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "image pick error", e);
                            Toast.makeText(requireContext(), "Error al seleccionar imagen.", Toast.LENGTH_SHORT).show();
                        }
                    }
                });
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        bindViews(view);
        wireListeners();
        loadBundleArgs();

        if ((bundleCorreo == null || bundleCorreo.isEmpty())
                && (bundleNumero == null || bundleNumero.isEmpty())
                && bundleIdDocente == 0) {
            SharedPreferences sp = requireActivity().getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
            String savedCorreo = sp.getString("logged_correo", null);
            String savedNumero = sp.getString("logged_numero", null);
            if (savedCorreo != null && !savedCorreo.isEmpty()) {
                currentCorreo = savedCorreo;
            } else if (savedNumero != null && !savedNumero.isEmpty()) {
                bundleNumero = savedNumero;
            }
        }
        loadModelFromServerIfPossible();
    }

    private void bindViews(View v) {
        txtNumero = v.findViewById(R.id.perfil_numero);
        txtNombre = v.findViewById(R.id.perfil_nombre);
        txtApp = v.findViewById(R.id.perfil_app);
        txtApm = v.findViewById(R.id.perfil_apm);
        txtCorreo = v.findViewById(R.id.perfil_correo);
        tvGenero = v.findViewById(R.id.perfil_genero);
        tvEstado = v.findViewById(R.id.perfil_estado);
        tvGrado = v.findViewById(R.id.perfil_grado);
        tvIdOptional = v.findViewById(R.id.tv_id_estudiante);
        ivProfile = v.findViewById(R.id.profileImage);
        btnEditar = v.findViewById(R.id.btn_edit_profile);
        crvGuardar = v.findViewById(R.id.perfil_btnguardar);
        if (crvGuardar != null) crvGuardar.setVisibility(View.GONE);

        generos = getResources().getStringArray(R.array.genero);
        grados = getResources().getStringArray(R.array.grado);
        estados = getResources().getStringArray(R.array.estado);
    }

    private void wireListeners() {
        if (btnEditar != null) btnEditar.setOnClickListener(v -> showEditDialog());
        if (ivProfile != null) {
            ivProfile.setOnClickListener(v -> {
                try { pickImageLauncher.launch("image/*"); }
                catch (Exception e) { Toast.makeText(requireContext(), "No se pudo abrir el selector de imágenes.", Toast.LENGTH_SHORT).show(); }
            });
        }
    }

    private void loadBundleArgs() {
        Bundle b = getArguments();
        if (b == null) return;
        bundleCorreo = b.getString("correo", null);
        bundleNumero = b.getString("numero", null);
        bundleIdDocente = b.getInt("id_docente", 0);
        if (bundleCorreo != null && !bundleCorreo.isEmpty()) currentCorreo = bundleCorreo;
    }

    private void loadModelFromServerIfPossible() {
        if (currentCorreo != null && !currentCorreo.isEmpty()) {
            cargarModeloPorCorreo(currentCorreo);
            return;
        }
        if (bundleIdDocente > 0) {
            cargarModeloPorId(bundleIdDocente);
            return;
        }
        if (bundleNumero != null && !bundleNumero.isEmpty()) {
            cargarModeloPorNumero(bundleNumero);
        }
    }

    private void cargarModeloPorCorreo(String correo) {
        Dialogo dlg = new Dialogo(requireContext());
        dlg.mostrarDialogoProgress("Cargando", "Obteniendo perfil...");
        RequestQueue q = VolleySingleton.getInstance(requireContext()).getRequestQueue();

        String url = API.DOC_BUSCAR_POR_CORREO != null && !API.DOC_BUSCAR_POR_CORREO.isEmpty()
                ? API.DOC_BUSCAR_POR_CORREO
                : (API.URL.endsWith("/") ? API.URL + "ApiD.php?api=consultarPorCorreo" : API.URL + "/ApiD.php?api=consultarPorCorreo");

        StringRequest req = new StringRequest(Request.Method.POST, url,
                response -> {
                    dlg.cerrarDialogo();
                    try {
                        parseAndApplyProfileResponse(response);
                    } catch (Exception ex) {
                        Log.e(TAG, "parse error cargarModeloPorCorreo", ex);
                        new Dialogo(requireContext()).mostrarDialogoBoton("Error", "Error al procesar respuesta: " + ex.getMessage());
                    }
                },
                error -> {
                    dlg.cerrarDialogo();
                    Log.e(TAG, "Volley error cargarModeloPorCorreo", error);
                    new Dialogo(requireContext()).mostrarDialogoBoton("Error de red", "No se pudo conectar con el servidor");
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String,String> p = new HashMap<>();
                p.put("correo", correo);
                return p;
            }
        };
        q.add(req);
    }

    private void cargarModeloPorId(int idDoc) {
        Dialogo dlg = new Dialogo(requireContext());
        dlg.mostrarDialogoProgress("Cargando", "Obteniendo perfil por ID...");
        RequestQueue q = VolleySingleton.getInstance(requireContext()).getRequestQueue();

        String listUrl = API.LISTAR_DOCENTES != null && !API.LISTAR_DOCENTES.isEmpty() ? API.LISTAR_DOCENTES
                : (API.URL.endsWith("/") ? API.URL + "ApiD.php?api=listar" : API.URL + "/ApiD.php?api=listar");

        StringRequest req = new StringRequest(Request.Method.GET, listUrl,
                response -> {
                    dlg.cerrarDialogo();
                    try {
                        JSONObject obj = new JSONObject(response);
                        JSONArray arr = obj.optJSONArray("data");
                        if (arr == null) arr = obj.optJSONArray("msg");
                        if (arr != null) {
                            for (int i = 0; i < arr.length(); i++) {
                                JSONObject r = arr.getJSONObject(i);
                                if (r.optInt("id_docente", 0) == idDoc) {
                                    applyJsonToModel(r);
                                    return;
                                }
                            }
                        }
                        Toast.makeText(requireContext(), "Perfil no encontrado (by id).", Toast.LENGTH_LONG).show();
                    } catch (Exception ex) {
                        Log.e(TAG, "parse error cargarModeloPorId", ex);
                        Toast.makeText(requireContext(), "Error al parsear respuesta.", Toast.LENGTH_LONG).show();
                    }
                },
                error -> {
                    dlg.cerrarDialogo();
                    Log.e(TAG, "Volley error cargarModeloPorId", error);
                    Toast.makeText(requireContext(), "Error de red al obtener perfil.", Toast.LENGTH_LONG).show();
                });
        q.add(req);
    }

    private void cargarModeloPorNumero(String numero) {
        Dialogo dlg = new Dialogo(requireContext());
        dlg.mostrarDialogoProgress("Cargando", "Obteniendo perfil por número...");
        RequestQueue q = VolleySingleton.getInstance(requireContext()).getRequestQueue();

        String url = API.URL.endsWith("/") ? API.URL + "ApiD.php?api=buscarPorNumero" : API.URL + "/ApiD.php?api=buscarPorNumero";
        if (API.DOC_BUSCAR_POR_CORREO != null && API.DOC_BUSCAR_POR_CORREO.contains("ApiAdmin.php")) {
            url = API.DOC_BUSCAR_POR_CORREO.replaceAll("api=[^&]*", "api=buscarPorNumero");
        }

        StringRequest req = new StringRequest(Request.Method.POST, url,
                response -> {
                    dlg.cerrarDialogo();
                    try {
                        parseAndApplyProfileResponse(response);
                    } catch (Exception ex) {
                        Log.e(TAG, "parse error cargarModeloPorNumero", ex);
                        Toast.makeText(requireContext(), "Error al procesar respuesta.", Toast.LENGTH_LONG).show();
                    }
                },
                error -> {
                    dlg.cerrarDialogo();
                    Log.e(TAG, "Volley error cargarModeloPorNumero", error);
                    Toast.makeText(requireContext(), "Error de red al obtener perfil.", Toast.LENGTH_LONG).show();
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String,String> p = new HashMap<>();
                p.put("mat", numero);
                return p;
            }
        };
        q.add(req);
    }

    private void parseAndApplyProfileResponse(String response) throws Exception {
        Log.d(TAG, "RAW server response: " + response);
        JSONObject obj = new JSONObject(response);

        if (obj.optBoolean("error", false) && obj.has("data")) {
            Object data = obj.get("data");
            if (data instanceof JSONObject) {
                applyJsonToModel((JSONObject) data);
                return;
            } else if (data instanceof JSONArray) {
                JSONArray arr = (JSONArray) data;
                if (arr.length() > 0) applyJsonToModel(arr.getJSONObject(0));
                return;
            }
        }

        if (obj.optBoolean("success", false) && obj.has("data")) {
            Object data = obj.get("data");
            if (data instanceof JSONObject) {
                applyJsonToModel((JSONObject) data);
                return;
            } else if (data instanceof JSONArray) {
                JSONArray arr = (JSONArray) data;
                if (arr.length() > 0) applyJsonToModel(arr.getJSONObject(0));
                return;
            }
        }

        JSONArray arr = obj.optJSONArray("data");
        if (arr != null && arr.length() > 0) { applyJsonToModel(arr.getJSONObject(0)); return; }

        JSONArray msgArr = obj.optJSONArray("msg");
        if (msgArr != null && msgArr.length() > 0) { applyJsonToModel(msgArr.getJSONObject(0)); return; }

        if (!obj.has("error") && obj.has("id_docente")) { applyJsonToModel(obj); return; }

        throw new Exception("Formato de respuesta no reconocido: " + response);
    }

    private void applyJsonToModel(org.json.JSONObject r) {
        try {
            MDocente m = new MDocente();
            int idd = r.optInt("id_docente", 0);
            m.setId_docente(idd);
            m.setNumero(r.optString("numero", ""));
            m.setNombre(r.optString("nombre", ""));
            m.setApp(r.optString("app", ""));
            m.setApm(r.optString("apm", ""));
            m.setCorreo(r.optString("correo", ""));
            m.setEstado(r.optInt("estado", 0));
            m.setGenero(r.optInt("genero", 0));
            m.setGrado(r.optInt("grado", 0));

            loadedEstado = m.getEstado();
            loadedGenero = m.getGenero();
            loadedGrado = m.getGrado();

            mostrarDatos(m);

            if (m.getNumero() != null && !m.getNumero().isEmpty()) descargarFotoPorNumero(m.getNumero());

            if (m.getCorreo() != null && !m.getCorreo().isEmpty()) {
                currentCorreo = m.getCorreo();
                SharedPreferences sp = requireActivity().getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
                sp.edit().putString("logged_correo", currentCorreo).putString("logged_numero", m.getNumero()).apply();
            }
        } catch (Exception ex) {
            Log.e(TAG, "applyJsonToModel error", ex);
            Toast.makeText(requireContext(), "Error al aplicar datos del perfil.", Toast.LENGTH_LONG).show();
        }
    }

    private void mostrarDatos(MDocente modelo) {
        if (modelo == null) return;
        txtNumero.setText(nullToEmpty(modelo.getNumero()));
        txtNombre.setText(nullToEmpty(modelo.getNombre()));
        txtApp.setText(nullToEmpty(modelo.getApp()));
        txtApm.setText(nullToEmpty(modelo.getApm()));
        txtCorreo.setText(nullToEmpty(modelo.getCorreo()));
        if (tvIdOptional != null) tvIdOptional.setText(String.valueOf(modelo.getId_docente()));

        tvEstado.setText(mapIndexToLabel(estados, modelo.getEstado()));
        tvGrado.setText(mapIndexToLabel(grados, modelo.getGrado()));
        tvGenero.setText(mapIndexToLabel(generos, modelo.getGenero()));
    }

    private String mapIndexToLabel(String[] array, int value) {
        if (array == null || array.length == 0) return "";
        if (value >= 1 && value <= array.length) return array[value - 1];
        if (value >= 0 && value < array.length) return array[value];
        return "";
    }

    private void descargarFotoPorNumero(String numero) {
        if (numero == null || numero.isEmpty()) return;
        String endpoint = API.URL.endsWith("/") ? API.URL + "ApiD.php?api=bajarfoto" : API.URL + "/ApiD.php?api=bajarfoto";

        RequestQueue rq = VolleySingleton.getInstance(requireContext()).getRequestQueue();
        StringRequest req = new StringRequest(Request.Method.POST, endpoint,
                response -> {
                    try {
                        JSONObject obj = new JSONObject(response);
                        boolean error = obj.optBoolean("error", true);
                        String contenido = obj.optString("contenido", "");
                        if (!error && contenido != null && !contenido.isEmpty()) {
                            byte[] decoded = Base64.decode(contenido, Base64.DEFAULT);
                            Bitmap bmp = BitmapFactory.decodeByteArray(decoded, 0, decoded.length);
                            if (ivProfile != null && bmp != null) ivProfile.setImageBitmap(bmp);
                        }
                    } catch (Exception ex) {
                        Log.e(TAG, "Error parse foto response", ex);
                    }
                },
                error -> Log.e(TAG, "Error descargando foto", error)) {
            @Override
            protected Map<String, String> getParams() {
                Map<String,String> p = new HashMap<>();
                try { p.put("mat", URLEncoder.encode(numero, "UTF-8")); }
                catch (Exception e) { p.put("mat", numero); }
                return p;
            }
        };
        rq.add(req);
    }

    /* ---------------------------
       EDIT / UPDATE FLOW (numeric inputs)
     --------------------------- */
    private void showEditDialog() {
        ScrollView sv = new ScrollView(getContext());
        LinearLayout container = new LinearLayout(getContext());
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = dpToPx(14);
        container.setPadding(pad,pad,pad,pad);
        sv.addView(container);

        final String originalNumero = getTextOrEmpty(txtNumero);

        EditText etNumero = new EditText(getContext());
        etNumero.setHint("Número");
        etNumero.setInputType(InputType.TYPE_CLASS_TEXT);
        etNumero.setText(getTextOrEmpty(txtNumero));
        container.addView(etNumero);

        EditText etNombre = new EditText(getContext());
        etNombre.setHint("Nombre(s)");
        etNombre.setInputType(InputType.TYPE_CLASS_TEXT);
        etNombre.setText(getTextOrEmpty(txtNombre));
        container.addView(etNombre);

        EditText etApp = new EditText(getContext());
        etApp.setHint("Apellido Paterno");
        etApp.setInputType(InputType.TYPE_CLASS_TEXT);
        etApp.setText(getTextOrEmpty(txtApp));
        container.addView(etApp);

        EditText etApm = new EditText(getContext());
        etApm.setHint("Apellido Materno");
        etApm.setInputType(InputType.TYPE_CLASS_TEXT);
        etApm.setText(getTextOrEmpty(txtApm));
        container.addView(etApm);

        EditText etCorreo = new EditText(getContext());
        etCorreo.setHint("Correo");
        etCorreo.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        etCorreo.setText(getTextOrEmpty(txtCorreo));
        container.addView(etCorreo);

        // NUMERIC fields for grado / estado / genero (force numbers)
        EditText etGrado = new EditText(getContext());
        etGrado.setHint("Grado (1=Lic.,2=Ing.,3=Mtro.,4=Mtra.,5=Dr.,6=Dra.)");
        etGrado.setInputType(InputType.TYPE_CLASS_NUMBER);
        if (loadedGrado != -999 && loadedGrado >= 1) etGrado.setText(String.valueOf(loadedGrado));
        else etGrado.setText(getTextOrEmpty(tvGrado));
        container.addView(etGrado);

        EditText etEstado = new EditText(getContext());
        etEstado.setHint("Estado (1=Activo,2=Inactivo)");
        etEstado.setInputType(InputType.TYPE_CLASS_NUMBER);
        if (loadedEstado != -999 && loadedEstado >= 1) etEstado.setText(String.valueOf(loadedEstado));
        else etEstado.setText(getTextOrEmpty(tvEstado));
        container.addView(etEstado);

        EditText etGenero = new EditText(getContext());
        etGenero.setHint("Género (1=Masculino,2=Femenino)");
        etGenero.setInputType(InputType.TYPE_CLASS_NUMBER);
        if (loadedGenero != -999 && loadedGenero >= 1) etGenero.setText(String.valueOf(loadedGenero));
        else etGenero.setText(getTextOrEmpty(tvGenero));
        container.addView(etGenero);

        EditText etNuevaPass = new EditText(getContext());
        etNuevaPass.setHint("Nueva contraseña (opcional)");
        etNuevaPass.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        container.addView(etNuevaPass);

        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Editar perfil");
        builder.setView(sv);
        builder.setNegativeButton("Cancelar", (d, which) -> d.dismiss());
        builder.setPositiveButton("Guardar", null);

        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(dlg -> {
            Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            positive.setOnClickListener(v -> {
                String newNumero = etNumero.getText().toString().trim();
                String newNombre = etNombre.getText().toString().trim();
                String newApp = etApp.getText().toString().trim();
                String newApm = etApm.getText().toString().trim();
                String newCorreo = etCorreo.getText().toString().trim();
                String strGrado = etGrado.getText().toString().trim();
                String strEstado = etEstado.getText().toString().trim();
                String strGenero = etGenero.getText().toString().trim();
                String nuevaPass = etNuevaPass.getText().toString().trim();

                if (newNumero.isEmpty() || newNombre.isEmpty() || newApp.isEmpty() || newApm.isEmpty() || newCorreo.isEmpty()) {
                    Toast.makeText(getContext(), "Por favor complete los campos obligatorios.", Toast.LENGTH_SHORT).show();
                    return;
                }

                int gradoToSend, estadoToSend, generoToSend;
                try { gradoToSend = Integer.parseInt(strGrado); } catch (Exception ex) { Toast.makeText(getContext(), "Grado inválido (debe ser número 1..6).", Toast.LENGTH_SHORT).show(); return; }
                try { estadoToSend = Integer.parseInt(strEstado); } catch (Exception ex) { Toast.makeText(getContext(), "Estado inválido (1 o 2).", Toast.LENGTH_SHORT).show(); return; }
                try { generoToSend = Integer.parseInt(strGenero); } catch (Exception ex) { Toast.makeText(getContext(), "Género inválido (1 o 2).", Toast.LENGTH_SHORT).show(); return; }

                if (!(estadoToSend == 1 || estadoToSend == 2)) { Toast.makeText(getContext(), "Estado inválido (1=Activo,2=Inactivo).", Toast.LENGTH_LONG).show(); return; }
                if (!(generoToSend == 1 || generoToSend == 2)) { Toast.makeText(getContext(), "Género inválido (1=Masculino,2=Femenino).", Toast.LENGTH_LONG).show(); return; }
                if (gradoToSend < 1 || gradoToSend > 6) { Toast.makeText(getContext(), "Grado inválido (1..6).", Toast.LENGTH_LONG).show(); return; }

                String updateUrl = (API.MODIFICAR_DOCENTE != null && !API.MODIFICAR_DOCENTE.isEmpty())
                        ? API.MODIFICAR_DOCENTE
                        : ((API.DOC_ACTUALIZAR != null && !API.DOC_ACTUALIZAR.isEmpty()) ? API.DOC_ACTUALIZAR
                        : (API.URL.endsWith("/") ? API.URL + "ApiD.php?api=actualizar" : API.URL + "/ApiD.php?api=actualizar"));

                enviarActualizacionAlServidor(updateUrl, /*identifier*/ String.valueOf(bundleIdDocente > 0 ? bundleIdDocente : newNumero),
                        originalNumero, newNumero, newNombre, newApp, newApm, newCorreo, estadoToSend, generoToSend, gradoToSend,
                        (nuevaPass.isEmpty() ? null : nuevaPass), dialog);
            });
        });
        dialog.show();
    }

    private void enviarActualizacionAlServidor(String url, String identificador,
                                               String originalNumero,
                                               String numero, String nombre, String app, String apm, String correo,
                                               int estado, int genero, int grado, String nuevaPass,
                                               AlertDialog dialogToClose) {

        Dialogo dlg = new Dialogo(requireContext());
        dlg.mostrarDialogoProgress("Actualizando", "Enviando al servidor...");
        RequestQueue q = VolleySingleton.getInstance(requireContext()).getRequestQueue();

        StringRequest req = new StringRequest(Request.Method.POST, url,
                response -> {
                    dlg.cerrarDialogo();
                    Log.d(TAG, "RAW server response: " + response);
                    try {
                        JSONObject obj = new JSONObject(response);

                        // Determine success similarly to DocenteProfileFragment
                        boolean success = obj.optBoolean("success", false);
                        if (!success && obj.has("error")) success = !obj.optBoolean("error", true);
                        if (!success && obj.has("data")) success = true;

                        if (success) {
                            JSONObject data = obj.optJSONObject("data");
                            if (data != null) applyJsonToModel(data);
                            else if (currentCorreo != null && !currentCorreo.isEmpty()) loadModelFromServerIfPossible();
                            else {
                                txtNumero.setText(numero);
                                txtNombre.setText(nombre);
                                txtApp.setText(app);
                                txtApm.setText(apm);
                                txtCorreo.setText(correo);
                                tvEstado.setText(mapIndexToLabel(estados, estado));
                                tvGenero.setText(mapIndexToLabel(generos, genero));
                                tvGrado.setText(mapIndexToLabel(grados, grado));
                            }
                            String msg = obj.optString("message", obj.optString("msg", "Docente actualizado correctamente."));
                            Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show();
                            if (dialogToClose != null) dialogToClose.dismiss();
                            return;
                        }

                        // Not success — show server-provided message if present
                        String serverMsg = obj.optString("message", obj.optString("msg", obj.optString("error", "")));
                        if (serverMsg == null || serverMsg.trim().isEmpty()) {
                            // Unrecognized response — show raw
                            showUnrecognizedResponseDialog(response);
                        } else {
                            Toast.makeText(requireContext(), serverMsg, Toast.LENGTH_LONG).show();
                        }

                    } catch (Exception ex) {
                        Log.e(TAG, "Error parse actualizar response", ex);
                        showUnrecognizedResponseDialog(response);
                    }
                },
                error -> {
                    dlg.cerrarDialogo();
                    Log.e(TAG, "Volley error actualizar", error);
                    Toast.makeText(requireContext(), "Error de red al actualizar. Revise conexión.", Toast.LENGTH_LONG).show();
                }) {
            @Override
            protected Map<String,String> getParams() {
                Map<String,String> p = new HashMap<>();

                // IMPORTANT: Prefer to send numeric id_docente / identificador (by=id) — this matches DocenteProfileFragment
                String idFromUi = (tvIdOptional != null && tvIdOptional.getText() != null) ? tvIdOptional.getText().toString().trim() : "";
                if (!idFromUi.isEmpty() && isNumeric(idFromUi)) {
                    p.put("id_docente", idFromUi);
                    p.put("identificador", idFromUi);
                    p.put("by", "id");
                } else if (bundleIdDocente > 0) {
                    p.put("id_docente", String.valueOf(bundleIdDocente));
                    p.put("identificador", String.valueOf(bundleIdDocente));
                    p.put("by", "id");
                } else {
                    // fallback: use original numero as identificador
                    p.put("identificador", originalNumero != null ? originalNumero : "");
                    p.put("by", "numero");
                }

                // new values
                p.put("numero", numero != null ? numero : "");
                p.put("nombre", nombre != null ? nombre : "");
                p.put("app", app != null ? app : "");
                p.put("apm", apm != null ? apm : "");
                p.put("correo", correo != null ? correo : "");
                // numeric strings required by server
                p.put("estado", String.valueOf(estado));
                p.put("genero", String.valueOf(genero));
                p.put("grado", String.valueOf(grado));
                if (nuevaPass != null && !nuevaPass.isEmpty()) p.put("nuevaPass", nuevaPass);

                Log.d("Opcion1->enviarParams", "POST params: " + p.toString());
                return p;
            }
        };
        q.add(req);
    }

    private boolean isNumeric(String s) {
        if (s == null || s.isEmpty()) return false;
        try { Long.parseLong(s); return true; } catch (Exception e) { return false; }
    }

    // Show an alert dialog with the raw response so you can copy/paste it here
    private void showUnrecognizedResponseDialog(String raw) {
        AlertDialog.Builder b = new AlertDialog.Builder(requireContext());
        b.setTitle("Respuesta no reconocida del servidor");
        b.setMessage(raw == null ? "(vacía)" : raw);
        b.setPositiveButton("OK", (d,w) -> d.dismiss());
        b.show();
    }

    private void fallbackActualizarPerfilAdmin(String numero, int genero, String nuevaPass, AlertDialog dialogToClose) {
        Dialogo dlg = new Dialogo(requireContext());
        dlg.mostrarDialogoProgress("Actualizando (admin)", "Intentando ruta de administrador...");
        RequestQueue rq = VolleySingleton.getInstance(requireContext()).getRequestQueue();

        String adminUrl = API.URL;
        if (!adminUrl.endsWith("/")) adminUrl += "/";
        adminUrl += "ApiD.php?api=modificarPerfilAdmin";

        StringRequest req = new StringRequest(Request.Method.POST, adminUrl,
                response -> {
                    dlg.cerrarDialogo();
                    Log.d(TAG, "Respuesta modificarPerfilAdmin: " + response);
                    try {
                        JSONObject obj = new JSONObject(response);
                        boolean success = obj.optBoolean("success", false) || !obj.optBoolean("error", true);
                        if (success) {
                            JSONObject data = obj.optJSONObject("data");
                            if (data != null) applyJsonToModel(data);
                            else if (currentCorreo != null && !currentCorreo.isEmpty()) loadModelFromServerIfPossible();
                            Toast.makeText(requireContext(), obj.optString("message", "Perfil administrador actualizado"), Toast.LENGTH_LONG).show();
                            if (dialogToClose != null) dialogToClose.dismiss();
                            return;
                        }
                        String msg = obj.optString("message", obj.optString("msg", obj.optString("error", "")));
                        if (msg == null || msg.trim().isEmpty()) showUnrecognizedResponseDialog(response);
                        else Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show();
                    } catch (Exception ex) {
                        Log.e(TAG, "Error parse modificarPerfilAdmin response", ex);
                        showUnrecognizedResponseDialog(response);
                    }
                },
                error -> {
                    dlg.cerrarDialogo();
                    Log.e(TAG, "Volley error modificarPerfilAdmin", error);
                    Toast.makeText(requireContext(), "Error de red al actualizar (admin).", Toast.LENGTH_LONG).show();
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String,String> p = new HashMap<>();
                p.put("numero", numero != null ? numero : "");
                p.put("genero", String.valueOf(genero));
                if (nuevaPass != null && !nuevaPass.isEmpty()) p.put("nuevaPass", nuevaPass);
                return p;
            }
        };
        rq.add(req);
    }

    private void uploadPhotoToServer(Bitmap bmp) {
        if (bmp == null) return;
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        bmp.compress(Bitmap.CompressFormat.JPEG, 80, baos);
        byte[] bytes = baos.toByteArray();
        final String encoded = Base64.encodeToString(bytes, Base64.NO_WRAP);

        String url = API.URL;
        if (!url.endsWith("/")) url += "/";
        url += "ApiD.php?api=foto";

        Dialogo dlg = new Dialogo(requireContext());
        dlg.mostrarDialogoProgress("Subiendo foto", "Enviando imagen...");

        RequestQueue q = VolleySingleton.getInstance(requireContext()).getRequestQueue();
        StringRequest req = new StringRequest(Request.Method.POST, url,
                response -> {
                    dlg.cerrarDialogo();
                    try {
                        JSONObject obj = new JSONObject(response);
                        boolean success = obj.optBoolean("success", false) || !obj.optBoolean("error", true);
                        if (success) {
                            Toast.makeText(requireContext(), obj.optString("message", "Foto subida"), Toast.LENGTH_SHORT).show();
                        } else {
                            String msg = obj.optString("message", obj.optString("msg", obj.optString("error", "Error al subir foto")));
                            showUnrecognizedResponseDialog(response);
                            Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show();
                        }
                    } catch (Exception ex) {
                        Log.e(TAG, "upload parse error", ex);
                        showUnrecognizedResponseDialog(response);
                    }
                },
                error -> {
                    dlg.cerrarDialogo();
                    Log.e(TAG, "Volley error upload photo", error);
                    Toast.makeText(requireContext(), "Error de red al subir imagen.", Toast.LENGTH_LONG).show();
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String,String> p = new HashMap<>();
                String numero = getTextOrEmpty(txtNumero);
                p.put("archivo", encoded);
                p.put("mat", numero != null ? numero : "");
                return p;
            }
        };

        q.add(req);
    }

    /* ---------------------------
       small helpers
     --------------------------- */
    private String getTextOrEmpty(TextView tv) {
        return tv == null ? "" : (tv.getText() == null ? "" : tv.getText().toString());
    }

    private String nullToEmpty(String s) { return s == null ? "" : s; }

    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }
}
