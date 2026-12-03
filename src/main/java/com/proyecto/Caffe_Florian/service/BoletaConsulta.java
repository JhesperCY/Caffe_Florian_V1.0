package com.proyecto.Caffe_Florian.service;

import com.proyecto.Caffe_Florian.dto.PedidoResponse;
import com.proyecto.Caffe_Florian.repository.DetallePedidoRepository;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class BoletaConsulta {

    private final JdbcTemplate jdbc;
    private final DetallePedidoRepository detalles;

    public BoletaConsulta(JdbcTemplate jdbc, DetallePedidoRepository detalles) {
        this.jdbc = jdbc;
        this.detalles = detalles;
    }

    @Transactional(readOnly = true)
    public Datos buscar(int idPedido, int idUsuario) {
        Cabecera c;
        try {
            c = jdbc.queryForObject("""
                    SELECT c.serie, c.numero, c.fecha_emision, p.direccion_entrega, p.op_gravada, p.igv, p.total,
                           CONCAT(u.nombres, ' ', u.apellidos) AS comprador, e.nombre AS estado,
                           (SELECT m.nombre FROM pago pg JOIN metodo_pago m ON pg.id_metodo = m.id_metodo
                            WHERE pg.id_pedido = p.id_pedido ORDER BY pg.id_pago LIMIT 1) AS metodo,
                           (SELECT pg.referencia FROM pago pg WHERE pg.id_pedido = p.id_pedido
                            ORDER BY pg.id_pago LIMIT 1) AS referencia
                    FROM pedido p JOIN comprobante c ON c.id_pedido = p.id_pedido
                    JOIN usuario u ON u.id_usuario = p.id_usuario
                    JOIN estado_pedido e ON e.id_estado = p.id_estado
                    WHERE p.id_pedido = ? AND p.id_usuario = ?
                    """, (rs, row) -> new Cabecera(rs.getString("serie"), rs.getInt("numero"),
                    rs.getObject("fecha_emision", LocalDateTime.class), rs.getString("direccion_entrega"),
                    rs.getBigDecimal("op_gravada"), rs.getBigDecimal("igv"), rs.getBigDecimal("total"),
                    rs.getString("comprador"), rs.getString("estado"), rs.getString("metodo"), rs.getString("referencia")), idPedido, idUsuario);
        } catch (EmptyResultDataAccessException error) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Comprobante no disponible");
        }
        var items = detalles.findByIdPedidoOrderByIdDetalleAsc(idPedido).stream().map(PedidoService::itemRespuesta).toList();
        return new Datos(new PedidoResponse(idPedido, c.serie(), c.numero(),
                c.emision().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                c.emision().format(DateTimeFormatter.ofPattern("HH:mm:ss")),
                items, c.gravada(), c.igv(), c.total()), c.comprador(), c.direccion(), c.estado(), c.metodo(), c.referencia());
    }

    public record Datos(PedidoResponse pedido, String comprador, String direccion, String estado, String metodo,
                        String referencia) {
        public String medioPago() {
            return switch (metodo == null ? "" : metodo) {
                case "YAPE" -> "Yape";
                case "TARJETA" -> referencia != null && referencia.matches("[0-9]{4}")
                        ? "Tarjeta •••• " + referencia : "Tarjeta";
                default -> "Sin registro";
            };
        }
        public String folio() {
            return "%s-%07d".formatted(pedido.serie(), pedido.numero());
        }
    }

    private record Cabecera(String serie, int numero, LocalDateTime emision, String direccion, BigDecimal gravada,
                            BigDecimal igv, BigDecimal total, String comprador, String estado, String metodo, String referencia) {
    }
}
