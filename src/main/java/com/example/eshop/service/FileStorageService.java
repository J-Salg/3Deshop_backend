package com.example.eshop.service;

import com.example.eshop.config.FileStorageProperties;
import com.example.eshop.dto.file.FileUploadResponse;
import com.example.eshop.exception.FileUploadException;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class FileStorageService {

    private final FileStorageProperties fileStorageProperties;

    private Path imageStorageLocation;
    private Path modelStorageLocation;

    @PostConstruct
    public void init() {
        try {
            this.imageStorageLocation = Paths.get(fileStorageProperties.getImagesDir())
                    .toAbsolutePath()
                    .normalize();
            Files.createDirectories(this.imageStorageLocation);
            log.info("Image storage directory created at: {}", this.imageStorageLocation);

            this.modelStorageLocation = Paths.get(fileStorageProperties.getModelsDir())
                    .toAbsolutePath()
                    .normalize();
            Files.createDirectories(this.modelStorageLocation);
            log.info("Model storage directory created at: {}", this.modelStorageLocation);

        } catch (IOException ex) {
            throw new FileUploadException("Could not create upload directories", ex);
        }
    }

    public FileUploadResponse uploadImage(MultipartFile file) {
        validateImageFile(file);
        return storeFile(file, imageStorageLocation, "images");
    }

    public FileUploadResponse uploadModel(MultipartFile file) {
        validateModelFile(file);
        return storeFile(file, modelStorageLocation, "models");
    }

    private FileUploadResponse storeFile(MultipartFile file, Path location, String fileType) {
        String originalFileName = StringUtils.cleanPath(file.getOriginalFilename());

        try {
            if (originalFileName.contains("..")) {
                throw new FileUploadException("Filename contains invalid path sequence: " + originalFileName);
            }

            String fileExtension = getFileExtension(originalFileName);
            String uniqueFileName = UUID.randomUUID().toString() + "." + fileExtension;

            Path targetLocation = location.resolve(uniqueFileName);
            Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);

            String fileDownloadUri = ServletUriComponentsBuilder.fromCurrentContextPath()
                    .path("/api/files/" + fileType + "/")
                    .path(uniqueFileName)
                    .toUriString();

            log.info("File uploaded successfully: {} -> {}", originalFileName, uniqueFileName);

            return FileUploadResponse.of(
                    uniqueFileName,
                    fileDownloadUri,
                    file.getContentType(),
                    file.getSize()
            );

        } catch (IOException ex) {
            throw new FileUploadException("Could not store file " + originalFileName, ex);
        }
    }

    public Resource loadImageAsResource(String fileName) {
        return loadFileAsResource(fileName, imageStorageLocation);
    }

    public Resource loadModelAsResource(String fileName) {
        return loadFileAsResource(fileName, modelStorageLocation);
    }

    private Resource loadFileAsResource(String fileName, Path location) {
        try {
            Path filePath = location.resolve(fileName).normalize();
            Resource resource = new UrlResource(filePath.toUri());

            if (resource.exists() && resource.isReadable()) {
                return resource;
            } else {
                throw new FileUploadException("File not found: " + fileName);
            }
        } catch (MalformedURLException ex) {
            throw new FileUploadException("File not found: " + fileName, ex);
        }
    }

    public void deleteImage(String fileName) {
        deleteFile(fileName, imageStorageLocation);
    }

    public void deleteModel(String fileName) {
        deleteFile(fileName, modelStorageLocation);
    }

    private void deleteFile(String fileName, Path location) {
        try {
            Path filePath = location.resolve(fileName).normalize();
            Files.deleteIfExists(filePath);
            log.info("File deleted: {}", fileName);
        } catch (IOException ex) {
            log.error("Could not delete file: {}", fileName, ex);
            throw new FileUploadException("Could not delete file: " + fileName, ex);
        }
    }

    private void validateImageFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new FileUploadException("Cannot upload empty file");
        }

        String fileName = file.getOriginalFilename();
        String extension = getFileExtension(fileName).toLowerCase();

        List<String> allowedExtensions = Arrays.stream(fileStorageProperties.getAllowedImageExtensions().split(","))
                .map(String::trim)
                .map(String::toLowerCase)
                .collect(Collectors.toList());

        if (!allowedExtensions.contains(extension)) {
            throw new FileUploadException("Invalid image file type. Allowed types: " + String.join(", ", allowedExtensions));
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new FileUploadException("File must be an image");
        }
    }

    private void validateModelFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new FileUploadException("Cannot upload empty file");
        }

        String fileName = file.getOriginalFilename();
        String extension = getFileExtension(fileName).toLowerCase();

        List<String> allowedExtensions = Arrays.stream(fileStorageProperties.getAllowedModelExtensions().split(","))
                .map(String::trim)
                .map(String::toLowerCase)
                .collect(Collectors.toList());

        if (!allowedExtensions.contains(extension)) {
            throw new FileUploadException("Invalid 3D model file type. Allowed types: " + String.join(", ", allowedExtensions));
        }
    }

    private String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf(".") + 1);
    }

}
