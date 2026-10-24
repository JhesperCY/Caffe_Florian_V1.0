package com.proyecto.Caffe_Florian.controller;

import com.proyecto.Caffe_Florian.dto.RegistroForm;
import com.proyecto.Caffe_Florian.model.Rol;
import com.proyecto.Caffe_Florian.model.Usuario;
import com.proyecto.Caffe_Florian.repository.RolRepository;
import com.proyecto.Caffe_Florian.repository.UsuarioRepository;
import jakarta.validation.Valid;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class AuthController {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthController(UsuarioRepository usuarioRepository, RolRepository rolRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/registro")
    public String registro(Model model) {
        model.addAttribute("registro", new RegistroForm());
        return "registro";
    }

    @PostMapping("/registro")
    public String registrar(@Valid @ModelAttribute("registro") RegistroForm form, BindingResult result) {
        String email = form.getEmail() == null ? "" : form.getEmail().trim().toLowerCase();

        if (!result.hasFieldErrors("email") && usuarioRepository.existsByEmail(email)) {
            result.rejectValue("email", "email.repetido", "Ese correo ya esta registrado");
        }
        if (!result.hasFieldErrors("confirmar") && form.getPassword() != null && !form.getPassword().equals(form.getConfirmar())) {
            result.rejectValue("confirmar", "clave.distinta", "Las claves no coinciden");
        }
        if (result.hasErrors()) {
            return "registro";
        }

        Rol rolCliente = rolRepository.findByNombre("CLIENTE")
                .orElseThrow(() -> new IllegalStateException("Falta el rol CLIENTE en la tabla rol"));
        Usuario usuario = new Usuario();
        usuario.setRol(rolCliente);
        usuario.setNombres(form.getNombres().trim());
        usuario.setApellidos(form.getApellidos().trim());
        usuario.setEmail(email);
        usuario.setTelefono(form.getTelefono() == null || form.getTelefono().isBlank() ? null : form.getTelefono());
        usuario.setPassword(passwordEncoder.encode(form.getPassword()));
        usuario.setActivo(true);
        usuarioRepository.save(usuario);
        return "redirect:/login?registrado";
    }
}
