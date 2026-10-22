package com.proyecto.Caffe_Florian.dto;

import java.math.BigDecimal;

public record ItemRequest(Integer idProducto, Integer cantidad, BigDecimal precio, String nombre) {
}
