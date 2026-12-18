package com.gemstock.storage;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.gemstock.common.BadRequestException;
import com.gemstock.common.NotFoundException;

/**
 * Saves photos and certificates on local disk under random names, so a file
 * can never be reached by guessing its path. Files are only served through
 * the authenticated stone endpoints.
 */
@Service
public class FileStorageService {

    private static final Pattern SAFE_NAME = Pattern.compile("^[a-f0-9\\-]{36}\\.[a-z]{3,4}$");

    private final Path root;

    public FileStorageService(StorageProperties properties) {
        this.root = Path.of(properties.dir()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not create storage directory " + root, ex);
        }
    }

    public StoredFile store(MultipartFile file, FileKind kind) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please choose a file to upload");
        }
        try (InputStream in = file.getInputStream()) {
            return store(in, file.getOriginalFilename(), kind);
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not save file", ex);
        }
    }

    /**
     * Saves the file if its content is a format accepted for {@code kind}. The type is read
     * from the file's first bytes, so a renamed or mislabelled file is judged by what it is.
     */
    public StoredFile store(InputStream in, String originalName, FileKind kind) throws IOException {
        BufferedInputStream buffered = new BufferedInputStream(in, FileSignature.HEAD_SIZE * 2);
        buffered.mark(FileSignature.HEAD_SIZE);
        byte[] head = buffered.readNBytes(FileSignature.HEAD_SIZE);
        buffered.reset();

        String contentType = FileSignature.detect(head);
        if (contentType == null || !kind.accepts(contentType)) {
            String allowed = kind == FileKind.PHOTO ? "a JPG, PNG, WEBP, GIF or HEIC photo"
                    : "a PDF, Word document, JPG, PNG or other image";
            throw new BadRequestException("This file is not a supported type. Please upload " + allowed + ".");
        }
        String storedName = UUID.randomUUID() + "." + kind.extensionFor(contentType);
        Files.copy(buffered, root.resolve(storedName), StandardCopyOption.REPLACE_EXISTING);
        String safeOriginal = originalName == null ? storedName : Path.of(originalName).getFileName().toString();
        return new StoredFile(storedName, safeOriginal, contentType);
    }

    public Resource load(String storedName) {
        Path path = resolve(storedName);
        if (!Files.isRegularFile(path)) {
            throw new NotFoundException("File not found");
        }
        return new FileSystemResource(path);
    }

    public void delete(String storedName) {
        if (storedName == null) {
            return;
        }
        try {
            Files.deleteIfExists(resolve(storedName));
        } catch (IOException ignored) {
            // A leftover file is harmless; the record no longer points at it.
        }
    }

    private Path resolve(String storedName) {
        if (storedName == null || !SAFE_NAME.matcher(storedName).matches()) {
            throw new NotFoundException("File not found");
        }
        return root.resolve(storedName);
    }
}
