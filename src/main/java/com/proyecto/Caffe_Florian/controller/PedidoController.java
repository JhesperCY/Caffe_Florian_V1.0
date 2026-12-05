package com.proyecto.Caffe_Florian.controller;

import com.proyecto.Caffe_Florian.dto.Cotizacion;
import com.proyecto.Caffe_Florian.dto.ItemRequest;
import com.proyecto.Caffe_Florian.dto.PedidoRequest;
import com.proyecto.Caffe_Florian.dto.PedidoResponse;
import com.proyecto.Caffe_Florian.security.UsuarioPrincipal;
import com.proyecto.Caffe_Florian.service.PedidoService;
import com.proyecto.Caffe_Florian.service.PrecioCambiadoException;
import com.proyecto.Caffe_Florian.service.StockInsuficienteException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/pedidos")
public class PedidoController {

    private final PedidoService pedidoService;

    public PedidoController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @PostMapping
    public PedidoResponse crear(@RequestBody PedidoRequest request, @AuthenticationPrincipal UsuarioPrincipal usuario) {
        return pedidoService.crear(request, usuario.getIdUsuario());
    }

    @PostMapping("/cotizacion")
    public Cotizacion cotizar(@RequestBody List<ItemRequest> items) {
        return pedidoService.cotizar(items);
    }

    @ExceptionHandler(PrecioCambiadoException.class)
    public ResponseEntity<Map<String, Object>> precioCambiado(PrecioCambiadoException error) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("mensaje", error.getMessage(), "cotizacion", error.getCotizacion()));
    }

    @ExceptionHandler(StockInsuficienteException.class)
    public ResponseEntity<Map<String, String>> sinStock(StockInsuficienteException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("mensaje", e.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> datosInvalidos(IllegalArgumentException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("mensaje", e.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> errorDeConfiguracion(IllegalStateException e) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("mensaje", e.getMessage()));
    }
}
