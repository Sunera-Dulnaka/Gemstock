package com.gemstock.storage;

/** A file saved on disk: its generated name, the original name and its content type. */
public record StoredFile(String storedName, String originalName, String contentType) {
}
