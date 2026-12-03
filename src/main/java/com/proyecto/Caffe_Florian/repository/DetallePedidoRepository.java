package com.proyecto.Caffe_Florian.repository;

import com.proyecto.Caffe_Florian.model.DetallePedido;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DetallePedidoRepository extends JpaRepository<DetallePedido, Integer> {

    List<DetallePedido> findByIdPedidoOrderByIdDetalleAsc(Integer idPedido);

    List<DetallePedido> findByIdPedidoInOrderByIdDetalleAsc(List<Integer> ids);
}
