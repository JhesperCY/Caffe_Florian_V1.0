package com.proyecto.Caffe_Florian.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "producto")
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_producto")
    private Integer idProducto;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_categoria", nullable = false)
    private Categoria categoria;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 120, message = "Maximo 120 caracteres")
    private String nombre;

    @NotBlank(message = "La descripcion corta es obligatoria")
    @Size(max = 255, message = "Maximo 255 caracteres")
    private String descripcion;

    private String detalle;

    @NotNull(message = "El precio es obligatorio")
    @DecimalMin(value = "0.00", message = "El precio no puede ser negativo")
    @Digits(integer = 8, fraction = 2, message = "Maximo 2 decimales")
    private BigDecimal precio;

    @DecimalMin(value = "0.00", message = "La oferta no puede ser negativa")
    @Digits(integer = 8, fraction = 2, message = "Maximo 2 decimales")
    @Column(name = "precio_oferta")
    private BigDecimal precioOferta;

    @NotNull(message = "El stock es obligatorio")
    @Min(value = 0, message = "El stock no puede ser negativo")
    private Integer stock;

    @Column(name = "controla_stock")
    private Boolean controlaStock = true;

    @NotBlank(message = "Elige el tipo")
    @Pattern(regexp = "VENTA|RESERVA", message = "El tipo debe ser VENTA o RESERVA")
    private String tipo = "VENTA";

    @Column(name = "config_modal")
    private String configModal;

    @Size(max = 150, message = "Maximo 150 caracteres")
    private String imagen;

    private Boolean activo = true;

    @Column(name = "fecha_creacion", insertable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    // ---------- ayudas para las plantillas ----------

    public boolean isEnOferta() {
        return precioOferta != null;
    }

    public BigDecimal getPrecioFinal() {
        return precioOferta != null ? precioOferta : precio;
    }

    public int getDescuento() {
        if (precioOferta == null || precio == null || precio.signum() == 0) {
            return 0;
        }
        return precio.subtract(precioOferta)
                .multiply(BigDecimal.valueOf(100))
                .divide(precio, 0, RoundingMode.HALF_UP)
                .intValue();
    }

    public boolean isReserva() {
        return "RESERVA".equals(tipo);
    }

    public boolean isConfigurable() {
        return configModal != null && !configModal.isBlank();
    }

    public boolean isDisponible() {
        return !Boolean.TRUE.equals(controlaStock) || (stock != null && stock > 0);
    }

    public String getModalId() {
        return isConfigurable() ? configModal : "modalProd" + idProducto;
    }

    public String getModalTarget() {
        return "#" + getModalId();
    }

    public String getUnidad() {
        if (isConfigurable()) {
            return " /persona";
        }
        if (categoria != null && "suscripcion".equals(categoria.getSlug())) {
            return " /mes";
        }
        return "";
    }

    public String getImagenUrl() {
        if (imagen == null || imagen.isBlank()) {
            return "/assets/img/logo.png";
        }
        if (imagen.startsWith("uploads/")) {
            return "/" + imagen;
        }
        return "/assets/img/" + imagen;
    }

    // El campo "detalle" guarda: una linea de introduccion, lineas "icono|titulo|descripcion"
    // (o "titulo|descripcion") y una linea final que empieza con "TIP:"
    private List<String> lineasDetalle() {
        List<String> lineas = new ArrayList<>();
        if (detalle == null) {
            return lineas;
        }
        for (String linea : detalle.split("\\R")) {
            if (!linea.isBlank()) {
                lineas.add(linea.trim());
            }
        }
        return lineas;
    }

    public String getIntro() {
        for (String linea : lineasDetalle()) {
            if (!linea.contains("|") && !linea.toUpperCase().startsWith("TIP:")) {
                return linea;
            }
        }
        return null;
    }

    public String getTip() {
        for (String linea : lineasDetalle()) {
            if (linea.toUpperCase().startsWith("TIP:")) {
                return linea.substring(4).trim();
            }
        }
        return null;
    }

    public List<Caracteristica> getCaracteristicas() {
        List<Caracteristica> lista = new ArrayList<>();
        for (String linea : lineasDetalle()) {
            if (!linea.contains("|")) {
                continue;
            }
            String[] partes = linea.split("\\|", 3);
            if (partes.length == 3) {
                lista.add(new Caracteristica(partes[0].trim(), partes[1].trim(), partes[2].trim()));
            } else if (partes.length == 2) {
                lista.add(new Caracteristica("fa-circle-check", partes[0].trim(), partes[1].trim()));
            }
        }
        return lista;
    }

    // ---------- getters y setters ----------

    public Integer getIdProducto() {
        return idProducto;
    }

    public void setIdProducto(Integer idProducto) {
        this.idProducto = idProducto;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getDetalle() {
        return detalle;
    }

    public void setDetalle(String detalle) {
        this.detalle = detalle;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    public void setPrecio(BigDecimal precio) {
        this.precio = precio;
    }

    public BigDecimal getPrecioOferta() {
        return precioOferta;
    }

    public void setPrecioOferta(BigDecimal precioOferta) {
        this.precioOferta = precioOferta;
    }

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }

    public Boolean getControlaStock() {
        return controlaStock;
    }

    public void setControlaStock(Boolean controlaStock) {
        this.controlaStock = controlaStock;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getConfigModal() {
        return configModal;
    }

    public void setConfigModal(String configModal) {
        this.configModal = configModal;
    }

    public String getImagen() {
        return imagen;
    }

    public void setImagen(String imagen) {
        this.imagen = imagen;
    }

    public Boolean getActivo() {
        return activo;
    }

    public void setActivo(Boolean activo) {
        this.activo = activo;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }
}
