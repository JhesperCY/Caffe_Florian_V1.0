package com.proyecto.Caffe_Florian.security;

import com.proyecto.Caffe_Florian.model.Usuario;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.Collection;

// El usuario que queda guardado en la sesion despues de iniciar sesion
public class UsuarioPrincipal extends User {

    private final Integer idUsuario;
    private final String nombres;

    public UsuarioPrincipal(Usuario usuario, Collection<? extends GrantedAuthority> authorities) {
        super(usuario.getEmail(), usuario.getPassword(), Boolean.TRUE.equals(usuario.getActivo()), true, true, true, authorities);
        this.idUsuario = usuario.getIdUsuario();
        this.nombres = usuario.getNombres();
    }

    public Integer getIdUsuario() {
        return idUsuario;
    }

    public String getNombres() {
        return nombres;
    }

    public boolean isAdmin() {
        return getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}
