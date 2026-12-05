package com.proyecto.Caffe_Florian.service;

import com.proyecto.Caffe_Florian.model.Comprobante;
import com.proyecto.Caffe_Florian.model.DetallePedido;
import com.proyecto.Caffe_Florian.model.EstadoPedido;
import com.proyecto.Caffe_Florian.model.HistorialEstadoPedido;
import com.proyecto.Caffe_Florian.model.Pedido;
import com.proyecto.Caffe_Florian.model.Usuario;
import com.proyecto.Caffe_Florian.repository.ComprobanteRepository;
import com.proyecto.Caffe_Florian.repository.DetallePedidoRepository;
import com.proyecto.Caffe_Florian.repository.EstadoPedidoRepository;
import com.proyecto.Caffe_Florian.repository.HistorialEstadoPedidoRepository;
import com.proyecto.Caffe_Florian.repository.PedidoRepository;
import com.proyecto.Caffe_Florian.repository.UsuarioRepository;
import com.proyecto.Caffe_Florian.vista.HistorialVista;
import com.proyecto.Caffe_Florian.vista.ItemVista;
import com.proyecto.Caffe_Florian.vista.PedidoVista;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class PedidoConsultaService {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final PedidoRepository pedidoRepository;
    private final ComprobanteRepository comprobantes;
    private final DetallePedidoRepository detalleRepository;
    private final HistorialEstadoPedidoRepository historialRepository;
    private final EstadoPedidoRepository estadoRepository;
    private final UsuarioRepository usuarioRepository;

    public PedidoConsultaService(PedidoRepository pedidoRepository, ComprobanteRepository comprobantes,
                                 DetallePedidoRepository detalleRepository,
                                 HistorialEstadoPedidoRepository historialRepository,
                                 EstadoPedidoRepository estadoRepository,
                                 UsuarioRepository usuarioRepository) {
        this.pedidoRepository = pedidoRepository;
        this.comprobantes = comprobantes;
        this.detalleRepository = detalleRepository;
        this.historialRepository = historialRepository;
        this.estadoRepository = estadoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<PedidoVista> misPedidos(Integer idUsuario) {
        return armar(pedidoRepository.findByIdUsuarioOrderByIdPedidoDesc(idUsuario), Map.of());
    }

    @Transactional(readOnly = true)
    public Page<PedidoVista> todos(int numeroPagina) {
        Page<Pedido> pagina = pedidoRepository.findAllByOrderByIdPedidoDesc(PageRequest.of(numeroPagina, 20));
        List<Integer> clientes = pagina.getContent().stream().map(Pedido::getIdUsuario).distinct().toList();
        Map<Integer, String> correos = new HashMap<>();
        for (Usuario u : usuarioRepository.findAllById(clientes)) {
            correos.put(u.getIdUsuario(), u.getEmail());
        }
        return new PageImpl<>(armar(pagina.getContent(), correos), pagina.getPageable(), pagina.getTotalElements());
    }

    private List<PedidoVista> armar(List<Pedido> pedidos, Map<Integer, String> correos) {
        if (pedidos.isEmpty()) {
            return List.of();
        }
        List<Integer> ids = pedidos.stream().map(Pedido::getIdPedido).toList();
        var conBoleta = comprobantes.findByIdPedidoIn(ids).stream()
                .map(Comprobante::getIdPedido).collect(Collectors.toSet());
        Map<Integer, List<DetallePedido>> detalles = detalleRepository.findByIdPedidoInOrderByIdDetalleAsc(ids)
                .stream().collect(Collectors.groupingBy(DetallePedido::getIdPedido));
        Map<Integer, List<HistorialEstadoPedido>> historiales = historialRepository.findByIdPedidoInOrderByIdHistorialAsc(ids)
                .stream().collect(Collectors.groupingBy(HistorialEstadoPedido::getIdPedido));
        Map<Integer, String> estados = new HashMap<>();
        for (EstadoPedido e : estadoRepository.findAll()) {
            estados.put(e.getIdEstado(), e.getNombre());
        }

        List<PedidoVista> lista = new ArrayList<>();
        for (Pedido p : pedidos) {
            List<ItemVista> items = new ArrayList<>();
            for (DetallePedido d : detalles.getOrDefault(p.getIdPedido(), List.of())) {
                items.add(new ItemVista(d.getNombreProducto(), d.getPersonalizacion(), d.getCantidad(), d.getPrecioUnitario(), d.getSubtotal()));
            }
            List<HistorialVista> historial = new ArrayList<>();
            for (HistorialEstadoPedido h : historiales.getOrDefault(p.getIdPedido(), List.of())) {
                historial.add(new HistorialVista(estados.get(h.getIdEstado()), h.getFechaCambio().format(FORMATO), h.getComentario()));
            }
            String estado = estados.get(p.getIdEstado());
            lista.add(new PedidoVista(p.getIdPedido(), p.getFechaPedido().format(FORMATO), correos.get(p.getIdUsuario()),
                    estado, p.getDireccionEntrega(), p.getTotal(), conBoleta.contains(p.getIdPedido()),
                    items, historial, PedidoService.siguientes(estado)));
        }
        return lista;
    }
}
