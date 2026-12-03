package com.proyecto.Caffe_Florian.controller;

import com.proyecto.Caffe_Florian.repository.UsuarioRepository;
import com.proyecto.Caffe_Florian.security.UsuarioPrincipal;
import com.proyecto.Caffe_Florian.service.PedidoConsultaService;
import com.proyecto.Caffe_Florian.service.PedidoService;
import com.proyecto.Caffe_Florian.vista.PedidoVista;
import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminPedidoController {

    private final PedidoConsultaService consultaService;
    private final PedidoService pedidoService;
    private final UsuarioRepository usuarioRepository;

    public AdminPedidoController(PedidoConsultaService consultaService,
                                 PedidoService pedidoService,
                                 UsuarioRepository usuarioRepository) {
        this.consultaService = consultaService;
        this.pedidoService = pedidoService;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping("/pedidos")
    public String pedidos(@RequestParam(defaultValue = "0") int pagina, Model model) {
        Page<PedidoVista> resultado = consultaService.todos(Math.max(0, pagina));
        model.addAttribute("pagina", resultado);
        model.addAttribute("pedidos", resultado.getContent());
        return "admin/pedidos";
    }

    @PostMapping("/pedidos/{id}/estado")
    public String cambiarEstado(@PathVariable Integer id,
                                @RequestParam("estado") String estado,
                                @AuthenticationPrincipal UsuarioPrincipal admin,
                                RedirectAttributes redirect) {
        try {
            pedidoService.cambiarEstado(id, estado, admin.getIdUsuario());
            redirect.addFlashAttribute("mensaje", "Pedido #" + id + " ahora esta " + estado);
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/pedidos";
    }

    @GetMapping("/usuarios")
    public String usuarios(Model model) {
        model.addAttribute("usuarios", usuarioRepository.findAllByOrderByIdUsuarioAsc());
        return "admin/usuarios";
    }
}
