package com.example.shop_app.common.storage.validation;

import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Locale;

@Component
public class ImageValidator {

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;
    private static final int MAX_DIMENSION = 8192;
    private static final long MAX_PIXELS = 24_000_000L;

    public ImageFormat validate(byte[] bytes){
        if(bytes == null || bytes.length == 0){
            throw new IllegalArgumentException(
                    "Image file is required"
            );
        }

        if(bytes.length > MAX_FILE_SIZE){
            throw new IllegalArgumentException(
                    "Image must not exceed 5 MB"
            );
        }

        try(var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))){
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);

            if(!readers.hasNext()){
                throw new IllegalArgumentException(
                        "Invalid or unsupported image"
                );
            }

            ImageReader reader = readers.next();

            try {
                reader.setInput(input);

                ImageFormat format = switch (reader.getFormatName().toLowerCase(Locale.ROOT)){
                    case "jpeg", "jpg" -> ImageFormat.JPEG;
                    case "png" -> ImageFormat.PNG;
                    case "webp" -> ImageFormat.WEBP;
                    default -> throw new IllegalArgumentException(
                            "Only JPEG, PNG and WebP are supported"
                    );
                };

                int width = reader.getWidth(0);
                int height = reader.getHeight(0);

                if(width <= 0
                        || height <= 0
                        || width > MAX_DIMENSION
                        || height > MAX_DIMENSION
                        || (long) width * height > MAX_PIXELS){

                    throw new IllegalArgumentException(
                            "Image dimensions exceed allowed limits"
                    );
                }

                var image = reader.read(0);

                if(image == null){
                    throw new IllegalArgumentException(
                            "Invalid image content"
                    );
                }

                image.flush();

                return format;

            }finally {
                reader.dispose();
            }
        }catch (IOException e){
            throw new IllegalArgumentException(
                    "Invalid or corrupted image", e
            );
        }

    }



}
