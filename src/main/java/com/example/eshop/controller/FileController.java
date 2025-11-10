package com.example.eshop.controller;

import com.example.eshop.dto.ApiResponse;
import com.example.eshop.dto.file.FileUploadResponse;
import com.example.eshop.service.FileStorageService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
@Slf4j
public class FileController {

    private final FileStorageService fileStorageService;

    @PostMapping("/images")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<FileUploadResponse>> uploadImage(
            @RequestParam("file") MultipartFile file
    ) {
        log.info("Uploading image: {}", file.getOriginalFilename());
        FileUploadResponse response = fileStorageService.uploadImage(file);
        return ResponseEntity.ok(ApiResponse.success("Image uploaded successfully", response));
    }

    @PostMapping("/models")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<FileUploadResponse>> uploadModel(
            @RequestParam("file") MultipartFile file
    ) {
        log.info("Uploading 3D model: {}", file.getOriginalFilename());
        FileUploadResponse response = fileStorageService.uploadModel(file);
        return ResponseEntity.ok(ApiResponse.success("3D model uploaded successfully", response));
    }

    @GetMapping("/images/{fileName:.+}")
    public ResponseEntity<Resource> downloadImage(
            @PathVariable String fileName,
            HttpServletRequest request
    ) {
        Resource resource = fileStorageService.loadImageAsResource(fileName);

        String contentType = null;
        try {
            contentType = request.getServletContext().getMimeType(resource.getFile().getAbsolutePath());
        } catch (IOException ex) {
            log.info("Could not determine file type, using default.");
        }
        if (contentType == null) {
            contentType = "application/octet-stream";
        }

        long size = 0;
        try {
            size = resource.getFile().length();
        } catch (IOException ignored) {}

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .contentLength(size)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }

    @GetMapping("/models/{fileName:.+}")
    public ResponseEntity<Resource> downloadModel(
            @PathVariable String fileName
    ) {
        Resource resource = fileStorageService.loadModelAsResource(fileName);

        String contentType = "model/gltf-binary";
        if (fileName.toLowerCase().endsWith(".gltf")) {
            contentType = "model/gltf+json";
        }

        long size = 0;
        try {
            size = resource.getFile().length();
        } catch (IOException ignored) {}

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .contentLength(size)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }

    @DeleteMapping("/images/{fileName:.+}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteImage(@PathVariable String fileName) {
        log.info("Deleting image: {}", fileName);
        fileStorageService.deleteImage(fileName);
        return ResponseEntity.ok(ApiResponse.success("Image deleted successfully", null));
    }

    @DeleteMapping("/models/{fileName:.+}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteModel(@PathVariable String fileName) {
        log.info("Deleting 3D model: {}", fileName);
        fileStorageService.deleteModel(fileName);
        return ResponseEntity.ok(ApiResponse.success("3D model deleted successfully", null));
    }


}
