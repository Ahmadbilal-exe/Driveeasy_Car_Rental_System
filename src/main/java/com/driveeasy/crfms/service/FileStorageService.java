package com.driveeasy.crfms.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024; // 5 MB
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "pdf");

    private final Path rootLocation;

    public FileStorageService(@Value("${app.upload.dir:uploads}") String uploadDir) {
        this.rootLocation = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public String storeFile(MultipartFile file, String subFolder) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select a file to upload.");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("File size exceeds maximum limit of 5MB.");
        }

        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "";
        String ext = "";
        int dotIdx = originalName.lastIndexOf('.');
        if (dotIdx >= 0 && dotIdx < originalName.length() - 1) {
            ext = originalName.substring(dotIdx + 1).toLowerCase();
        }
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new IllegalArgumentException("Invalid file type. Allowed types: JPG, JPEG, PNG, PDF.");
        }

        String safeSubFolder = subFolder.replaceAll("[^a-zA-Z0-9_-]", "");
        String storedFileName = UUID.randomUUID() + "." + ext;
        Path targetDir = rootLocation.resolve(safeSubFolder).normalize();

        try {
            Files.createDirectories(targetDir);
            Path targetPath = targetDir.resolve(storedFileName).normalize();
            if (!targetPath.startsWith(rootLocation)) {
                throw new IllegalArgumentException("Invalid storage path.");
            }
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
            return safeSubFolder + "/" + storedFileName;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to store uploaded file.", e);
        }
    }

    public Resource loadAsResource(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            throw new IllegalArgumentException("File path is missing.");
        }
        Path filePath = rootLocation.resolve(relativePath).normalize();
        if (!filePath.startsWith(rootLocation)) {
            throw new IllegalArgumentException("Invalid file path.");
        }
        try {
            Resource resource = new UrlResource(filePath.toUri());
            if (resource.exists() && resource.isReadable()) {
                return resource;
            }
            throw new IllegalArgumentException("File not found.");
        } catch (MalformedURLException e) {
            throw new IllegalArgumentException("Invalid file URL.", e);
        }
    }
}
