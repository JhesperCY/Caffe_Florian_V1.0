package com.proyecto.Caffe_Florian.controller;

import com.proyecto.Caffe_Florian.dto.ContactoForm;
import jakarta.validation.Valid;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ContactoController {

    private final JdbcTemplate jdbc;

    public ContactoController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/contacto")
    public String formulario(Model model) {
        model.addAttribute("contacto", new ContactoForm(null, null, null, null, null, null, null, null, false));
        return "contacto";
    }

    @PostMapping("/contacto")
    public String enviar(@Valid @ModelAttribute("contacto") ContactoForm form,
                         BindingResult result, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return "contacto";
        }
        jdbc.update("""
                INSERT INTO mensaje_contacto (nombre, correo, telefono, motivo, fecha, hora, personas, mensaje)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                form.nombre().strip(), form.correo().strip(), form.telefono(), form.motivo(),
                form.fecha(), form.hora(), form.personas(), form.mensaje().strip());
        redirect.addFlashAttribute("contactoEnviado", true);
        return "redirect:/contacto";
    }

    @GetMapping("/admin/contacto")
    public String mensajes(Model model) {
        model.addAttribute("mensajes", jdbc.queryForList("""
                SELECT nombre, correo, telefono, motivo, fecha, hora, personas, mensaje, recibido
                FROM mensaje_contacto ORDER BY id_mensaje DESC LIMIT 100
                """));
        return "admin/contacto";
    }
}
