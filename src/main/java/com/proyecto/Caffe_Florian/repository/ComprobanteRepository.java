package com.proyecto.Caffe_Florian.repository;

import com.proyecto.Caffe_Florian.model.Comprobante;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;


public interface ComprobanteRepository extends JpaRepository<Comprobante, Integer> {
    List<Comprobante> findByIdPedidoIn(List<Integer> ids);

}
