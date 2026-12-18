package com.gemstock.storage;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

class FileSignatureTest {

    private static byte[] bytes(int... values) {
        byte[] out = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            out[i] = (byte) values[i];
        }
        return out;
    }

    private static byte[] ascii(String text) {
        return text.getBytes(StandardCharsets.ISO_8859_1);
    }

    @Test
    void recognisesImageFormats() {
        assertThat(FileSignature.detect(bytes(0xFF, 0xD8, 0xFF, 0xE0))).isEqualTo("image/jpeg");
        assertThat(FileSignature.detect(bytes(0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A))).isEqualTo("image/png");
        assertThat(FileSignature.detect(ascii("GIF89a..."))).isEqualTo("image/gif");
        assertThat(FileSignature.detect(ascii("RIFF\0\0\0\0WEBPVP8 "))).isEqualTo("image/webp");
        assertThat(FileSignature.detect(ascii("\0\0\0\u0018ftypheic"))).isEqualTo("image/heic");
        assertThat(FileSignature.detect(ascii("\0\0\0\u0018ftypmif1"))).isEqualTo("image/heif");
        assertThat(FileSignature.detect(ascii("II*\0"))).isEqualTo("image/tiff");
        assertThat(FileSignature.detect(ascii("MM\0*"))).isEqualTo("image/tiff");
        assertThat(FileSignature.detect(ascii("BM6\0\0\0"))).isEqualTo("image/bmp");
    }

    @Test
    void recognisesDocuments() {
        assertThat(FileSignature.detect(ascii("%PDF-1.7"))).isEqualTo("application/pdf");
        assertThat(FileSignature.detect(ascii("\r\n%PDF-1.4"))).isEqualTo("application/pdf");
        assertThat(FileSignature.detect(bytes(0xD0, 0xCF, 0x11, 0xE0, 0xA1, 0xB1, 0x1A, 0xE1)))
                .isEqualTo("application/msword");
        assertThat(FileSignature.detect(ascii("PK\u0003\u0004")))
                .isEqualTo("application/vnd.openxmlformats-officedocument.wordprocessingml.document");
    }

    @Test
    void unknownOrShortContentIsNotRecognised() {
        assertThat(FileSignature.detect(new byte[0])).isNull();
        assertThat(FileSignature.detect(bytes(1, 2, 3))).isNull();
        assertThat(FileSignature.detect(ascii("MZ\u0090\0"))).isNull(); // a Windows program
        assertThat(FileSignature.detect(ascii("<html><script>"))).isNull();
        assertThat(FileSignature.detect(ascii("RIFF\0\0\0\0WAVE"))).isNull(); // RIFF but not WebP
    }
}
