package com.proyecto.Caffe_Florian.service;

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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
public class PedidoService {

    private static final BigDecimal IGV_FACTOR = new BigDecimal("1.18");
    private static final String SERIE = "BF01";

    private final ProductoRepository productoRepository;
    private final PedidoRepository pedidoRepository;
    private final DetallePedidoRepository detalleRepository;
    private final PagoRepository pagoRepository;
    private final ComprobanteRepository comprobanteRepository;
    private final HistorialEstadoPedidoRepository historialRepository;
    private final EstadoPedidoRepository estadoRepository;
    private final MetodoPagoRepository metodoPagoRepository;

    public PedidoService(ProductoRepository productoRepository,
                         PedidoRepository pedidoRepository,
                         DetallePedidoRepository detalleRepository,
                         PagoRepository pagoRepository,
                         ComprobanteRepository comprobanteRepository,
                         HistorialEstadoPedidoRepository historialRepository,
                         EstadoPedidoRepository estadoRepository,
                         MetodoPagoRepository metodoPagoRepository) {
        this.productoRepository = productoRepository;
        this.pedidoRepository = pedidoRepository;
        this.detalleRepository = detalleRepository;
        this.pagoRepository = pagoRepository;
        this.comprobanteRepository = comprobanteRepository;
        this.historialRepository = historialRepository;
        this.estadoRepository = estadoRepository;
        this.metodoPagoRepository = metodoPagoRepository;
    }

    // Todo ocurre en UNA transaccion: si algo falla (por ejemplo falta stock) no se guarda nada
    // y el stock de los productos vuelve a su valor anterior.
    @Transactional
    public PedidoResponse crear(PedidoRequest request, Integer idUsuario) {
        if (request == null || request.items() == null || request.items().isEmpty()) {
            throw new IllegalArgumentException("El carrito esta vacio");
        }
        for (ItemRequest item : request.items()) {
            if (item.idProducto() == null || item.cantidad() == null || item.cantidad() < 1) {
                throw new IllegalArgumentException("Tu carrito tiene productos de una version anterior. Vacialo y vuelve a agregarlos.");
            }
        }

        String nombreMetodo = request.metodoPago() == null ? "" : request.metodoPago().trim().toUpperCase();
        MetodoPago metodo = metodoPagoRepository.findByNombre(nombreMetodo)
                .orElseThrow(() -> new IllegalArgumentException("Elige un metodo de pago valido"));
        EstadoPedido pendiente = estado("PENDIENTE");
        EstadoPedido pagado = estado("PAGADO");

        // se bloquean los productos siempre en el mismo orden para evitar bloqueos cruzados
        List<ItemRequest> items = new ArrayList<>(request.items());
        items.sort(Comparator.comparing(ItemRequest::idProducto));

        BigDecimal total = BigDecimal.ZERO;
        List<DetallePedido> detalles = new ArrayList<>();
        List<ItemResponse> respuesta = new ArrayList<>();

        for (ItemRequest item : items) {
            Producto producto = productoRepository.buscarParaComprar(item.idProducto())
                    .orElseThrow(() -> new IllegalArgumentException("Un producto de tu carrito ya no existe"));
            if (!Boolean.TRUE.equals(producto.getActivo())) {
                throw new IllegalArgumentException("\"" + producto.getNombre() + "\" ya no esta disponible");
            }

            int cantidad = item.cantidad();
            if (Boolean.TRUE.equals(producto.getControlaStock())) {
                int disponible = producto.getStock() == null ? 0 : producto.getStock();
                if (disponible < cantidad) {
                    throw new StockInsuficienteException(producto.getNombre(), disponible);
                }
                producto.setStock(disponible - cantidad);
            }

            // el precio sale de la base de datos; solo el catering (que se arma en el modal) trae su precio calculado
            BigDecimal precio = producto.isConfigurable() ? item.precio() : producto.getPrecioFinal();
            if (precio == null || precio.signum() <= 0) {
                throw new IllegalArgumentException("Precio no valido para \"" + producto.getNombre() + "\"");
            }
            precio = precio.setScale(2, RoundingMode.HALF_UP);
            BigDecimal subtotal = precio.multiply(BigDecimal.valueOf(cantidad));
            total = total.add(subtotal);

            String personalizacion = producto.isConfigurable() ? recortar(item.nombre(), 500) : null;

            DetallePedido detalle = new DetallePedido();
            detalle.setIdProducto(producto.getIdProducto());
            detalle.setNombreProducto(producto.getNombre());
            detalle.setPersonalizacion(personalizacion);
            detalle.setPrecioUnitario(precio);
            detalle.setCantidad(cantidad);
            detalle.setSubtotal(subtotal);
            detalles.add(detalle);
            respuesta.add(new ItemResponse(producto.getNombre(), personalizacion, cantidad, precio, subtotal));
        }

        BigDecimal opGravada = total.divide(IGV_FACTOR, 2, RoundingMode.HALF_UP);
        BigDecimal igv = total.subtract(opGravada);
        LocalDateTime ahora = LocalDateTime.now();

        Pedido pedido = new Pedido();
        pedido.setIdUsuario(idUsuario);
        pedido.setIdEstado(pendiente.getIdEstado());
        pedido.setFechaPedido(ahora);
        pedido.setDireccionEntrega(request.direccion() == null || request.direccion().isBlank()
                ? "Av. Los Cafetales 123, Lima" : recortar(request.direccion(), 200));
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
        pago.setReferencia(recortar(request.referencia(), 30));
        pagoRepository.save(pago);

        int numero = comprobanteRepository.ultimoNumero(SERIE) + 1;
        Comprobante comprobante = new Comprobante();
        comprobante.setIdPedido(pedido.getIdPedido());
        comprobante.setSerie(SERIE);
        comprobante.setNumero(numero);
        comprobante.setFechaEmision(ahora);
        comprobanteRepository.save(comprobante);

        pedido.setIdEstado(pagado.getIdEstado());
        pedidoRepository.save(pedido);
        registrarEstado(pedido, pagado, "Pago confirmado", ahora, idUsuario);

        return new PedidoResponse(pedido.getIdPedido(), SERIE, numero,
                ahora.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                ahora.format(DateTimeFormatter.ofPattern("HH:mm:ss")),
                respuesta, opGravada, igv, total);
    }

    // Flujo permitido: de un estado solo se puede pasar a los que aparecen aqui
    private static final Map<String, List<String>> TRANSICIONES = Map.of(
            "PENDIENTE", List.of("PAGADO", "CANCELADO"),
            "PAGADO", List.of("EN_PREPARACION", "CANCELADO"),
            "EN_PREPARACION", List.of("ENVIADO", "CANCELADO"),
            "ENVIADO", List.of("ENTREGADO"),
            "ENTREGADO", List.of(),
            "CANCELADO", List.of());

    public static List<String> siguientes(String estado) {
        return TRANSICIONES.getOrDefault(estado, List.of());
    }

    @Transactional
    public void cambiarEstado(Integer idPedido, String nuevoEstado, Integer idAdmin) {
        Pedido pedido = pedidoRepository.findById(idPedido)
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

    // al cancelar, las unidades vuelven al stock
    private void devolverStock(Integer idPedido) {
        for (DetallePedido detalle : detalleRepository.findByIdPedidoOrderByIdDetalleAsc(idPedido)) {
            productoRepository.buscarParaComprar(detalle.getIdProducto()).ifPresent(producto -> {
                if (Boolean.TRUE.equals(producto.getControlaStock())) {
                    producto.setStock(producto.getStock() + detalle.getCantidad());
                }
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

    private String recortar(String texto, int maximo) {
        if (texto == null) {
            return null;
        }
        return texto.length() <= maximo ? texto : texto.substring(0, maximo);
    }
}
