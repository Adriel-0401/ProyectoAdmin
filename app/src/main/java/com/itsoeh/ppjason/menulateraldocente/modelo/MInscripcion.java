package com.itsoeh.ppjason.menulateraldocente.modelo;

public class MInscripcion {
    private int idInscripcion;
    private int idEstudiante;
    private int modalidad;    // stored as int in DB (0 if unknown)
    private int estado;       // stored as int in DB (0 pending, 1 accepted, ...)
    private String matricula;
    private String nombre;

    public MInscripcion() { }

    public int getIdInscripcion() { return idInscripcion; }
    public void setIdInscripcion(int idInscripcion) { this.idInscripcion = idInscripcion; }

    public int getIdEstudiante() { return idEstudiante; }
    public void setIdEstudiante(int idEstudiante) { this.idEstudiante = idEstudiante; }

    public int getModalidad() { return modalidad; }
    public void setModalidad(int modalidad) { this.modalidad = modalidad; }

    public int getEstado() { return estado; }
    public void setEstado(int estado) { this.estado = estado; }

    public String getMatricula() { return matricula == null ? "" : matricula; }
    public void setMatricula(String matricula) { this.matricula = matricula; }

    public String getNombre() { return nombre == null ? "" : nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
}
