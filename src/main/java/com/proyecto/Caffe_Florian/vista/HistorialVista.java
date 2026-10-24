package com.proyecto.Caffe_Florian.vista;

import java.math.BigDecimal;
import java.util.List;

public class HistorialVista {

    private final String estado;
    private final String fecha;
    private final String comentario;

    public HistorialVista(String estado, String fecha, String comentario) {
        this.estado = estado;
        this.fecha = fecha;
        this.comentario = comentario;
    }

    public String getEstado() {
        return estado;
    }

    public String getFecha() {
        return fecha;
    }

    public String getComentario() {
        return comentario;
    }
}
