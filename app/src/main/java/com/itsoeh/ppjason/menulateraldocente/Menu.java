package com.itsoeh.ppjason.menulateraldocente;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.google.android.material.navigation.NavigationView;
import com.google.gson.Gson;
import com.itsoeh.ppjason.menulateraldocente.conexion.API;
import com.itsoeh.ppjason.menulateraldocente.conexion.VolleySingleton;
import com.itsoeh.ppjason.menulateraldocente.modelo.MDocente;
import com.itsoeh.ppjason.menulateraldocente.util.Dialogo;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link Menu#newInstance} factory method to
 * create an instance of this fragment.
 */
public class Menu extends Fragment {
    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private Toolbar toolbar;
    private ActionBarDrawerToggle drawerToggle;
    private NavController controlDeNavegacion;

    private TextView txtDocente;
    private TextView txtCorreo;

    private Bundle paquete;

    private SharedPreferences prefs;

    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";

    private String mParam1;
    private String mParam2;

    public Menu() {
        // Required empty public constructor
    }

    public static Menu newInstance(String param1, String param2) {
        Menu fragment = new Menu();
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
        View v= inflater.inflate(R.layout.fragment_menu, container, false);
        this.cargaMenuLateral(v);
        return v;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        vincularComponentes(view);
        escuchadores(view);
        String correo = this.leerCorreoDesdeShareP(view);
        this.cargarUsuarioDesdeBD(correo);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // cleanup: remove drawer listener to avoid leaks
        if (drawerLayout != null && drawerToggle != null) {
            drawerLayout.removeDrawerListener(drawerToggle);
        }
    }

    private String leerCorreoDesdeShareP(View view){
        prefs = requireActivity().getSharedPreferences("MisPreferencias", view.getContext().MODE_PRIVATE);
        String correo = prefs.getString("correo", "");
        return correo;
    }

    private void vincularComponentes(View view) {
        controlDeNavegacion = Navigation.findNavController(view);
        paquete = getArguments();//lee la informacion enviada del fragment anterior
    }

    private void escuchadores(View view) {
        // reserved for future listeners
    }

    private void cargarUsuarioDesdeBD(String correo){
        Dialogo nuevo=new Dialogo(this.getContext());//crear un cuadro de dialogo
        nuevo.mostrarDialogoProgress("Por favor espere","Conectando con el servidor");
        RequestQueue colaDeSolicitudes= VolleySingleton.getInstance(this.getContext()).getRequestQueue();
        StringRequest solicitud= new StringRequest(Request.Method.POST, API.DOC_BUSCAR_POR_CORREO,
                new Response.Listener<String>() {
                    @Override
                    public void onResponse(String response) {
                        nuevo.cerrarDialogo();//apaga el cuadro de dialogo
                        try {
                            JSONObject obj=new JSONObject(response);
                            JSONArray array = obj.getJSONArray("msg");
                            JSONObject reg0=new JSONObject(array.getString(0));

                            MDocente modelo=new MDocente();
                            modelo.setId_docente(reg0.getInt("id_docente"));
                            modelo.setNumero(reg0.getString("numero"));
                            modelo.setNombre(reg0.getString("nombre"));
                            modelo.setApp(reg0.getString("app"));
                            modelo.setApm(reg0.getString("apm"));
                            modelo.setCorreo(reg0.getString("correo"));
                            modelo.setEstado(reg0.getInt("estado"));
                            modelo.setGenero(reg0.getInt("genero"));
                            modelo.setGrado(reg0.getInt("grado"));
                            txtDocente.setText(modelo.getNombre()+" "+modelo.getApp()+" "+modelo.getApm());
                            txtCorreo.setText(modelo.getCorreo());
                            guardaObjetoEnSharedP(modelo);
                        }catch (Exception ex){
                            nuevo.mostrarDialogoBoton("Error","Error de formato "+ex.getMessage());
                        }
                    }
                }, new Response.ErrorListener() {
            @Override
            public void onErrorResponse(VolleyError error) {
                nuevo.cerrarDialogo();
                nuevo.mostrarDialogoBoton("No se puedo conectar","Verifique su conexion a Internet");
            }
        }){
            @Override
            protected Map<String, String> getParams(){
                Map<String, String> param=new HashMap<String,String>();
                param.put("correo", correo);
                return param;
            }
        };
        colaDeSolicitudes.add(solicitud);
    }

    private void guardaObjetoEnSharedP(MDocente modelo){
        prefs = requireActivity().getSharedPreferences("MisPreferencias", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        Gson gson = new Gson();
        String usuario = gson.toJson(modelo);
        editor.putString("usuario", usuario);
        editor.apply();
    }

    private void cargaMenuLateral(View view) {
        // find views from fragment layout
        drawerLayout = view.findViewById(R.id.drawer_menulayout);
        navigationView = view.findViewById(R.id.menu_navview);
        toolbar = view.findViewById(R.id.menu_toolbar);

        // obtain NavController here too (safer than relying only on vincularComponentes)
        try {
            controlDeNavegacion = Navigation.findNavController(view);
        } catch (Exception ex) {
            controlDeNavegacion = null;
        }

        // set header textviews
        View encabezado = navigationView.getHeaderView(0);
        txtDocente = encabezado.findViewById(R.id.encabezado_txtnombreusuario);
        txtCorreo = encabezado.findViewById(R.id.encabezado_txtcorreo);

        // Set Toolbar as ActionBar (ensure you used a NoActionBar theme; otherwise remove this)
        AppCompatActivity activity = (AppCompatActivity) requireActivity();
        try {
            activity.setSupportActionBar(toolbar);
            if (activity.getSupportActionBar() != null) {
                activity.getSupportActionBar().setTitle("Menú principal");
            }
        } catch (IllegalStateException ise) {
            toolbar.setTitle("Menú principal");
        }

        // Create and sync the drawer toggle (hamburger)
        drawerToggle = new ActionBarDrawerToggle(
                activity,
                drawerLayout,
                toolbar,
                R.string.open,
                R.string.close
        );
        drawerLayout.addDrawerListener(drawerToggle);
        drawerToggle.syncState();

        // Cargar el fragmento por defecto (Perfil)
        getChildFragmentManager()
                .beginTransaction()
                .replace(R.id.menu_contenedor_interno, new Opcion1())
                .commit();

        // Ensure the first item is shown selected
        navigationView.setCheckedItem(R.id.lateral_opcion1);

        // Listener de opciones del drawer
        navigationView.setNavigationItemSelectedListener(item -> {
            Fragment fragment = null;
            int id = item.getItemId();

            // Perfil
            if (id == R.id.lateral_opcion1) {
                fragment = new Opcion1();
                fragment.setArguments(paquete);
                toolbar.setTitle("Perfil");

                // Gestión de Usuarios (handle typo "latelar_opcion2" too)
            } else if (id == R.id.latelar_opcion2) {
                fragment = new Opcion2();
                toolbar.setTitle("Gestión de Usuarios");

                // Gestión de Materias
            } else if (id == R.id.lateral_opcion3) {
                fragment = new Opcion3();
                toolbar.setTitle("Gestión de Materias");

                // Gestión de Docentes
            } else if (id == R.id.lateral_opcion4) {
                fragment = new Opcion4();
                toolbar.setTitle("Gestión de Docentes");

                // Riesgo (NEW)
            } else if (id == R.id.lateral_riesgo) {
                fragment = new RiesgoFragment();
                toolbar.setTitle("Estudiantes en Riesgo");

                // Riesgo (NEW)
            } else if (id == R.id.lateral_graficar) {
                fragment = new GraficasFragment();
                toolbar.setTitle("Graficacion");


                // Acerca de
            } else if (id == R.id.lateral_opcion5) {
                toolbar.setTitle("Acerca de");
                androidx.appcompat.app.AlertDialog.Builder b = new androidx.appcompat.app.AlertDialog.Builder(requireContext());
                String aboutMsg = "ISICheck\nVersión: 1.0\nDesarrollado por: Tu Equipo\n\nAplicación de administración escolar.";
                b.setTitle("Acerca de")
                        .setMessage(aboutMsg)
                        .setPositiveButton("Aceptar", (dialog, which) -> dialog.dismiss())
                        .show();

                // Ajustes (placeholder)
            } else if (id == R.id.lateral_opcion6) {
                fragment = new Opcion6();
                toolbar.setTitle("Estudiante en Riesgo");

                // Salir (logout)
            } else if (id == R.id.lateral_opcion7) {
                toolbar.setTitle("Salir");
                new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                        .setTitle("Confirmar")
                        .setMessage("¿Desea cerrar sesión?")
                        .setPositiveButton("Sí", (dialog, which) -> {
                            // clear saved user info
                            prefs = requireActivity().getSharedPreferences("MisPreferencias", Context.MODE_PRIVATE);
                            SharedPreferences.Editor editor = prefs.edit();
                            editor.remove("usuario");
                            editor.remove("correo");
                            editor.apply();

                            // close drawer then navigate to login (if nav controller available) or finish activity
                            drawerLayout.closeDrawer(GravityCompat.START);

                            if (controlDeNavegacion != null) {
                                try {
                                    controlDeNavegacion.navigate(R.id.action_menu_to_login);
                                } catch (Exception ex) {
                                    requireActivity().finish();
                                }
                            } else {
                                requireActivity().finish();
                            }
                        })
                        .setNegativeButton("No", (dialog, which) -> {
                            drawerLayout.closeDrawer(GravityCompat.START);
                            dialog.dismiss();
                        })
                        .show();
            }

            // If a fragment was selected, swap it in
            if (fragment != null) {
                getChildFragmentManager()
                        .beginTransaction()
                        .replace(R.id.menu_contenedor_interno, fragment)
                        .commit();
                drawerLayout.closeDrawer(GravityCompat.START);
            } else {
                // no fragment -> ensure drawer closes (dialogs/logout already handle closing)
                drawerLayout.closeDrawer(GravityCompat.START);
            }

            return true;
        });
    }
}
