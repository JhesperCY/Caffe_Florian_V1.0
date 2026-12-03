package com.proyecto.Caffe_Florian.service;

import com.proyecto.Caffe_Florian.dto.Cotizacion;

public class PrecioCambiadoException extends RuntimeException {
    private final Cotizacion cotizacion;

    public PrecioCambiadoException(Cotizacion cotizacion) {
        super("El importe cambió. Revisa la nueva cotización antes de confirmar.");
        this.cotizacion = cotizacion;
    }

    public Cotizacion getCotizacion() {
        return cotizacion;
    }
}
