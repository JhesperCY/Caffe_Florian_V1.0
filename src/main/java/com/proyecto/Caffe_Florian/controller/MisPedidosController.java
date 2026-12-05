package com.proyecto.Caffe_Florian.controller;

import com.proyecto.Caffe_Florian.security.UsuarioPrincipal;
import com.proyecto.Caffe_Florian.service.PedidoConsultaService;
import com.proyecto.Caffe_Florian.service.BoletaConsulta;
import com.proyecto.Caffe_Florian.service.BoletaPdf;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.io.IOException;

@Controller
public class MisPedidosController {

    private final PedidoConsultaService consultaService;

    private final BoletaConsulta boletas;
    private final BoletaPdf pdf;

    public MisPedidosController(PedidoConsultaService consultaService, BoletaConsulta boletas, BoletaPdf pdf) {
        this.consultaService = consultaService;
        this.boletas = boletas;
        this.pdf = pdf;
    }

    @GetMapping("/mis-pedidos")
    public String misPedidos(@AuthenticationPrincipal UsuarioPrincipal usuario, Model model) {
        model.addAttribute("pedidos", consultaService.misPedidos(usuario.getIdUsuario()));
        return "mis-pedidos";
    }
    @GetMapping("/mis-pedidos/{id}/boleta.pdf")
    public ResponseEntity<byte[]> boleta(@PathVariable int id, @AuthenticationPrincipal UsuarioPrincipal usuario)
            throws IOException {
        BoletaConsulta.Datos datos = boletas.buscar(id, usuario.getIdUsuario());
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("boleta-" + datos.folio() + ".pdf").build().toString())
                .body(pdf.generar(datos));
    }
}
