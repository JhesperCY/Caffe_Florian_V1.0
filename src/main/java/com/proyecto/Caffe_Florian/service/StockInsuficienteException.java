package com.proyecto.Caffe_Florian.service;

public class StockInsuficienteException extends RuntimeException {

    public StockInsuficienteException(String producto, int disponible) {
        super(disponible <= 0
                ? "\"" + producto + "\" se agoto. Quitalo del carrito para continuar."
                : "Solo quedan " + disponible + " unidad(es) de \"" + producto + "\". Ajusta la cantidad en tu carrito.");
    }
}
