package com.proyecto.Caffe_Florian.controller;

import com.proyecto.Caffe_Florian.dto.UsuarioAdminForm;
import com.proyecto.Caffe_Florian.repository.UsuarioRepository;
import com.proyecto.Caffe_Florian.security.UsuarioPrincipal;
import com.proyecto.Caffe_Florian.service.UsuarioAdminService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/usuarios")
public class AdminUsuarioController {

    private final UsuarioRepository usuarios;
    private final UsuarioAdminService servicio;
    private final SessionRegistry sesiones;

    public AdminUsuarioController(UsuarioRepository usuarios, UsuarioAdminService servicio, SessionRegistry sesiones) {
        this.usuarios = usuarios;
        this.servicio = servicio;
        this.sesiones = sesiones;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("usuarios", usuarios.findAllByOrderByIdUsuarioAsc());
        return "admin/usuarios";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("formulario", UsuarioAdminForm.nuevo());
        return formulario(model, null);
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Integer id, Model model) {
        var usuario = usuarios.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
        model.addAttribute("formulario", UsuarioAdminForm.desde(usuario));
        return formulario(model, id);
    }

    @PostMapping({"", "/{id}"})
    public String guardar(@PathVariable(required = false) Integer id,
                          @Valid @ModelAttribute("formulario") UsuarioAdminForm datos, BindingResult errores,
                          @AuthenticationPrincipal UsuarioPrincipal administrador,
                          Model model, RedirectAttributes redirect) {
        if (errores.hasErrors()) {
            return formulario(model, id);
        }
        try {
            servicio.guardar(id, datos, administrador.getIdUsuario());
        } catch (DataIntegrityViolationException error) {
            var repetido = usuarios.findByEmail(UsuarioAdminService.normalizarCorreo(datos.email()))
                    .filter(usuario -> !usuario.getIdUsuario().equals(id));
            if (repetido.isEmpty()) {
                throw error;
            }
            errores.rejectValue("email", "email.repetido", "Ese correo ya está registrado.");
            return formulario(model, id);
        } catch (IllegalArgumentException error) {
            errores.reject("usuario.invalido", error.getMessage());
            return formulario(model, id);
        }
        if (id != null) {
            cerrarSesiones(id);
        }
        redirect.addFlashAttribute("mensaje", id == null ? "Usuario creado." : "Usuario actualizado.");
        return "redirect:/admin/usuarios";
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable Integer id, @AuthenticationPrincipal UsuarioPrincipal administrador,
                           RedirectAttributes redirect) {
        try {
            boolean eliminado = servicio.eliminar(id, administrador.getIdUsuario());
            cerrarSesiones(id);
            redirect.addFlashAttribute("mensaje", eliminado ? "Usuario eliminado."
                    : "Cuenta desactivada. Se conservó su historial de pedidos.");
        } catch (IllegalArgumentException error) {
            redirect.addFlashAttribute("error", error.getMessage());
        }
        return "redirect:/admin/usuarios";
    }

    private String formulario(Model model, Integer id) {
        model.addAttribute("idUsuarioEditado", id);
        return "admin/usuario-form";
    }

    private void cerrarSesiones(Integer id) {
        for (Object principal : sesiones.getAllPrincipals()) {
            if (principal instanceof UsuarioPrincipal usuario && id.equals(usuario.getIdUsuario())) {
                sesiones.getAllSessions(principal, false).forEach(SessionInformation::expireNow);
            }
        }
    }
}
