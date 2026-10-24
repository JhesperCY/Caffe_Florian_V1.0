package com.proyecto.Caffe_Florian.repository;

import com.proyecto.Caffe_Florian.model.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PedidoRepository extends JpaRepository<Pedido, Integer> {

    List<Pedido> findByIdUsuarioOrderByIdPedidoDesc(Integer idUsuario);

    List<Pedido> findAllByOrderByIdPedidoDesc();
}
