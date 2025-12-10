package com.itsoeh.ppjason.menulateraldocente;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.itsoeh.ppjason.menulateraldocente.util.Dialogo;

import java.security.SecureRandom;
import java.util.Locale;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.mail.AuthenticationFailedException;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.SendFailedException;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;

/**
 * OlvideContrasena fragment - sends token to user's email and then opens the token input dialog.
 *
 * Behavior:
 *  - Attempts to send the token via SMTP using configured credentials.
 *  - Does NOT show the token value anywhere.
 *  - After send attempt (success or failure) it opens the "Introduce el token" dialog
 *    so the user can paste the token from another device.
 *
 * REQUIREMENTS:
 *  - <uses-permission android:name="android.permission.INTERNET" /> in AndroidManifest.
 *  - JavaMail libs in Gradle.
 *
 * SECURITY NOTE:
 *  - Hardcoding credentials in the app is insecure. For production, implement server-side sending.
 */
public class OlvideContrasena extends Fragment {

    private static final String TAG = "OlvideContrasena";

    private TextInputEditText etEmail;
    private MaterialButton btnSend;
    private View rootView;

    // Token handling
    private String tokenGenerado = null;
    private long tokenTimestamp = 0L;
    private static final long TOKEN_VALID_MS = 5 * 60 * 1000; // 5 minutes

    // Executor for background email sending
    private static final ExecutorService EMAIL_EXEC = Executors.newSingleThreadExecutor();

    // === CONFIGURATION ===
    private static final String DEFAULT_PLACEHOLDER_EMAIL = "youremail@example.com";
    private static final String DEFAULT_PLACEHOLDER_APP_PASS = "your-app-password";

    // Your SMTP credentials (you already asked to have these)
    private static final String REMITENTE = "isichecksistemas@gmail.com";
    private static final String APP_PASSWORD = "jrzr urpd zskx icir";
    // =====================

    public OlvideContrasena() { /* Required empty constructor */ }

    public static OlvideContrasena newInstance(String param1, String param2) {
        OlvideContrasena fragment = new OlvideContrasena();
        Bundle args = new Bundle();
        args.putString("param1", param1);
        args.putString("param2", param2);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_olvide_contrasena, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        rootView = view;
        bindViews(view);
        setupListeners();
    }

    private void bindViews(View view) {
        etEmail = view.findViewById(R.id.editTextEmail);
        btnSend = view.findViewById(R.id.buttonSendEmail);
    }

    private void setupListeners() {
        btnSend.setOnClickListener(v -> attemptSendReset());
    }

    private void attemptSendReset() {
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        if (TextUtils.isEmpty(email)) {
            etEmail.setError("Ingrese su correo institucional");
            etEmail.requestFocus();
            return;
        }

        Dialogo dlg = new Dialogo(requireContext());
        dlg.mostrarDialogoProgress("Por favor espere", "Generando y enviando token...");

        tokenGenerado = generarToken(6);
        tokenTimestamp = System.currentTimeMillis();

        String asunto = "Recuperación de Contraseña";
        String mensaje = String.format(Locale.getDefault(),
                "Tu token de recuperación es: %s\n\nEste token es válido por 5 minutos.", tokenGenerado);

        boolean credentialsConfigured = !REMITENTE.equals(DEFAULT_PLACEHOLDER_EMAIL) && !APP_PASSWORD.equals(DEFAULT_PLACEHOLDER_APP_PASS);

        // If credentials are not configured, DON'T show token; just notify and open input dialog
        if (!credentialsConfigured) {
            new Handler(Looper.getMainLooper()).post(() -> {
                dlg.cerrarDialogo();
                Toast.makeText(requireContext(), "SMTP no configurado. Si el token fue enviado desde el servidor, revísalo; de lo contrario reintenta.", Toast.LENGTH_LONG).show();
                showTokenDialog(email);
            });
            return;
        }

        // Attempt SMTP send; regardless of outcome open the token input dialog
        enviarCorreo(email, asunto, mensaje, REMITENTE, APP_PASSWORD, requireContext(), new EmailCallback() {
            @Override
            public void onSuccess() {
                new Handler(Looper.getMainLooper()).post(() -> {
                    dlg.cerrarDialogo();
                    Toast.makeText(requireContext(), "Correo enviado (si la dirección existe). Introduce el token desde tu otro dispositivo.", Toast.LENGTH_LONG).show();
                    showTokenDialog(email);
                });
            }

            @Override
            public void onFailure(String reason) {
                new Handler(Looper.getMainLooper()).post(() -> {
                    dlg.cerrarDialogo();
                    Toast.makeText(requireContext(), "Error al enviar token: " + reason + ". Introduce el token si ya lo recibiste o reintenta.", Toast.LENGTH_LONG).show();
                    showTokenDialog(email);
                });
            }
        });
    }

    /**
     * Shows the token input dialog ("Introduce el token"). DOES NOT display the token itself.
     */
    private void showTokenDialog(String email) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Introduce el token");

        final EditText input = new EditText(requireContext());
        input.setHint("Token (pega desde el otro dispositivo)");
        builder.setView(input);

        builder.setPositiveButton("Confirmar", (dialog, which) -> {
            String tokenInsertado = input.getText() != null ? input.getText().toString().trim() : "";
            if (tokenGenerado == null) {
                // If no token generated in this session
                Toast.makeText(requireContext(), "No se ha generado token. Pulsa Enviar.", Toast.LENGTH_SHORT).show();
                return;
            }
            long ahora = System.currentTimeMillis();
            if (ahora - tokenTimestamp > TOKEN_VALID_MS) {
                tokenGenerado = null;
                Toast.makeText(requireContext(), "Token vencido. Solicita uno nuevo.", Toast.LENGTH_LONG).show();
                return;
            }
            if (tokenGenerado.equals(tokenInsertado)) {
                Toast.makeText(requireContext(), "Token correcto.", Toast.LENGTH_LONG).show();
                tokenGenerado = null; // invalidate after use
                // navigate to change password screen, pass the correo
                try {
                    Bundle args = new Bundle();
                    args.putString("correo", email);
                    Navigation.findNavController(rootView).navigate(R.id.action_olvideContrasena_to_nuevoContrasena, args);
                } catch (Exception ex) {
                    new Dialogo(requireContext()).mostrarDialogoBoton("Navegación", "No se pudo abrir la pantalla de nueva contraseña: " + ex.getMessage());
                }
            } else {
                Toast.makeText(requireContext(), "Token incorrecto.", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Reenviar", (dialog, which) -> {
            // regenerate token and resend (still don't display token)
            tokenGenerado = generarToken(6);
            tokenTimestamp = System.currentTimeMillis();

            String asunto = "Recuperación de Contraseña - Reenvío";
            String mensaje = String.format(Locale.getDefault(),
                    "Tu nuevo token de recuperación es: %s\n\nEste token es válido por 5 minutos.", tokenGenerado);

            Dialogo dlg = new Dialogo(requireContext());
            dlg.mostrarDialogoProgress("Por favor espere", "Reenviando token...");

            boolean credentialsConfigured = !REMITENTE.equals(DEFAULT_PLACEHOLDER_EMAIL) && !APP_PASSWORD.equals(DEFAULT_PLACEHOLDER_APP_PASS);

            if (!credentialsConfigured) {
                new Handler(Looper.getMainLooper()).post(() -> {
                    dlg.cerrarDialogo();
                    Toast.makeText(requireContext(), "SMTP no configurado. Si el token fue enviado desde el servidor, revísalo; de lo contrario reintenta.", Toast.LENGTH_LONG).show();
                    // open the same input dialog again
                    showTokenDialog(email);
                });
                return;
            }

            enviarCorreo(email, asunto, mensaje, REMITENTE, APP_PASSWORD, requireContext(), new EmailCallback() {
                @Override
                public void onSuccess() {
                    new Handler(Looper.getMainLooper()).post(() -> {
                        dlg.cerrarDialogo();
                        Toast.makeText(requireContext(), "Correo reenviado (si la dirección existe). Introduce el token desde tu otro dispositivo.", Toast.LENGTH_LONG).show();
                        showTokenDialog(email);
                    });
                }

                @Override
                public void onFailure(String reason) {
                    new Handler(Looper.getMainLooper()).post(() -> {
                        dlg.cerrarDialogo();
                        Toast.makeText(requireContext(), "Error al reenviar token: " + reason + ". Introduce el token si ya lo recibiste o reintenta.", Toast.LENGTH_LONG).show();
                        showTokenDialog(email);
                    });
                }
            });
        });

        builder.setNeutralButton("Cancelar", (dialog, which) -> dialog.dismiss());
        builder.setCancelable(false);
        builder.show();
    }

    /**
     * Sends mail using JavaMail in background using SMTP.
     * Uses explicit Transport connect for better exception diagnostics.
     * On completion invokes callback on the main thread.
     */
    private void enviarCorreo(final String correo, final String asunto, final String mensaje,
                              final String remitente, final String appPassword, final android.content.Context context,
                              final EmailCallback callback) {

        EMAIL_EXEC.execute(() -> {
            final Handler mainHandler = new Handler(Looper.getMainLooper());
            try {
                Properties props = new Properties();
                props.put("mail.transport.protocol", "smtp");
                props.put("mail.smtp.auth", "true");
                props.put("mail.smtp.starttls.enable", "true"); // use STARTTLS (port 587)
                props.put("mail.smtp.host", "smtp.gmail.com");
                props.put("mail.smtp.port", "587");
                props.put("mail.smtp.ssl.trust", "smtp.gmail.com");
                props.put("mail.smtp.ssl.protocols", "TLSv1.2");

                Session session = Session.getInstance(props, null);

                Message msg = new MimeMessage(session);
                msg.setFrom(new InternetAddress(remitente));
                msg.setRecipients(Message.RecipientType.TO, InternetAddress.parse(correo, false));
                msg.setSubject(asunto);
                msg.setText(mensaje);
                msg.setHeader("X-Mailer", "AndroidMail");

                Transport transport = session.getTransport("smtp");
                try {
                    // explicit connect gives clearer exception messages
                    transport.connect("smtp.gmail.com", 587, remitente, appPassword);
                    transport.sendMessage(msg, msg.getAllRecipients());
                } finally {
                    try { transport.close(); } catch (Exception ignored) {}
                }

                // notify success on UI thread
                mainHandler.post(() -> {
                    if (callback != null) callback.onSuccess();
                });

            } catch (final AuthenticationFailedException authEx) {
                Log.e(TAG, "Auth failed sending email", authEx);
                final String reason = "Autenticación fallida: revisa el remitente y la contraseña de aplicación (app password).";
                mainHandler.post(() -> {
                    Toast.makeText(context, "Error SMTP: " + reason, Toast.LENGTH_LONG).show();
                    if (callback != null) callback.onFailure(reason);
                });
            } catch (final SendFailedException sendFailed) {
                Log.e(TAG, "SendFailedException", sendFailed);
                final String reason = "Error al enviar (dirección inválida o rechazo del servidor): " + safeMessage(sendFailed);
                mainHandler.post(() -> {
                    Toast.makeText(context, "Error SMTP: " + reason, Toast.LENGTH_LONG).show();
                    if (callback != null) callback.onFailure(reason);
                });
            } catch (final MessagingException me) {
                Log.e(TAG, "MessagingException sending email", me);
                final String reason = "Problema de mensajería SMTP: " + safeMessage(me);
                mainHandler.post(() -> {
                    Toast.makeText(context, "Error SMTP: " + reason, Toast.LENGTH_LONG).show();
                    if (callback != null) callback.onFailure(reason);
                });
            } catch (final Exception ex) {
                Log.e(TAG, "Unexpected error sending email", ex);
                final String reason = "Error inesperado al enviar correo: " + safeMessage(ex);
                mainHandler.post(() -> {
                    Toast.makeText(context, "Error SMTP: " + reason, Toast.LENGTH_LONG).show();
                    if (callback != null) callback.onFailure(reason);
                });
            }
        });
    }

    /**
     * Generate secure alphanumeric token
     */
    private String generarToken(int longitud) {
        final String caracteres = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        SecureRandom rnd = new SecureRandom();
        StringBuilder sb = new StringBuilder(longitud);
        for (int i = 0; i < longitud; i++) {
            int idx = rnd.nextInt(caracteres.length());
            sb.append(caracteres.charAt(idx));
        }
        return sb.toString();
    }

    /**
     * Return safe message (avoid nulls)
     */
    private static String safeMessage(Throwable t) {
        if (t == null) return "";
        if (t.getMessage() != null && !t.getMessage().isEmpty()) return t.getMessage();
        if (t.getCause() != null && t.getCause().getMessage() != null) return t.getCause().getMessage();
        return t.toString();
    }

    /**
     * Simple callback to notify sender outcome.
     */
    private interface EmailCallback {
        void onSuccess();
        void onFailure(String reason);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        // Do not shutdown EMAIL_EXEC here; application lifecycle should handle executor shutdown if desired.
    }
}
