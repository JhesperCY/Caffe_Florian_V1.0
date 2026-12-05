package com.proyecto.Caffe_Florian.repository;

import com.proyecto.Caffe_Florian.model.Pedido;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PedidoRepository extends JpaRepository<Pedido, Integer> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pedido p where p.idPedido = :id")
    Optional<Pedido> buscarParaCambiarEstado(@Param("id") Integer id);

    List<Pedido> findByIdUsuarioOrderByIdPedidoDesc(Integer idUsuario);

    Page<Pedido> findAllByOrderByIdPedidoDesc(Pageable pagina);
}
