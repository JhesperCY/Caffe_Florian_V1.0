package com.proyecto.Caffe_Florian.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class RegistroForm {

    @NotBlank(message = "Escribe tus nombres")
    @Size(max = 80, message = "Maximo 80 caracteres")
    private String nombres;

    @NotBlank(message = "Escribe tus apellidos")
    @Size(max = 80, message = "Maximo 80 caracteres")
    private String apellidos;

    @NotBlank(message = "Escribe tu correo")
    @Email(message = "El correo no es valido")
    @Size(max = 120, message = "Maximo 120 caracteres")
    private String email;

    @Pattern(regexp = "^$|^[0-9]{7,15}$", message = "Solo numeros (7 a 15 digitos)")
    private String telefono;

    @NotBlank(message = "Escribe una clave")
    @Size(min = 6, max = 60, message = "La clave debe tener entre 6 y 60 caracteres")
    private String password;

    @NotBlank(message = "Repite la clave")
    private String confirmar;

    public String getNombres() {
        return nombres;
    }

    public void setNombres(String nombres) {
        this.nombres = nombres;
    }

    public String getApellidos() {
        return apellidos;
    }

    public void setApellidos(String apellidos) {
        this.apellidos = apellidos;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getConfirmar() {
        return confirmar;
    }

    public void setConfirmar(String confirmar) {
        this.confirmar = confirmar;
    }
}
