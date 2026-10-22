package com.proyecto.Caffe_Florian.repository;

import com.proyecto.Caffe_Florian.model.MetodoPago;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MetodoPagoRepository extends JpaRepository<MetodoPago, Integer> {

    Optional<MetodoPago> findByNombre(String nombre);
}
