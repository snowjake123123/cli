package com.huake.erp.file.util;

import com.huake.erp.file.util.ImageDownloadException.Reason;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 图片链接下载的 SSRF 防护与文件头识别；全部用地址字面量或 hosts 解析，不访问外网。
 *
 * @author kian
 */
class SafeImageDownloaderTest {

    @TempDir
    Path dir;

    @Test
    void detectsSupportedFormatsByMagicBytes() throws IOException {
        assertEquals(Optional.of("jpg"), detect(0xFF, 0xD8, 0xFF, 0xE0, 0x00, 0x10));
        assertEquals(Optional.of("png"), detect(0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D));
        assertEquals(Optional.of("gif"), detectAscii("GIF89a\u0001\u0000"));
        assertEquals(Optional.of("gif"), detectAscii("GIF87a\u0001\u0000"));
        assertEquals(Optional.of("webp"), detectAscii("RIFF$\u0000\u0000\u0000WEBPVP8 "));
        assertEquals(Optional.of("bmp"), detectAscii("BM6\u0000\u0000\u0000"));
    }

    @Test
    void rejectsNonImages() throws IOException {
        assertEquals(Optional.empty(), detectAscii("<!DOCTYPE html><html>"));
        assertEquals(Optional.empty(), detectAscii("RIFF$\u0000\u0000\u0000WAVEfmt "));
        assertEquals(Optional.empty(), detect(0xFF, 0xD8));
        assertEquals(Optional.empty(), detect());
        assertEquals(Optional.empty(), SafeImageDownloader.detectImageExtension(dir.resolve("missing.png")));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "http://127.0.0.1/a.png",
        "http://localhost/a.png",
        "http://10.0.0.1/a.png",
        "http://192.168.1.1/a.png",
        "http://169.254.169.254/latest/meta-data/",
        "http://100.100.100.200/latest/meta-data/",
        "http://[::1]/a.png",
        "https://0.0.0.0/a.png",
        "http://2130706433/a.png"
    })
    void rejectsInternalAddressesWithoutConnecting(String url) throws IOException {
        Set<Path> before = leftoverTempFiles();
        ImageDownloadException e = assertThrows(ImageDownloadException.class, () -> SafeImageDownloader.download(url));
        assertEquals(Reason.BLOCKED_ADDRESS, e.getReason());
        assertEquals(before, leftoverTempFiles(), "失败后临时文件应已删除");
    }

    @ParameterizedTest
    @ValueSource(strings = {"file:///etc/passwd", "ftp://example.com/a.png", "gopher://example.com/", "not a url", ""})
    void rejectsNonHttpUrls(String url) {
        ImageDownloadException e = assertThrows(ImageDownloadException.class, () -> SafeImageDownloader.download(url));
        assertEquals(Reason.INVALID_URL, e.getReason());
    }

    @Test
    void rejectsNullUrl() {
        ImageDownloadException e = assertThrows(ImageDownloadException.class, () -> SafeImageDownloader.download(null));
        assertEquals(Reason.INVALID_URL, e.getReason());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "127.0.0.1", "127.255.255.254", "10.1.2.3", "172.16.0.1", "172.31.255.255", "192.168.0.1",
        "169.254.169.254", "100.64.0.1", "100.100.100.200", "100.127.255.255", "0.0.0.0", "0.1.2.3",
        "224.0.0.1", "::", "::1", "fe80::1", "fc00::1", "fd12:3456::1", "ff02::1",
        "::ffff:10.0.0.1", "::ffff:169.254.169.254", "::127.0.0.1"
    })
    void blocksInternalAddresses(String literal) throws IOException {
        assertTrue(SafeImageDownloader.isBlockedAddress(InetAddress.getByName(literal)), literal);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "8.8.8.8", "1.1.1.1", "47.96.0.1", "100.63.255.255", "100.128.0.1", "172.15.255.255", "172.32.0.1",
        "2001:4860:4860::8888", "2400:3200::1", "::ffff:8.8.8.8"
    })
    void allowsPublicAddresses(String literal) throws IOException {
        assertFalse(SafeImageDownloader.isBlockedAddress(InetAddress.getByName(literal)), literal);
    }

    private Optional<String> detect(int... values) throws IOException {
        byte[] bytes = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            bytes[i] = (byte) values[i];
        }
        Path file = Files.createTempFile(dir, "img", null);
        Files.write(file, bytes);
        return SafeImageDownloader.detectImageExtension(file);
    }

    private Optional<String> detectAscii(String text) throws IOException {
        Path file = Files.createTempFile(dir, "img", null);
        Files.write(file, text.getBytes(StandardCharsets.ISO_8859_1));
        return SafeImageDownloader.detectImageExtension(file);
    }

    private static Set<Path> leftoverTempFiles() throws IOException {
        try (Stream<Path> files = Files.list(Paths.get(System.getProperty("java.io.tmpdir")))) {
            return files.filter(p -> p.getFileName().toString().startsWith("pd-import-img-")).collect(Collectors.toSet());
        }
    }
}
