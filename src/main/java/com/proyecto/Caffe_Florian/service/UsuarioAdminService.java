package com.proyecto.Caffe_Florian.service;

import com.proyecto.Caffe_Florian.dto.UsuarioAdminForm;
import com.proyecto.Caffe_Florian.model.Usuario;
import com.proyecto.Caffe_Florian.repository.RolRepository;
import com.proyecto.Caffe_Florian.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Objects;

@Service
public class UsuarioAdminService {

    private final UsuarioRepository usuarios;
    private final RolRepository roles;
    private final PasswordEncoder encoder;
    private final JdbcTemplate jdbc;

    public UsuarioAdminService(UsuarioRepository usuarios, RolRepository roles,
                               PasswordEncoder encoder, JdbcTemplate jdbc) {
        this.usuarios = usuarios;
        this.roles = roles;
        this.encoder = encoder;
        this.jdbc = jdbc;
    }

    @Transactional
    public void guardar(Integer id, UsuarioAdminForm form, Integer administrador) {
        verificarAdministrador(administrador);
        Usuario usuario = id == null ? new Usuario() : buscarParaModificar(id);
        if (Objects.equals(id, administrador) && (!form.activo() || !"ADMIN".equals(form.rol()))) {
            throw new IllegalArgumentException("Tu cuenta debe conservar el rol Administrador y seguir activa.");
        }

        String clave = form.password();
        boolean cambiarClave = clave != null && !clave.isEmpty();
        if (id == null || cambiarClave) {
            if (clave == null || clave.isBlank() || clave.length() < 6
                    || clave.getBytes(StandardCharsets.UTF_8).length > 72) {
                throw new IllegalArgumentException("Ingresa una contraseña de al menos 6 caracteres y hasta 72 bytes.");
            }
            usuario.setPassword(encoder.encode(clave));
        }
        usuario.setRol(roles.findByNombre(form.rol())
                .orElseThrow(() -> new IllegalArgumentException("Selecciona un rol válido.")));
        usuario.setNombres(form.nombres().strip());
        usuario.setApellidos(form.apellidos().strip());
        usuario.setEmail(normalizarCorreo(form.email()));
        usuario.setTelefono(form.telefono() == null || form.telefono().isBlank() ? null : form.telefono());
        usuario.setActivo(form.activo());
        usuarios.saveAndFlush(usuario);
    }

    @Transactional
    public boolean eliminar(Integer id, Integer administrador) {
        verificarAdministrador(administrador);
        if (Objects.equals(id, administrador)) {
            throw new IllegalArgumentException("No puedes eliminar tu propia cuenta.");
        }
        Usuario usuario = buscarParaModificar(id);
        boolean tieneHistorial = Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM pedido WHERE id_usuario = ?)
                    OR EXISTS (SELECT 1 FROM historial_estado_pedido WHERE id_usuario = ?)
                    OR EXISTS (SELECT 1 FROM intento_compra WHERE id_usuario = ?)
                """, Boolean.class, id, id, id));
        if (tieneHistorial) {
            usuario.setActivo(false);
            return false;
        }
        usuarios.delete(usuario);
        usuarios.flush();
        return true;
    }

    public static String normalizarCorreo(String correo) {
        return correo.strip().toLowerCase(Locale.ROOT);
    }

    private void verificarAdministrador(Integer administrador) {
        // Serializa los cambios de usuarios y vuelve a comprobar el rol del actor dentro de la transacción.
        jdbc.queryForObject("SELECT id_rol FROM rol WHERE nombre = 'ADMIN' FOR UPDATE", Integer.class);
        Usuario actor = usuarios.findById(administrador).orElseThrow(() -> new AccessDeniedException("Acceso denegado"));
        if (!Boolean.TRUE.equals(actor.getActivo()) || !"ADMIN".equals(actor.getRol().getNombre())) {
            throw new AccessDeniedException("Acceso denegado");
        }
    }

    private Usuario buscarParaModificar(Integer id) {
        return usuarios.buscarParaModificar(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
    }
}
