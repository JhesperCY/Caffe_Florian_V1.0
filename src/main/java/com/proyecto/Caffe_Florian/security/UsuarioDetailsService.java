package com.proyecto.Caffe_Florian.security;

import com.proyecto.Caffe_Florian.model.Usuario;
import com.proyecto.Caffe_Florian.repository.UsuarioRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UsuarioDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    public UsuarioDetailsService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Usuario usuario = usuarioRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
        // el rol de la base (ADMIN / CLIENTE) se convierte en ROLE_ADMIN / ROLE_CLIENTE
        return new UsuarioPrincipal(usuario, List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol().getNombre())));
    }
}
