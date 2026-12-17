package com.gemstock.storage;

import java.util.Map;
import java.util.Set;

/** What a file is for, and which formats are accepted for it. */
public enum FileKind {

    PHOTO(Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp",
            "image/gif", "gif",
            "image/heic", "heic",
            "image/heif", "heif")),

    CERTIFICATE(Map.ofEntries(
            Map.entry("image/jpeg", "jpg"),
            Map.entry("image/png", "png"),
            Map.entry("image/webp", "webp"),
            Map.entry("image/heic", "heic"),
            Map.entry("image/tiff", "tiff"),
            Map.entry("image/bmp", "bmp"),
            Map.entry("application/pdf", "pdf"),
            Map.entry("application/msword", "doc"),
            Map.entry("application/vnd.openxmlformats-officedocument.wordprocessingml.document", "docx")));

    private final Map<String, String> extensions;

    FileKind(Map<String, String> extensions) {
        this.extensions = extensions;
    }

    public boolean accepts(String contentType) {
        return contentType != null && extensions.containsKey(contentType);
    }

    public String extensionFor(String contentType) {
        return extensions.get(contentType);
    }

    public Set<String> contentTypes() {
        return extensions.keySet();
    }
}
