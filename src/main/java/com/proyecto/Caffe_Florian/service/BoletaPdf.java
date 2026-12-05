package com.proyecto.Caffe_Florian.service;

import com.proyecto.Caffe_Florian.dto.ItemResponse;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;

@Service
public class BoletaPdf {

    private static final Color TINTA = new Color(48, 32, 26);
    private static final Color SUAVE = new Color(103, 86, 76);
    private static final Color CREMA = new Color(246, 239, 231);
    private static final Color LINEA = new Color(216, 205, 195);
    private static final float IZQUIERDA = 40;
    private static final float DERECHA = PDRectangle.A4.getWidth() - 40;
    private static final float ANCHO = DERECHA - IZQUIERDA;
    private static final Charset TIPOGRAFIA = Charset.forName("windows-1252");

    public byte[] generar(BoletaConsulta.Datos datos) throws IOException {
        try (var documento = new PDDocument(); var bytes = new ByteArrayOutputStream()) {
            documento.getDocumentInformation().setTitle("Boleta de venta " + datos.folio());
            documento.getDocumentInformation().setAuthor("Caffè Florian");
            try (var formato = new Formato(documento, datos)) {
                formato.abrirPagina();
                for (ItemResponse item : datos.pedido().items()) {
                    formato.producto(item);
                }
                formato.totales();
            }
            documento.save(bytes);
            return bytes.toByteArray();
        }
    }

    private static final class Formato implements AutoCloseable {
        private final PDDocument documento;
        private final BoletaConsulta.Datos datos;
        private final PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        private final PDType1Font negrita = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        private final PDImageXObject logo;
        private PDPageContentStream papel;
        private int pagina;
        private int fila;
        private float y;

        Formato(PDDocument documento, BoletaConsulta.Datos datos) throws IOException {
            this.documento = documento;
            this.datos = datos;
            try (var archivo = BoletaPdf.class.getResourceAsStream("/static/assets/img/logo.png")) {
                logo = archivo == null ? null : PDImageXObject.createFromByteArray(documento, archivo.readAllBytes(), "logo");
            }
        }

        void abrirPagina() throws IOException {
            close();
            var hoja = new PDPage(PDRectangle.A4);
            documento.addPage(hoja);
            papel = new PDPageContentStream(documento, hoja);
            pagina++;

            rectangulo(IZQUIERDA, 798, ANCHO, 4, TINTA);
            if (logo != null) {
                float escala = Math.min(38f / logo.getWidth(), 38f / logo.getHeight());
                papel.drawImage(logo, IZQUIERDA, 751, logo.getWidth() * escala, logo.getHeight() * escala);
            }
            texto("Caffè Florian", IZQUIERDA + 48, 777, 21, negrita, TINTA);
            texto("Cafetería · Lima, Perú", IZQUIERDA + 48, 760, 9, regular, SUAVE);

            rectangulo(350, 746, DERECHA - 350, 43, CREMA);
            texto("BOLETA DE VENTA", 360, 773, 9, negrita, TINTA);
            texto(datos.folio(), 360, 755, 15, negrita, TINTA);

            texto("EMISIÓN  " + datos.pedido().fecha() + "  " + datos.pedido().hora(), IZQUIERDA, 727, 9, negrita, TINTA);
            derecha("PEDIDO #" + datos.pedido().idPedido(), DERECHA, 727, 9, negrita, TINTA);
            float base = 706;
            if (pagina == 1) {
                texto("COMPRADOR", IZQUIERDA, base, 8, negrita, SUAVE);
                texto("DIRECCIÓN DE ENTREGA", 230, base, 8, negrita, SUAVE);
                float compradorFinal = bloque(datos.comprador(), IZQUIERDA, base - 14, 170, 10);
                float direccionFinal = bloque(datos.direccion(), 230, base - 14, DERECHA - 230, 10);
                base = Math.min(compradorFinal, direccionFinal) - 6;
                texto("Medio de pago: " + datos.medioPago(),
                        IZQUIERDA, base, 9, regular, SUAVE);
                derecha("Estado: " + datos.estado().replace('_', ' '), DERECHA, base, 9, negrita, TINTA);
                base -= 19;
            }

            rectangulo(IZQUIERDA, base - 18, ANCHO, 22, TINTA);
            texto("DESCRIPCIÓN", IZQUIERDA + 8, base - 10, 8, negrita, Color.WHITE);
            derecha("CANT.", 376, base - 10, 8, negrita, Color.WHITE);
            derecha("P. UNIT. (S/)", 455, base - 10, 8, negrita, Color.WHITE);
            derecha("IMPORTE (S/)", DERECHA - 8, base - 10, 8, negrita, Color.WHITE);
            y = base - 18;

            linea(55);
            texto("Sin validez tributaria", IZQUIERDA, 38, 8, negrita, SUAVE);
            derecha("Pág. " + pagina, DERECHA, 38, 8, regular, SUAVE);
        }

        void producto(ItemResponse item) throws IOException {
            List<String> nombre = envolver(item.nombre(), 255, 10);
            List<String> detalle = envolver(item.personalizacion(), 255, 9);
            float alto = 10 + nombre.size() * 13 + detalle.size() * 12;
            if (y - alto < 75) {
                abrirPagina();
            }
            if (fila++ % 2 == 1) {
                rectangulo(IZQUIERDA, y - alto, ANCHO, alto, new Color(252, 248, 244));
            }
            float base = y - 13;
            derecha(item.cantidad().toString(), 376, base, 10, regular, TINTA);
            derecha(moneda(item.precioUnitario()), 455, base, 10, regular, TINTA);
            derecha(moneda(item.subtotal()), DERECHA - 8, base, 10, negrita, TINTA);
            for (String renglon : nombre) {
                texto(renglon, IZQUIERDA + 8, base, 10, regular, TINTA);
                base -= 13;
            }
            for (String renglon : detalle) {
                texto(renglon, IZQUIERDA + 8, base, 9, regular, SUAVE);
                base -= 12;
            }
            y -= alto;
            linea(y);
        }

        void totales() throws IOException {
            if (y < 162) {
                abrirPagina();
            }
            y -= 22;
            importe("Op. gravada", datos.pedido().opGravada(), y);
            importe("IGV (18 %)", datos.pedido().igv(), y - 16);
            rectangulo(338, y - 51, DERECHA - 338, 24, CREMA);
            texto("TOTAL", 346, y - 43, 11, negrita, TINTA);
            derecha("S/ " + moneda(datos.pedido().total()), DERECHA - 8, y - 43, 12, negrita, TINTA);
        }

        private void importe(String etiqueta, BigDecimal valor, float base) throws IOException {
            texto(etiqueta, 346, base, 10, regular, SUAVE);
            derecha("S/ " + moneda(valor), DERECHA - 8, base, 10, regular, TINTA);
        }

        private float bloque(String valor, float x, float base, float ancho, float tamano) throws IOException {
            for (String renglon : envolver(valor, ancho, tamano)) {
                texto(renglon, x, base, tamano, regular, TINTA);
                base -= 13;
            }
            return base;
        }

        private List<String> envolver(String valor, float ancho, float tamano) throws IOException {
            List<String> lineas = new ArrayList<>();
            if (valor == null || valor.isBlank()) {
                return lineas;
            }
            String pendiente = compatible(valor);
            while (!pendiente.isEmpty()) {
                int corte = 0;
                while (corte < pendiente.length() && ancho(regular, pendiente.substring(0, corte + 1), tamano) <= ancho) {
                    corte++;
                }
                if (corte < pendiente.length()) {
                    int espacio = pendiente.lastIndexOf(' ', corte);
                    if (espacio > 0) {
                        corte = espacio;
                    }
                }
                lineas.add(pendiente.substring(0, corte));
                pendiente = pendiente.substring(corte).stripLeading();
            }
            return lineas;
        }

        private void derecha(String valor, float x, float y, float tamano, PDType1Font fuente, Color color) throws IOException {
            texto(valor, x - ancho(fuente, valor, tamano), y, tamano, fuente, color);
        }

        private void texto(String valor, float x, float y, float tamano, PDType1Font fuente, Color color) throws IOException {
            papel.beginText();
            papel.setNonStrokingColor(color);
            papel.setFont(fuente, tamano);
            papel.newLineAtOffset(x, y);
            papel.showText(compatible(valor));
            papel.endText();
        }

        private void rectangulo(float x, float y, float ancho, float alto, Color color) throws IOException {
            papel.setNonStrokingColor(color);
            papel.addRect(x, y, ancho, alto);
            papel.fill();
        }

        private void linea(float y) throws IOException {
            papel.setStrokingColor(LINEA);
            papel.setLineWidth(0.6f);
            papel.moveTo(IZQUIERDA, y);
            papel.lineTo(DERECHA, y);
            papel.stroke();
        }

        @Override
        public void close() throws IOException {
            if (papel != null) {
                papel.close();
                papel = null;
            }
        }
    }

    private static String compatible(String valor) {
        String texto = Normalizer.normalize(valor, Normalizer.Form.NFC).replaceAll("[\\p{C}\\p{Z}]+", " ").strip();
        return new String(texto.getBytes(TIPOGRAFIA), TIPOGRAFIA);
    }

    private static float ancho(PDType1Font fuente, String texto, float tamano) throws IOException {
        return fuente.getStringWidth(compatible(texto)) / 1000 * tamano;
    }

    private static String moneda(BigDecimal valor) {
        return valor.setScale(2).toPlainString();
    }
}
