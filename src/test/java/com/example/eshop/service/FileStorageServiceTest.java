package com.example.eshop.service;

import com.example.eshop.config.FileStorageProperties;
import com.example.eshop.dto.file.FileUploadResponse;
import com.example.eshop.exception.FileUploadException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("File Storage Service Unit Tests")
class FileStorageServiceTest {

    private FileStorageProperties properties;
    private FileStorageService service;
    private Path imagesDir;
    private Path modelsDir;

    @BeforeEach
    void setUp() throws Exception {
        properties = new FileStorageProperties();
        imagesDir = Files.createTempDirectory("test-images");
        modelsDir = Files.createTempDirectory("test-models");
        properties.setImagesDir(imagesDir.toString());
        properties.setModelsDir(modelsDir.toString());
        properties.setAllowedImageExtensions("png,jpg,jpeg");
        properties.setAllowedModelExtensions("obj,fbx");

        service = new FileStorageService(properties);
        service.init();

        MockHttpServletRequest mockRequest = new MockHttpServletRequest();
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(mockRequest));
    }

    @AfterEach
    void tearDown() throws Exception {
        Files.walk(imagesDir).map(Path::toFile).forEach(f -> { if (!f.delete()) f.deleteOnExit(); });
        Files.walk(modelsDir).map(Path::toFile).forEach(f -> { if (!f.delete()) f.deleteOnExit(); });

        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void uploadImageSuccessStoresFile() {
        MockMultipartFile multipart = new MockMultipartFile(
                "file", "picture.png", "image/png", "hello".getBytes()
        );

        FileUploadResponse resp = service.uploadImage(multipart);

        assertNotNull(resp);
        assertTrue(resp.getFileName().endsWith(".png"));
        Path stored = imagesDir.resolve(resp.getFileName());
        assertTrue(Files.exists(stored));
    }

    @Test
    void uploadImageInvalidExtensionThrows() {
        MockMultipartFile multipart = new MockMultipartFile(
                "file", "picture.gif", "image/gif", "hello".getBytes()
        );

        FileUploadException ex = assertThrows(FileUploadException.class,
                () -> service.uploadImage(multipart));

        assertTrue(ex.getMessage().toLowerCase().contains("invalid"));
    }

    @Test
    void loadImageNonExistingThrows() {
        FileUploadException ex = assertThrows(FileUploadException.class,
                () -> service.loadImageAsResource("no-such-file.png"));

        assertTrue(ex.getMessage().toLowerCase().contains("file not found"));
    }
}