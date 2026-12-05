package com.proyecto.Caffe_Florian.controller;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Controller
public class AdminDashboardController {

    private static final int STOCK_BAJO = 5;
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final JdbcTemplate jdbc;

    public AdminDashboardController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping({"/admin", "/admin/"})
    public String dashboard(Model model) {
        model.addAttribute("resumen", jdbc.queryForMap("""
                SELECT
                    (SELECT COUNT(*) FROM producto WHERE activo = TRUE) AS productos,
                    (SELECT COUNT(*) FROM pedido WHERE id_estado IN (SELECT id_estado FROM estado_pedido
                     WHERE nombre IN ('PENDIENTE', 'PAGADO', 'EN_PREPARACION', 'ENVIADO'))) AS pedidos,
                    (SELECT COUNT(*) FROM usuario WHERE activo = TRUE) AS usuarios,
                    (SELECT COUNT(*) FROM mensaje_contacto) AS mensajes
                """));
        model.addAttribute("pedidosRecientes", jdbc.query("""
                SELECT p.id_pedido, p.fecha_pedido, p.total, e.nombre AS estado, u.email
                FROM pedido p
                JOIN estado_pedido e ON e.id_estado = p.id_estado
                JOIN usuario u ON u.id_usuario = p.id_usuario
                ORDER BY p.id_pedido DESC LIMIT 5
                """, (rs, fila) -> new PedidoReciente(rs.getInt("id_pedido"),
                rs.getObject("fecha_pedido", LocalDateTime.class).format(FECHA),
                rs.getString("email"), rs.getString("estado"), rs.getBigDecimal("total"))));
        model.addAttribute("stockBajo", jdbc.queryForList("""
                SELECT id_producto, nombre, stock FROM producto
                WHERE activo = TRUE AND controla_stock = TRUE AND stock <= ?
                ORDER BY stock, id_producto LIMIT 5
                """, STOCK_BAJO));
        return "admin/dashboard";
    }

    public record PedidoReciente(int id, String fecha, String correo, String estado, BigDecimal total) {
    }
}
