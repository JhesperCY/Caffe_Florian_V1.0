package com.proyecto.Caffe_Florian.controller;

import com.proyecto.Caffe_Florian.security.UsuarioPrincipal;
import com.proyecto.Caffe_Florian.service.PedidoConsultaService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class MisPedidosController {

    private final PedidoConsultaService consultaService;

    public MisPedidosController(PedidoConsultaService consultaService) {
        this.consultaService = consultaService;
    }

    @GetMapping("/mis-pedidos")
    public String misPedidos(@AuthenticationPrincipal UsuarioPrincipal usuario, Model model) {
        model.addAttribute("pedidos", consultaService.misPedidos(usuario.getIdUsuario()));
        return "mis-pedidos";
    }
}
