package com.itsoeh.ppjason.menulateraldocente.util;

import android.content.Context;
import android.util.Log;
import android.widget.Toast;

import com.android.volley.NetworkResponse;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.itsoeh.ppjason.menulateraldocente.conexion.API;
import com.itsoeh.ppjason.menulateraldocente.conexion.VolleySingleton;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class PaseHelper {
    private static final String TAG = "PaseHelper";

    public interface Callback {
        void onSuccess(JSONObject data);
        void onError(String message);
    }

    public static void registrarPase(Context ctx, int idInscripcion, String fecha /* yyyy-MM-dd or "" */, int valor, Callback cb) {
        RequestQueue q = VolleySingleton.getInstance(ctx).getRequestQueue();
        String url = API.GUARDAR_PASE;

        StringRequest post = new StringRequest(Request.Method.POST, url,
                response -> {
                    try {
                        JSONObject obj = new JSONObject(response);
                        if (obj.optBoolean("success", false)) {
                            // prefer "data" object if server returned it, otherwise return whole response
                            JSONObject data = obj.optJSONObject("data");
                            if (data == null) data = obj;
                            if (cb != null) cb.onSuccess(data);
                        } else {
                            String err = obj.optString("error", obj.optString("message", "Error servidor"));
                            if (cb != null) cb.onError(err);
                        }
                    } catch (Exception ex) {
                        Log.e(TAG, "Parse error", ex);
                        if (cb != null) cb.onError("Respuesta inválida del servidor");
                    }
                },
                error -> {
                    NetworkResponse nr = error.networkResponse;
                    String msg = error.getMessage();
                    if (nr != null) {
                        String body = "";
                        try { body = new String(nr.data); } catch (Exception ignored) {}
                        msg = "HTTP " + nr.statusCode + " - " + body;
                    }
                    Log.e(TAG, "Volley error registrarPase: " + msg, error);
                    if (cb != null) cb.onError(msg);
                    else Toast.makeText(ctx, "Error al registrar pase: " + msg, Toast.LENGTH_LONG).show();
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String,String> p = new HashMap<>();
                p.put("id_inscripcion", String.valueOf(idInscripcion));
                if (fecha != null && !fecha.isEmpty()) p.put("fecha", fecha);
                p.put("valor", String.valueOf(valor));
                return p;
            }
        };

        q.add(post);
    }

}
