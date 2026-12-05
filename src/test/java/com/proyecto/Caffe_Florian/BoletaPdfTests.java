package com.proyecto.Caffe_Florian;

import com.proyecto.Caffe_Florian.dto.ItemResponse;
import com.proyecto.Caffe_Florian.dto.PedidoResponse;
import com.proyecto.Caffe_Florian.service.BoletaConsulta;
import com.proyecto.Caffe_Florian.service.BoletaPdf;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertTrue;

class BoletaPdfTests {

    @Test
    void unaBoletaLargaConservaElUltimoArticuloYLosTotales() throws Exception {
        var precio = new BigDecimal("10.00");
        var items = IntStream.rangeClosed(1, 40)
                .mapToObj(n -> new ItemResponse("Café especial de temporada número " + n,
                        "Preferencias: café peruano, postre y sin lactosa", 1, precio, precio))
                .toList();
        var pedido = new PedidoResponse(1, "BF01", 42, "29/11/2026", "10:30", items,
                new BigDecimal("338.98"), new BigDecimal("61.02"), new BigDecimal("400.00"));
        var datos = new BoletaConsulta.Datos(pedido, "Comprador de prueba", "Dirección de prueba", "PAGADO", "TARJETA", "1111");
        try (var documento = Loader.loadPDF(new BoletaPdf().generar(datos))) {
            assertTrue(documento.getNumberOfPages() > 1);
            assertTrue(new PDFTextStripper().getText(documento).contains("Tarjeta •••• 1111"));
            var lector = new PDFTextStripper();
            lector.setStartPage(documento.getNumberOfPages());
            var textoFinal = lector.getText(documento);
            assertTrue(textoFinal.contains("número 40"));
            assertTrue(textoFinal.contains("400.00"));
            assertTrue(textoFinal.contains("Sin validez tributaria"));
        }
    }
}
