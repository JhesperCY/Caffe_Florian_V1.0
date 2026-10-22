package com.proyecto.Caffe_Florian.model;

public class Caracteristica {

    private final String icono;
    private final String titulo;
    private final String descripcion;

    public Caracteristica(String icono, String titulo, String descripcion) {
        this.icono = icono;
        this.titulo = titulo;
        this.descripcion = descripcion;
    }

    public String getIcono() {
        return icono;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getDescripcion() {
        return descripcion;
    }
}
