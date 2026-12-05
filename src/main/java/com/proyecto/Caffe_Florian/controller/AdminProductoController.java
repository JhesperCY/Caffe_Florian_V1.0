package com.proyecto.Caffe_Florian.controller;

import com.proyecto.Caffe_Florian.model.Categoria;
import com.proyecto.Caffe_Florian.model.Producto;
import com.proyecto.Caffe_Florian.repository.CategoriaRepository;
import com.proyecto.Caffe_Florian.repository.ProductoRepository;
import com.proyecto.Caffe_Florian.service.Catering;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Controller
@RequestMapping("/admin/productos")
public class AdminProductoController {

    private static final Map<String, String> EXTENSIONES = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp",
            "image/gif", ".gif");

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final Path carpetaUploads;

    public AdminProductoController(ProductoRepository productoRepository,
                                   CategoriaRepository categoriaRepository,
                                   @Value("${app.uploads-dir:uploads}") String carpeta) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
        this.carpetaUploads = Paths.get(carpeta).toAbsolutePath().normalize();
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("productos", productoRepository.findAll(Sort.by("idProducto")));
        return "admin/productos";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        Producto producto = new Producto();
        producto.setCategoria(new Categoria());
        producto.setStock(0);
        return formulario(model, producto, "Nuevo producto");
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Integer id, Model model, RedirectAttributes redirect) {
        Optional<Producto> producto = productoRepository.findById(id);
        if (producto.isEmpty()) {
            redirect.addFlashAttribute("error", "El producto no existe");
            return "redirect:/admin/productos";
        }
        return formulario(model, producto.get(), "Editar producto");
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("producto") Producto producto,
                          BindingResult result,
                          @RequestParam(value = "archivoImagen", required = false) MultipartFile archivo,
                          Model model,
                          RedirectAttributes redirect) {

        Integer idCategoria = producto.getCategoria() != null ? producto.getCategoria().getIdCategoria() : null;
        Optional<Categoria> categoria = idCategoria != null ? categoriaRepository.findById(idCategoria) : Optional.empty();
        if (categoria.isEmpty()) {
            result.rejectValue("categoria", "categoria.vacia", "Selecciona una categoria");
        } else {
            producto.setCategoria(categoria.get());
        }

        if (producto.getPrecio() != null && producto.getPrecioOferta() != null
                && producto.getPrecioOferta().compareTo(producto.getPrecio()) >= 0) {
            result.rejectValue("precioOferta", "oferta.invalida", "La oferta debe ser menor que el precio");
        }

        String modalidad = producto.getConfigModal();
        if (modalidad == null || modalidad.isBlank()) {
            producto.setConfigModal(null);
        } else if (!producto.isReserva() || !Catering.servicios().containsKey(modalidad)) {
            result.rejectValue("configModal", "catering.invalido", "Elige una modalidad válida para un producto de reserva");
        }
        if (producto.getIdProducto() != null) {
            Optional<Producto> actual = productoRepository.findById(producto.getIdProducto());
            if (actual.isEmpty() || !actual.get().getVersion().equals(producto.getVersion())) {
                redirect.addFlashAttribute("error", "El producto cambió desde que abriste el formulario. Vuelve a editarlo.");
                return "redirect:/admin/productos";
            }
            producto.setImagen(actual.get().getImagen());
        } else {
            producto.setVersion(null);
            producto.setImagen(null);
        }

        boolean hayArchivo = archivo != null && !archivo.isEmpty();
        if (hayArchivo && (archivo.getContentType() == null || !EXTENSIONES.containsKey(archivo.getContentType()))) {
            result.rejectValue("imagen", "imagen.invalida", "El archivo debe ser una imagen (jpg, png, webp o gif)");
        }

        if (result.hasErrors()) {
            if (producto.getCategoria() == null) {
                producto.setCategoria(new Categoria());
            }
            return formulario(model, producto, producto.getIdProducto() == null ? "Nuevo producto" : "Editar producto");
        }

        Path nuevaImagen = null;
        if (hayArchivo) {
            try {
                String nombreArchivo = UUID.randomUUID() + EXTENSIONES.get(archivo.getContentType());
                Files.createDirectories(carpetaUploads);
                nuevaImagen = carpetaUploads.resolve(nombreArchivo);
                archivo.transferTo(nuevaImagen);
                producto.setImagen("uploads/" + nombreArchivo);
            } catch (IOException e) {
                result.rejectValue("imagen", "imagen.error", "No se pudo guardar la imagen");
                return formulario(model, producto, "Producto");
            }
        }

        try {
            productoRepository.save(producto);
        } catch (RuntimeException error) {
            if (nuevaImagen != null) {
                try {
                    Files.deleteIfExists(nuevaImagen);
                } catch (IOException cleanup) {
                    error.addSuppressed(cleanup);
                }
            }
            if (error instanceof OptimisticLockingFailureException) {
                redirect.addFlashAttribute("error", "El producto cambió mientras lo guardabas. Vuelve a editarlo.");
                return "redirect:/admin/productos";
            }
            throw error;
        }
        redirect.addFlashAttribute("mensaje", "Producto guardado correctamente");
        return "redirect:/admin/productos";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminar(@PathVariable Integer id, RedirectAttributes redirect) {
        try {
            productoRepository.deleteById(id);
            redirect.addFlashAttribute("mensaje", "Producto eliminado");
        } catch (DataIntegrityViolationException e) {
            redirect.addFlashAttribute("error",
                    "No se puede eliminar: el producto ya esta en pedidos. Desactivalo desde Editar.");
        }
        return "redirect:/admin/productos";
    }

    private String formulario(Model model, Producto producto, String titulo) {
        model.addAttribute("producto", producto);
        model.addAttribute("categorias", categoriaRepository.findByActivoTrueOrderByNombreAsc());
        model.addAttribute("titulo", titulo);
        return "admin/producto-form";
    }
}
