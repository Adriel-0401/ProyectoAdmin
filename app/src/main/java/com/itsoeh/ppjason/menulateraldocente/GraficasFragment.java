package com.itsoeh.ppjason.menulateraldocente;

import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.android.volley.DefaultRetryPolicy;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.itsoeh.ppjason.menulateraldocente.conexion.API;
import com.itsoeh.ppjason.menulateraldocente.conexion.VolleySingleton;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class GraficasFragment extends Fragment {

    private static final String TAG = "GraficasFragment";

    // UI Components
    private BarChart graficaBarras;
    private PieChart graficaPastel;
    private ChipGroup chipGroupCharts;
    private Chip chipBarras;
    private FloatingActionButton fabReset;
    private TextView tvMetric1Value, tvMetric2Value, tvMetric3Value, tvEmpty;
    private TextView tvLastUpdate, tvDebugRaw;
    private ProgressBar progress;

    // Logic
    // We keep this variable in case you need it later, but we won't send it in the request to match Postman
    private String periodo = "2025-1";

    public GraficasFragment() { /* required */ }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_graficas, container, false);

        bindViews(v);
        setupListeners();

        if (getArguments() != null) {
            periodo = getArguments().getString("periodo", periodo);
        }

        cargarGraficas(); // Removed argument to indicate we are fetching general data

        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        cargarGraficas();
    }

    private void bindViews(View v) {
        graficaBarras = v.findViewById(R.id.grafbarras);
        graficaPastel = v.findViewById(R.id.grafpastel);
        chipGroupCharts = v.findViewById(R.id.chipGroupCharts);
        chipBarras = v.findViewById(R.id.chip_barras);
        fabReset = v.findViewById(R.id.fab_reset);

        tvMetric1Value = v.findViewById(R.id.tvMetric1Value);
        tvMetric2Value = v.findViewById(R.id.tvMetric2Value);
        tvMetric3Value = v.findViewById(R.id.tvMetric3Value);

        progress = v.findViewById(R.id.graf_progress);
        tvEmpty = v.findViewById(R.id.graf_empty);

        // Optional views handling
        int idLast = v.getResources().getIdentifier("tvLastUpdate", "id", requireContext().getPackageName());
        tvLastUpdate = (idLast != 0) ? v.findViewById(idLast) : null;
        if (tvLastUpdate != null) tvLastUpdate.setVisibility(View.GONE);

        int idRaw = v.getResources().getIdentifier("tvDebugRaw", "id", requireContext().getPackageName());
        tvDebugRaw = (idRaw != 0) ? v.findViewById(idRaw) : null;
        if (tvDebugRaw != null) tvDebugRaw.setVisibility(View.GONE);
    }

    private void setupListeners() {
        chipGroupCharts.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chip_barras) {
                graficaBarras.setVisibility(View.VISIBLE);
                graficaPastel.setVisibility(View.GONE);
                graficaBarras.animateY(800);
            } else {
                graficaPastel.setVisibility(View.VISIBLE);
                graficaBarras.setVisibility(View.GONE);
                graficaPastel.animateY(800);
            }
        });

        fabReset.setOnClickListener(v -> {
            cargarGraficas();
            Toast.makeText(requireContext(), "Actualizando...", Toast.LENGTH_SHORT).show();
        });
    }

    private void cargarGraficas() {
        showLoading(true);

        String url = API.GRAFICAR_GENERAL;
        // We append the timestamp here for caching issues
        final String urlWithTs = url + "&_=" + System.currentTimeMillis();

        Log.d(TAG, "Requesting URL (GET): " + urlWithTs);

        // CHANGED: Request.Method.POST -> Request.Method.GET
        StringRequest req = new StringRequest(Request.Method.GET, urlWithTs,
                response -> {
                    showLoading(false);
                    Log.d(TAG, "Response RAW: " + response);

                    if (tvDebugRaw != null) {
                        tvDebugRaw.setText(response);
                        tvDebugRaw.setVisibility(View.VISIBLE);
                    }

                    try {
                        if (response == null || response.trim().isEmpty()) {
                            showError("Respuesta vacía del servidor");
                            return;
                        }

                        JSONObject rootObj = new JSONObject(response);
                        JSONObject dataObj = null;

                        // Check success flag
                        if (rootObj.has("success") && !rootObj.optBoolean("success")) {
                            showError("Error: " + rootObj.optString("message"));
                            return;
                        }

                        // Extract 'data' object
                        if (rootObj.has("data")) {
                            dataObj = rootObj.getJSONObject("data");
                        } else {
                            // Fallback if data is in root
                            dataObj = rootObj;
                        }

                        // Parse Integers directly
                        int asistencia = dataObj.optInt("asistencia", 0);
                        int permiso = dataObj.optInt("permiso", 0);
                        int falta = dataObj.optInt("falta", 0);
                        int justificacion = dataObj.optInt("justificacion", 0);

                        // Parse Total
                        // Note: We prioritize the calculated total to ensure chart consistency
                        int calculatedTotal = asistencia + permiso + falta + justificacion;
                        int serverTotal = dataObj.optInt("total", calculatedTotal);

                        // Parse Last Update
                        String lastUpdate = dataObj.optString("last_update", "");
                        if (tvLastUpdate != null) {
                            if(!lastUpdate.isEmpty()) {
                                tvLastUpdate.setText("Actualizado: " + lastUpdate);
                                tvLastUpdate.setVisibility(View.VISIBLE);
                            } else {
                                tvLastUpdate.setVisibility(View.GONE);
                            }
                        }

                        Log.d(TAG, "Parsed: A=" + asistencia + " P=" + permiso + " F=" + falta + " J=" + justificacion);

                        // Update UI Metrics
                        tvMetric1Value.setText(String.valueOf(serverTotal)); // Total
                        tvMetric2Value.setText(String.valueOf(asistencia));  // Asistencia
                        tvMetric3Value.setText(String.valueOf(falta));       // Falta

                        if (serverTotal == 0) {
                            showError("No hay datos para mostrar");
                            graficaBarras.clear();
                            graficaPastel.clear();
                            return;
                        } else {
                            tvEmpty.setVisibility(View.GONE);
                        }

                        // Prepare Chart Data
                        String[] labels = {"Asistencia", "Permiso", "Falta", "Justif."};
                        float[] values = {(float) asistencia, (float) permiso, (float) falta, (float) justificacion};

                        configurarBarChart(labels, values);
                        configurarPieChart(labels, values);

                        // Refresh Visibility
                        if (chipBarras.isChecked()) {
                            graficaBarras.setVisibility(View.VISIBLE);
                            graficaPastel.setVisibility(View.GONE);
                            graficaBarras.animateY(1000);
                        } else {
                            graficaPastel.setVisibility(View.VISIBLE);
                            graficaBarras.setVisibility(View.GONE);
                            graficaPastel.animateY(1000);
                        }

                    } catch (Exception ex) {
                        Log.e(TAG, "JSON Parsing Error", ex);
                        showError("Error al procesar datos");
                    }
                },
                error -> {
                    showLoading(false);
                    Log.e(TAG, "Volley Error: " + error.toString());
                    showError("Error de conexión");
                }) {

            @Override
            public Map<String, String> getHeaders() {
                Map<String, String> headers = new HashMap<>();
                headers.put("Cache-Control", "no-cache");
                return headers;
            }

            // CHANGED: getParams is removed/commented because we are using GET.
            // This ensures we get the exact same data as the browser/Postman URL.
            /*
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> p = new HashMap<>();
                p.put("periodo", periodo);
                return p;
            }
            */
        };

        req.setShouldCache(false);
        req.setRetryPolicy(new DefaultRetryPolicy(
                10000,
                DefaultRetryPolicy.DEFAULT_MAX_RETRIES,
                DefaultRetryPolicy.DEFAULT_BACKOFF_MULT
        ));

        VolleySingleton.getInstance(requireContext()).addToRequestQueue(req);
    }

    private void showLoading(boolean show) {
        if (show) {
            progress.setVisibility(View.VISIBLE);
            tvEmpty.setVisibility(View.GONE);
            graficaBarras.setVisibility(View.INVISIBLE);
            graficaPastel.setVisibility(View.INVISIBLE);
        } else {
            progress.setVisibility(View.GONE);
        }
    }

    private void showError(String msg) {
        tvEmpty.setText(msg);
        tvEmpty.setVisibility(View.VISIBLE);
    }

    private void configurarBarChart(String[] labels, float[] values) {
        graficaBarras.clear();
        ArrayList<BarEntry> entries = new ArrayList<>();
        for (int i = 0; i < values.length; i++) entries.add(new BarEntry(i, values[i]));

        BarDataSet set = new BarDataSet(entries, "Asistencia");
        set.setColors(
                Color.parseColor("#4CAF50"), // Green
                Color.parseColor("#FFC107"), // Amber
                Color.parseColor("#F44336"), // Red
                Color.parseColor("#2196F3")  // Blue
        );
        set.setValueTextSize(14f);

        BarData data = new BarData(set);
        data.setBarWidth(0.9f);

        graficaBarras.setData(data);
        graficaBarras.getDescription().setEnabled(false);
        graficaBarras.getAxisRight().setEnabled(false);
        graficaBarras.setFitBars(true);

        XAxis xAxis = graficaBarras.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setDrawGridLines(false);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(labels));

        graficaBarras.invalidate();
    }

    private void configurarPieChart(String[] labels, float[] values) {
        graficaPastel.clear();
        ArrayList<PieEntry> entries = new ArrayList<>();
        int[] colors = new int[]{
                Color.parseColor("#4CAF50"),
                Color.parseColor("#FFC107"),
                Color.parseColor("#F44336"),
                Color.parseColor("#2196F3")
        };

        ArrayList<Integer> activeColors = new ArrayList<>();
        for (int i = 0; i < values.length; i++) {
            if (values[i] > 0) {
                entries.add(new PieEntry(values[i], labels[i]));
                activeColors.add(colors[i]);
            }
        }

        PieDataSet set = new PieDataSet(entries, "");
        set.setColors(activeColors);
        set.setValueTextSize(16f);
        set.setValueTextColor(Color.WHITE);

        PieData data = new PieData(set);
        graficaPastel.setData(data);
        graficaPastel.getDescription().setEnabled(false);
        graficaPastel.setCenterText("Total");
        graficaPastel.setCenterTextSize(16f);
        graficaPastel.setEntryLabelColor(Color.BLACK);

        graficaPastel.invalidate();
    }
}