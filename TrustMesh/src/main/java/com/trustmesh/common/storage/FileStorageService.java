package com.trustmesh.common.storage;

import org.springframework.web.multipart.MultipartFile;

public interface FileStorageService {
    String store(String keyPrefix, MultipartFile file);
    String createDownloadUrl(String fileUrl);
}