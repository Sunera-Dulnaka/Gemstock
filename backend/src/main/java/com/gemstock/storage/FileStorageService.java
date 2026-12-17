package com.gemstock.storage;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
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

    /** Browsers and phones sometimes send a generic type; fall back to the file extension. */
    private static final Map<String, String> TYPE_BY_EXTENSION = Map.ofEntries(
            Map.entry("jpg", "image/jpeg"), Map.entry("jpeg", "image/jpeg"), Map.entry("jfif", "image/jpeg"),
            Map.entry("png", "image/png"), Map.entry("webp", "image/webp"), Map.entry("gif", "image/gif"),
            Map.entry("heic", "image/heic"), Map.entry("heif", "image/heif"), Map.entry("tif", "image/tiff"),
            Map.entry("tiff", "image/tiff"), Map.entry("bmp", "image/bmp"), Map.entry("img", "image/jpeg"),
            Map.entry("pdf", "application/pdf"), Map.entry("doc", "application/msword"),
            Map.entry("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"));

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
        String contentType = resolveContentType(file);
        if (!kind.accepts(contentType)) {
            String allowed = kind == FileKind.PHOTO ? "JPG, PNG, WEBP, GIF or HEIC" : "PDF, Word, JPG, PNG or other image";
            throw new BadRequestException("This file type is not supported. Please upload " + allowed + ".");
        }
        try (InputStream in = file.getInputStream()) {
            return store(in, contentType, file.getOriginalFilename(), kind);
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not save file", ex);
        }
    }

    public StoredFile store(InputStream in, String contentType, String originalName, FileKind kind) throws IOException {
        String storedName = UUID.randomUUID() + "." + kind.extensionFor(contentType);
        Files.copy(in, root.resolve(storedName), StandardCopyOption.REPLACE_EXISTING);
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

    static String resolveContentType(MultipartFile file) {
        String declared = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        if ("image/jpg".equals(declared) || "image/pjpeg".equals(declared)) {
            return "image/jpeg";
        }
        if (!declared.isEmpty() && !"application/octet-stream".equals(declared)) {
            return declared;
        }
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        int dot = name.lastIndexOf('.');
        return dot < 0 ? declared : TYPE_BY_EXTENSION.getOrDefault(name.substring(dot + 1), declared);
    }
}
