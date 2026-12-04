package com.example.shop_app.common.storage.service;

import com.example.shop_app.common.storage.dto.ImageUploadResponse;
import org.springframework.web.multipart.MultipartFile;

public interface ImageStorageService {

    ImageUploadResponse upload(MultipartFile file);

    void delete(String key);
}
