package com.proyecto.Caffe_Florian.repository;

import com.proyecto.Caffe_Florian.model.HistorialEstadoPedido;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistorialEstadoPedidoRepository extends JpaRepository<HistorialEstadoPedido, Integer> {

    List<HistorialEstadoPedido> findByIdPedidoInOrderByIdHistorialAsc(List<Integer> ids);
}
