package com.huake.erp.common.tools.util;

import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;

/**
 * 基于 byte[] 的 MultipartFile 实现
 * <p>用于将内存中的文件字节数组包装为 MultipartFile，以复用现有文件上传接口</p>
 *
 * @author kimi
 * @since 2026-06-12
 **/
public class ByteArrayMultipartFile implements MultipartFile {

    private final byte[] content;
    private final String name;
    private final String originalFilename;
    private final String contentType;

    public ByteArrayMultipartFile(byte[] content, String originalFilename) {
        this.content = content;
        this.name = originalFilename;
        this.originalFilename = originalFilename;
        this.contentType = resolveContentType(originalFilename);
    }

    private String resolveContentType(String filename) {
        if (filename == null) {
            return "application/octet-stream";
        }
        String ext = filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
        return switch (ext) {
            case "pdf" -> "application/pdf";
            case "ofd" -> "application/ofd";
            case "xml" -> "application/xml";
            default -> "application/octet-stream";
        };
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getOriginalFilename() {
        return originalFilename;
    }

    @Override
    public String getContentType() {
        return contentType;
    }

    @Override
    public boolean isEmpty() {
        return content == null || content.length == 0;
    }

    @Override
    public long getSize() {
        return content == null ? 0 : content.length;
    }

    @Override
    public byte[] getBytes() throws IOException {
        return content;
    }

    @Override
    public InputStream getInputStream() throws IOException {
        return new ByteArrayInputStream(content);
    }

    @Override
    public void transferTo(File dest) throws IOException, IllegalStateException {
        throw new UnsupportedOperationException("transferTo is not supported");
    }
}
