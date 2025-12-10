package com.itsoeh.ppjason.menulateraldocente.conexion;

public interface API {
    String URL = "http://192.168.137.33/integrador/admin/";
    //String URL = "http://192.168.101.6/integrador/";
    String VERIFICA = URL + "apiD.php?api=validar";
    String DOC_GUARDAR = URL + "apiD.php?api=guardar";
    String DOC_BUSCAR_POR_CORREO = URL + "apiD.php?api=consultarPorCorreo";
    String DOC_ACTUALIZAR = URL + "apiD.php?api=actualizar";
    

    // Grupo
    String ACTUALIZAR_GRUPO = URL + "ApiAdmin.php?api=actualizarGrupo";
    // inside public interface API { ... }
    String GUARDAR_GRUPO = URL + "ApiAdmin.php?api=guardarGrupo";
    String DOC_LISTAR_GRUPOS = URL + "ApiAdmin.php?api=listarGrupos";
    // API.java (add)


    // RIESGO
    String DETECTAR_RIESGO = URL + "ApiAdmin.php?api=detectarRiesgo";
    // New: PASE
    String GUARDAR_PASE = URL + "ApiAdmin.php?api=guardarPase";
    String LISTAR_INSCRIPCIONES = URL + "ApiAdmin.php?api=listarInscripciones";

    // Attendance summary per period (Asistencia, Permiso, Falta, Justificacion)
    String ASISTENCIA_GENERAL = URL + "ApiAdmin.php?api=asistenciaGeneral";
    String GRAFICAR_GENERAL = URL + "ApiAdmin.php?api=graficarGeneral";



    //Estudiante
    String LISTAR_ESTUDIANTES = URL + "ApiAdmin.php?api=listarEstudiantes";
    String GUARDAR_ESTUDIANTE = URL + "ApiAdmin.php?api=guardarEstudiante";
    String MODIFICAR_ESTUDIANTE = URL + "ApiAdmin.php?api=actualizarEstudiante";

    // Docente
    String DOC_GUARDAR_ADMIN = URL + "ApiAdmin.php?api=guardarDocente";
    String MODIFICAR_DOCENTE = URL + "ApiAdmin.php?api=actualizarDocente";
    String LISTAR_DOCENTES = URL + "ApiAdmin.php?api=listarDocentes";
}
