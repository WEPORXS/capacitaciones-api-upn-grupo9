package com.upn.capacitaciones.api.modulo.controller;

import com.upn.capacitaciones.api.common.exception.ResourceNotFoundException;
import com.upn.capacitaciones.api.modulo.dto.ArchivoAdjuntoDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@Tag(
        name = "2C. Archivos y Recursos Multimedia",
        description = "Subida organizada por capacitación (portadas, materiales e imágenes), visualización en línea y descarga"
)
@RestController
@RequestMapping("/api/v1/archivos")
public class ArchivoController {

    private static final Set<String> EXTENSIONES_PERMITIDAS = Set.of(
            "pdf", "doc", "docx", "ppt", "pptx", "xls", "xlsx", "png", "jpg", "jpeg", "webp", "gif"
    );

    private final Path uploadDir;

    public ArchivoController(@Value("${app.storage.upload-dir:uploads}") String dir) throws IOException {
        this.uploadDir = Paths.get(dir).toAbsolutePath().normalize();
        Files.createDirectories(this.uploadDir);
    }

    @Operation(summary = "Subir documento (PDF, Word, PPT) o imagen organizado en carpeta por capacitación")
    @PreAuthorize("hasAnyRole('ADMIN', 'CREADOR')")
    @PostMapping(value = "/subir", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ArchivoAdjuntoDto> subirArchivo(
            @RequestParam("archivo") MultipartFile archivo,
            @RequestParam(value = "carpeta", required = false) String carpeta) throws IOException {

        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException("Seleccione un archivo válido para subir");
        }

        String nombreOriginal = StringUtils.cleanPath(
                archivo.getOriginalFilename() != null ? archivo.getOriginalFilename() : "documento"
        );
        String extension = obtenerExtension(nombreOriginal).toLowerCase();

        if (!EXTENSIONES_PERMITIDAS.contains(extension)) {
            throw new IllegalArgumentException(
                    "Formato no permitido. Puede subir archivos PDF, Word (.doc/.docx), PowerPoint (.ppt/.pptx), Excel o imágenes."
            );
        }

        String carpetaLimpia = sanitizarCarpeta(carpeta);
        Path dirDestino = carpetaLimpia.isEmpty()
                ? this.uploadDir
                : this.uploadDir.resolve(carpetaLimpia).normalize();

        if (!dirDestino.startsWith(this.uploadDir)) {
            throw new IllegalArgumentException("Carpeta de destino inválida");
        }
        Files.createDirectories(dirDestino);

        String nombreSeguro = UUID.randomUUID().toString().substring(0, 12) + "_" +
                nombreOriginal.replaceAll("[^a-zA-Z0-9._-]", "_");

        Path destino = dirDestino.resolve(nombreSeguro).normalize();
        if (!destino.startsWith(this.uploadDir)) {
            throw new IllegalArgumentException("Ruta de archivo inválida");
        }

        Files.copy(archivo.getInputStream(), destino, StandardCopyOption.REPLACE_EXISTING);

        String rutaRelativaWeb = carpetaLimpia.isEmpty()
                ? nombreSeguro
                : carpetaLimpia + "/" + nombreSeguro;

        String urlPublica = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/v1/archivos/")
                .path(rutaRelativaWeb)
                .toUriString();

        long tamanoKb = Math.max(1L, Math.round(archivo.getSize() / 1024.0));

        return ResponseEntity.ok(ArchivoAdjuntoDto.builder()
                .nombre(nombreOriginal)
                .url(urlPublica)
                .tipo(clasificarTipo(extension))
                .tamanoKb(tamanoKb)
                .build());
    }

    @Operation(summary = "Visualizar en línea o descargar (?descargar=true) un archivo adjunto")
    @GetMapping("/**")
    public ResponseEntity<Resource> servirArchivo(
            HttpServletRequest request,
            @RequestParam(defaultValue = "false") boolean descargar,
            @RequestParam(required = false) String nombre) throws IOException {

        String uri = request.getRequestURI();
        String prefijo = "/api/v1/archivos/";
        int idxPrefijo = uri.indexOf(prefijo);
        if (idxPrefijo < 0) {
            throw new ResourceNotFoundException("El archivo solicitado no existe");
        }

        String rutaRelativa = URLDecoder.decode(
                uri.substring(idxPrefijo + prefijo.length()),
                StandardCharsets.UTF_8
        );

        Path ruta = this.uploadDir.resolve(rutaRelativa).normalize();
        if (!ruta.startsWith(this.uploadDir) || !Files.exists(ruta) || Files.isDirectory(ruta)) {
            throw new ResourceNotFoundException("El archivo solicitado no existe");
        }

        Resource recurso = new UrlResource(ruta.toUri());
        String contentType = Files.probeContentType(ruta);
        String nombreArchivo = ruta.getFileName().toString();
        if (contentType == null) {
            String ext = obtenerExtension(nombreArchivo).toLowerCase();
            contentType = switch (ext) {
                case "pdf" -> "application/pdf";
                case "doc" -> "application/msword";
                case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
                case "ppt" -> "application/vnd.ms-powerpoint";
                case "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation";
                default -> "application/octet-stream";
            };
        }

        String nombreDescarga = (nombre != null && !nombre.isBlank()) ? nombre : nombreArchivo;
        ContentDisposition disposition = descargar
                ? ContentDisposition.attachment().filename(nombreDescarga, StandardCharsets.UTF_8).build()
                : ContentDisposition.inline().filename(nombreDescarga, StandardCharsets.UTF_8).build();

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(recurso);
    }

    private String sanitizarCarpeta(String carpeta) {
        if (carpeta == null || carpeta.isBlank()) {
            return "";
        }
        String[] segmentos = carpeta.replace("\\", "/").split("/");
        StringBuilder sb = new StringBuilder();
        for (String seg : segmentos) {
            String limpio = seg.replaceAll("[^a-zA-Z0-9_-]", "");
            if (!limpio.isEmpty() && !".".equals(limpio) && !"..".equals(limpio)) {
                if (!sb.isEmpty()) sb.append('/');
                sb.append(limpio);
            }
        }
        return sb.toString();
    }

    private String obtenerExtension(String nombre) {
        int idx = nombre.lastIndexOf('.');
        return idx >= 0 ? nombre.substring(idx + 1) : "";
    }

    private String clasificarTipo(String ext) {
        return switch (ext) {
            case "pdf" -> "PDF";
            case "doc", "docx" -> "WORD";
            case "ppt", "pptx" -> "PPT";
            case "xls", "xlsx" -> "EXCEL";
            default -> "IMAGEN";
        };
    }
}
