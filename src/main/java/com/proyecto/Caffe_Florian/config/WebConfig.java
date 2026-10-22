package com.proyecto.Caffe_Florian.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${app.uploads-dir:uploads}")
    private String carpeta;

    // las imagenes que sube el administrador se guardan en una carpeta del disco
    // y se sirven en la direccion /uploads/...
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        try {
            Path dir = Paths.get(carpeta).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            registry.addResourceHandler("/uploads/**").addResourceLocations(dir.toUri().toString());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
