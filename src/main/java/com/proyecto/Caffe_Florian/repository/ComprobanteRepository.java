package com.proyecto.Caffe_Florian.repository;

import com.proyecto.Caffe_Florian.model.Comprobante;
import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ComprobanteRepository extends JpaRepository<Comprobante, Integer> {

    @Query("select coalesce(max(c.numero), 0) from Comprobante c where c.serie = :serie")
    int ultimoNumero(@Param("serie") String serie);
}
