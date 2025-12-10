package com.itsoeh.ppjason.menulateraldocente.util;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.cardview.widget.CardView;

import com.itsoeh.ppjason.menulateraldocente.R;

/**
 * Small dialog helper used across the app for progress and simple messages.
 */
public class Dialogo {
    private Dialog dialogo;
    private TextView tvtitulo;
    private TextView tvMessage;
    private CardView btnAccept;
    private ProgressBar progressBar;
    private final Context contexto;

    public Dialogo(Context contexto) {
        this.contexto = contexto;
        dialogo = new Dialog(contexto);
        dialogo.setContentView(R.layout.dialogo_msg);
        if (dialogo.getWindow() != null) {
            dialogo.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        tvtitulo = dialogo.findViewById(R.id.msg_titulo);
        tvMessage = dialogo.findViewById(R.id.msg_mensaje);
        btnAccept = dialogo.findViewById(R.id.msg_btnAccept);
        progressBar = dialogo.findViewById(R.id.msg_progres);

        // default: dismiss when user taps accept
        if (btnAccept != null) {
            btnAccept.setOnClickListener(v -> {
                if (dialogo != null && dialogo.isShowing()) dialogo.dismiss();
            });
        }
    }

    public void mostrarDialogoBoton(String titulo, String mensaje) {
        if (tvtitulo != null) tvtitulo.setText(titulo);
        if (tvMessage != null) tvMessage.setText(mensaje);
        if (progressBar != null) progressBar.setVisibility(View.GONE);
        if (btnAccept != null) btnAccept.setVisibility(View.VISIBLE);
        if (dialogo != null && !dialogo.isShowing()) dialogo.show();
    }

    public void mostrarDialogoProgress(String titulo, String mensaje) {
        if (tvtitulo != null) tvtitulo.setText(titulo);
        if (tvMessage != null) tvMessage.setText(mensaje);
        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
        if (btnAccept != null) btnAccept.setVisibility(View.GONE);
        if (dialogo != null && !dialogo.isShowing()) dialogo.show();
    }

    public void cerrarDialogo() {
        if (dialogo != null && dialogo.isShowing()) dialogo.dismiss();
    }

    /**
     * Allow caller to control whether the dialog is cancelable by back button / touch outside.
     */
    public void setCancelable(boolean cancelable) {
        if (dialogo != null) dialogo.setCancelable(cancelable);
    }
}
