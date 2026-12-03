package com.proyecto.Caffe_Florian.dto;

import java.math.BigDecimal;
import java.util.List;

public record Cotizacion(List<ItemResponse> items, BigDecimal total) {
}
