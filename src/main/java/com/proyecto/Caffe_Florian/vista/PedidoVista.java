package com.proyecto.Caffe_Florian.vista;

import java.math.BigDecimal;
import java.util.List;

public class PedidoVista {

    private final Integer idPedido;
    private final String fecha;
    private final String cliente;
    private final String estado;
    private final String direccion;
    private final BigDecimal total;
    private final boolean boletaDisponible;
    private final List<ItemVista> items;
    private final List<HistorialVista> historial;
    private final List<String> siguientes;

    public PedidoVista(Integer idPedido, String fecha, String cliente, String estado, String direccion, BigDecimal total, boolean boletaDisponible, List<ItemVista> items, List<HistorialVista> historial, List<String> siguientes) {
        this.idPedido = idPedido;
        this.fecha = fecha;
        this.cliente = cliente;
        this.estado = estado;
        this.direccion = direccion;
        this.total = total;
        this.boletaDisponible = boletaDisponible;
        this.items = items;
        this.historial = historial;
        this.siguientes = siguientes;
    }

    public Integer getIdPedido() {
        return idPedido;
    }

    public String getFecha() {
        return fecha;
    }

    public String getCliente() {
        return cliente;
    }

    public String getEstado() {
        return estado;
    }

    public String getDireccion() {
        return direccion;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public boolean isBoletaDisponible() { return boletaDisponible; }

    public List<ItemVista> getItems() {
        return items;
    }

    public List<HistorialVista> getHistorial() {
        return historial;
    }

    public List<String> getSiguientes() {
        return siguientes;
    }

    public String getClaseEstado() {
        switch (estado) {
            case "CANCELADO":
                return "bg-danger";
            case "ENTREGADO":
                return "bg-success";
            case "ENVIADO":
                return "bg-info text-dark";
            default:
                return "bg-warning text-dark";
        }
    }
}
