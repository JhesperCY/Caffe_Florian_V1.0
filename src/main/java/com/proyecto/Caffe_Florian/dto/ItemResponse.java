package com.proyecto.Caffe_Florian.dto;

import java.math.BigDecimal;

public record ItemResponse(String nombre, String personalizacion, Integer cantidad, BigDecimal precioUnitario, BigDecimal subtotal) {
}
