package com.proyecto.Caffe_Florian.service;

import com.proyecto.Caffe_Florian.model.DetallePedido;
import com.proyecto.Caffe_Florian.model.EstadoPedido;
import com.proyecto.Caffe_Florian.model.HistorialEstadoPedido;
import com.proyecto.Caffe_Florian.model.Pedido;
import com.proyecto.Caffe_Florian.model.Usuario;
import com.proyecto.Caffe_Florian.repository.DetallePedidoRepository;
import com.proyecto.Caffe_Florian.repository.EstadoPedidoRepository;
import com.proyecto.Caffe_Florian.repository.HistorialEstadoPedidoRepository;
import com.proyecto.Caffe_Florian.repository.PedidoRepository;
import com.proyecto.Caffe_Florian.repository.UsuarioRepository;
import com.proyecto.Caffe_Florian.vista.HistorialVista;
import com.proyecto.Caffe_Florian.vista.ItemVista;
import com.proyecto.Caffe_Florian.vista.PedidoVista;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PedidoConsultaService {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final PedidoRepository pedidoRepository;
    private final DetallePedidoRepository detalleRepository;
    private final HistorialEstadoPedidoRepository historialRepository;
    private final EstadoPedidoRepository estadoRepository;
    private final UsuarioRepository usuarioRepository;

    public PedidoConsultaService(PedidoRepository pedidoRepository,
                                 DetallePedidoRepository detalleRepository,
                                 HistorialEstadoPedidoRepository historialRepository,
                                 EstadoPedidoRepository estadoRepository,
                                 UsuarioRepository usuarioRepository) {
        this.pedidoRepository = pedidoRepository;
        this.detalleRepository = detalleRepository;
        this.historialRepository = historialRepository;
        this.estadoRepository = estadoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<PedidoVista> misPedidos(Integer idUsuario) {
        return armar(pedidoRepository.findByIdUsuarioOrderByIdPedidoDesc(idUsuario));
    }

    @Transactional(readOnly = true)
    public List<PedidoVista> todos() {
        return armar(pedidoRepository.findAllByOrderByIdPedidoDesc());
    }

    private List<PedidoVista> armar(List<Pedido> pedidos) {
        Map<Integer, String> estados = new HashMap<>();
        for (EstadoPedido e : estadoRepository.findAll()) {
            estados.put(e.getIdEstado(), e.getNombre());
        }
        Map<Integer, String> correos = new HashMap<>();
        for (Usuario u : usuarioRepository.findAll()) {
            correos.put(u.getIdUsuario(), u.getEmail());
        }

        List<PedidoVista> lista = new ArrayList<>();
        for (Pedido p : pedidos) {
            List<ItemVista> items = new ArrayList<>();
            for (DetallePedido d : detalleRepository.findByIdPedidoOrderByIdDetalleAsc(p.getIdPedido())) {
                items.add(new ItemVista(d.getNombreProducto(), d.getPersonalizacion(), d.getCantidad(), d.getPrecioUnitario(), d.getSubtotal()));
            }
            List<HistorialVista> historial = new ArrayList<>();
            for (HistorialEstadoPedido h : historialRepository.findByIdPedidoOrderByIdHistorialAsc(p.getIdPedido())) {
                historial.add(new HistorialVista(estados.get(h.getIdEstado()), h.getFechaCambio().format(FORMATO), h.getComentario()));
            }
            String estado = estados.get(p.getIdEstado());
            lista.add(new PedidoVista(p.getIdPedido(), p.getFechaPedido().format(FORMATO), correos.get(p.getIdUsuario()),
                    estado, p.getTotal(), items, historial, PedidoService.siguientes(estado)));
        }
        return lista;
    }
}
