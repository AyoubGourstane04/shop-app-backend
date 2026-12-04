package com.example.shop_app.common.storage.service;

import com.example.shop_app.common.storage.config.R2Properties;
import com.example.shop_app.common.storage.dto.ImageUploadResponse;
import com.example.shop_app.common.storage.exception.ImageStorageException;
import com.example.shop_app.common.storage.validation.ImageFormat;
import com.example.shop_app.common.storage.validation.ImageValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class R2ImageStorageService implements ImageStorageService{

    private final S3Client s3Client;
    private final R2Properties properties;
    private final ImageValidator imageValidator;


    @Override
    public ImageUploadResponse upload(MultipartFile file) {
        if(file == null || file.isEmpty()){
            throw new IllegalArgumentException("Image file is required");
        }

        if(file.getSize() > 5 * 1024 * 1024){
            throw new IllegalArgumentException(
                    "Image must not exceed 5 MB"
            );
        }

        byte[] bytes;

        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(
                    "Failed to read image file", e
            );
        }

        ImageFormat format = imageValidator.validate(bytes);

        String key = "products/" + UUID.randomUUID() + format.getExtension();

        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(properties.bucketName())
                .key(key)
                .contentType(format.getContentType())
                .contentLength((long) bytes.length)
                .cacheControl("public, max-age=31536000, immutable")
                .build();

        try{
            s3Client.putObject(
                    request,
                    RequestBody.fromBytes(bytes)
            );
        } catch (SdkClientException e) {
            throw new ImageStorageException(
                    "Failed to upload image to storage", e
            );
        }


        String publishUrl = properties.publicUrl().replaceAll("/+$", "");

        String imageUrl = publishUrl + "/" + key;

        return new ImageUploadResponse(key, imageUrl);
    }


    @Override
    public void delete(String key) {
        if(key == null || !key.matches("products/[a-f0-9-]{36}\\.(jpg|png|webp)")){
            throw new IllegalArgumentException("Invalid image key");
        }

        DeleteObjectRequest request = DeleteObjectRequest.builder()
                .bucket(properties.bucketName())
                .key(key)
                .build();

        s3Client.deleteObject(request);
    }


}
