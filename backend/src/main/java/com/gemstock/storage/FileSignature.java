package com.gemstock.storage;

import java.nio.charset.StandardCharsets;

/**
 * Tells a file's real format from its first bytes, so a file is judged by what it is,
 * not by its name or the type the browser claims.
 */
final class FileSignature {

    /** Bytes to read before deciding. PDF allows some leading bytes before its header. */
    static final int HEAD_SIZE = 1024;

    private FileSignature() {
    }

    /** The content type the bytes show, or null when the format is not one Gemstock stores. */
    static String detect(byte[] head) {
        if (startsWith(head, 0, 0xFF, 0xD8, 0xFF)) {
            return "image/jpeg";
        }
        if (startsWith(head, 0, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)) {
            return "image/png";
        }
        if (startsWith(head, 0, "GIF87a") || startsWith(head, 0, "GIF89a")) {
            return "image/gif";
        }
        if (startsWith(head, 0, "RIFF") && startsWith(head, 8, "WEBP")) {
            return "image/webp";
        }
        if (startsWith(head, 4, "ftyp")) {
            String brand = ascii(head, 8, 4);
            if (brand.startsWith("hei") || brand.startsWith("hev")) {
                return "image/heic";
            }
            if (brand.equals("mif1") || brand.equals("msf1")) {
                return "image/heif";
            }
            return null; // MP4 video and other ISO media files
        }
        if (startsWith(head, 0, "II*\0") || startsWith(head, 0, "MM\0*")) {
            return "image/tiff";
        }
        if (startsWith(head, 0, "BM") && head.length >= 6) {
            return "image/bmp";
        }
        if (ascii(head, 0, head.length).contains("%PDF-")) {
            return "application/pdf";
        }
        if (startsWith(head, 0, 0xD0, 0xCF, 0x11, 0xE0, 0xA1, 0xB1, 0x1A, 0xE1)) {
            return "application/msword";
        }
        if (startsWith(head, 0, "PK\u0003\u0004")) {
            return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        }
        return null;
    }

    private static boolean startsWith(byte[] data, int offset, int... expected) {
        if (data.length < offset + expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if ((data[offset + i] & 0xFF) != expected[i]) {
                return false;
            }
        }
        return true;
    }

    private static boolean startsWith(byte[] data, int offset, String expected) {
        return startsWith(data, offset, expected.chars().toArray());
    }

    private static String ascii(byte[] data, int offset, int length) {
        if (data.length < offset + length) {
            return "";
        }
        return new String(data, offset, length, StandardCharsets.ISO_8859_1);
    }
}
