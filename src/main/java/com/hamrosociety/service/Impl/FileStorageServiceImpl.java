package com.hamrosociety.service.Impl;

import com.hamrosociety.exception.ApiException;
import com.hamrosociety.service.Interface.FileStorageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Slf4j
@Service
public class FileStorageServiceImpl implements FileStorageService {

    private static final long MAX_PDF_BYTES = 5 * 1024 * 1024;
    private static final int TAIL_BYTES = 1024;

    private final Path uploadDir;

    public FileStorageServiceImpl(@Value("${file.upload-dir}") String uploadDir) {
        this.uploadDir = Path.of(uploadDir).toAbsolutePath().normalize();
    }

    /** The name and content type come from the user and can lie, so the real bytes are checked. */
    @Override
    public void checkPdf(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("The registration PDF is required");
        }
        if (file.getSize() > MAX_PDF_BYTES) {
            throw ApiException.badRequest("The PDF can be at most 5 MB");
        }

        byte[] bytes = readBytes(file);
        String start = new String(bytes, 0, Math.min(5, bytes.length), StandardCharsets.ISO_8859_1);
        int tail = Math.min(TAIL_BYTES, bytes.length);
        String end = new String(bytes, bytes.length - tail, tail, StandardCharsets.ISO_8859_1);
        if (!start.equals("%PDF-") || !end.contains("%%EOF")) {
            throw ApiException.badRequest("Only a real PDF file is allowed");
        }
    }

    @Override
    public String savePdf(MultipartFile file) {
        checkPdf(file);
        String fileName = UUID.randomUUID() + ".pdf";
        Path target = uploadDir.resolve(fileName);
        try {
            Files.createDirectories(uploadDir);
            Files.write(target, file.getBytes());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        deleteIfRolledBack(target);
        return fileName;
    }

    @Override
    public Resource load(String fileName) {
        Path path = fileName == null ? null : uploadDir.resolve(fileName).normalize();
        if (path == null || !path.startsWith(uploadDir) || !Files.isRegularFile(path)) {
            throw ApiException.notFound("File");
        }
        return new FileSystemResource(path);
    }

    private byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** If the database save fails, the file must not stay behind. */
    private void deleteIfRolledBack(Path path) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_COMMITTED) {
                    return;
                }
                try {
                    Files.deleteIfExists(path);
                } catch (IOException e) {
                    log.warn("Could not delete {}", path, e);
                }
            }
        });
    }
}
