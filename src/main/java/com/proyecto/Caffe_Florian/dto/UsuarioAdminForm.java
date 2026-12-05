package com.proyecto.Caffe_Florian.dto;

import com.proyecto.Caffe_Florian.model.Usuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UsuarioAdminForm(
        @NotBlank(message = "Ingresa los nombres") @Size(max = 80) String nombres,
        @NotBlank(message = "Ingresa los apellidos") @Size(max = 80) String apellidos,
        @NotBlank(message = "Ingresa el correo") @Email(message = "Ingresa un correo válido")
        @Size(max = 120) String email,
        @Pattern(regexp = "^$|^[0-9]{7,15}$", message = "Ingresa de 7 a 15 dígitos") String telefono,
        @NotBlank(message = "Selecciona el rol")
        @Pattern(regexp = "CLIENTE|ADMIN", message = "Selecciona un rol válido") String rol,
        boolean activo,
        @Size(max = 60, message = "La contraseña admite hasta 60 caracteres") String password) {

    public static UsuarioAdminForm nuevo() {
        return new UsuarioAdminForm("", "", "", "", "CLIENTE", true, "");
    }

    public static UsuarioAdminForm desde(Usuario usuario) {
        return new UsuarioAdminForm(usuario.getNombres(), usuario.getApellidos(), usuario.getEmail(),
                usuario.getTelefono(), usuario.getRol().getNombre(), Boolean.TRUE.equals(usuario.getActivo()), "");
    }
}
