package com.proyecto.Caffe_Florian.config;

import com.proyecto.Caffe_Florian.model.Rol;
import com.proyecto.Caffe_Florian.model.Usuario;
import com.proyecto.Caffe_Florian.repository.RolRepository;
import com.proyecto.Caffe_Florian.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

// Al arrancar crea el administrador (con la clave encriptada) si todavia no existe.
// El correo y la clave se escriben en application.properties.
@Component
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String clave;

    public DataInitializer(UsuarioRepository usuarioRepository,
                           RolRepository rolRepository,
                           PasswordEncoder passwordEncoder,
                           @Value("${app.admin.email:admin@caffeflorian.com}") String email,
                           @Value("${app.admin.password:}") String clave) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email.trim().toLowerCase();
        this.clave = clave;
    }

    @Override
    public void run(String... args) {
        if (clave == null || clave.isBlank()) {
            System.out.println("[Caffe Florian] Falta app.admin.password en application.properties: no se crea el administrador.");
            return;
        }
        if (usuarioRepository.existsByEmail(email)) {
            return;
        }
        Rol rolAdmin = rolRepository.findByNombre("ADMIN")
                .orElseThrow(() -> new IllegalStateException("Falta el rol ADMIN en la tabla rol"));
        Usuario admin = new Usuario();
        admin.setRol(rolAdmin);
        admin.setNombres("Administrador");
        admin.setApellidos("Caffe Florian");
        admin.setEmail(email);
        admin.setPassword(passwordEncoder.encode(clave));
        admin.setActivo(true);
        usuarioRepository.save(admin);
        System.out.println("[Caffe Florian] Administrador creado: " + email);
    }
}
