package com.proyecto.Caffe_Florian.dto;

import java.math.BigDecimal;
import java.util.List;

public record PedidoResponse(Integer idPedido, String serie, Integer numero, String fecha, String hora,
                             List<ItemResponse> items, BigDecimal opGravada, BigDecimal igv, BigDecimal total) {
}
