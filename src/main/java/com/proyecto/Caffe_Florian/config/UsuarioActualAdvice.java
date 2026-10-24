package com.proyecto.Caffe_Florian.config;

import com.proyecto.Caffe_Florian.security.UsuarioPrincipal;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

// Pone "usuarioActual" disponible en TODAS las plantillas (navbar: Ingresar / nombre / admin)
@ControllerAdvice
public class UsuarioActualAdvice {

    @ModelAttribute("usuarioActual")
    public UsuarioPrincipal usuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UsuarioPrincipal principal) {
            return principal;
        }
        return null;
    }
}
