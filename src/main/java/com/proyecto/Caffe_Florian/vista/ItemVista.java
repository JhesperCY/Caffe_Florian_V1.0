package com.proyecto.Caffe_Florian.vista;

import java.math.BigDecimal;
import java.util.List;

public class ItemVista {

    private final String nombre;
    private final String personalizacion;
    private final Integer cantidad;
    private final BigDecimal precioUnitario;
    private final BigDecimal subtotal;

    public ItemVista(String nombre, String personalizacion, Integer cantidad, BigDecimal precioUnitario, BigDecimal subtotal) {
        this.nombre = nombre;
        this.personalizacion = personalizacion;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
        this.subtotal = subtotal;
    }

    public String getNombre() {
        return nombre;
    }

    public String getPersonalizacion() {
        return personalizacion;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public BigDecimal getPrecioUnitario() {
        return precioUnitario;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }
}
