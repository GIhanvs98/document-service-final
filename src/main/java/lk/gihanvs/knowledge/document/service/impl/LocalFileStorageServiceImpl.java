package lk.gihanvs.knowledge.document.service.impl;

import jakarta.annotation.PostConstruct;
import lk.gihanvs.knowledge.document.exception.StorageException;
import lk.gihanvs.knowledge.document.service.FileStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/**
 * Local filesystem implementation of FileStorageService.
 */
@Service
public class LocalFileStorageServiceImpl implements FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(LocalFileStorageServiceImpl.class);

    private final Path rootLocation;

    public LocalFileStorageServiceImpl(@Value("${app.storage.location:uploads}") String storageLocation) {
        this.rootLocation = Paths.get(storageLocation).toAbsolutePath().normalize();
    }

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(rootLocation);
            log.info("File storage directory initialized at: {}", rootLocation);
        } catch (IOException e) {
            throw new StorageException("Could not initialize file storage directory at " + rootLocation, e);
        }
    }

    @Override
    public String store(MultipartFile file, String targetFilename) {
        if (file.isEmpty()) {
            throw new StorageException("Failed to store empty file");
        }

        try {
            Path destinationFile = this.rootLocation.resolve(Paths.get(targetFilename)).normalize();
            if (!destinationFile.getParent().equals(this.rootLocation)) {
                // Security check to prevent directory traversal attacks
                throw new StorageException("Cannot store file outside current storage directory");
            }

            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, destinationFile, StandardCopyOption.REPLACE_EXISTING);
            }

            log.info("File stored successfully: {}", destinationFile);
            return targetFilename;
        } catch (IOException e) {
            throw new StorageException("Failed to store file: " + targetFilename, e);
        }
    }

    @Override
    public Path load(String filename) {
        Path resolved = rootLocation.resolve(filename).normalize();
        if (!Files.exists(resolved) || !Files.isReadable(resolved)) {
            throw new StorageException("File not found or not readable: " + filename);
        }
        return resolved;
    }

    @Override
    public byte[] readBytes(String filename) {
        try {
            Path file = load(filename);
            return Files.readAllBytes(file);
        } catch (IOException e) {
            throw new StorageException("Failed to read file bytes: " + filename, e);
        }
    }

    @Override
    public void delete(String filename) {
        try {
            Path file = rootLocation.resolve(filename).normalize();
            Files.deleteIfExists(file);
            log.info("Deleted stored file: {}", file);
        } catch (IOException e) {
            log.warn("Failed to delete stored file {}: {}", filename, e.getMessage());
        }
    }
}
