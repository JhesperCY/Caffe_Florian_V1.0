package com.proyecto.Caffe_Florian.service;

import com.proyecto.Caffe_Florian.dto.Cotizacion;
import com.proyecto.Caffe_Florian.dto.ItemRequest;
import com.proyecto.Caffe_Florian.dto.ItemResponse;
import com.proyecto.Caffe_Florian.dto.PedidoRequest;
import com.proyecto.Caffe_Florian.dto.PedidoResponse;
import com.proyecto.Caffe_Florian.model.Comprobante;
import com.proyecto.Caffe_Florian.model.DetallePedido;
import com.proyecto.Caffe_Florian.model.EstadoPedido;
import com.proyecto.Caffe_Florian.model.HistorialEstadoPedido;
import com.proyecto.Caffe_Florian.model.MetodoPago;
import com.proyecto.Caffe_Florian.model.Pago;
import com.proyecto.Caffe_Florian.model.Pedido;
import com.proyecto.Caffe_Florian.model.Producto;
import com.proyecto.Caffe_Florian.repository.ComprobanteRepository;
import com.proyecto.Caffe_Florian.repository.DetallePedidoRepository;
import com.proyecto.Caffe_Florian.repository.EstadoPedidoRepository;
import com.proyecto.Caffe_Florian.repository.HistorialEstadoPedidoRepository;
import com.proyecto.Caffe_Florian.repository.MetodoPagoRepository;
import com.proyecto.Caffe_Florian.repository.PagoRepository;
import com.proyecto.Caffe_Florian.repository.PedidoRepository;
import com.proyecto.Caffe_Florian.repository.ProductoRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class PedidoService {

    private static final BigDecimal IGV_FACTOR = new BigDecimal("1.18");
    private static final String SERIE = "BF01";

    private static final BigDecimal TOTAL_MAXIMO = new BigDecimal("99999999.99");

    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private final BoletaConsulta boletas;
    private final ProductoRepository productoRepository;
    private final PedidoRepository pedidoRepository;
    private final DetallePedidoRepository detalleRepository;
    private final PagoRepository pagoRepository;
    private final ComprobanteRepository comprobanteRepository;
    private final HistorialEstadoPedidoRepository historialRepository;
    private final EstadoPedidoRepository estadoRepository;
    private final MetodoPagoRepository metodoPagoRepository;

    public PedidoService(JdbcTemplate jdbc, ObjectMapper json, BoletaConsulta boletas,
                         ProductoRepository productoRepository,
                         PedidoRepository pedidoRepository,
                         DetallePedidoRepository detalleRepository,
                         PagoRepository pagoRepository,
                         ComprobanteRepository comprobanteRepository,
                         HistorialEstadoPedidoRepository historialRepository,
                         EstadoPedidoRepository estadoRepository,
                         MetodoPagoRepository metodoPagoRepository) {
        this.jdbc = jdbc;
        this.json = json;
        this.boletas = boletas;
        this.productoRepository = productoRepository;
        this.pedidoRepository = pedidoRepository;
        this.detalleRepository = detalleRepository;
        this.pagoRepository = pagoRepository;
        this.comprobanteRepository = comprobanteRepository;
        this.historialRepository = historialRepository;
        this.estadoRepository = estadoRepository;
        this.metodoPagoRepository = metodoPagoRepository;
    }

    @Transactional
    public PedidoResponse crear(PedidoRequest request, Integer idUsuario) {
        if (request == null || request.intento() == null || request.totalConfirmado() == null) {
            throw new IllegalArgumentException("Cotiza el pedido antes de confirmarlo");
        }
        String direccion = request.direccion() == null ? "" : request.direccion().strip();
        if (direccion.isBlank() || direccion.length() > 200) {
            throw new IllegalArgumentException("Ingresa una dirección de entrega de hasta 200 caracteres");
        }
        String clave = request.intento().toString();
        String huella = huella(request);
        jdbc.update("""
                INSERT INTO intento_compra (id_usuario, clave, huella)
                VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE clave = intento_compra.clave
                """, idUsuario, clave, huella);
        Integer anterior = jdbc.queryForObject("""
                SELECT huella, id_pedido FROM intento_compra
                WHERE id_usuario = ? AND clave = ? FOR UPDATE
                """, (rs, row) -> {
                    if (!huella.equals(rs.getString("huella"))) {
                        throw new IllegalArgumentException("Ese intento pertenece a otra compra");
                    }
                    return rs.getObject("id_pedido", Integer.class);
                }, idUsuario, clave);
        if (anterior != null) {
            return boletas.buscar(anterior, idUsuario).pedido();
        }

        List<DetallePedido> detalles = prepararDetalles(request.items(), true);
        Cotizacion cotizacion = cotizacion(detalles);
        BigDecimal total = cotizacion.total();
        if (total.compareTo(request.totalConfirmado()) != 0) {
            throw new PrecioCambiadoException(cotizacion);
        }

        String nombreMetodo = request.metodoPago() == null ? "" : request.metodoPago().trim().toUpperCase(Locale.ROOT);
        if (!List.of("YAPE", "TARJETA").contains(nombreMetodo)) {
            throw new IllegalArgumentException("Elige un método de pago válido");
        }
        String terminacion = request.tarjetaTerminacion();
        if ("TARJETA".equals(nombreMetodo) && (terminacion == null || !terminacion.matches("[0-9]{4}"))) {
            throw new IllegalArgumentException("Agrega una tarjeta antes de pagar");
        }
        if ("YAPE".equals(nombreMetodo) && terminacion != null) {
            throw new IllegalArgumentException("Yape no requiere una tarjeta");
        }
        MetodoPago metodo = metodoPagoRepository.findByNombre(nombreMetodo)
                .orElseThrow(() -> new IllegalArgumentException("Elige un metodo de pago valido"));
        EstadoPedido pendiente = estado("PENDIENTE");
        EstadoPedido pagado = estado("PAGADO");

        BigDecimal opGravada = total.divide(IGV_FACTOR, 2, RoundingMode.HALF_UP);
        BigDecimal igv = total.subtract(opGravada);
        LocalDateTime ahora = LocalDateTime.now();

        Pedido pedido = new Pedido();
        pedido.setIdUsuario(idUsuario);
        pedido.setIdEstado(pendiente.getIdEstado());
        pedido.setFechaPedido(ahora);
        pedido.setDireccionEntrega(direccion);
        pedido.setOpGravada(opGravada);
        pedido.setIgv(igv);
        pedido.setTotal(total);
        pedido = pedidoRepository.save(pedido);
        registrarEstado(pedido, pendiente, "Pedido creado", ahora, idUsuario);

        for (DetallePedido detalle : detalles) {
            detalle.setIdPedido(pedido.getIdPedido());
            detalleRepository.save(detalle);
        }

        Pago pago = new Pago();
        pago.setIdPedido(pedido.getIdPedido());
        pago.setIdMetodo(metodo.getIdMetodo());
        pago.setMonto(total);
        pago.setFechaPago(ahora);
        pago.setReferencia(terminacion);
        pagoRepository.save(pago);

        int numero = siguienteNumero();
        guardarComprobante(pedido, numero, ahora);

        pedido.setIdEstado(pagado.getIdEstado());
        registrarEstado(pedido, pagado, "Pago registrado y boleta emitida", ahora, idUsuario);

        jdbc.update("UPDATE intento_compra SET id_pedido = ? WHERE id_usuario = ? AND clave = ?",
                pedido.getIdPedido(), idUsuario, clave);

        return new PedidoResponse(pedido.getIdPedido(), SERIE, numero,
                ahora.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                ahora.format(DateTimeFormatter.ofPattern("HH:mm:ss")),
                cotizacion.items(), opGravada, igv, total);
    }

    @Transactional(readOnly = true)
    public Cotizacion cotizar(List<ItemRequest> items) {
        return cotizacion(prepararDetalles(items, false));
    }

    private Cotizacion cotizacion(List<DetallePedido> detalles) {
        return new Cotizacion(detalles.stream().map(PedidoService::itemRespuesta).toList(),
                detalles.stream().map(DetallePedido::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    static ItemResponse itemRespuesta(DetallePedido detalle) {
        return new ItemResponse(detalle.getNombreProducto(), detalle.getPersonalizacion(), detalle.getCantidad(),
                detalle.getPrecioUnitario(), detalle.getSubtotal());
    }

    private String huella(PedidoRequest request) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(json.writeValueAsBytes(request)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("No fue posible identificar la compra", e);
        }
    }

    private List<DetallePedido> prepararDetalles(List<ItemRequest> solicitud, boolean descontar) {
        if (solicitud == null || solicitud.isEmpty() || solicitud.size() > 100) {
            throw new IllegalArgumentException("El carrito debe tener entre 1 y 100 líneas");
        }
        for (ItemRequest item : solicitud) {
            if (item == null || item.idProducto() == null || item.idProducto() < 1
                    || item.cantidad() == null || item.cantidad() < 1) {
                throw new IllegalArgumentException("El carrito contiene un producto o una cantidad inválida");
            }
        }
        List<ItemRequest> items = new ArrayList<>(solicitud);
        items.sort(Comparator.comparing(ItemRequest::idProducto));

        BigDecimal total = BigDecimal.ZERO;
        List<DetallePedido> detalles = new ArrayList<>();
        Map<Integer, Integer> stockRestante = new HashMap<>();

        for (ItemRequest item : items) {
            Producto producto = (descontar
                    ? productoRepository.buscarParaComprar(item.idProducto())
                    : productoRepository.findById(item.idProducto()))
                    .orElseThrow(() -> new IllegalArgumentException("Un producto de tu carrito ya no existe"));
            if (!Boolean.TRUE.equals(producto.getActivo())) {
                throw new IllegalArgumentException("\"" + producto.getNombre() + "\" ya no esta disponible");
            }

            int cantidad = item.cantidad();
            int stockDescontado = 0;
            if (Boolean.TRUE.equals(producto.getControlaStock())) {
                int disponible = stockRestante.getOrDefault(item.idProducto(), producto.getStock());
                if (disponible < cantidad) {
                    throw new StockInsuficienteException(producto.getNombre(), disponible);
                }
                stockRestante.put(item.idProducto(), disponible - cantidad);
                if (descontar) {
                    producto.setStock(disponible - cantidad);
                }
                stockDescontado = cantidad;
            }

            BigDecimal precio = producto.isConfigurable() ? Catering.cotizar(producto.getConfigModal(), item) : producto.getPrecioFinal();
            if (precio == null || precio.signum() <= 0) {
                throw new IllegalArgumentException("Precio no valido para \"" + producto.getNombre() + "\"");
            }
            precio = precio.setScale(2, RoundingMode.HALF_UP);
            BigDecimal subtotal = precio.multiply(BigDecimal.valueOf(cantidad));
            total = total.add(subtotal);

            if (total.compareTo(TOTAL_MAXIMO) > 0) {
                throw new IllegalArgumentException("El total del pedido excede el importe permitido");
            }
            String personalizacion = producto.isConfigurable()
                    ? "Plan " + item.plan() + " para " + item.personas() + " personas"
                        + (item.preferencias() == null || item.preferencias().isBlank() ? "" : " | " + item.preferencias())
                    : null;

            DetallePedido detalle = new DetallePedido();
            detalle.setIdProducto(producto.getIdProducto());
            detalle.setNombreProducto(producto.getNombre());
            detalle.setPersonalizacion(personalizacion);
            detalle.setPrecioUnitario(precio);
            detalle.setCantidad(cantidad);
            detalle.setStockDescontado(stockDescontado);
            detalle.setSubtotal(subtotal);
            detalles.add(detalle);
        }

        return detalles;
    }

    private int siguienteNumero() {
        int actual = jdbc.queryForObject(
                "SELECT ultimo_numero FROM serie_comprobante WHERE serie = ? FOR UPDATE", Integer.class, SERIE);
        int numero = Math.incrementExact(actual);
        jdbc.update("UPDATE serie_comprobante SET ultimo_numero = ? WHERE serie = ?", numero, SERIE);
        return numero;
    }

    private void guardarComprobante(Pedido pedido, int numero, LocalDateTime ahora) {
        Comprobante comprobante = new Comprobante();
        comprobante.setIdPedido(pedido.getIdPedido());
        comprobante.setSerie(SERIE);
        comprobante.setNumero(numero);
        comprobante.setFechaEmision(ahora);
        comprobanteRepository.save(comprobante);
    }

    private static final Map<String, List<String>> TRANSICIONES = Map.of(
            "PENDIENTE", List.of("PAGADO", "CANCELADO"),
            "PAGADO", List.of("EN_PREPARACION", "CANCELADO"),
            "EN_PREPARACION", List.of("ENVIADO", "CANCELADO"),
            "ENVIADO", List.of("ENTREGADO"),
            "ENTREGADO", List.of(),
            "CANCELADO", List.of());

    public static List<String> siguientes(String estado) {
        return estado == null ? List.of() : TRANSICIONES.getOrDefault(estado, List.of());
    }

    @Transactional
    public void cambiarEstado(Integer idPedido, String nuevoEstado, Integer idAdmin) {
        Pedido pedido = pedidoRepository.buscarParaCambiarEstado(idPedido)
                .orElseThrow(() -> new IllegalArgumentException("El pedido no existe"));
        EstadoPedido actual = estadoRepository.findById(pedido.getIdEstado())
                .orElseThrow(() -> new IllegalStateException("Estado actual desconocido"));
        if (!siguientes(actual.getNombre()).contains(nuevoEstado)) {
            throw new IllegalArgumentException("No se puede pasar de " + actual.getNombre() + " a " + nuevoEstado);
        }
        EstadoPedido destino = estado(nuevoEstado);
        if ("CANCELADO".equals(nuevoEstado)) {
            devolverStock(idPedido);
        }
        pedido.setIdEstado(destino.getIdEstado());
        pedidoRepository.save(pedido);
        registrarEstado(pedido, destino, "Cambio de estado hecho por el administrador", LocalDateTime.now(), idAdmin);
    }

    private void devolverStock(Integer idPedido) {
        List<DetallePedido> detalles = detalleRepository.findByIdPedidoOrderByIdDetalleAsc(idPedido);
        detalles.sort(Comparator.comparing(DetallePedido::getIdProducto));
        for (DetallePedido detalle : detalles) {
            Integer descontado = detalle.getStockDescontado();
            if (Integer.valueOf(0).equals(descontado)) {
                continue;
            }
            productoRepository.buscarParaComprar(detalle.getIdProducto()).ifPresent(producto -> {
                int unidades = descontado != null ? descontado
                        : Boolean.TRUE.equals(producto.getControlaStock()) ? detalle.getCantidad() : 0;
                producto.setStock(producto.getStock() + unidades);
            });
        }
    }

    private EstadoPedido estado(String nombre) {
        return estadoRepository.findByNombre(nombre)
                .orElseThrow(() -> new IllegalStateException("Falta el estado " + nombre + " en la tabla estado_pedido"));
    }

    private void registrarEstado(Pedido pedido, EstadoPedido estado, String comentario, LocalDateTime fecha, Integer idUsuario) {
        HistorialEstadoPedido h = new HistorialEstadoPedido();
        h.setIdPedido(pedido.getIdPedido());
        h.setIdEstado(estado.getIdEstado());
        h.setIdUsuario(idUsuario);
        h.setFechaCambio(fecha);
        h.setComentario(comentario);
        historialRepository.save(h);
    }

}
