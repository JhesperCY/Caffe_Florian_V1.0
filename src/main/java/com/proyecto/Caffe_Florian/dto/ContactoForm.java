package com.proyecto.Caffe_Florian.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalTime;

public record ContactoForm(
        @NotBlank @Size(max = 80) String nombre,
        @NotBlank @Email @Size(max = 120) String correo,
        @Pattern(regexp = "^$|^[+0-9 ()-]{7,20}$") String telefono,
        @NotBlank @Pattern(regexp = "consulta|reserva|pedido|reclamo|sugerencia|otro") String motivo,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
        @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime hora,
        @Min(1) @Max(20) Integer personas,
        @NotBlank @Size(max = 2000) String mensaje,
        @AssertTrue(message = "Acepta la política de privacidad para enviar el mensaje") boolean aceptado) {
}
