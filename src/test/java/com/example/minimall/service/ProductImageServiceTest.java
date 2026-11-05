package com.example.minimall.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductImageServiceTest {

    private final ProductImageService service = new ProductImageService();

    @Test
    void rejectsNullAndEmptyFiles() {
        assertBadRequest(null, "请选择商品图片");
        assertBadRequest(new MockMultipartFile("file", new byte[0]), "请选择商品图片");
    }

    @Test
    void rejectsFilesLargerThanTwoMegabytes() {
        assertBadRequest(new MockMultipartFile(
                "file", "large.png", "image/png", new byte[2 * 1024 * 1024 + 1]
        ), "商品图片不能超过2MB");
    }

    @Test
    void acceptsRealJpegAndPng() throws IOException {
        for (String format : new String[]{"jpeg", "png"}) {
            MockMultipartFile file = new MockMultipartFile(
                    "file", "image." + format, "image/" + format,
                    imageBytes(format, 2, 2)
            );
            assertDoesNotThrow(() -> service.validateImage(file));
        }
    }

    @Test
    void checksContentInsteadOfTrustingFileNameOrContentType() throws IOException {
        assertBadRequest(new MockMultipartFile(
                "file", "fake.jpg", "image/jpeg",
                "This is not an image".getBytes(StandardCharsets.UTF_8)
        ), "仅支持JPEG和PNG");

        MockMultipartFile realPng = new MockMultipartFile(
                "file", "upload.bin", "application/octet-stream",
                imageBytes("png", 2, 2)
        );
        assertDoesNotThrow(() -> service.validateImage(realPng));
    }

    @Test
    void rejectsGifAndSvg() throws IOException {
        assertBadRequest(new MockMultipartFile(
                "file", "image.gif", "image/gif", imageBytes("gif", 2, 2)
        ), "仅支持JPEG和PNG");

        assertBadRequest(new MockMultipartFile(
                "file", "image.svg", "image/svg+xml",
                "<svg xmlns='http://www.w3.org/2000/svg'/>".getBytes(StandardCharsets.UTF_8)
        ), "仅支持JPEG和PNG");
    }

    @Test
    void rejectsDamagedPngEvenWithRecognizableHeader() throws IOException {
        byte[] valid = imageBytes("png", 2, 2);
        assertBadRequest(new MockMultipartFile(
                "file", "broken.png", "image/png", Arrays.copyOf(valid, 33)
        ), "图片无法读取或文件已损坏");
    }

    @Test
    void checksWidthAndHeightBeforeDecoding() throws IOException {
        assertBadRequest(new MockMultipartFile(
                "file", "wide.png", "image/png", imageBytes("png", 4097, 1)
        ), "4096");

        assertBadRequest(new MockMultipartFile(
                "file", "tall.png", "image/png", imageBytes("png", 1, 4097)
        ), "4096");

        MockMultipartFile atLimit = new MockMultipartFile(
                "file", "limit.png", "image/png", imageBytes("png", 4096, 1)
        );
        assertDoesNotThrow(() -> service.validateImage(atLimit));
    }

    @Test
    void convertsReadFailuresToBadRequest() {
        MockMultipartFile unreadable = new MockMultipartFile("file", new byte[]{1}) {
            @Override
            public InputStream getInputStream() throws IOException {
                throw new IOException("Test read failure");
            }
        };
        assertBadRequest(unreadable, "图片无法读取或文件已损坏");
    }

    private void assertBadRequest(MockMultipartFile file, String messagePart) {
        ResponseStatusException error = assertThrows(
                ResponseStatusException.class, () -> service.validateImage(file)
        );
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        assertTrue(error.getReason().contains(messagePart), error.getReason());
    }

    private byte[] imageBytes(String format, int width, int height) throws IOException {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            assertTrue(ImageIO.write(image, format, output));
            return output.toByteArray();
        } finally {
            image.flush();
        }
    }
}
