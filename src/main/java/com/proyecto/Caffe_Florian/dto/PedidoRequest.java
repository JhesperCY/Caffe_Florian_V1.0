package com.proyecto.Caffe_Florian.dto;

import java.util.List;

public record PedidoRequest(List<ItemRequest> items, String metodoPago, String referencia, String direccion) {
}
