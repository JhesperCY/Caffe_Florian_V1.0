package com.proyecto.Caffe_Florian.service;

import com.proyecto.Caffe_Florian.dto.ItemRequest;

import java.math.BigDecimal;
import java.util.Map;

public record Catering(int minimo, Map<String, BigDecimal> tarifas) {

    private static final Map<String, Catering> SERVICIOS = Map.of(
            "modalCateringRecepciones", new Catering(20, tarifas(10, 16, 24)),
            "modalCateringCorporativo", new Catering(15, tarifas(8, 14, 20)),
            "modalCateringExposiciones", new Catering(30, tarifas(9, 15, 22)));

    private static Map<String, BigDecimal> tarifas(int basico, int medio, int premium) {
        return Map.of("basico", BigDecimal.valueOf(basico),
                "medio", BigDecimal.valueOf(medio), "premium", BigDecimal.valueOf(premium));
    }

    public static Map<String, Catering> servicios() {
        return SERVICIOS;
    }

    public static BigDecimal cotizar(String modal, ItemRequest item) {
        Catering servicio = SERVICIOS.get(modal);
        if (servicio == null || item.plan() == null || !servicio.tarifas().containsKey(item.plan())
                || item.personas() == null || item.personas() < servicio.minimo() || item.personas() > 500
                || (item.preferencias() != null && item.preferencias().length() > 400)) {
            throw new IllegalArgumentException("Revisa el plan, la cantidad de personas y las preferencias de catering");
        }
        return servicio.tarifas().get(item.plan()).multiply(BigDecimal.valueOf(item.personas()));
    }
}
