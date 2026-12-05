package com.proyecto.Caffe_Florian.controller;

import com.proyecto.Caffe_Florian.repository.ProductoRepository;
import com.proyecto.Caffe_Florian.service.Catering;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class CatalogoController {

    private final ProductoRepository productoRepository;

    public CatalogoController(ProductoRepository productoRepository) {
        this.productoRepository = productoRepository;
    }

    @GetMapping("/catalogo")
    public String catalogo(Model model) {
        model.addAttribute("productos", productoRepository.findByActivoTrueOrderByIdProductoAsc());
        model.addAttribute("catering", Catering.servicios());
        return "catalogo";
    }
}
