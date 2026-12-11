package com.itq.itqinsidencias.model;

import com.google.firebase.firestore.GeoPoint;
import java.util.ArrayList;
import java.util.List;

public class Incidencia {
    private String id;
    private String titulo;
    private String descripcion;
    private String edificio;
    private GeoPoint ubicacion;
    private List<String> fotos;
    private String estatus; // "Pendiente", "En proceso", "Resuelto"
    private String prioridad; // "Baja", "Media", "Alta"
    private String usuario_id;
    private long timestamp;

    // Constructor vacío requerido por Firestore
    public Incidencia() {
        this.fotos = new ArrayList<>();
    }

    public Incidencia(String id, String titulo, String descripcion, String edificio,
                      GeoPoint ubicacion, List<String> fotos, String estatus,
                      String prioridad, String usuario_id, long timestamp) {
        this.id = id;
        this.titulo = titulo;
        this.descripcion = descripcion;
        this.edificio = edificio;
        this.ubicacion = ubicacion;
        this.fotos = (fotos != null) ? fotos : new ArrayList<>();
        this.estatus = estatus;
        this.prioridad = prioridad;
        this.usuario_id = usuario_id;
        this.timestamp = timestamp;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getEdificio() {
        return edificio;
    }

    public void setEdificio(String edificio) {
        this.edificio = edificio;
    }

    public GeoPoint getUbicacion() {
        return ubicacion;
    }

    public void setUbicacion(GeoPoint ubicacion) {
        this.ubicacion = ubicacion;
    }

    public List<String> getFotos() {
        return fotos;
    }

    public void setFotos(List<String> fotos) {
        this.fotos = fotos;
    }

    public String getEstatus() {
        return estatus;
    }

    public void setEstatus(String estatus) {
        this.estatus = estatus;
    }

    public String getPrioridad() {
        return prioridad;
    }

    public void setPrioridad(String prioridad) {
        this.prioridad = prioridad;
    }

    public String getUsuario_id() {
        return usuario_id;
    }

    public void setUsuario_id(String usuario_id) {
        this.usuario_id = usuario_id;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}
