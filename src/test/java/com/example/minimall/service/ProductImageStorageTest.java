package com.example.minimall.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ProductImageStorageTest {
    @TempDir
    Path directory;

    @Test
    void storesReencodedImageUsingGeneratedName() throws Exception {
        ProductImageStorage storage = storage();
        String url = storage.save(image("jpeg"));
        assertTrue(url.matches("/uploads/products/[a-f0-9]{32}\\.png"));
        Path saved = localPath(url);
        byte[] bytes = Files.readAllBytes(saved);
        assertEquals((byte) 0x89, bytes[0]);
        assertEquals('P', (char) bytes[1]);
        assertNotNull(ImageIO.read(saved.toFile()));
        assertEquals(1, fileCount());
    }

    @Test
    void invalidUploadCreatesNoFile() {
        ProductImageStorage storage = storage();
        MockMultipartFile fake = new MockMultipartFile("file", "../../fake.png", "image/png", new byte[]{1, 2, 3});
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> storage.save(fake));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        assertFalse(Files.exists(directory.resolve("products")));
    }

    @Test
    void deletionIsLimitedToGeneratedFiles() throws Exception {
        ProductImageStorage storage = storage();
        String url = storage.save(image("png"));
        Path outside = directory.resolve("keep.txt");
        Files.writeString(outside, "keep");
        storage.deleteManagedImage("/uploads/products/../keep.txt");
        storage.deleteManagedImage(outside.toString());
        storage.deleteManagedImage(null);
        assertTrue(Files.exists(outside));
        assertTrue(Files.exists(localPath(url)));
        storage.deleteManagedImage(url);
        assertFalse(Files.exists(localPath(url)));
        assertTrue(Files.exists(outside));
    }

    @Test
    void unwritableDirectoryReturnsServerError() throws Exception {
        Files.writeString(directory.resolve("products"), "not a directory");
        ResponseStatusException error = assertThrows(
                ResponseStatusException.class, () -> storage().save(image("png")));
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, error.getStatusCode());
        assertEquals("not a directory", Files.readString(directory.resolve("products")));
    }

    private ProductImageStorage storage() {
        return new ProductImageStorage(new ProductImageService(), directory.toString());
    }

    private Path localPath(String url) {
        return directory.resolve("products").resolve(url.substring(url.lastIndexOf('/') + 1));
    }

    private long fileCount() throws Exception {
        try (var files = Files.list(directory.resolve("products"))) {
            return files.count();
        }
    }

    static MockMultipartFile image(String format) throws Exception {
        BufferedImage image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            assertTrue(ImageIO.write(image, format, out));
            return new MockMultipartFile("file", "../../client-name." + format, "image/" + format, out.toByteArray());
        } finally {
            image.flush();
        }
    }
}
