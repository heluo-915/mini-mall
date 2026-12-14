package com.example.minimall.service;

import com.example.minimall.entity.Product;
import com.example.minimall.exception.ProductNotFoundException;
import com.example.minimall.mapper.ProductMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ProductImageUploadServiceTest {
    @TempDir
    Path directory;
    private ProductMapper mapper;
    private ProductImageStorage storage;
    private ProductImageUploadService service;

    @BeforeEach
    void setUp() {
        mapper = mock(ProductMapper.class);
        storage = new ProductImageStorage(new ProductImageService(), directory.toString());
        service = new ProductImageUploadService(mapper, storage);
        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void tearDown() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            complete(TransactionSynchronization.STATUS_ROLLED_BACK);
        }
    }

    @Test
    void deletesOldImageOnlyAfterCommit() throws Exception {
        String old = prepareProduct();
        when(mapper.updateImage(eq(11L), anyString(), eq(old))).thenReturn(1);
        String uploaded = service.upload(11L, ProductImageStorageTest.image("jpeg"));
        assertTrue(exists(old));
        assertTrue(exists(uploaded));
        complete(TransactionSynchronization.STATUS_COMMITTED);
        assertFalse(exists(old));
        assertTrue(exists(uploaded));
    }

    @Test
    void rollbackRemovesNewImageAndKeepsOldImage() throws Exception {
        String old = prepareProduct();
        when(mapper.updateImage(eq(11L), anyString(), eq(old)))
                .thenThrow(new DataAccessResourceFailureException("Test database failure"));
        assertThrows(DataAccessResourceFailureException.class,
                () -> service.upload(11L, ProductImageStorageTest.image("png")));
        assertEquals(2, fileCount());
        complete(TransactionSynchronization.STATUS_ROLLED_BACK);
        assertEquals(1, fileCount());
        assertTrue(exists(old));
    }

    @Test
    void concurrentReplacementRejectsStaleUpdateAndCleansNewFile() throws Exception {
        String old = prepareProduct();
        when(mapper.updateImage(eq(11L), anyString(), eq(old))).thenReturn(0);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.upload(11L, ProductImageStorageTest.image("png")));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        complete(TransactionSynchronization.STATUS_ROLLED_BACK);
        assertEquals(1, fileCount());
        assertTrue(exists(old));
    }

    @Test
    void unknownCommitResultPreservesBothFiles() throws Exception {
        String old = prepareProduct();
        when(mapper.updateImage(eq(11L), anyString(), eq(old))).thenReturn(1);
        String uploaded = service.upload(11L, ProductImageStorageTest.image("png"));
        complete(TransactionSynchronization.STATUS_UNKNOWN);
        assertTrue(exists(old));
        assertTrue(exists(uploaded));
    }

    @Test
    void missingProductCreatesNoFile() {
        when(mapper.findById(999L)).thenReturn(null);
        assertThrows(ProductNotFoundException.class,
                () -> service.upload(999L, ProductImageStorageTest.image("png")));
        verify(mapper, never()).updateImage(anyLong(), anyString(), any());
        assertFalse(Files.exists(directory.resolve("products")));
    }

    private String prepareProduct() throws Exception {
        String old = storage.save(ProductImageStorageTest.image("png"));
        Product product = new Product();
        product.setId(11L);
        product.setImageUrl(old);
        when(mapper.findById(11L)).thenReturn(product);
        return old;
    }

    private boolean exists(String url) {
        return Files.exists(directory.resolve("products").resolve(url.substring(url.lastIndexOf('/') + 1)));
    }

    private long fileCount() throws Exception {
        try (var files = Files.list(directory.resolve("products"))) {
            return files.count();
        }
    }

    private void complete(int status) {
        for (var synchronization : TransactionSynchronizationManager.getSynchronizations()) {
            synchronization.afterCompletion(status);
        }
        TransactionSynchronizationManager.clearSynchronization();
    }
}
