package com.proyecto.Caffe_Florian.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record PedidoRequest(List<ItemRequest> items, String metodoPago, String direccion,
                            UUID intento, BigDecimal totalConfirmado,
                            @JsonInclude(JsonInclude.Include.NON_NULL) String tarjetaTerminacion) {
}
