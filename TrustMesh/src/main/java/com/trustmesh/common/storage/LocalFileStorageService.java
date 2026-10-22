package com.trustmesh.common.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.trustmesh.common.config.AppProperties;
import com.trustmesh.common.exception.BusinessRuleException;

@Service
@ConditionalOnProperty(name = "trustmesh.storage.type", havingValue = "local", matchIfMissing = true)
public class LocalFileStorageService implements FileStorageService {

    private final Path rootDir;

    public LocalFileStorageService(AppProperties props) {
        this.rootDir = Paths.get(props.storage().localDir()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.rootDir);
        } catch (IOException e) {
            throw new RuntimeException("Could not initialize local upload directory", e);
        }
    }

    @Override
    public String store(String keyPrefix, MultipartFile file) {
        validateFile(file);
        String cleanKey = keyPrefix.replaceAll("^/+", "");
        String filename = UUID.randomUUID() + "-" + sanitize(file.getOriginalFilename());
        Path targetDir = rootDir.resolve(cleanKey);
        Path targetFile = targetDir.resolve(filename);

        try {
            Files.createDirectories(targetDir);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, targetFile, StandardCopyOption.REPLACE_EXISTING);
            }
            return targetFile.toString();
        } catch (IOException e) {
            throw new RuntimeException("Failed to store file locally", e);
        }
    }

    @Override
    public String createDownloadUrl(String fileUrl) {
        return "/api/v1/evidence/local-file?path=" + fileUrl;
    }

    private void validateFile(MultipartFile file) {
        if (file.isEmpty()) throw new BusinessRuleException("Uploaded file cannot be empty");
        if (file.getSize() > 10 * 1024 * 1024) throw new BusinessRuleException("File exceeds 10MB limit");
        String ct = file.getContentType();
        if (ct == null || (!ct.equals("application/pdf") && !ct.equals("image/png") && !ct.equals("image/jpeg"))) {
            throw new BusinessRuleException("Only PDF, PNG, and JPEG files are permitted");
        }
    }

    private String sanitize(String name) {
        if (name == null) return "file";
        return Paths.get(name).getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
