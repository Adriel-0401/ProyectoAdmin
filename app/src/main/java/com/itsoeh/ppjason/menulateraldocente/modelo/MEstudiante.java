package com.itsoeh.ppjason.menulateraldocente.modelo;

/**
 * Model for Estudiante returned by the API. Includes common fields and
 * provides a default no-arg constructor required by some libraries.
 */
public class MEstudiante {

    private int id_estudiante;
    private int matricula;
    private String nombre;
    private String app;
    private String apm;
    private String correo;
    private int estado;
    private int genero;

    public MEstudiante() {
        // empty required constructor
    }

    public MEstudiante(int id_estudiante, int matricula, String nombre, String app, String apm,
                       String correo, int estado, int genero, String carrera) {
        this.id_estudiante = id_estudiante;
        this.matricula = matricula;
        this.nombre = nombre;
        this.app = app;
        this.apm = apm;
        this.correo = correo;
        this.estado = estado;
        this.genero = genero;
    }

    // --- Getters and setters ---
    public int getId_estudiante() {
        return id_estudiante;
    }

    public void setId_estudiante(int id_estudiante) {
        this.id_estudiante = id_estudiante;
    }

    public int getMatricula() {
        return matricula;
    }

    public void setMatricula(int matricula) {
        this.matricula = matricula;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApp() {
        return app;
    }

    public void setApp(String app) {
        this.app = app;
    }

    public String getApm() {
        return apm;
    }

    public void setApm(String apm) {
        this.apm = apm;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public int getEstado() {
        return estado;
    }

    public void setEstado(int estado) {
        this.estado = estado;
    }

    public int getGenero() {
        return genero;
    }

    public void setGenero(int genero) {
        this.genero = genero;
    }


    // Convenience: full name
    public String getFullName() {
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
}
