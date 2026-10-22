package com.proyecto.Caffe_Florian.repository;

import jakarta.persistence.LockModeType;
import com.proyecto.Caffe_Florian.model.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, Integer> {

    List<Producto> findByActivoTrueOrderByIdProductoAsc();

    // bloquea la fila mientras dura la compra, asi dos clientes no pueden comprar la ultima unidad a la vez
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Producto p where p.idProducto = :id")
    Optional<Producto> buscarParaComprar(@Param("id") Integer id);
}
