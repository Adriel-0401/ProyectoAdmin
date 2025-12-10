package com.itsoeh.ppjason.menulateraldocente.modelo;

public class MGrupo {
    private int id_grupo;
    private String clave;
    private String periodo;
    private String carrera;
    private String asignatura;
    private int estado;
    private int inscripciones;
    private String horario;

    public MGrupo() {
    }

    public MGrupo(String asignatura, String carrera, String clave, int estado, String horario, int id_grupo, int inscripciones, String periodo) {
        this.asignatura = asignatura;
        this.carrera = carrera;
        this.clave = clave;
        this.estado = estado;
        this.horario = horario;
        this.id_grupo = id_grupo;
        this.inscripciones = inscripciones;
        this.periodo = periodo;
    }

    public String getAsignatura() {
        return asignatura;
    }

    public void setAsignatura(String asignatura) {
        this.asignatura = asignatura;
    }

    public String getCarrera() {
        return carrera;
    }

    public void setCarrera(String carrera) {
        this.carrera = carrera;
    }

    public String getClave() {
        return clave;
    }

    public void setClave(String clave) {
        this.clave = clave;
    }

    public int getEstado() {
        return estado;
    }

    public void setEstado(int estado) {
        this.estado = estado;
    }

    public String getHorario() {
        return horario;
    }

    public void setHorario(String horario) {
        this.horario = horario;
    }

    public int getId_grupo() {
        return id_grupo;
    }

    public void setId_grupo(int id_grupo) {
        this.id_grupo = id_grupo;
    }

    public int getInscripciones() {
        return inscripciones;
    }

    public void setInscripciones(int inscripciones) {
        this.inscripciones = inscripciones;
    }

    public String getPeriodo() {
        return periodo;
    }

    public void setPeriodo(String periodo) {
        this.periodo = periodo;
    }

    @Override
    public String toString() {
        return "MGrupo{" +
                "asignatura='" + asignatura + '\'' +
                ", id_grupo=" + id_grupo +
                ", clave='" + clave + '\'' +
                ", periodo='" + periodo + '\'' +
                ", carrera='" + carrera + '\'' +
                ", estado=" + estado +
                ", inscripciones=" + inscripciones +
                ", horario='" + horario + '\'' +
                '}';
    }
}

