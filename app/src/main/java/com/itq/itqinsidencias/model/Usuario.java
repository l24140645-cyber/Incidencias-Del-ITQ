package com.itq.itqinsidencias.model;

public class Usuario {
    private String uid;
    private String nombre;
    private String correo;
    private String rol; // "alumno" | "admin"
    private long fecha_registro;

    // Constructor vacío requerido para Firestore
    public Usuario() {
    }

    public Usuario(String uid, String nombre, String correo, String rol, long fecha_registro) {
        this.uid = uid;
        this.nombre = nombre;
        this.correo = correo;
        this.rol = rol;
        this.fecha_registro = fecha_registro;
    }

    public String getUid() {
        return uid;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    public long getFecha_registro() {
        return fecha_registro;
    }

    public void setFecha_registro(long fecha_registro) {
        this.fecha_registro = fecha_registro;
    }
}
